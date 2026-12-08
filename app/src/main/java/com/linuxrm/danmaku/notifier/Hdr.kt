package com.linuxrm.danmaku.notifier

import android.graphics.Bitmap
import android.content.res.Resources
import androidx.core.graphics.drawable.toDrawable
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.Build
import android.graphics.ColorSpace
import android.graphics.Color
import androidx.core.graphics.createBitmap

object Hdr {
	const val GAIN = 2.0f
	const val HEADROOM = 2.5f
	fun canPack() : Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
	fun versionOk() : Boolean = Build.VERSION.SDK_INT >= 34
	fun anyDisplaySupports(ctx : android.content.Context) : Boolean {
		if (! versionOk()) return false
		val dm = ctx.getSystemService(android.hardware.display.DisplayManager::class.java) ?: return false
		return dm.displays.any { d ->
			runCatching { hdrTypes(d)?.isNotEmpty() == true }.getOrDefault(false)
		}
	}

	private fun hdrTypes(d : android.view.Display) : IntArray? = if (Build.VERSION.SDK_INT >= 34) runCatching { d.mode?.supportedHdrTypes }.getOrNull() else null
	fun supports(ctx : android.content.Context) : Boolean = versionOk() && anyDisplaySupports(ctx)
	fun activeOn(ctx : android.content.Context) : Boolean {
		if (! versionOk()) return false
		val d = (ctx as? android.app.Activity)?.display ?: return false
		return runCatching { d.isHdr }.getOrDefault(false)
	}

	fun brighten(src : Drawable, sizePx : Int, gain : Float, res : Resources) : Drawable {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return src
		val size = sizePx.coerceIn(1, 512)
		val flat = createBitmap(size, size)
		val c0 = Canvas(flat)
		val iw = src.intrinsicWidth
		val ih = src.intrinsicHeight
		if (iw > 0 && ih > 0) {
			val sc = minOf(size.toFloat() / iw, size.toFloat() / ih)
			val w = (iw * sc).toInt().coerceAtLeast(1)
			val h = (ih * sc).toInt().coerceAtLeast(1)
			val l = (size - w) / 2
			val t = (size - h) / 2
			src.setBounds(l, t, l + w, t + h)
		} else {
			src.setBounds(0, 0, size, size)
		}
		src.draw(c0)
		val wide = createBitmap(size, size, Bitmap.Config.RGBA_F16, true, ColorSpace.get(ColorSpace.Named.EXTENDED_SRGB))
		val c1 = Canvas(wide)
		val p = Paint().apply { style = Paint.Style.FILL; isAntiAlias = false }
		val px = IntArray(size * size)
		flat.getPixels(px, 0, size, 0, 0, size, size)
		for (y in 0 until size) {
			var x = 0
			val base = y * size
			while (x < size) {
				val argb = px[base + x]
				var x2 = x + 1
				while (x2 < size && px[base + x2] == argb) x2 ++
				if (Color.alpha(argb) != 0) {
					p.setColor(pack(argb, gain))
					c1.drawRect(x.toFloat(), y.toFloat(), x2.toFloat(), y + 1f, p)
				}
				x = x2
			}
		}
		return wide.toDrawable(res)
	}

	fun pack(argb : Int, gain : Float) : Long {
		if (! canPack()) return argb.toLong()
		val a = Color.alpha(argb) / 255f
		val r = Color.red(argb) / 255f * gain
		val g = Color.green(argb) / 255f * gain
		val b = Color.blue(argb) / 255f * gain
		return Color.pack(r, g, b, a, ColorSpace.get(ColorSpace.Named.EXTENDED_SRGB))
	}
}

class HdrBgDrawable(argb : Int, private val radius : Float, private val gain : Float) : Drawable() {
	private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
		style = Paint.Style.FILL
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) setColor(Hdr.pack(argb, gain))
		else color = argb
	}
	private val rect = RectF()
	override fun draw(canvas : Canvas) {
		val b = bounds
		if (b.isEmpty) return
		rect.set(b)
		canvas.drawRoundRect(rect, radius, radius, paint)
	}

	override fun setAlpha(alpha : Int) {
		paint.alpha = alpha
		invalidateSelf()
	}

	override fun getAlpha() : Int = paint.alpha
	override fun setColorFilter(colorFilter : ColorFilter?) {
		paint.colorFilter = colorFilter
		invalidateSelf()
	}

	@Deprecated("Drawable 的不透明度机制已废弃", ReplaceWith("PixelFormat.TRANSLUCENT")) override fun getOpacity() : Int = PixelFormat.TRANSLUCENT
}
