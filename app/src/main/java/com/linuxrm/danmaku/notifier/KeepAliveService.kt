package com.linuxrm.danmaku.notifier

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class KeepAliveService : Service() {
	private val handler = Handler(Looper.getMainLooper())
	private val watchdog = object : Runnable {
		override fun run() {
			val ctx = applicationContext
			if (Prefs.enabled(ctx) && DanmakuManager.canShowNow(ctx) && ! DanmakuManager.isAttached()) {
				DanmakuManager.rebuild(ctx)
			}
			handler.postDelayed(this, INTERVAL_MS)
		}
	}

	override fun onCreate() {
		super.onCreate()
		ensureChannel()
		handler.postDelayed(watchdog, INTERVAL_MS)
	}

	override fun onDestroy() {
		handler.removeCallbacks(watchdog)
		super.onDestroy()
	}

	override fun onStartCommand(intent : Intent?, flags : Int, startId : Int) : Int {
		val n = buildNotification()
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
			startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
		} else {
			startForeground(NOTIF_ID, n)
		}
		return START_STICKY
	}

	override fun onBind(intent : Intent?) : IBinder? = null
	private fun ensureChannel() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			val nm = getSystemService(NotificationManager::class.java)
			if (nm.getNotificationChannel(CHANNEL) == null) {
				nm.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.keepalive_channel_name), NotificationManager.IMPORTANCE_MIN).apply {
					description = getString(R.string.keepalive_channel_desc)
					setShowBadge(false)
				})
			}
		}
	}

	private fun buildNotification() : Notification {
		val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
		return NotificationCompat.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_notify_chat).setContentTitle(getString(R.string.keepalive_notif_title)).setContentText(getString(R.string.keepalive_notif_text)).setContentIntent(pi).setOngoing(true).setOnlyAlertOnce(true).setPriority(NotificationCompat.PRIORITY_MIN).setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE).build()
	}

	companion object {
		private const val INTERVAL_MS = 30_000L
		private const val CHANNEL = "keepalive"
		private const val NOTIF_ID = 1024
		fun start(context : android.content.Context) {
			val intent = Intent(context, KeepAliveService::class.java)
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				context.startForegroundService(intent)
			} else {
				context.startService(intent)
			}
		}

		fun stop(context : android.content.Context) {
			context.stopService(Intent(context, KeepAliveService::class.java))
		}
	}
}
