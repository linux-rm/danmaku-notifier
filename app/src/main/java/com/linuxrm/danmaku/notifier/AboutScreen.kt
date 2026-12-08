package com.linuxrm.danmaku.notifier

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import com.linuxrm.danmaku.notifier.ui.theme.AppScaffold
import com.linuxrm.danmaku.notifier.ui.theme.DanmakuTheme
import com.linuxrm.danmaku.notifier.ui.theme.GroupedRow
import com.linuxrm.danmaku.notifier.ui.theme.GroupedSurface
import com.linuxrm.danmaku.notifier.ui.theme.Position
import com.linuxrm.danmaku.notifier.ui.theme.RowChevron
import com.linuxrm.danmaku.notifier.ui.theme.SpacerGroup
import com.linuxrm.danmaku.notifier.ui.theme.screenPadding
import kotlinx.coroutines.launch

private const val URL_USER = "https://gitee.com/linux-rm"
private const val URL_REPO = "https://gitee.com/linux-rm/danmaku-notifier"
private const val URL_RELEASE = "https://gitee.com/linux-rm/danmaku-notifier/releases"
private const val URL_LICENSE = "https://gitee.com/linux-rm/danmaku-notifier/raw/main/LICENSE"
private const val URL_GITHUB = "https://github.com/linux-rm/danmaku-notifier"
private const val EMAIL_ADDRESS = "linux-rm@outlook.com"
@Composable fun AboutScreen(onBack : () -> Unit) {
	val ctx = LocalContext.current
	val clipboard = LocalClipboard.current
	val scope = rememberCoroutineScope()
	val version = remember { appVersion(ctx) }
	val labelEmail = stringResource(R.string.about_email)
	AppScaffold(title = stringResource(R.string.about_title), showBack = true, onBack = onBack) { padding ->
		LazyColumn(modifier = Modifier
			.fillMaxSize()
			.padding(padding)
			.screenPadding()) {
			item {
				GroupedSurface(position = Position.Alone, onClick = { openUrl(ctx, URL_REPO) }) {
					Column(modifier = Modifier.fillMaxWidth()) {
						Row(verticalAlignment = Alignment.CenterVertically) {
							AppIcon(ctx)
							Column(modifier = Modifier.padding(start = 14.dp)) {
								Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, maxLines = 1)
								Row(verticalAlignment = Alignment.CenterVertically) {
									Text(stringResource(R.string.about_version, version), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
									Text(" made by ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
									Text("linux-rm", style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline), maxLines = 1, softWrap = false, modifier = Modifier.clickable { openUrl(ctx, URL_USER) })
								}
							}
						}
					}
				}
				SpacerGroup()
				Column {
					GroupedRow(title = stringResource(R.string.about_check_update), summary = stringResource(R.string.about_check_update_summary), position = Position.Top, onClick = { openUrl(ctx, URL_RELEASE) }, trailing = { RowChevron() })
					GroupedRow(title = stringResource(R.string.about_license), summary = "GNU General Public License v3.0", position = Position.Middle, onClick = { openUrl(ctx, URL_LICENSE) }, trailing = { RowChevron() })
					GroupedSurface(position = Position.Middle, color = MaterialTheme.colorScheme.surfaceBright) {
						Row(modifier = Modifier.fillMaxWidth()) {
							SourceHalf("gitee", Modifier.weight(1f)) { openUrl(ctx, URL_REPO) }
							SourceHalf("github", Modifier.weight(1f)) { openUrl(ctx, URL_GITHUB) }
						}
					}
					GroupedRow(title = stringResource(R.string.about_email), summary = EMAIL_ADDRESS, position = Position.Bottom, onClick = {
						openMail(ctx) {
							scope.launch {
								clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(labelEmail, EMAIL_ADDRESS)))
							}
						}
					}, trailing = { RowChevron() })
				}
				SpacerGroup()
			}
		}
	}
}

@Composable private fun AppIcon(ctx : Context) {
	val bmp = remember {
		runCatching { ctx.packageManager.getApplicationIcon(ctx.packageName).toBitmap(96, 96) }.getOrNull()
	}
	if (bmp != null) {
		Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = Modifier
			.size(64.dp)
			.clip(RoundedCornerShape(16.dp)))
	}
}

@Composable private fun SourceHalf(text : String, modifier : Modifier = Modifier, onClick : () -> Unit) {
	androidx.compose.foundation.layout.Box(modifier = modifier
		.height(44.dp)
		.clickable(onClick = onClick), contentAlignment = Alignment.Center) {
		Text(text = text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
	}
}

private fun appVersion(ctx : Context) : String = runCatching {
	ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
}.getOrNull().orEmpty().ifEmpty { "1.0" }

private fun openUrl(ctx : Context, url : String) {
	runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }.onFailure {
		Toast.makeText(ctx, ctx.getString(R.string.toast_no_link_app), Toast.LENGTH_SHORT).show()
	}
}

private fun openMail(ctx : Context, copyToClipboard : () -> Unit) {
	val intent = Intent(Intent.ACTION_SENDTO, "mailto:$EMAIL_ADDRESS".toUri())
	val handler = runCatching { intent.resolveActivity(ctx.packageManager) }.getOrNull()
	val usable = handler != null && handler.packageName != "com.android.fallback"
	if (usable) {
		if (runCatching { ctx.startActivity(intent) }.isSuccess) return
	}
	copyToClipboard()
	Toast.makeText(ctx, ctx.getString(R.string.toast_no_mail_app, EMAIL_ADDRESS), Toast.LENGTH_SHORT).show()
}

class AboutActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState : Bundle?) {
		enableEdgeToEdge()
		super.onCreate(savedInstanceState)
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
			WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
		}
		setContent {
			DanmakuTheme {
				AboutScreen(onBack = { finish() })
			}
		}
	}
}
