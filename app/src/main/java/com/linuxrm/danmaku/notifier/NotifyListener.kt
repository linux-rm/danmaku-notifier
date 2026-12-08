package com.linuxrm.danmaku.notifier

import android.app.Notification
import android.app.NotificationManager
import android.os.Build
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.content.res.ResourcesCompat
import androidx.core.os.BundleCompat

class NotifyListener : NotificationListenerService() {
	private var lastComposed : String? = null
	private var lastComposedAt = 0L
	override fun onListenerConnected() {
		super.onListenerConnected()
		connected = true
	}

	override fun onListenerDisconnected() {
		super.onListenerDisconnected()
		connected = false
	}

	override fun onNotificationPosted(sbn : StatusBarNotification?) {
		if (sbn == null) return
		if (! Prefs.enabled(this)) return
		val n = sbn.notification ?: return
		val pkg = sbn.packageName ?: return
		val isSelfTest = n.extras?.getBoolean(TestNotification.EXTRA_TEST, false) == true
		if (pkg == packageName && ! isSelfTest) return
		if (sbn.isOngoing) return
		if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
		val showIcon = Prefs.showIcon(this)
		val showApp = Prefs.showAppTitle(this)
		val showTitle = Prefs.showTitle(this)
		val showSub = Prefs.showSubText(this)
		val showText = Prefs.showText(this)
		val showSender = Prefs.showSender(this)
		if (! showIcon && ! showApp && ! showTitle && ! showSub && ! showText && ! showSender) return
		val extras = n.extras ?: return
		val label = appLabel(pkg)
		val conversation = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()
		var sender : String? = null
		var msgText : String? = null
		val messages = messagesOf(extras)
		if (messages.isNotEmpty()) {
			val last = messages.last()
			sender = last.getCharSequence("sender")?.toString()?.trim()
			msgText = last.getCharSequence("text")?.toString()?.trim()
		}
		val raw = (extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: msgText)?.trim()
		val text = stripPrefix(raw, sender)
		val textOut = if (showText) text?.takeIf { it.isNotBlank() } else null
		var titleRaw = extras.getString(Notification.EXTRA_TITLE)?.trim()
		titleRaw = stripPrefix(titleRaw, conversation)
		titleRaw = stripPrefix(titleRaw, sender)
		val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()
		val senderOut = if (showSender) sender?.takeIf { it.isNotBlank() } else null
		val isMessaging = extras.getString("android.template")?.contains("MessagingStyle") == true
		val titleText = mergeTitles(conversation, if (showTitle && ! isMessaging) titleRaw else null, senderOut, if (showSub) subText else null)
		if (titleText == null && textOut == null && ! showIcon) return
		if (! accept(pkg)) return
		val body = joinAll(listOfNotNull(titleText, textOut))
		val composed = if (body.isBlank()) null else if (showApp) "$label${getString(R.string.title_separator)}$body" else body
		val icon = if (showIcon) notifyIcon(pkg, n) else null
		if (composed == null && icon == null) return
		val now = android.os.SystemClock.elapsedRealtime()
		if (composed == lastComposed && now - lastComposedAt < 3000L) return
		lastComposed = composed
		lastComposedAt = now
		DanmakuManager.show(applicationContext, composed, icon)
	}

	private fun stripPrefix(value : String?, prefix : String?) : String? {
		if (value.isNullOrEmpty() || prefix.isNullOrBlank()) return value
		for (sep in SEPARATORS) {
			val p = prefix + sep
			if (value.startsWith(p)) return value.removePrefix(p).trim().ifEmpty { null }
		}
		return value
	}

	private fun mergeTitles(vararg parts : String?) : String? = joinParts(parts.toList(), getString(R.string.title_separator)).ifEmpty { null }
	private fun joinAll(parts : List<String?>) : String = joinParts(parts, "  ")
	private fun accept(pkg : String) : Boolean = when (Prefs.scope(this)) {
		Prefs.SCOPE_ALL -> true
		Prefs.SCOPE_INCLUDE -> pkg in Prefs.apps(this)
		else -> pkg !in Prefs.apps(this)
	}

	private fun appLabel(pkg : String) : String {
		return try {
			val pm : PackageManager = packageManager
			val ai : ApplicationInfo = pm.getApplicationInfo(pkg, 0)
			pm.getApplicationLabel(ai).toString().takeIf { it.isNotEmpty() } ?: pkg
		} catch (_ : Throwable) {
			pkg
		}
	}

	private fun notifyIcon(pkg : String, n : Notification) : Drawable? {
		runCatching { n.getLargeIcon()?.loadDrawable(this) }.getOrNull()?.let { return it }
		personIcon(n)?.let { return it }
		avatarIcon(n)?.let { return it }
		smallIconOf(pkg, n)?.let { return it }
		return appIcon(pkg)
	}

	@android.annotation.SuppressLint("NewApi") private fun smallIconOf(pkg : String, n : Notification) : Drawable? {
		val icon = n.smallIcon ?: return null
		val type = runCatching { icon.type }.getOrNull()
		if (type != null && type != android.graphics.drawable.Icon.TYPE_RESOURCE) return null
		val resId = runCatching { icon.resId }.getOrDefault(0)
		if (resId == 0) return null
		val resPkg = runCatching { icon.resPackage }.getOrNull()?.takeIf { it.isNotBlank() } ?: pkg
		val d = runCatching { ResourcesCompat.getDrawable(packageManager.getResourcesForApplication(resPkg), resId, null) }.getOrNull() ?: return null
		val night = isNight()
		val bgColor = DanmakuStyle.iconBg(night)
		val fgColor = DanmakuStyle.iconFg(night)
		runCatching { d.mutate().setColorFilter(android.graphics.PorterDuffColorFilter(fgColor, android.graphics.PorterDuff.Mode.SRC_IN)) }
		val circle = android.graphics.drawable.GradientDrawable().apply {
			shape = android.graphics.drawable.GradientDrawable.OVAL
			setColor(bgColor)
		}
		val inset = (resources.displayMetrics.density * 3.4f).toInt()
		return android.graphics.drawable.LayerDrawable(arrayOf(circle, android.graphics.drawable.InsetDrawable(d, inset, inset, inset, inset)))
	}

	private fun isNight() : Boolean {
		val v = runCatching { android.provider.Settings.Secure.getInt(contentResolver, "ui_night_mode") }.getOrDefault(0)
		when (v) {
			2 -> return true
			1 -> return false
		}
		return (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
	}

	private fun personIcon(n : Notification) : Drawable? {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
		val extras = n.extras ?: return null
		val user = BundleCompat.getParcelable(extras, "android.messagingUser", android.app.Person::class.java)
		val messages = messagesOf(extras)
		val sender : android.app.Person? = messages.lastOrNull()?.let { BundleCompat.getParcelable(it, "sender_person", android.app.Person::class.java) }
		for (person in listOfNotNull(user, sender)) {
			runCatching { person.icon?.loadDrawable(this) }.getOrNull()?.let { return it }
		}
		return null
	}

	private fun avatarIcon(n : Notification) : Drawable? {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
		val extras = n.extras ?: return null
		val isMsg = extras.getString("android.template")?.contains("MessagingStyle") == true
		val messages = messagesOf(extras)
		if (! isMsg && messages.isEmpty()) return null
		var name : CharSequence? = null
		messages.lastOrNull()?.let {
			var senderName : CharSequence? = null
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
				val p = BundleCompat.getParcelable(it, "sender_person", android.app.Person::class.java)
				senderName = p?.name
			}
			name = senderName ?: it.getString("sender")
		}
		name = name ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
		name = name ?: extras.getCharSequence(Notification.EXTRA_TITLE)
		return DanmakuStyle.avatar(this, name?.toString())
	}

	private fun messagesOf(extras : android.os.Bundle) : List<android.os.Bundle> = BundleCompat.getParcelableArray(extras, Notification.EXTRA_MESSAGES, android.os.Bundle::class.java)?.filterIsInstance<android.os.Bundle>() ?: emptyList()
	private fun appIcon(pkg : String) : Drawable? = try {
		packageManager.getApplicationIcon(pkg)
	} catch (_ : Throwable) {
		null
	}

	companion object {
		@Volatile var connected : Boolean = false
		private val SEPARATORS = listOf("：", ":")
		fun isAccessGranted(ctx : Context) : Boolean {
			val cn = ComponentName(ctx, NotifyListener::class.java)
			return try {
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
					val nm = ctx.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
					nm?.isNotificationListenerAccessGranted(cn) == true
				} else {
					val v = android.provider.Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") ?: ""
					v.split(":").any { part ->
						ComponentName.unflattenFromString(part)?.packageName == ctx.packageName
					}
				}
			} catch (_ : Throwable) {
				false
			}
		}
	}
}

internal fun joinParts(parts : List<String?>, sep : String) : String = parts.mapNotNull { it?.trim()?.takeIf { v : String -> v.isNotEmpty() } }.joinToString(sep)
