package com.linuxrm.danmaku.notifier

import android.animation.Animator
import android.animation.ObjectAnimator
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.res.Configuration
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.Paint
import android.graphics.Canvas
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.lang.ref.WeakReference
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable

internal object DanmakuStyle {
	const val PAD_H_DP = 10f
	const val PAD_V_DP = 4f
	const val CORNER_DP = 12f
	const val ICON_SCALE = 1.3f
	const val ICON_GAP_DP = 6f
	fun row(ctx : Context, density : Float, bgColor : Int, hdr : Boolean) : LinearLayout = LinearLayout(ctx).apply { applyRow(this, density, bgColor, hdr) }
	fun applyRow(v : LinearLayout, density : Float, bgColor : Int, hdr : Boolean) {
		v.orientation = LinearLayout.HORIZONTAL
		v.gravity = Gravity.CENTER_VERTICAL
		v.setPadding((PAD_H_DP * density).toInt(), (PAD_V_DP * density).toInt(), (PAD_H_DP * density).toInt(), (PAD_V_DP * density).toInt())
		v.background = background(bgColor, hdr, density)
	}

	fun iconGap(density : Float) : Int = (ICON_GAP_DP * density).toInt()
	fun iconParams(sizePx : Int, gapPx : Int) : LinearLayout.LayoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply { marginEnd = gapPx }
	fun iconView(ctx : Context, sizePx : Int, icon : Drawable?, hdr : Boolean) : View {
		if (icon != null) return ImageView(ctx).apply {
			setImageDrawable(if (hdr) Hdr.brighten(icon, sizePx, Hdr.GAIN, ctx.resources) else icon)
			scaleType = ImageView.ScaleType.FIT_CENTER
		}
		val night = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
		val color = iconBg(night)
		return View(ctx).apply {
			background = if (hdr && Hdr.canPack()) HdrBgDrawable(color, sizePx / 2f, Hdr.GAIN)
			else GradientDrawable().apply {
				shape = GradientDrawable.OVAL
				setColor(color)
			}
		}
	}

	fun textView(ctx : Context, text : String, sizePx : Float, textColor : Int, borderColor : Int, borderWidthPx : Float, hdr : Boolean) : TextView = (if (borderColor != 0 || hdr) OutlineTextView(ctx).apply {
		if (borderColor != 0) {
			outlineColor = borderColor
			outlineWidth = borderWidthPx
		}
		if (hdr) hdrGain = Hdr.GAIN
	} else TextView(ctx)).apply {
		this.text = text
		setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx)
		setTextColor(textColor)
		isSingleLine = true
	}

	fun avatar(ctx : Context, label : String?) : Drawable {
		val density = ctx.resources.displayMetrics.density
		val night = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
		val bg = iconBg(night)
		val fg = iconFg(night)
		val size = (density * 96).toInt()
		val bmp = createBitmap(size, size)
		val c = Canvas(bmp)
		val paint = Paint(Paint.ANTI_ALIAS_FLAG)
		paint.color = bg
		c.drawCircle(size / 2f, size / 2f, size / 2f, paint)
		paint.color = fg
		val raw = label?.trim().orEmpty()
		val first = raw.firstOrNull()
		val initial = if (first != null && first.isLetterOrDigit()) first.toString() else null
		if (initial != null) {
			paint.textAlign = Paint.Align.CENTER
			paint.textSize = size * 0.56f
			val fm = paint.fontMetrics
			c.drawText(initial, size / 2f, size / 2f - (fm.ascent + fm.descent) / 2f, paint)
		} else {
			c.drawCircle(size / 2f, size * 0.40f, size * 0.17f, paint)
			c.drawCircle(size / 2f, size * 0.95f, size * 0.34f, paint)
		}
		return bmp.toDrawable(ctx.resources)
	}

	fun background(bgColor : Int, hdr : Boolean, density : Float) : Drawable? = when {
		bgColor == 0 -> null
		hdr -> HdrBgDrawable(bgColor, CORNER_DP * density, Hdr.GAIN)
		else -> GradientDrawable().apply {
			setColor(bgColor)
			cornerRadius = CORNER_DP * density
		}
	}

	fun iconBg(night : Boolean) : Int = if (night) 0xFF202124.toInt() else 0xFFFFFFFF.toInt()
	fun iconFg(night : Boolean) : Int = if (night) 0xFFFFFFFF.toInt() else 0xFF202124.toInt()
}

object DanmakuManager {
	private val main = Handler(Looper.getMainLooper())
	private const val MAX_ROWS = 24
	private val rowBusyUntil = LongArray(MAX_ROWS)
	private var wmRef : WeakReference<WindowManager>? = null
	private var rootRef : WeakReference<FrameLayout>? = null
	private var attached = false
	private var baseCtxRef : WeakReference<Context>? = null
	private var accCtxRef : WeakReference<Context>? = null
	private var active = 0
	private var rootHdr = false
	private var windowDisplayId = Display.DEFAULT_DISPLAY
	private var targetDisplay : Display? = null
	private var displayListener : DisplayManager.DisplayListener? = null
	private var screenReceiver : BroadcastReceiver? = null
	private var screenOn = true
	private val runningAnimators = ArrayList<ObjectAnimator>()

	private class Root(ctx : Context) : FrameLayout(ctx) {
		var onVis : ((Int) -> Unit)? = null
		override fun onWindowVisibilityChanged(visibility : Int) {
			super.onWindowVisibilityChanged(visibility)
			onVis?.invoke(visibility)
		}
	}

	fun show(context : Context?, text : String?, icon : Drawable? = null) {
		val ctx = context?.applicationContext ?: return
		baseCtxRef = WeakReference(ctx)
		if (text.isNullOrBlank() && icon == null) return
		if (accCtxRef?.get() == null && ! Settings.canDrawOverlays(ctx)) return
		if (Looper.myLooper() != Looper.getMainLooper()) {
			main.post { show(ctx, text, icon) }
			return
		}
		observeScreen(ctx)
		if (! canShow(ctx)) return
		try {
			active ++
			ensureRoot(ctx)
			addDanmaku(ctx, text, icon)
		} catch (_ : Throwable) {
			active = (active - 1).coerceAtLeast(0)
			attached = false
		}
	}

	fun isAttached() : Boolean = attached && rootRef?.get()?.isAttachedToWindow == true
	fun setAccessibility(ctx : Context?) {
		if (accCtxRef?.get() === ctx) return
		accCtxRef = ctx?.let { WeakReference(it) }
		main.post {
			val ctxNow = accCtxRef?.get() ?: baseCtxRef?.get() ?: return@post
			rebuildNow(ctxNow)
		}
	}

	private fun clearRows() {
		runningAnimators.forEach { runCatching { it.cancel() } }
		runningAnimators.clear()
		active = 0
		rowBusyUntil.fill(0L)
	}

	private fun hideAll() {
		clearRows()
		teardown()
	}

	private fun observeScreen(ctx : Context) {
		if (screenReceiver != null) return
		val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
		screenOn = pm?.isInteractive ?: true
		val r = object : BroadcastReceiver() {
			override fun onReceive(c : Context?, i : Intent?) {
				when (i?.action) {
					Intent.ACTION_SCREEN_OFF -> {
						screenOn = false
						hideAll()
					}
					Intent.ACTION_SCREEN_ON -> screenOn = true
					Intent.ACTION_USER_PRESENT -> screenOn = pm?.isInteractive ?: true
				}
			}
		}
		val f = IntentFilter().apply {
			addAction(Intent.ACTION_SCREEN_OFF)
			addAction(Intent.ACTION_SCREEN_ON)
			addAction(Intent.ACTION_USER_PRESENT)
		}
		runCatching { ContextCompat.registerReceiver(ctx, r, f, ContextCompat.RECEIVER_NOT_EXPORTED) }
		screenReceiver = r
	}

	private fun canShow(ctx : Context) : Boolean {
		if (! screenOn) return false
		val km = ctx.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
		return km?.isKeyguardLocked != true
	}

	private fun teardown() {
		val r = rootRef?.get()
		val w = wmRef?.get()
		rootRef = null
		wmRef = null
		attached = false
		rootHdr = false
		if (r != null && w != null) {
			try {
				w.removeView(r)
			} catch (_ : Throwable) {
			}
		}
	}

	fun rebuild(context : Context?) {
		val app = (context?.applicationContext ?: baseCtxRef?.get()) ?: return
		baseCtxRef = WeakReference(app)
		main.post { rebuildNow(app) }
	}

	private fun rebuildNow(app : Context) {
		clearRows()
		teardown()
		if (! Prefs.enabled(app) || ! canShow(app)) return
		try {
			ensureRoot(app)
		} catch (_ : Throwable) {
			attached = false
		}
	}

	fun canShowNow(ctx : Context) : Boolean = canShow(ctx)
	@Suppress("DEPRECATION") private fun legacyOverlayType() : Int = WindowManager.LayoutParams.TYPE_PHONE
	private fun ensureRoot(appCtx : Context) {
		val hdrOn = Prefs.hdr(appCtx) && Hdr.supports(appCtx)
		val acc = accCtxRef?.get()
		var base = acc ?: appCtx
		watchDisplays(appCtx)
		val ext = pickPresentationDisplay(base)
		val targetDisplayId = ext?.displayId ?: Display.DEFAULT_DISPLAY
		targetDisplay = ext
		if (ext != null) {
			base = runCatching { base.createDisplayContext(ext) }.getOrDefault(base)
		}
		if (rootRef?.get() != null && attached && rootHdr == hdrOn && windowDisplayId == targetDisplayId) return
		if (rootRef?.get() != null) teardown()
		val ctx = base
		val windowManager = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
		wmRef = WeakReference(windowManager)
		val container = FrameLayout(ctx)
		container.clipChildren = false
		container.setPadding(0, initialTopInset(windowManager, appCtx), 0, 0)
		container.setOnApplyWindowInsetsListener { v, insets ->
			val compat = WindowInsetsCompat.toWindowInsetsCompat(insets, v)
			var top = compat.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()).top
			if (top == 0 && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) top = Prefs.statusInset(appCtx)
			if (v.paddingTop != top) v.setPadding(0, top, 0, 0)
			insets
		}
		val lp = WindowManager.LayoutParams()
		lp.type = if (acc != null) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
		else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
		else legacyOverlayType()
		lp.format = if (hdrOn) PixelFormat.RGBA_F16 else PixelFormat.TRANSLUCENT
		if (hdrOn) {
			runCatching { lp.colorMode = ActivityInfo.COLOR_MODE_HDR }
		}
		if (hdrOn && Build.VERSION.SDK_INT >= 37) {
			runCatching { lp.desiredHdrHeadroom = Hdr.HEADROOM }
		}
		lp.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
		lp.gravity = Gravity.TOP or Gravity.START
		lp.width = WindowManager.LayoutParams.MATCH_PARENT
		lp.height = WindowManager.LayoutParams.MATCH_PARENT
		lp.packageName = ctx.packageName
		lp.alpha = 1f
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
			lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
		}
		try {
			windowManager.addView(container, lp)
		} catch (t : Throwable) {
			if (! hdrOn) throw t
			lp.format = PixelFormat.TRANSLUCENT
			windowManager.addView(container, lp)
		}
		rootRef = WeakReference(container)
		attached = true
		rootHdr = hdrOn
		windowDisplayId = targetDisplayId
		rowBusyUntil.fill(0L)
	}

	private fun initialTopInset(wm : WindowManager, ctx : Context) : Int {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
			val t = runCatching {
				wm.currentWindowMetrics.windowInsets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout()).top
			}.getOrDefault(0)
			if (t > 0) return t
		}
		return Prefs.statusInset(ctx)
	}

	private fun metricsOf(display : Display?, ctx : Context) : DisplayMetrics {
		val dm = DisplayMetrics()
		val owner = display?.let { runCatching { ctx.createDisplayContext(it) }.getOrNull() } ?: ctx
		dm.setTo(owner.resources.displayMetrics)
		if (display == null) return dm
		val mode = runCatching { display.mode }.getOrNull()
		if (mode != null && mode.physicalWidth > 0 && mode.physicalHeight > 0) {
			dm.widthPixels = mode.physicalWidth
			dm.heightPixels = mode.physicalHeight
		}
		return dm
	}

	private fun pickPresentationDisplay(ctx : Context) : Display? {
		val dm = ctx.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return null
		return dm.displays.filter {
			it.displayId != Display.DEFAULT_DISPLAY && it.state == Display.STATE_ON && (it.flags and Display.FLAG_PRESENTATION) != 0
		}.minByOrNull { it.displayId }
	}

	private fun watchDisplays(ctx : Context) {
		if (displayListener != null) return
		val dm = ctx.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return
		val l = object : DisplayManager.DisplayListener {
			override fun onDisplayAdded(displayId : Int) = onDisplaysChanged()
			override fun onDisplayRemoved(displayId : Int) = onDisplaysChanged()
			override fun onDisplayChanged(displayId : Int) = onDisplaysChanged()
		}
		runCatching { dm.registerDisplayListener(l, main) }
		displayListener = l
	}

	private fun onDisplaysChanged() {
		val c = baseCtxRef?.get() ?: return
		val target = pickPresentationDisplay(c)?.displayId ?: Display.DEFAULT_DISPLAY
		if (target == windowDisplayId) return
		rebuild(c)
	}

	private fun addDanmaku(ctx : Context, text : String?, icon : Drawable?) {
		val container = rootRef?.get() ?: run {
			active = (active - 1).coerceAtLeast(0)
			return
		}
		val alphaValue = Prefs.alpha(ctx)
		val sizeSp = Prefs.textSize(ctx)
		val speedDp = Prefs.speed(ctx)
		val pos = Prefs.position(ctx)
		val textColor = Prefs.textColor(ctx)
		val borderColor = Prefs.borderColor(ctx)
		val borderWidthDp = Prefs.borderWidth(ctx)
		val bgColor = Prefs.bgColor(ctx)
		val dm = metricsOf(targetDisplay, ctx)
		val baseDm = metricsOf(null, baseCtxRef?.get() ?: ctx)
		val dpiRatio = if (targetDisplay != null && dm.xdpi > 0f && baseDm.xdpi > 0f) (dm.xdpi / baseDm.xdpi).coerceIn(0.5f, 2.5f) else 1f
		val fontScale = ctx.resources.configuration.fontScale.takeIf { it > 0f } ?: 1f
		val density = baseDm.density * dpiRatio
		val scaled = density * fontScale
		val hdrOn = Prefs.hdr(ctx) && Hdr.supports(ctx)
		val padV = (DanmakuStyle.PAD_V_DP * density).toInt()
		val rowView = DanmakuStyle.row(ctx, density, bgColor, hdrOn).apply {
			this.alpha = (alphaValue / 255f).coerceIn(0f, 1f)
		}
		val iconSize = (sizeSp * scaled * DanmakuStyle.ICON_SCALE).toInt().coerceAtLeast((16 * density).toInt())
		if (icon != null) {
			rowView.addView(DanmakuStyle.iconView(ctx, iconSize, icon, hdrOn), DanmakuStyle.iconParams(iconSize, DanmakuStyle.iconGap(density)))
		}
		if (! text.isNullOrEmpty()) {
			rowView.addView(DanmakuStyle.textView(ctx, text, sizeSp * scaled, textColor, borderColor, borderWidthDp * density, hdrOn))
		}
		val screenW = container.width.takeIf { it > 0 } ?: dm.widthPixels
		val screenH = container.height.takeIf { it > 0 } ?: dm.heightPixels
		val rowHeight = (sizeSp * scaled * 1.55f + padV * 2 + 6 * density).toInt().coerceAtLeast((24 * density).toInt())
		rowView.layoutDirection = View.LAYOUT_DIRECTION_LTR
		rowView.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
		val rowW = rowView.measuredWidth.coerceAtLeast(1)
		val rowH = rowView.measuredHeight.coerceAtLeast(rowHeight)
		val usable = (screenH - rowHeight).coerceAtLeast(1)
		val startY = usable * pos.coerceIn(0, 100) / 100
		val rows = ((screenH - startY) / rowHeight).coerceIn(1, MAX_ROWS)
		val speedPxPerSec = (speedDp * density).coerceAtLeast(1f)
		val roughMs = (screenW * 2f / speedPxPerSec * 1000f).toLong().coerceAtLeast(400L)
		val now = System.currentTimeMillis()
		var row = - 1
		var earliest = Long.MAX_VALUE
		var earliestRow = 0
		for (i in 0 until rows) {
			if (rowBusyUntil[i] <= now) {
				row = i
				break
			}
			if (rowBusyUntil[i] < earliest) {
				earliest = rowBusyUntil[i]
				earliestRow = i
			}
		}
		if (row < 0) row = earliestRow
		rowBusyUntil[row] = now + roughMs + 300L
		val lp = FrameLayout.LayoutParams(rowW, rowH).apply {
			gravity = Gravity.TOP or Gravity.START
			topMargin = startY + row * rowHeight
		}
		rowView.translationX = 10000f
		container.addView(rowView, lp)
		rowView.post {
			val from = screenW.toFloat()
			val target = - rowW.toFloat()
			val durationMs = ((screenW + rowW) / speedPxPerSec * 1000f).toLong().coerceAtLeast(400L)
			rowBusyUntil[row] = System.currentTimeMillis() + durationMs + 300L
			rowView.translationX = from
			val anim = ObjectAnimator.ofFloat(rowView, "translationX", from, target)
			anim.duration = durationMs
			anim.interpolator = LinearInterpolator()
			anim.addListener(object : android.animation.AnimatorListenerAdapter() {
				override fun onAnimationEnd(animation : Animator) {
					runningAnimators.remove(anim)
					try {
						rootRef?.get()?.removeView(rowView)
					} catch (_ : Throwable) {
					}
					active = (active - 1).coerceAtLeast(0)
				}
			})
			anim.addListener(object : android.animation.AnimatorListenerAdapter() {
				override fun onAnimationCancel(animation : Animator) {
					runningAnimators.remove(anim)
				}
			})
			runningAnimators.add(anim)
			anim.start()
		}
	}
}
