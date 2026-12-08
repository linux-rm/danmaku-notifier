package com.linuxrm.danmaku.notifier

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import android.text.Layout
import android.text.TextPaint
import android.view.ContextThemeWrapper
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.graphics.createBitmap

class OutlineTextView(context : Context) : AppCompatTextView(themedContext(context)) {
	var outlineColor : Int = 0
		set(v) {
			field = v
			invalidateCache()
		}
	var outlineWidth : Float = 0f
		set(v) {
			field = v
			invalidateCache()
		}
	var hdrGain : Float = 0f
		set(v) {
			field = v
			invalidateCache()
		}
	private var fillColor : Int = Color.WHITE
	private var cache : Bitmap? = null
	private val cachePaint = Paint(Paint.FILTER_BITMAP_FLAG)
	override fun onTextChanged(text : CharSequence?, start : Int, lengthBefore : Int, lengthAfter : Int) {
		super.onTextChanged(text, start, lengthBefore, lengthAfter)
		invalidateCache()
	}

	override fun setTextColor(color : Int) {
		fillColor = color
		super.setTextColor(color)
		invalidateCache()
	}

	override fun onSizeChanged(w : Int, h : Int, oldw : Int, oldh : Int) {
		super.onSizeChanged(w, h, oldw, oldh)
		invalidateCache()
	}

	override fun onDetachedFromWindow() {
		cache?.recycle()
		cache = null
		super.onDetachedFromWindow()
	}

	private fun invalidateCache() {
		cache?.recycle()
		cache = null
		invalidate()
	}

	private fun outlineEnabled() : Boolean = outlineColor != 0 && outlineWidth > 0f && Color.alpha(outlineColor) > 0
	override fun onDraw(canvas : Canvas) {
		val lay = layout ?: run { super.onDraw(canvas); return }
		if (width <= 0 || height <= 0) {
			super.onDraw(canvas)
			return
		}
		if (hdrGain > 1f && Hdr.canPack()) {
			drawOutline(canvas, lay)
			drawFillHdr(canvas, lay)
			return
		}
		if (! outlineEnabled()) {
			super.onDraw(canvas)
			return
		}
		if (width.toLong() * height <= MAX_CACHE_PIXELS) {
			val bmp = cache ?: renderToBitmap(lay).also { cache = it }
			canvas.drawBitmap(bmp, 0f, 0f, cachePaint)
		} else {
			drawOutline(canvas, lay)
			drawFill(canvas, lay)
		}
	}

	private fun renderToBitmap(lay : Layout) : Bitmap {
		val bmp = createBitmap(width, height, Bitmap.Config.ARGB_8888)
		val c = Canvas(bmp)
		drawOutline(c, lay)
		drawFill(c, lay)
		return bmp
	}

	private fun drawOutline(c : Canvas, lay : Layout) {
		val tp : TextPaint = paint
		val stroke = Paint(tp).apply {
			style = Paint.Style.STROKE
			strokeWidth = outlineWidth * 2f
			strokeJoin = Paint.Join.ROUND
			strokeCap = Paint.Cap.ROUND
			if (hdrGain > 1f && Hdr.canPack()) setColor(Hdr.pack(outlineColor, hdrGain))
			else color = outlineColor
			isAntiAlias = true
			clearShadowLayer()
		}
		val px = compoundPaddingLeft.toFloat()
		val py = extendedPaddingTop.toFloat()
		val path = Path()
		val src = text?.toString().orEmpty()
		for (i in 0 until lay.lineCount) {
			val st = lay.getLineStart(i)
			val en = lay.getLineEnd(i)
			if (en <= st || en > src.length) continue
			path.reset()
			tp.getTextPath(src, st, en, px + lay.getLineLeft(i), py + lay.getLineBaseline(i), path)
			c.drawPath(path, stroke)
		}
	}

	private fun drawFill(c : Canvas, lay : Layout) {
		val p = Paint(paint).apply {
			style = Paint.Style.FILL
			isAntiAlias = true
			clearShadowLayer()
			color = fillColor
		}
		val src = text?.toString().orEmpty()
		val px = compoundPaddingLeft.toFloat()
		val py = extendedPaddingTop.toFloat()
		for (i in 0 until lay.lineCount) {
			val st = lay.getLineStart(i)
			val en = lay.getLineEnd(i)
			if (en <= st || en > src.length) continue
			c.drawText(src, st, en, px + lay.getLineLeft(i), py + lay.getLineBaseline(i), p)
		}
	}

	private fun drawFillHdr(c : Canvas, lay : Layout) {
		val p = Paint(paint).apply {
			style = Paint.Style.FILL
			isAntiAlias = true
			clearShadowLayer()
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) setColor(Hdr.pack(fillColor, hdrGain))
			else color = fillColor
		}
		val src = text?.toString().orEmpty()
		val px = compoundPaddingLeft.toFloat()
		val py = extendedPaddingTop.toFloat()
		for (i in 0 until lay.lineCount) {
			val st = lay.getLineStart(i)
			val en = lay.getLineEnd(i)
			if (en <= st || en > src.length) continue
			c.drawText(src, st, en, px + lay.getLineLeft(i), py + lay.getLineBaseline(i), p)
		}
	}

	private companion object {
		const val MAX_CACHE_PIXELS = 300_000L
		fun themedContext(context : Context) : Context = ContextThemeWrapper(context, androidx.appcompat.R.style.Theme_AppCompat)
	}
}
