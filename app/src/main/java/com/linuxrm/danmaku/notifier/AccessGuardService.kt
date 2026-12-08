package com.linuxrm.danmaku.notifier

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.view.accessibility.AccessibilityEvent

@SuppressLint("AccessibilityPolicy") class AccessGuardService : AccessibilityService() {
	private val handler = Handler(Looper.getMainLooper())
	private var heartbeat : Runnable? = null
	override fun onServiceConnected() {
		super.onServiceConnected()
		instance = this
		DanmakuManager.setAccessibility(this)
		serviceInfo = serviceInfo?.apply {
			eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
			feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
			notificationTimeout = 100
		}
		startHeartbeat()
	}

	override fun onAccessibilityEvent(event : AccessibilityEvent?) {
		if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) checkAlive()
	}

	override fun onInterrupt() = Unit
	override fun onUnbind(intent : Intent?) : Boolean {
		stopHeartbeat()
		instance = null
		DanmakuManager.setAccessibility(null)
		return super.onUnbind(intent)
	}

	override fun onDestroy() {
		stopHeartbeat()
		instance = null
		DanmakuManager.setAccessibility(null)
		super.onDestroy()
	}

	private fun startHeartbeat() {
		stopHeartbeat()
		val r = object : Runnable {
			override fun run() {
				checkAlive()
				handler.postDelayed(this, INTERVAL_MS)
			}
		}
		heartbeat = r
		handler.postDelayed(r, INTERVAL_MS)
	}

	private fun stopHeartbeat() {
		heartbeat?.let { handler.removeCallbacks(it) }
		heartbeat = null
	}

	private fun checkAlive() {
		if (! DanmakuManager.isAttached()) {
			DanmakuManager.rebuild(this)
		}
		if (! NotifyListener.connected && NotifyListener.isAccessGranted(this)) {
			try {
				NotificationListenerService.requestRebind(ComponentName(this, NotifyListener::class.java))
			} catch (_ : Throwable) {
			}
		}
	}

	companion object {
		private const val INTERVAL_MS = 45_000L
		@Volatile private var instance : AccessGuardService? = null
		fun disableIfRunning() {
			val svc = instance
			instance = null
			try {
				svc?.disableSelf()
			} catch (_ : Throwable) {
			}
		}
	}
}
