package com.linuxrm.danmaku.notifier

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat

object TestNotification {
	const val EXTRA_TEST = "com.linuxrm.danmaku.notifier.extra.TEST"
	private const val CHANNEL_ID = "danmaku_test"
	private const val NOTIFY_ID = 1001
	private const val CANCEL_DELAY_MS = 2000L
	fun post(ctx : Context) : Boolean {
		val nm = ctx.getSystemService(NotificationManager::class.java) ?: return false
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			val ch = NotificationChannel(CHANNEL_ID, ctx.getString(R.string.test_channel_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
				description = ctx.getString(R.string.test_channel_desc)
				setShowBadge(true)
			}
			nm.createNotificationChannel(ch)
		}
		val now = System.currentTimeMillis()
		val body = ctx.getString(R.string.preview_text)
		val builder = NotificationCompat.Builder(ctx, CHANNEL_ID).setSmallIcon(R.drawable.ic_stat_test).setContentTitle(ctx.getString(R.string.preview_group)).setContentText(body).setSubText(ctx.getString(R.string.preview_sub)).setCategory(NotificationCompat.CATEGORY_MESSAGE).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setWhen(now).setShowWhen(true).setNumber(1).setAutoCancel(true).setOnlyAlertOnce(false)
		val n = builder.build()
		val senderName = ctx.getString(R.string.test_sender)
		n.extras.putCharSequence(Notification.EXTRA_CONVERSATION_TITLE, ctx.getString(R.string.test_conversation))
		n.extras.putParcelableArray(Notification.EXTRA_MESSAGES, arrayOf(android.os.Bundle().apply {
			putCharSequence("sender", senderName)
			putCharSequence("text", "$senderName：$body")
			putLong("time", now)
		}))
		n.extras.putString("android.template", $$"android.app.Notification$MessagingStyle")
		n.extras.putBoolean(EXTRA_TEST, true)
		runCatching { nm.notify(NOTIFY_ID, n) }.onFailure { return false }
		Handler(Looper.getMainLooper()).postDelayed({ runCatching { nm.cancel(NOTIFY_ID) } }, CANCEL_DELAY_MS)
		return true
	}
}
