package com.linuxrm.danmaku.notifier.ui.theme
import android.app.Activity
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
private val LightColorScheme = lightColorScheme()
private val DarkColorScheme = darkColorScheme()
object AppDimens {
	val pageHorizontalPadding = 16.dp
	val groupSpacing = 24.dp
}
fun Modifier.screenPadding() : Modifier = this.padding(horizontal = AppDimens.pageHorizontalPadding, 0.dp)
@Composable fun SpacerGroup() = Spacer(modifier = Modifier.height(AppDimens.groupSpacing))
@Composable fun DanmakuTheme(darkTheme : Boolean = isSystemInDarkTheme(), content : @Composable () -> Unit) {
	val context = LocalContext.current
	val baseScheme = when {
		Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
			if (darkTheme) dynamicDarkColorScheme(context)
			else dynamicLightColorScheme(context)
		}
		else -> {
			if (darkTheme) DarkColorScheme else LightColorScheme
		}
	}
	val colorScheme = baseScheme.copy(background = baseScheme.surfaceContainer)
	val view = LocalView.current
	if (! view.isInEditMode) {
		SideEffect {
			val win = (view.context as? Activity)?.window ?: return@SideEffect
			val gesture = NavMode.isGesture(view.context)
			val controller = WindowCompat.getInsetsController(win, win.decorView)
			val lightNavIcons = Build.VERSION.SDK_INT >= 26
			controller.isAppearanceLightNavigationBars = lightNavIcons && ! darkTheme
			controller.isAppearanceLightStatusBars = ! darkTheme
			if (! gesture) {
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) win.isNavigationBarContrastEnforced = false
				val argb = if (lightNavIcons) colorScheme.surfaceContainer.copy(alpha = NAV_BAR_ALPHA).toArgb()
				else Color.Black.copy(alpha = 0.45f).toArgb()
				runCatching { win.navigationBarColor = argb }
			} else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
				win.isNavigationBarContrastEnforced = false
			}
		}
	}
	MaterialTheme(colorScheme = colorScheme, content = content)
}
private const val NAV_BAR_ALPHA = 0.75f
/**
 * Highlighted master-switch block (the AOSP "enable developer options" full-bleed
 * style): the whole row is filled with the primary container color, capsule corners,
 * and the [RowSwitch] with its check mark sits on the right, so it reads apart from the
 * plain settings rows below.
 * 总开关的高亮样式（AOSP「启用开发者选项」那种整条色块）：整行填 primaryContainer、
 * 圆角胶囊、右侧带对勾的开关，用来和下面的普通设置项区分开。
 */
@Composable fun HeroSwitchRow(title : String, summary : String? = null, checked : Boolean, onCheckedChange : (Boolean) -> Unit, modifier : Modifier = Modifier) {
	Surface(onClick = { onCheckedChange(! checked) }, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.primaryContainer) {
		Row(modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
			Column(modifier = Modifier.weight(1f)) {
				Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
				if (summary != null) Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
			}
			RowSwitch(checked = checked, onCheckedChange = onCheckedChange)
		}
	}
}
/**
 * Position of a row within a grouped list (the Android-15 settings pattern): a
 * run of rows shares one rounded container, full corners at the group's outer
 * edges and small corners between, separated by small gaps. The family's
 * canonical grouped-row primitive.
 * 分组列表里某行的位置（Android 15 设置页那种范式）：一段行共用一个圆角容器，组外侧是
 * 完整圆角、中间是小圆角，行之间留小间隙。整个分组行族的基础类型。
 */
enum class Position { Top, Middle, Bottom, Alone }
fun positionOf(index : Int, count : Int) : Position = when {
	count <= 1 -> Position.Alone
	index == 0 -> Position.Top
	index == count - 1 -> Position.Bottom
	else -> Position.Middle
}
/**
 * Corner radii for a grouped segment: full at the group's outer edges, small between.
 * 分组段内的圆角半径：组外侧用完整圆角，组中间用小圆角。
 */
fun groupedShape(position : Position, full : Dp, small : Dp) : Shape = when (position) {
	Position.Alone -> RoundedCornerShape(full)
	Position.Top -> RoundedCornerShape(topStart = full, topEnd = full, bottomStart = small, bottomEnd = small)
	Position.Middle -> RoundedCornerShape(small)
	Position.Bottom -> RoundedCornerShape(topStart = small, topEnd = small, bottomStart = full, bottomEnd = full)
}
/**
 * One segment of a grouped list: a tonal [Surface] whose corner radii come from
 * [position] (so a run reads as a single rounded card), with a small gap below
 * all but the last.
 * The caller supplies [content] and any horizontal inset via [modifier], so the
 * same primitive serves both the 16dp-inset lists and full-width detail cards.
 *
 * Set [gapBelow] to false to suppress that 2dp separation — for a caller that
 * owns uniform spacing itself and every slot must share the same pitch.
 *
 * [onLongClick] adds a long-press to the same surface (with the platform's
 * long-press haptic), for lists that enter a selection mode from a row.
 *
 * 分组列表的一段：一块带底色的 [Surface]，圆角半径来自 [position]（所以连续几段看起来
 * 是一张圆角卡），除最后一段外下方留一个小间隙。
 * 内容 [content] 和横向内边距由调用方通过 [modifier] 提供，所以同一套组件既能用在
 * 16dp 缩进的列表里，也能用在整宽的详情卡上。把 [gapBelow] 设为 false 就不画那 2dp
 * 间隙，适用于自己统一处理间距、要求每格节距一致的调用方。[onLongClick] 给同一块表面
 * 加长按（带系统长按触感），用于从某一行进入多选模式的列表。
 */
@Composable fun GroupedSurface(
	position : Position,
	modifier : Modifier = Modifier,
	onClick : (() -> Unit)? = null,
	onLongClick : (() -> Unit)? = null,
	color : Color = MaterialTheme.colorScheme.surfaceContainerHigh,
	gapBelow : Boolean = true,
	content : @Composable () -> Unit,
) {
	val interaction = remember { MutableInteractionSource() }
	val shape = groupedShape(position, 22.dp, 3.dp)
	val gap = when {
		! gapBelow -> Modifier
		position == Position.Top || position == Position.Middle -> Modifier.padding(bottom = 2.dp)
		else -> Modifier
	}
	val base = modifier
		.fillMaxWidth()
		.then(gap)
	val haptics = LocalHapticFeedback.current
	when {
		onLongClick != null -> Surface(
			color = color,
			shape = shape,
			modifier = base.combinedClickable(
				interactionSource = interaction,
				indication = ripple(),
				onClick = { onClick?.invoke() },
				onLongClick = {
					haptics.performHapticFeedback(HapticFeedbackType.LongPress)
					onLongClick()
				},
			),
		) { content() }
		onClick != null -> Surface(onClick = onClick, color = color, shape = shape, interactionSource = interaction, modifier = base) { content() }
		else -> Surface(color = color, shape = shape, modifier = base) { content() }
	}
}
/**
 * One row in a grouped list: an M3 [ListItem] over a [GroupedSurface] (the
 * tonal, position-shaped family container). No inset of its own — the caller
 * supplies the 16dp horizontal inset, e.g. via [screenPadding].
 *
 * [selected] highlights the row in the secondary container. [dimmed] fades the
 * headline and summary to the M3 disabled emphasis while leaving the [trailing]
 * control at full opacity — for rows that are present but switched off.
 * [container] overrides the row's tonal color (e.g. a category tint); ignored
 * when [selected]. [gapBelow] (see [GroupedSurface]) suppresses the inter-row
 * gap for a caller that owns its own uniform spacing.
 * [onLongClick] (see [GroupedSurface]) adds a long-press to the row.
 *
 * 分组列表里的一行：M3 的 [ListItem] 套在 [GroupedSurface]（带底色、按位置切角的分组
 * 容器）上，自身不加内边距，16dp 的横向内边距由调用方提供（例如 [screenPadding]）。
 * [selected] 用次级容器色高亮该行；
 * [dimmed] 把标题与摘要降到 M3 的禁用强调色，但 [trailing] 控件保持全不透明，用于
 * "存在但已关闭"的行。[container] 覆盖该行底色（例如分类色调），[selected] 时忽略。
 * [gapBelow] 见 [GroupedSurface]，用于抑制行间隙；[onLongClick] 见 [GroupedSurface]，
 * 给该行加长按。
 */
@Composable fun GroupedRow(
	title : String,
	position : Position,
	modifier : Modifier = Modifier,
	summary : String? = null,
	selected : Boolean = false,
	dimmed : Boolean = false,
	container : Color? = null,
	minHeight : Dp = 36.dp,
	gapBelow : Boolean = true,
	leading : @Composable (() -> Unit)? = null,
	trailing : @Composable (() -> Unit)? = null,
	onClick : (() -> Unit)? = null,
	onLongClick : (() -> Unit)? = null,
) = GroupedRow(
	title = AnnotatedString(title),
	position = position,
	modifier = modifier,
	summary = summary?.let { AnnotatedString(it) },
	selected = selected,
	dimmed = dimmed,
	container = container,
	minHeight = minHeight,
	gapBelow = gapBelow,
	leading = leading,
	trailing = trailing,
	onClick = onClick,
	onLongClick = onLongClick,
)
/**
 * [GroupedRow] with styled text, for a row whose title or summary carries its own
 * emphasis — a search hit marking the run that matched, say. Identical otherwise;
 * the plain-[String] overload delegates here.
 * 带样式的 [GroupedRow]：标题或摘要本身带强调时用（例如搜索命中高亮命中的片段），其余
 * 完全相同；纯 [String] 的重载最终委托到这里。
 */
@Composable fun GroupedRow(
	title : AnnotatedString,
	position : Position,
	modifier : Modifier = Modifier,
	summary : AnnotatedString? = null,
	selected : Boolean = false,
	dimmed : Boolean = false,
	container : Color? = null,
	minHeight : Dp = 36.dp,
	gapBelow : Boolean = true,
	leading : @Composable (() -> Unit)? = null,
	trailing : @Composable (() -> Unit)? = null,
	onClick : (() -> Unit)? = null,
	onLongClick : (() -> Unit)? = null,
) {
	val itemColors = if (selected) {
		ListItemDefaults.colors(
			containerColor = Color.Transparent,
			headlineColor = MaterialTheme.colorScheme.onSecondaryContainer,
			leadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
			supportingColor = MaterialTheme.colorScheme.onSecondaryContainer,
			trailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
		)
	} else if (dimmed) {
		val muted = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
		ListItemDefaults.colors(
			containerColor = Color.Transparent,
			headlineColor = muted,
			leadingIconColor = muted,
			supportingColor = muted,
		)
	} else {
		ListItemDefaults.colors(containerColor = Color.Transparent)
	}
	val containerColor = when {
		selected -> MaterialTheme.colorScheme.secondaryContainer
		container != null -> container
		else -> MaterialTheme.colorScheme.surfaceBright
	}
	GroupedSurface(
		position = position,
		modifier = modifier,
		onClick = onClick,
		onLongClick = onLongClick,
		color = containerColor,
		gapBelow = gapBelow,
	) {
		ListItem(
			headlineContent = { Text(title) },
			supportingContent = summary?.let { text -> { Text(text) } },
			leadingContent = leading,
			trailingContent = trailing,
			colors = itemColors,
			modifier = Modifier.heightIn(min = minHeight),
		)
	}
}
@Composable fun AppScaffold(title : String, showBack : Boolean = false, onBack : (() -> Unit)? = null, actions : (@Composable () -> Unit)? = null, compactTitle : (@Composable () -> Unit)? = null, content : @Composable (PaddingValues) -> Unit) {
	val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
	val context = LocalContext.current
	val layoutDirection = LocalLayoutDirection.current
	Scaffold(containerColor = MaterialTheme.colorScheme.surfaceContainer, contentWindowInsets = WindowInsets.displayCutout, modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection), topBar = @Composable {
		if (compactTitle != null) {
			TopAppBar(title = { compactTitle() }, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), navigationIcon = {
				if (showBack) {
					IconButton(onClick = { onBack?.invoke() ?: (context as? ComponentActivity)?.finish() }) {
						Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
					}
				}
			}, actions = { actions?.invoke() })
		} else {
			LargeTopAppBar(title = { Text(title) }, scrollBehavior = scrollBehavior, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), navigationIcon = {
				if (showBack) {
					IconButton(onClick = { onBack?.invoke() ?: (context as? ComponentActivity)?.finish() }) {
						Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
					}
				}
			}, actions = { actions?.invoke() })
		}
	}) { paddingValues ->
		val modifiedPadding = PaddingValues(start = paddingValues.calculateLeftPadding(layoutDirection), top = paddingValues.calculateTopPadding(), end = paddingValues.calculateRightPadding(layoutDirection), bottom = 0.dp)
		content(modifiedPadding)
	}
}
/**
 * Trailing chevron for a navigable row: the official Material auto-mirrored icon, so it
 * flips by itself under RTL.
 * 行尾跳转箭头：用官方 Material 图标，随系统方向在 RTL 下自动镜像。
 */
@Composable fun RowChevron(tint : Color = MaterialTheme.colorScheme.onSurfaceVariant, modifier : Modifier = Modifier) {
	Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = tint, modifier = modifier.size(22.dp))
}
/**
 * Group expand indicator, the official Material pattern: a single down arrow rotated
 * 180° when expanded and back to 0° when collapsed.
 * 分组展开指示：Material 官方做法，单个下箭头展开时旋转 180°，关闭时回到 0°。
 */
@Composable fun ExpandChevron(expanded : Boolean, contentDescription : String? = null, tint : Color = MaterialTheme.colorScheme.onSurfaceVariant, modifier : Modifier = Modifier) {
	val angle by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "expandChevron")
	Icon(imageVector = Icons.Filled.KeyboardArrowDown, contentDescription = contentDescription, tint = tint, modifier = modifier
		.size(24.dp)
		.rotate(angle))
}
/**
 * Android 17 style switch: a check or cross glyph inside the thumb, check when on and
 * cross when off. The only switch style source in the project — [HeroSwitchRow],
 * [GroupedRow] and list rows all use it, so the whole block can be lifted into another
 * project as-is. Colors come only from the theme: checked track primary with thumb
 * onPrimary (light mode keeps the white fill instead of turning blue); unchecked track
 * surfaceContainerHighest with thumb and border in outline; disabled just fades the same
 * colors and never falls back to the M3 default gray. It only renders by default — the
 * tap belongs to the enclosing row; pass [onCheckedChange] when the switch has to react
 * to taps itself.
 * Android 17 风格开关：拇指内带对勾/叉号图案，开启为对勾、关闭为叉号。
 * 全项目唯一的开关样式来源 —— [HeroSwitchRow]、[GroupedRow]、设置行都用它，换到别的
 * 项目时整块拿走即可。配色只用主题色：开启轨道 primary + 拇指 onPrimary（浅色模式保持
 * 白底，不改蓝）；关闭轨道 surfaceContainerHighest + 拇指与描边 outline；禁用态同色降
 * 透明度，不落 M3 默认灰。默认只负责显示，点击交给所在整行处理；需要开关自己响应点击时
 * 传入 [onCheckedChange]。
 */
@Composable fun RowSwitch(checked : Boolean, enabled : Boolean = true, onCheckedChange : ((Boolean) -> Unit)? = null) {
	val cs = MaterialTheme.colorScheme
	Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange, thumbContent = {
		Icon(imageVector = if (checked) Icons.Filled.Check else Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
	}, colors = SwitchDefaults.colors(
		checkedThumbColor = cs.onPrimary,
		checkedTrackColor = cs.primary,
		checkedIconColor = cs.primary,
		checkedBorderColor = Color.Transparent,
		uncheckedThumbColor = cs.outline,
		uncheckedTrackColor = cs.surfaceContainerHighest,
		uncheckedIconColor = cs.surface,
		uncheckedBorderColor = cs.outline,
		disabledCheckedThumbColor = cs.onPrimary.copy(alpha = 0.8f),
		disabledCheckedTrackColor = cs.primary.copy(alpha = 0.5f),
		disabledCheckedBorderColor = Color.Transparent,
		disabledCheckedIconColor = cs.primary.copy(alpha = 0.5f),
		disabledUncheckedThumbColor = cs.outline.copy(alpha = 0.5f),
		disabledUncheckedTrackColor = cs.surfaceContainerHighest,
		disabledUncheckedBorderColor = cs.outline.copy(alpha = 0.5f),
		disabledUncheckedIconColor = cs.surface,
	))
}
/**
 * Group header row: a small title on the left, summary plus [ExpandChevron] on the
 * right, with the whole row clickable to toggle the group.
 * 分组标题行：左侧小标题，右侧摘要 + 展开指示，整行可点开关分组。
 */
@Composable fun SectionHeader(title : String, expanded : Boolean, onToggle : () -> Unit, summary : String? = null) {
	Row(modifier = Modifier
		.fillMaxWidth()
		.clickable(onClick = onToggle), verticalAlignment = Alignment.CenterVertically) {
		Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
		Spacer(Modifier.weight(1f))
		if (summary != null) {
			Text(text = summary, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
		}
		ExpandChevron(expanded = expanded, contentDescription = if (expanded) "折叠" else "展开")
	}
}
/**
 * Settings row with a slider: title and current value on top, the slider below, all
 * inside a [GroupedSurface] card.
 * 带滑块的设置行：标题 + 当前值在上，滑块在下，嵌在分组卡片里。
 */
@Composable fun SliderRow(title : String, valueText : String, value : Float, range : ClosedFloatingPointRange<Float>, position : Position, onChange : (Float) -> Unit, onFinished : () -> Unit) {
	GroupedSurface(position = position) {
		Column(modifier = Modifier
			.fillMaxWidth()
			.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp)) {
			Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
				Text(title, style = MaterialTheme.typography.bodyLarge)
				Text(valueText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
			val state = rememberSliderState(value, 0, range)
			LaunchedEffect(value) { if (state.value != value) state.value = value }
			Slider(state = state, onValueChange = {
				state.value = it
				onChange(it)
			}, onValueChangeFinished = onFinished)
		}
	}
}
/**
 * Color preview dot: a transparent color is drawn as a hollow ring, anything else filled
 * solid.
 * 颜色预览圆点：透明用空心圆表示，其余填实色。
 */
@Composable fun ColorDot(color : Int) {
	val transparent = android.graphics.Color.alpha(color) == 0
	Box(modifier = Modifier
		.size(24.dp)
		.clip(CircleShape)
		.background(if (transparent) Color.Transparent else Color(color))
		.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape))
}
/**
 * Gesture navigation detection: in gesture mode the navigation bar has no real height,
 * so [DanmakuTheme] does not paint a nav bar color there and only turns off contrast
 * enforcement. Kept in the same file as the theme components so the whole set can be
 * lifted into another project.
 * 手势导航判定：手势模式下导航栏没有实体高度，[DanmakuTheme] 因此不画导航栏底色，只关掉
 * 对比度强制。与主题组件放同一文件，换项目时整套拿走即可（入口见 [isGesture]）。
 */
object NavMode {
	fun isGesture(ctx : Context) : Boolean {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
		val v = runCatching {
			Settings.Secure.getInt(ctx.contentResolver, "navigation_mode")
		}.getOrDefault(0)
		return v == 2
	}
}
