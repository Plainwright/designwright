package app.plainwright.design.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.plainwright.design.R
import app.plainwright.design.model.Hsv
import app.plainwright.design.model.colourOf
import app.plainwright.design.model.hex

/** Any colour: drag in the square for how strong and light it is, along the bar for which one, or type its number. */
@Composable
fun ColourPicker(start: Int, onClose: () -> Unit, onDone: (Int) -> Unit) {
    var hsv by remember { mutableStateOf(Hsv.of(if (start ushr 24 == 0) 0xFF7C3AED.toInt() else start)) }
    var text by rememberSaveable { mutableStateOf(hex(hsv.argb())) }
    fun set(next: Hsv) { hsv = next; text = hex(next.argb()) }
    val square = stringResource(R.string.colour_square)
    val bar = stringResource(R.string.colour_bar)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.pick_colour)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Canvas(Modifier.fillMaxWidth().height(190.dp).clip(MaterialTheme.shapes.small).semantics { contentDescription = square }.pointerInput(Unit) { follow { x, y -> set(hsv.copy(strong = x, light = 1 - y)) } }) {
                    drawRect(Brush.horizontalGradient(listOf(Color.White, Color(Hsv(hsv.hue, 1f, 1f).argb()))))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val at = Offset(hsv.strong * size.width, (1 - hsv.light) * size.height)
                    drawCircle(Color.Black, 11.dp.toPx(), at, style = Stroke(3.dp.toPx()))
                    drawCircle(Color.White, 10.dp.toPx(), at, style = Stroke(2.dp.toPx()))
                }
                Canvas(Modifier.fillMaxWidth().height(36.dp).clip(MaterialTheme.shapes.small).semantics { contentDescription = bar }.pointerInput(Unit) { follow { x, _ -> set(hsv.copy(hue = (x * 360).coerceAtMost(359.9f))) } }) {
                    drawRect(Brush.horizontalGradient((0..6).map { Color(Hsv(it * 60f % 360, 1f, 1f).argb()) }))
                    val x = hsv.hue / 360 * size.width
                    drawLine(Color.Black, Offset(x, 0f), Offset(x, size.height), 6.dp.toPx())
                    drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), 3.dp.toPx())
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Color(hsv.argb())).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
                    OutlinedTextField(
                        text, onValueChange = { t -> text = t.take(7); colourOf(t)?.let { hsv = Hsv.of(it) } }, Modifier.weight(1f), singleLine = true, prefix = { Text("#") }, label = { Text(stringResource(R.string.colour_number)) },
                        isError = colourOf(text) == null, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { colourOf(text)?.let(onDone) }, enabled = colourOf(text) != null) { Text(stringResource(R.string.done)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Tells where a finger is, from 0 to 1 across and down, for as long as it is held. */
private suspend fun PointerInputScope.follow(at: (Float, Float) -> Unit) = awaitEachGesture {
    var finger = awaitFirstDown()
    while (true) {
        finger.consume()
        at((finger.position.x / size.width).coerceIn(0f, 1f), (finger.position.y / size.height).coerceIn(0f, 1f))
        finger = awaitPointerEvent().changes.firstOrNull { it.id == finger.id && it.pressed } ?: break
    }
}
