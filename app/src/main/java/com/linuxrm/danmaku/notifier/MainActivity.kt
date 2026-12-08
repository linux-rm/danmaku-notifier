package com.linuxrm.danmaku.notifier

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.WindowCompat
import com.linuxrm.danmaku.notifier.ui.theme.AppScaffold
import com.linuxrm.danmaku.notifier.ui.theme.ExpandChevron
import com.linuxrm.danmaku.notifier.ui.theme.RowChevron
import com.linuxrm.danmaku.notifier.ui.theme.RowSwitch
import com.linuxrm.danmaku.notifier.ui.theme.SectionHeader
import com.linuxrm.danmaku.notifier.ui.theme.SliderRow
import com.linuxrm.danmaku.notifier.ui.theme.ColorDot
import com.linuxrm.danmaku.notifier.ui.theme.DanmakuTheme
import com.linuxrm.danmaku.notifier.ui.theme.HeroSwitchRow
import com.linuxrm.danmaku.notifier.ui.theme.GroupedRow
import com.linuxrm.danmaku.notifier.ui.theme.GroupedSurface
import com.linuxrm.danmaku.notifier.ui.theme.Position
import com.linuxrm.danmaku.notifier.ui.theme.screenPadding
import androidx.core.net.toUri
import com.linuxrm.danmaku.notifier.ui.theme.SpacerGroup

class MainActivity : ComponentActivity() {
	private val resumeTick = mutableIntStateOf(0)
	override fun onCreate(savedInstanceState : Bundle?) {
		enableEdgeToEdge()
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) applyHdrWindow(this, Prefs.hdr(this))
		super.onCreate(savedInstanceState)
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
			WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
		}
		if (Prefs.enabled(this)) KeepAliveService.start(this)
		setContent {
			DanmakuTheme {
				HomeScreen(tick = resumeTick.intValue)
			}
		}
		window.decorView.post {
			val insets = androidx.core.view.ViewCompat.getRootWindowInsets(window.decorView)
			val top = insets?.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())?.top ?: 0
			if (top > 0) Prefs.setStatusInset(this, top)
		}
	}

	override fun onResume() {
		super.onResume()
		resumeTick.intValue ++
	}
}

internal fun applyHdrWindow(activity : Activity, on : Boolean) {
	if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
	try {
		if (on && Hdr.supports(activity)) {
			activity.window.setFormat(PixelFormat.RGBA_F16)
			activity.window.colorMode = ActivityInfo.COLOR_MODE_HDR
			if (Build.VERSION.SDK_INT >= 37) {
				activity.window.desiredHdrHeadroom = Hdr.HEADROOM
			}
		} else {
			activity.window.colorMode = ActivityInfo.COLOR_MODE_DEFAULT
		}
	} catch (_ : Throwable) {
	}
}

private fun setHdrState(ctx : Context, v : Boolean, apply : (Boolean) -> Unit) {
	apply(v)
	Prefs.setHdr(ctx, v)
	DanmakuManager.rebuild(ctx)
	(ctx as? Activity)?.let { applyHdrWindow(it, v) }
}

@Composable private fun HomeScreen(tick : Int) {
	val ctx = LocalContext.current
	var permTick by remember { mutableIntStateOf(0) }
	var askFromRow by remember { mutableStateOf(false) }
	val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
		permTick ++
		if (! granted && askFromRow) openAppNotificationSettings(ctx)
		askFromRow = false
	}
	val msgKeepOne = stringResource(R.string.toast_keep_one)
	val msgNoOverlay = stringResource(R.string.toast_no_overlay)
	val msgPostFailed = stringResource(R.string.toast_post_failed)
	var enabled by remember { mutableStateOf(Prefs.enabled(ctx)) }
	var scope by remember { mutableIntStateOf(Prefs.scope(ctx)) }
	var apps by remember { mutableStateOf(Prefs.apps(ctx)) }
	var alpha by remember { mutableIntStateOf(Prefs.alpha(ctx)) }
	var textSize by remember { mutableIntStateOf(Prefs.textSize(ctx)) }
	var speed by remember { mutableIntStateOf(Prefs.speed(ctx)) }
	var pos by remember { mutableIntStateOf(Prefs.position(ctx)) }
	var textColor by remember { mutableIntStateOf(Prefs.textColor(ctx)) }
	var borderColor by remember { mutableIntStateOf(Prefs.borderColor(ctx)) }
	var borderWidth by remember { mutableFloatStateOf(Prefs.borderWidth(ctx)) }
	var bgColor by remember { mutableIntStateOf(Prefs.bgColor(ctx)) }
	var hdr by remember { mutableStateOf(Prefs.hdr(ctx)) }
	var showIcon by remember { mutableStateOf(Prefs.showIcon(ctx)) }
	var showApp by remember { mutableStateOf(Prefs.showAppTitle(ctx)) }
	var showTitle by remember { mutableStateOf(Prefs.showTitle(ctx)) }
	var showSub by remember { mutableStateOf(Prefs.showSubText(ctx)) }
	var titleOpen by remember { mutableStateOf(false) }
	var showText by remember { mutableStateOf(Prefs.showText(ctx)) }
	var showSender by remember { mutableStateOf(Prefs.showSender(ctx)) }
	var textOpen by remember { mutableStateOf(false) }
	var colorTarget by remember { mutableIntStateOf(- 1) }
	var notifyGuide by remember { mutableStateOf(false) }
	var notifyGuideShown by remember { mutableStateOf(false) }
	val hasNotify = remember(tick) { NotifyListener.isAccessGranted(ctx) }
	val hasPostNotif = remember(tick, permTick) { postNotifEnabled(ctx) }
	val deadChannel = remember(tick, permTick) { blockedChannel(ctx) }
	val askNotif : () -> Unit = {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
			askFromRow = true
			notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
		} else if (deadChannel != null && NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
			openChannelSettings(ctx, deadChannel)
		} else {
			openAppNotificationSettings(ctx)
		}
	}
	val hasOverlay = remember(tick) { Settings.canDrawOverlays(ctx) }
	val hasA11y = remember(tick) { a11yEnabled(ctx) }
	val hasBattery = remember(tick) { batteryUnrestricted(ctx) }
	val hdrSupported = remember(tick) { Hdr.supports(ctx) }
	val hdrActive = remember(tick) { Hdr.activeOn(ctx) }
	val allPermsOk = hasNotify && hasPostNotif && hasOverlay && hasA11y && hasBattery
	LaunchedEffect(Unit) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
			notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
		}
	}
	var permOpen by remember { mutableStateOf(! allPermsOk) }
	var styleOpen by remember { mutableStateOf(false) }
	LaunchedEffect(enabled, hasNotify) {
		if (enabled && ! hasNotify && ! notifyGuideShown) {
			notifyGuideShown = true
			notifyGuide = true
		}
	}
	val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
		scope = Prefs.scope(ctx)
		apps = Prefs.apps(ctx)
	}

	fun setEnabled(v : Boolean) {
		enabled = v
		Prefs.setEnabled(ctx, v)
		if (v) {
			KeepAliveService.start(ctx)
		} else {
			KeepAliveService.stop(ctx)
			AccessGuardService.disableIfRunning()
		}
	}

	fun commitShow(icon : Boolean = showIcon, app : Boolean = showApp, title : Boolean = showTitle, sub : Boolean = showSub, text : Boolean = showText, sender : Boolean = showSender) {
		if (! icon && ! app && ! title && ! sub && ! text && ! sender) {
			Toast.makeText(ctx, msgKeepOne, Toast.LENGTH_SHORT).show()
			return
		}
		showIcon = icon; showApp = app; showTitle = title; showSub = sub; showText = text; showSender = sender
		Prefs.setShowIcon(ctx, icon)
		Prefs.setShowAppTitle(ctx, app)
		Prefs.setShowTitle(ctx, title)
		Prefs.setShowSubText(ctx, sub)
		Prefs.setShowText(ctx, text)
		Prefs.setShowSender(ctx, sender)
	}

	fun toggleShow(which : Int) {
		when (which) {
			0 -> commitShow(icon = ! showIcon)
			1 -> commitShow(sender = ! showSender)
			else -> commitShow(text = ! showText)
		}
	}

	val previewApp = stringResource(R.string.preview_app)
	val previewSub = stringResource(R.string.preview_sub)
	val previewSample = stringResource(R.string.preview_text)
	val previewSender = stringResource(R.string.test_sender)
	val titleSeparator = stringResource(R.string.title_separator)
	AppScaffold(title = stringResource(R.string.app_name)) { padding ->
		Column(modifier = Modifier
			.fillMaxSize()
			.padding(padding)) {
			Column(modifier = Modifier
				.fillMaxWidth()
				.background(MaterialTheme.colorScheme.surfaceContainer)
				.screenPadding()) {
				HeroSwitchRow(title = stringResource(R.string.main_switch_title), checked = enabled, onCheckedChange = { setEnabled(it) })
				if (enabled) {
					GroupedSurface(position = Position.Alone) {
						Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
							val previewIcon = DanmakuStyle.avatar(ctx, previewSender)
							AndroidView(factory = { PreviewDanmakuView(ctx) }, update = { v ->
								val parts = listOfNotNull(if (showApp) previewApp else null, if (showSender) previewSender else null, if (showSub) previewSub else null)
								val previewTitle = joinParts(parts, titleSeparator)
								val previewBody = if (showText) previewSample else ""
								v.bind(sizeSp = textSize, alphaInt = alpha, textColor = textColor, borderColor = borderColor, borderWidthDp = borderWidth, bgColor = bgColor, showIcon = showIcon, text = previewBody, hdr = hdr, title = previewTitle, icon = previewIcon)
							}, modifier = Modifier)
						}
					}
				}
			}
			Box(modifier = Modifier
				.fillMaxWidth()
				.height(1.dp)
				.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)))
			LazyColumn(modifier = Modifier
				.weight(1f)
				.fillMaxWidth()
				.screenPadding()) {
				if (enabled) {
					item {
						SectionHeader(title = stringResource(R.string.permission_section), expanded = permOpen, onToggle = { permOpen = ! permOpen }, summary = if (allPermsOk) stringResource(R.string.permission_all_ok) else stringResource(R.string.permission_some_missing))
						if (permOpen) Column {
							GroupedRow(title = stringResource(R.string.notify_access_title), summary = if (hasNotify) stringResource(R.string.notify_access_granted) else stringResource(R.string.notify_access_denied), position = Position.Top, onClick = {
								if (hasNotify) {
									ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
								} else {
									notifyGuide = true
								}
							}, trailing = {
								TextButton(onClick = {
									if (hasNotify) {
										ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
									} else {
										notifyGuide = true
									}
								}) {
									Text(if (hasNotify) stringResource(R.string.action_enabled) else stringResource(R.string.action_must_grant), color = if (hasNotify) MaterialTheme.colorScheme.primary
									else MaterialTheme.colorScheme.error)
								}
							})
							GroupedRow(title = stringResource(R.string.notif_post_title), summary = if (hasPostNotif) stringResource(R.string.notif_post_granted)
							else if (deadChannel != null) stringResource(R.string.notif_post_channel_denied)
							else stringResource(R.string.notif_post_denied), position = Position.Middle, onClick = askNotif, trailing = {
								TextButton(onClick = askNotif) {
									Text(if (hasPostNotif) stringResource(R.string.action_enabled) else stringResource(R.string.action_grant), color = if (hasPostNotif) MaterialTheme.colorScheme.primary
									else MaterialTheme.colorScheme.error)
								}
							})
							GroupedRow(title = stringResource(R.string.overlay_title), summary = if (hasOverlay) stringResource(R.string.overlay_granted) else stringResource(R.string.overlay_denied), position = Position.Middle, onClick = { openOverlaySettings(ctx) }, trailing = {
								TextButton(onClick = { openOverlaySettings(ctx) }) {
									Text(if (hasOverlay) stringResource(R.string.action_enabled) else stringResource(R.string.action_must_grant), color = if (hasOverlay) MaterialTheme.colorScheme.primary
									else MaterialTheme.colorScheme.error)
								}
							})
							GroupedRow(title = stringResource(R.string.keepalive_title), summary = if (hasA11y) stringResource(R.string.keepalive_on)
							else stringResource(R.string.keepalive_off), position = Position.Middle, onClick = {
								ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
							}, trailing = {
								TextButton(onClick = {
									ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
								}) {
									Text(if (hasA11y) stringResource(R.string.action_enabled) else stringResource(R.string.action_enable), color = if (hasA11y) MaterialTheme.colorScheme.primary
									else MaterialTheme.colorScheme.error)
								}
							})
							GroupedRow(title = stringResource(R.string.battery_title), summary = if (hasBattery) stringResource(R.string.battery_on)
							else stringResource(R.string.battery_off), position = Position.Bottom, onClick = { openBatterySettings(ctx) }, trailing = {
								TextButton(onClick = { openBatterySettings(ctx) }) {
									Text(if (hasBattery) stringResource(R.string.action_enabled) else stringResource(R.string.action_enable), color = if (hasBattery) MaterialTheme.colorScheme.primary
									else MaterialTheme.colorScheme.error)
								}
							})
						}
						SpacerGroup()
					}
					item {
						GroupedRow(title = stringResource(R.string.scope_title), summary = scopeSummary(ctx, scope, apps.size), position = Position.Alone, onClick = { picker.launch(Intent(ctx, AppPickerActivity::class.java)) }, trailing = {
							RowChevron()
						})
						SpacerGroup()
					}
					item {
						Button(onClick = {
							Prefs.setEnabled(ctx, enabled)
							Prefs.setScope(ctx, scope)
							Prefs.setApps(ctx, apps)
							Prefs.setAlpha(ctx, alpha)
							Prefs.setTextSize(ctx, textSize)
							Prefs.setSpeed(ctx, speed)
							Prefs.setPosition(ctx, pos)
							Prefs.setTextColor(ctx, textColor)
							Prefs.setBorderColor(ctx, borderColor)
							Prefs.setBorderWidth(ctx, borderWidth)
							Prefs.setBgColor(ctx, bgColor)
							Prefs.setShowIcon(ctx, showIcon)
							Prefs.setShowAppTitle(ctx, showApp)
							Prefs.setShowTitle(ctx, showTitle)
							Prefs.setShowSubText(ctx, showSub)
							Prefs.setShowText(ctx, showText)
							Prefs.setShowSender(ctx, showSender)
							if (! Settings.canDrawOverlays(ctx)) {
								Toast.makeText(ctx, msgNoOverlay, Toast.LENGTH_SHORT).show()
							} else if (! TestNotification.post(ctx)) {
								Toast.makeText(ctx, msgPostFailed, Toast.LENGTH_SHORT).show()
							}
						}, modifier = Modifier.fillMaxWidth()) {
							Text(stringResource(R.string.test_danmaku))
						}
						SpacerGroup()
					}
					item {
						SectionHeader(title = stringResource(R.string.style_section), expanded = styleOpen, onToggle = { styleOpen = ! styleOpen }, summary = stringResource(R.string.style_summary, alpha, textSize))
						if (styleOpen) {
							Column {
								SliderRow(title = stringResource(R.string.slider_alpha), valueText = "$alpha", value = alpha.toFloat(), range = 0f .. 255f, position = Position.Top, onChange = { alpha = it.toInt() }, onFinished = { Prefs.setAlpha(ctx, alpha) })
								SliderRow(title = stringResource(R.string.slider_text_size), valueText = "${textSize}sp", value = textSize.toFloat(), range = 8f .. 40f, position = Position.Middle, onChange = { textSize = it.toInt() }, onFinished = { Prefs.setTextSize(ctx, textSize) })
								SliderRow(title = stringResource(R.string.slider_speed), valueText = stringResource(R.string.speed_value, speed), value = speedToPos(speed.toFloat()), range = 0f .. 1f, position = Position.Middle, onChange = { speed = posToSpeed(it).toInt() }, onFinished = { Prefs.setSpeed(ctx, speed) })
								SliderRow(title = stringResource(R.string.slider_position), valueText = "${pos}%", value = pos.toFloat(), range = 0f .. 100f, position = Position.Middle, onChange = { pos = it.toInt() }, onFinished = { Prefs.setPosition(ctx, pos) })
								SliderRow(title = stringResource(R.string.slider_border), valueText = "${"%.1f".format(borderWidth)}dp", value = borderWidth, range = 0.2f .. 8f, position = Position.Middle, onChange = { borderWidth = it }, onFinished = { Prefs.setBorderWidth(ctx, borderWidth) })
								GroupedRow(title = stringResource(R.string.hdr_title), summary = when {
									! hdrSupported -> stringResource(R.string.hdr_unsupported)
									! hdr -> stringResource(R.string.hdr_off)
									hdrActive -> stringResource(R.string.hdr_on)
									else -> stringResource(R.string.hdr_on_no_hdr_screen)
								}, position = Position.Middle, dimmed = ! hdrSupported, onClick = if (hdrSupported) {
									{ setHdrState(ctx, ! hdr) { hdr = it } }
								} else null, trailing = {
									RowSwitch(checked = hdr && hdrSupported, enabled = hdrSupported, onCheckedChange = { setHdrState(ctx, it) { v -> hdr = v } })
								})
								GroupedRow(title = stringResource(R.string.color_text), summary = hex(textColor), position = Position.Middle, onClick = { colorTarget = 0 }, trailing = { ColorDot(textColor) })
								GroupedRow(title = stringResource(R.string.color_border), summary = if (borderColor == 0) stringResource(R.string.no_border) else hex(borderColor), position = Position.Middle, onClick = { colorTarget = 1 }, trailing = { ColorDot(borderColor) })
								GroupedRow(title = stringResource(R.string.color_bg), summary = if (bgColor == 0) stringResource(R.string.transparent_bg) else hex(bgColor), position = Position.Bottom, onClick = { colorTarget = 2 }, trailing = { ColorDot(bgColor) })
							}
						}
						SpacerGroup()
					}
					item {
						Text(text = stringResource(R.string.display_section), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
						Column {
							GroupedRow(title = stringResource(R.string.show_icon), summary = stringResource(R.string.show_icon_summary), position = Position.Top, onClick = { toggleShow(0) }, trailing = { RowSwitch(checked = showIcon) })
							GroupedRow(title = stringResource(R.string.title_parts), summary = stringResource(R.string.title_parts_summary), position = Position.Middle, onClick = { titleOpen = ! titleOpen }, trailing = {
								IconButton(onClick = { titleOpen = ! titleOpen }) {
									ExpandChevron(expanded = titleOpen, contentDescription = stringResource(if (titleOpen) R.string.collapse else R.string.expand))
								}
							})
							if (titleOpen) {
								GroupedRow(title = stringResource(R.string.part_app), summary = stringResource(R.string.part_app_summary), position = Position.Middle, onClick = { commitShow(app = ! showApp) }, trailing = { RowSwitch(checked = showApp) })
								GroupedRow(title = stringResource(R.string.part_title), summary = stringResource(R.string.part_title_summary), position = Position.Middle, onClick = { commitShow(title = ! showTitle) }, trailing = { RowSwitch(checked = showTitle) })
								GroupedRow(title = stringResource(R.string.part_sub), summary = stringResource(R.string.part_sub_summary), position = Position.Middle, onClick = { commitShow(sub = ! showSub) }, trailing = { RowSwitch(checked = showSub) })
							}
							GroupedRow(title = stringResource(R.string.show_text), summary = stringResource(R.string.show_text_summary), position = if (textOpen) Position.Middle else Position.Bottom, onClick = { textOpen = ! textOpen }, trailing = {
								IconButton(onClick = { textOpen = ! textOpen }) {
									ExpandChevron(expanded = textOpen, contentDescription = stringResource(if (textOpen) R.string.collapse else R.string.expand))
								}
							})
							if (textOpen) {
								GroupedRow(title = stringResource(R.string.part_sender), summary = stringResource(R.string.part_sender_summary), position = Position.Middle, onClick = { toggleShow(1) }, trailing = { RowSwitch(checked = showSender) })
								GroupedRow(title = stringResource(R.string.part_text), summary = stringResource(R.string.part_text_summary), position = Position.Bottom, onClick = { toggleShow(2) }, trailing = { RowSwitch(checked = showText) })
							}
						}
						SpacerGroup()
					}
				}
				item {
					GroupedRow(title = stringResource(R.string.about_title), summary = stringResource(R.string.about_summary), position = Position.Alone, onClick = {
						ctx.startActivity(Intent(ctx, AboutActivity::class.java))
					}, trailing = {
						RowChevron()
					})
				}
			}
		}
	}
	if (notifyGuide) {
		AlertDialog(onDismissRequest = { notifyGuide = false }, title = { Text(stringResource(R.string.guide_title)) }, text = {
			Column {
				Text(stringResource(R.string.guide_intro))
				Text(stringResource(R.string.guide_step1))
				Text(stringResource(R.string.guide_step2))
				Text(stringResource(R.string.guide_step3))
				Text(stringResource(R.string.guide_tail), color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
		}, confirmButton = {
			TextButton(onClick = {
				notifyGuide = false
				openNotifyAccessSettings(ctx)
			}) { Text(stringResource(R.string.guide_settings)) }
		}, dismissButton = {
			TextButton(onClick = { notifyGuide = false }) { Text(stringResource(R.string.guide_later)) }
		})
	}
	if (colorTarget >= 0) {
		ColorPickerDialog(initial = when (colorTarget) {
			0 -> textColor
			1 -> borderColor
			else -> bgColor
		}, allowTransparent = colorTarget == 2, onDismiss = { colorTarget = - 1 }, onPick = { picked ->
			when (colorTarget) {
				0 -> {
					textColor = picked
					Prefs.setTextColor(ctx, picked)
				}
				1 -> {
					borderColor = picked
					Prefs.setBorderColor(ctx, picked)
				}
				else -> {
					bgColor = picked
					Prefs.setBgColor(ctx, picked)
				}
			}
			colorTarget = - 1
		})
	}
}

private fun scopeSummary(ctx : Context, scope : Int, count : Int) : String = when (scope) {
	Prefs.SCOPE_INCLUDE -> ctx.getString(R.string.scope_summary_include, count)
	Prefs.SCOPE_EXCLUDE -> ctx.getString(R.string.scope_summary_exclude, count)
	else -> ctx.getString(R.string.scope_all)
}

private const val SPEED_MIN = 20f
private const val SPEED_MAX = 400f
private fun speedToPos(v : Float) : Float = (kotlin.math.ln(v.coerceIn(SPEED_MIN, SPEED_MAX) / SPEED_MIN) / kotlin.math.ln(SPEED_MAX / SPEED_MIN)).coerceIn(0f, 1f)
private fun posToSpeed(p : Float) : Float = (SPEED_MIN * kotlin.math.exp(kotlin.math.ln(SPEED_MAX / SPEED_MIN) * p.coerceIn(0f, 1f)))
private fun openOverlaySettings(ctx : Context) {
	val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${ctx.packageName}".toUri())
	val ok = runCatching { ctx.startActivity(intent) }.isSuccess
	if (! ok) {
		val fallback = runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)) }.isSuccess
		if (! fallback) Toast.makeText(ctx, ctx.getString(R.string.toast_overlay_manual), Toast.LENGTH_LONG).show()
	}
}

private fun batteryUnrestricted(ctx : Context) : Boolean {
	val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
	return pm.isIgnoringBatteryOptimizations(ctx.packageName)
}

@SuppressLint("BatteryLife") private fun openBatterySettings(ctx : Context) {
	val req = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${ctx.packageName}".toUri())
	val ok = runCatching { ctx.startActivity(req) }.isSuccess
	if (! ok) {
		runCatching {
			ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
		}
	}
}

private fun openNotifyAccessSettings(ctx : Context) {
	val ok = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && runCatching {
		ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
			putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, ComponentName(ctx, NotifyListener::class.java).flattenToString())
		})
	}.isSuccess
	if (! ok) {
		runCatching { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
	}
}

private fun openAppNotificationSettings(ctx : Context) {
	val pkg = ctx.packageName
	val tries = ArrayList<Intent>()
	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
		tries.add(Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", pkg))
	} else {
		tries.add(Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("app_package", pkg).putExtra("app_uid", ctx.applicationInfo.uid))
	}
	tries.add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", pkg, null)))
	for (i in tries) {
		if (runCatching { ctx.startActivity(i) }.isSuccess) return
	}
}

private val APP_CHANNELS = arrayOf("keepalive", "danmaku_test")
private fun blockedChannel(ctx : Context) : String? {
	if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
	val nm = ctx.getSystemService(NotificationManager::class.java) ?: return null
	return APP_CHANNELS.firstOrNull { id -> nm.getNotificationChannel(id)?.importance == NotificationManager.IMPORTANCE_NONE }
}

private fun postNotifEnabled(ctx : Context) : Boolean {
	val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
	if (! granted) return false
	if (! NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return false
	return blockedChannel(ctx) == null
}

private fun openChannelSettings(ctx : Context, id : String) {
	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
		runCatching {
			ctx.startActivity(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName).putExtra(Settings.EXTRA_CHANNEL_ID, id))
		}.onSuccess { return }
	}
	openAppNotificationSettings(ctx)
}

private fun a11yEnabled(ctx : Context) : Boolean {
	val expected = ComponentName(ctx, AccessGuardService::class.java)
	val flat = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
	return flat.split(':').any { part ->
		ComponentName.unflattenFromString(part) == expected
	}
}

private fun hex(color : Int) : String = String.format("#%08X", color)
