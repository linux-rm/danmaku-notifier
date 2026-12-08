package com.linuxrm.danmaku.notifier

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.linuxrm.danmaku.notifier.ui.theme.AppScaffold
import com.linuxrm.danmaku.notifier.ui.theme.DanmakuTheme
import com.linuxrm.danmaku.notifier.ui.theme.GroupedRow
import com.linuxrm.danmaku.notifier.ui.theme.RowSwitch
import com.linuxrm.danmaku.notifier.ui.theme.SpacerGroup
import com.linuxrm.danmaku.notifier.ui.theme.positionOf
import com.linuxrm.danmaku.notifier.ui.theme.screenPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppPickerActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState : Bundle?) {
		enableEdgeToEdge()
		super.onCreate(savedInstanceState)
		if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
			androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
		}
		setContent {
			DanmakuTheme {
				PickerScreen(tick = resumeTick.intValue)
			}
		}
	}

	private val resumeTick = mutableIntStateOf(0)
	override fun onResume() {
		super.onResume()
		resumeTick.intValue ++
	}

	override fun onPause() {
		super.onPause()
		resetScopeIfEmpty(this)
	}
}

private data class AppEntry(val label : String, val pkg : String, val icon : ImageBitmap?)

@Composable private fun PickerScreen(tick : Int) {
	val ctx = LocalContext.current
	var query by remember { mutableStateOf("") }
	var searching by remember { mutableStateOf(false) }
	var showSystem by remember { mutableStateOf(false) }
	var menuOpen by remember { mutableStateOf(false) }
	var scope by remember { mutableIntStateOf(Prefs.scope(ctx)) }
	var selected by remember { mutableStateOf(Prefs.apps(ctx)) }
	var items by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
	var loading by remember { mutableStateOf(true) }
	val msgNoApps = stringResource(R.string.picker_no_apps)
	val focus = remember { FocusRequester() }
	val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
	var warnedEmpty by remember { mutableStateOf(false) }
	LaunchedEffect(showSystem, tick) {
		loading = true
		items = withContext(Dispatchers.IO) { loadApps(ctx, showSystem) }
		loading = false
		if (items.isEmpty() && ! warnedEmpty) {
			warnedEmpty = true
			Toast.makeText(ctx, msgNoApps, Toast.LENGTH_LONG).show()
			openAppDetails(ctx)
		}
	}
	LaunchedEffect(searching) {
		if (searching) runCatching { focus.requestFocus() }
	}
	LaunchedEffect(scope) {
		if (scope == Prefs.SCOPE_ALL) {
			searching = false
			query = ""
		}
	}
	val showList = scope != Prefs.SCOPE_ALL
	androidx.activity.compose.BackHandler(enabled = searching) {
		searching = false
		query = ""
		focusManager.clearFocus()
	}
	AppScaffold(title = stringResource(R.string.picker_title), showBack = true, onBack = {
		if (searching) {
			searching = false
			query = ""
			focusManager.clearFocus()
		} else {
			resetScopeIfEmpty(ctx)
			(ctx as? Activity)?.finish()
		}
	}, compactTitle = if (searching) {
		{
			Box(Modifier.fillMaxWidth()) {
				if (query.isEmpty()) {
					Text(stringResource(R.string.picker_search_hint), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
				}
				BasicTextField(value = query, onValueChange = { query = it }, singleLine = true, textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface), cursorBrush = SolidColor(MaterialTheme.colorScheme.primary), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { searching = false }), modifier = Modifier
					.fillMaxWidth()
					.focusRequester(focus))
			}
		}
	} else null, actions = {
		if (searching) {
			IconButton(onClick = { menuOpen = true }) {
				Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.picker_more))
			}
		} else if (showList) {
			IconButton(onClick = { searching = true }) {
				Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.picker_search))
			}
			IconButton(onClick = { menuOpen = true }) {
				Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.picker_more))
			}
		}
		Box {
			DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
				DropdownMenuItem(text = { Text(stringResource(R.string.picker_show_system)) }, onClick = {
					showSystem = ! showSystem
					menuOpen = false
				}, trailingIcon = {
					if (showSystem) Icon(Icons.Filled.Check, contentDescription = null)
				})
			}
		}
	}) { padding ->
		Column(modifier = Modifier
			.fillMaxSize()
			.padding(padding)) {
			if (! searching) Column(modifier = Modifier
				.fillMaxWidth()
				.screenPadding()) {
				GroupedRow(title = stringResource(R.string.scope_all), position = positionOf(0, 3), selected = scope == Prefs.SCOPE_ALL, onClick = {
					scope = Prefs.SCOPE_ALL
					Prefs.setScope(ctx, scope)
				}, trailing = {
					RadioButton(selected = scope == Prefs.SCOPE_ALL, onClick = null)
				})
				GroupedRow(title = stringResource(R.string.scope_include), summary = stringResource(R.string.scope_include_summary), position = positionOf(1, 3), selected = scope == Prefs.SCOPE_INCLUDE, onClick = {
					if (ensureAppListAccess(ctx, msgNoApps)) {
						scope = Prefs.SCOPE_INCLUDE
						Prefs.setScope(ctx, scope)
					}
				}, trailing = {
					RadioButton(selected = scope == Prefs.SCOPE_INCLUDE, onClick = null)
				})
				GroupedRow(title = stringResource(R.string.scope_exclude), summary = stringResource(R.string.scope_exclude_summary), position = positionOf(2, 3), selected = scope == Prefs.SCOPE_EXCLUDE, onClick = {
					if (ensureAppListAccess(ctx, msgNoApps)) {
						scope = Prefs.SCOPE_EXCLUDE
						Prefs.setScope(ctx, scope)
					}
				}, trailing = {
					RadioButton(selected = scope == Prefs.SCOPE_EXCLUDE, onClick = null)
				})
				SpacerGroup()
			}
			if (showList) {
				if (loading) {
					Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
						CircularProgressIndicator()
					}
				} else {
					val keyword = query.trim()
					val filtered = remember(items, keyword) {
						if (keyword.isEmpty()) items
						else items.filter {
							it.label.contains(keyword, ignoreCase = true) || it.pkg.contains(keyword, ignoreCase = true)
						}
					}
					LazyColumn(modifier = Modifier
						.fillMaxSize()
						.screenPadding()) {
						itemsIndexed(items = filtered, key = { _, item -> item.pkg }) { index, item ->
							GroupedRow(title = item.label, summary = item.pkg, position = positionOf(index, filtered.size), leading = {
								item.icon?.let { bitmap ->
									Image(bitmap = bitmap, contentDescription = null, modifier = Modifier
										.size(38.dp)
										.clip(RoundedCornerShape(8.dp)))
								}
							}, trailing = {
								RowSwitch(checked = item.pkg in selected)
							}, onClick = {
								selected = if (item.pkg in selected) selected - item.pkg
								else selected + item.pkg
								Prefs.setApps(ctx, selected)
								if (selected.isEmpty() && scope != Prefs.SCOPE_ALL) {
									scope = Prefs.SCOPE_ALL
									Prefs.setScope(ctx, Prefs.SCOPE_ALL)
								}
							})
						}
					}
				}
			}
		}
	}
}

private fun resetScopeIfEmpty(ctx : Context) {
	if (Prefs.scope(ctx) != Prefs.SCOPE_ALL && Prefs.apps(ctx).isEmpty()) Prefs.setScope(ctx, Prefs.SCOPE_ALL)
}

private fun openAppDetails(ctx : Context) {
	runCatching {
		ctx.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", ctx.packageName, null)))
	}
}

private fun ensureAppListAccess(ctx : Context, msg : String) : Boolean {
	if (android.os.Build.VERSION.SDK_INT < 30) return true
	val ok = ctx.checkSelfPermission("android.permission.QUERY_ALL_PACKAGES") == PackageManager.PERMISSION_GRANTED
	if (! ok) {
		Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
		openAppDetails(ctx)
	}
	return ok
}

private fun loadApps(ctx : Context, showSystem : Boolean) : List<AppEntry> {
	val pm = ctx.packageManager
	val self = ctx.packageName
	val launcherPackages = HashSet<String>()
	val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
	runCatching {
		pm.queryIntentActivities(main, 0).forEach { ri ->
			ri.activityInfo?.packageName?.let { launcherPackages.add(it) }
		}
	}
	val installed : List<ApplicationInfo> = runCatching {
		pm.getInstalledApplications(PackageManager.GET_META_DATA)
	}.getOrNull() ?: emptyList()
	val list = ArrayList<AppEntry>()
	for (ai in installed) {
		if (ai.packageName == self) continue
		val isSystem = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
		if (isSystem && ! showSystem && ai.packageName !in launcherPackages) continue
		val label = runCatching { pm.getApplicationLabel(ai).toString() }.getOrNull()?.takeIf { it.isNotEmpty() } ?: ai.packageName
		var bitmap : ImageBitmap? = null
		runCatching {
			val d : Drawable = pm.getApplicationIcon(ai.packageName)
			bitmap = d.toBitmap(48, 48).asImageBitmap()
		}
		list.add(AppEntry(label, ai.packageName, bitmap))
	}
	return list.sortedBy { it.label.lowercase() }
}
