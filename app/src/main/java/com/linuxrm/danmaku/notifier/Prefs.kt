package com.linuxrm.danmaku.notifier

import android.content.Context
import androidx.core.content.edit

object Prefs {
	const val FILE = "cfg"
	const val SCOPE_ALL = 0
	const val SCOPE_INCLUDE = 1
	const val SCOPE_EXCLUDE = 2
	private fun sp(c : Context) = c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
	fun scope(c : Context) : Int = sp(c).getInt("scope", SCOPE_ALL)
	fun setScope(c : Context, v : Int) = sp(c).edit { putInt("scope", v) }
	fun apps(c : Context) : Set<String> = (sp(c).getStringSet("apps", null) ?: emptySet()).toSet()
	fun setApps(c : Context, v : Set<String>) = sp(c).edit { putStringSet("apps", HashSet(v)) }
	fun alpha(c : Context) : Int = sp(c).getInt("alpha", 255).coerceIn(0, 255)
	fun setAlpha(c : Context, v : Int) = sp(c).edit { putInt("alpha", v.coerceIn(0, 255)) }
	fun textSize(c : Context) : Int = sp(c).getInt("textSize", 20).coerceIn(8, 40)
	fun setTextSize(c : Context, v : Int) = sp(c).edit { putInt("textSize", v.coerceIn(8, 40)) }
	fun speed(c : Context) : Int = sp(c).getInt("speed", 60).coerceIn(20, 400)
	fun setSpeed(c : Context, v : Int) = sp(c).edit { putInt("speed", v.coerceIn(20, 400)) }
	fun position(c : Context) : Int = sp(c).getInt("posPercent", 0).coerceIn(0, 100)
	fun setPosition(c : Context, v : Int) = sp(c).edit { putInt("posPercent", v.coerceIn(0, 100)) }
	fun textColor(c : Context) : Int = sp(c).getInt("textColor", 0xFF000000.toInt())
	fun setTextColor(c : Context, v : Int) = sp(c).edit { putInt("textColor", v) }
	fun borderColor(c : Context) : Int = sp(c).getInt("borderColor", 0xFFFFFFFF.toInt())
	fun setBorderColor(c : Context, v : Int) = sp(c).edit { putInt("borderColor", v) }
	fun borderWidth(c : Context) : Float = sp(c).getFloat("borderWidth", 1.2f).coerceIn(0.2f, 8f)
	fun setBorderWidth(c : Context, v : Float) = sp(c).edit { putFloat("borderWidth", v.coerceIn(0.2f, 8f)) }
	fun bgColor(c : Context) : Int = sp(c).getInt("bgColor", 0)
	fun setBgColor(c : Context, v : Int) = sp(c).edit { putInt("bgColor", v) }
	fun hdr(c : Context) : Boolean = sp(c).getBoolean("hdr", true)
	fun setHdr(c : Context, v : Boolean) = sp(c).edit { putBoolean("hdr", v) }
	fun enabled(c : Context) : Boolean = sp(c).getBoolean("enabled", true)
	fun setEnabled(c : Context, v : Boolean) = sp(c).edit { putBoolean("enabled", v) }
	fun showIcon(c : Context) : Boolean = sp(c).getBoolean("showIcon", true)
	fun setShowIcon(c : Context, v : Boolean) = sp(c).edit { putBoolean("showIcon", v) }
	fun showAppTitle(c : Context) : Boolean = sp(c).getBoolean("showAppTitle", true)
	fun setShowAppTitle(c : Context, v : Boolean) = sp(c).edit { putBoolean("showAppTitle", v) }
	fun showTitle(c : Context) : Boolean = sp(c).getBoolean("showTitle", false)
	fun setShowTitle(c : Context, v : Boolean) = sp(c).edit { putBoolean("showTitle", v) }
	fun showSubText(c : Context) : Boolean = sp(c).getBoolean("showSubText", true)
	fun setShowSubText(c : Context, v : Boolean) = sp(c).edit { putBoolean("showSubText", v) }
	fun statusInset(c : Context) : Int = sp(c).getInt("statusInset", 0)
	fun setStatusInset(c : Context, v : Int) = sp(c).edit { putInt("statusInset", v) }
	fun showText(c : Context) : Boolean = sp(c).getBoolean("showText", true)
	fun setShowText(c : Context, v : Boolean) = sp(c).edit { putBoolean("showText", v) }
	fun showSender(c : Context) : Boolean = sp(c).getBoolean("showSender", true)
	fun setShowSender(c : Context, v : Boolean) = sp(c).edit { putBoolean("showSender", v) }
}
