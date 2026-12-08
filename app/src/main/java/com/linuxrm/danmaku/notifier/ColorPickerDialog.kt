package com.linuxrm.danmaku.notifier

import android.graphics.Color as AColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.min

@Composable fun ColorPickerDialog(initial : Int, allowTransparent : Boolean, onDismiss : () -> Unit, onPick : (Int) -> Unit) {
	val startHsv = remember { FloatArray(3).also { AColor.colorToHSV(initial or 0xFF000000.toInt(), it) } }
	var hue by remember { mutableFloatStateOf(startHsv[0]) }
	var sat by remember { mutableFloatStateOf(startHsv[1]) }
	var bri by remember { mutableFloatStateOf(startHsv[2]) }
	val curColor = Color.hsv(hue, sat, bri)
	val curInt = curColor.toArgb()
	val baseColor = AColor.HSVToColor(startHsv)
	var rText by remember { mutableStateOf(((baseColor shr 16) and 0xFF).toString()) }
	var gText by remember { mutableStateOf(((baseColor shr 8) and 0xFF).toString()) }
	var bText by remember { mutableStateOf((baseColor and 0xFF).toString()) }
	var hexText by remember {
		mutableStateOf(String.format("%06X", baseColor and 0xFFFFFF))
	}
	var alphaInt by remember { mutableIntStateOf(AColor.alpha(initial)) }
	fun refreshTexts(c : Int) {
		rText = ((c shr 16) and 0xFF).toString()
		gText = ((c shr 8) and 0xFF).toString()
		bText = (c and 0xFF).toString()
		hexText = String.format("%06X", c and 0xFFFFFF)
	}

	fun applyRgbText() {
		val r = rText.toIntOrNull()?.coerceIn(0, 255) ?: return
		val g = gText.toIntOrNull()?.coerceIn(0, 255) ?: return
		val b = bText.toIntOrNull()?.coerceIn(0, 255) ?: return
		val c = AColor.rgb(r, g, b)
		val hsv = FloatArray(3)
		AColor.colorToHSV(c, hsv)
		hue = hsv[0]
		sat = hsv[1]
		bri = hsv[2]
		hexText = String.format("%06X", c and 0xFFFFFF)
	}

	fun applyHex() {
		if (hexText.length != 6) return
		val v = hexText.toLongOrNull(16) ?: return
		val c = 0xFF000000.toInt() or v.toInt()
		val hsv = FloatArray(3)
		AColor.colorToHSV(c, hsv)
		hue = hsv[0]
		sat = hsv[1]
		bri = hsv[2]
		rText = ((c shr 16) and 0xFF).toString()
		gText = ((c shr 8) and 0xFF).toString()
		bText = (c and 0xFF).toString()
	}

	val chRed = stringResource(R.string.channel_red)
	val chGreen = stringResource(R.string.channel_green)
	val chBlue = stringResource(R.string.channel_blue)
	AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.color_dialog_title)) }, text = {
		val focusRequester = remember { FocusRequester() }
		LaunchedEffect(Unit) {
			runCatching { focusRequester.requestFocus() }
		}
		Box(Modifier
			.focusRequester(focusRequester)
			.focusable()) {
			Column(Modifier.verticalScroll(rememberScrollState())) {
				BoxWithConstraints(Modifier.fillMaxWidth()) {
					val hueBarW = 24.dp
					val side = min(maxWidth.value - 34f, 168f).dp
					Row(verticalAlignment = Alignment.CenterVertically) {
						Canvas(modifier = Modifier
							.size(side)
							.clip(RoundedCornerShape(8.dp))
							.pointerInput(Unit) {
								detectTapGestures { p ->
									sat = (p.x / size.width).coerceIn(0f, 1f)
									bri = (1f - p.y / size.height).coerceIn(0f, 1f)
									refreshTexts(Color.hsv(hue, sat, bri).toArgb())
								}
							}
							.pointerInput(Unit) {
								detectDragGestures { change, _ ->
									sat = (change.position.x / size.width).coerceIn(0f, 1f)
									bri = (1f - change.position.y / size.height).coerceIn(0f, 1f)
									refreshTexts(Color.hsv(hue, sat, bri).toArgb())
								}
							}) {
							drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
							drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
							val cx = sat * size.width
							val cy = (1f - bri) * size.height
							drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
						}
						Spacer(Modifier.width(10.dp))
						Canvas(modifier = Modifier
							.width(hueBarW)
							.height(side)
							.clip(RoundedCornerShape(6.dp))
							.pointerInput(Unit) {
								detectTapGestures { p ->
									hue = (p.y / size.height * 360f).coerceIn(0f, 360f)
									refreshTexts(Color.hsv(hue, sat, bri).toArgb())
								}
							}
							.pointerInput(Unit) {
								detectDragGestures { change, _ ->
									hue = (change.position.y / size.height * 360f).coerceIn(0f, 360f)
									refreshTexts(Color.hsv(hue, sat, bri).toArgb())
								}
							}) {
							drawRect(Brush.verticalGradient(listOf(Color.hsv(0f, 1f, 1f), Color.hsv(60f, 1f, 1f), Color.hsv(120f, 1f, 1f), Color.hsv(180f, 1f, 1f), Color.hsv(240f, 1f, 1f), Color.hsv(300f, 1f, 1f), Color.hsv(359.9f, 1f, 1f))))
							val y = hue / 360f * size.height
							drawLine(color = Color.White, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 2.dp.toPx())
						}
					}
				}
				Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
					Box(modifier = Modifier
						.size(34.dp)
						.clip(CircleShape)
						.background(curColor.copy(alpha = alphaInt / 255f))
						.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape))
					Spacer(Modifier.width(12.dp))
					OutlinedTextField(value = hexText, onValueChange = { t ->
						hexText = t.filter { ch -> ch.isDigit() || ch in 'a' .. 'f' || ch in 'A' .. 'F' }.uppercase().take(6)
						applyHex()
					}, label = { Text(stringResource(R.string.hex_label)) }, singleLine = true, modifier = Modifier.weight(1f))
				}
				Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
					listOf(Triple(chRed, rText) { v : String -> rText = v }, Triple(chGreen, gText) { v : String -> gText = v }, Triple(chBlue, bText) { v : String -> bText = v }).forEach { [label, value, setter] ->
						OutlinedTextField(value = value, onValueChange = { t ->
							val digits = t.filter { ch -> ch.isDigit() }.take(3)
							setter(digits)
							applyRgbText()
						}, label = { Text(label) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
					}
				}
				Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
					Text(stringResource(R.string.alpha_label), style = MaterialTheme.typography.bodyMedium)
					val alphaState = rememberSliderState(alphaInt.toFloat(), 0, 0f .. 255f)
					LaunchedEffect(alphaInt) { if (alphaState.value != alphaInt.toFloat()) alphaState.value = alphaInt.toFloat() }
					Slider(state = alphaState, onValueChange = {
						alphaState.value = it
						alphaInt = it.toInt()
					}, modifier = Modifier
						.weight(1f)
						.padding(horizontal = 8.dp))
					Text("$alphaInt", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
				}
				if (allowTransparent) {
					TextButton(onClick = { onPick(0) }) { Text(stringResource(R.string.transparent_option)) }
				}
			}
		}
	}, confirmButton = {
		TextButton(onClick = {
			onPick((alphaInt shl 24) or (curInt and 0xFFFFFF))
		}) { Text(stringResource(R.string.ok)) }
	}, dismissButton = {
		TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
	})
}
