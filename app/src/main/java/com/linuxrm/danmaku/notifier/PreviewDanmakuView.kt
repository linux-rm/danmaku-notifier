package com.linuxrm.danmaku.notifier

import android.content.Context
import android.graphics.drawable.Drawable
import android.widget.LinearLayout

class PreviewDanmakuView(context : Context) : LinearLayout(context) {
	fun bind(sizeSp : Int, alphaInt : Int, textColor : Int, borderColor : Int, borderWidthDp : Float, bgColor : Int, showIcon : Boolean, text : String, hdr : Boolean, title : String = "", icon : Drawable? = null) {
		val density = resources.displayMetrics.density
		val sizePx = sizeSp.toFloat() * resources.displayMetrics.density * resources.configuration.fontScale
		removeAllViews()
		DanmakuStyle.applyRow(this, density, bgColor, hdr)
		if (showIcon) {
			val s = (sizePx * DanmakuStyle.ICON_SCALE).toInt()
			addView(DanmakuStyle.iconView(context, s, icon, hdr), DanmakuStyle.iconParams(s, DanmakuStyle.iconGap(density)))
		}
		val composed = if (title.isNotEmpty() && text.isNotEmpty()) "$title${context.getString(R.string.title_separator)}$text"
		else title.ifEmpty { text }
		addView(DanmakuStyle.textView(context, composed, sizePx, textColor, borderColor, borderWidthDp * density, hdr))
		alpha = (alphaInt / 255f).coerceIn(0f, 1f)
	}
}
