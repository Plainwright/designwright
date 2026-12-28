package app.plainwright.design.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.plainwright.design.draw.Painter
import app.plainwright.design.model.Design
import app.plainwright.design.model.Drawn
import app.plainwright.design.model.Handle
import app.plainwright.design.model.Item
import app.plainwright.design.model.Kind
import app.plainwright.design.model.angled
import app.plainwright.design.model.handle
import app.plainwright.design.model.handles
import app.plainwright.design.model.pulled
import app.plainwright.design.model.snapped
import app.plainwright.design.model.thinned
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.min

/**
 * The page. A tap picks a thing, a finger moves it, two fingers size and turn it, and so do its handles. Changes show at once and are
 * handed to [onChange] when the fingers let go. A tap on text that is already picked, or
 * on an empty place for a photo, opens it with [onEdit].
 */
@Composable
fun PageView(
    design: Design,
    picked: Int?,
    description: String,
    photo: (String) -> Bitmap?,
    onPick: (Int?) -> Unit,
    onChange: (Item) -> Unit,
    onEdit: (Item) -> Unit,
    modifier: Modifier = Modifier,
    /** While this is given, a finger draws a line with it, which goes to [onLine]. */
    pen: Pen? = null,
    onLine: (Drawn) -> Unit = {},
) {
    val held by rememberUpdatedState(pen)
    val drew by rememberUpdatedState(onLine)
    // The line under the finger, x and y by turns, on the page.
    var line by remember { mutableStateOf(emptyList<Float>()) }
    val page by rememberUpdatedState(design)
    val chosen by rememberUpdatedState(picked)
    var live by remember(design.id) { mutableStateOf<Item?>(null) }
    var guides by remember { mutableStateOf<Pair<Float?, Float?>>(null to null) }
    val accent = MaterialTheme.colorScheme.primary
    Canvas(
        modifier.fillMaxSize().semantics { contentDescription = description }.pointerInput(design.id) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val area = place(page, Size(size.width.toFloat(), size.height.toFloat()), PAD.toPx())
                val scale = area.width / page.width
                fun on(p: Offset) = Offset((p.x - area.left) / scale, (p.y - area.top) / scale)
                held?.let { pen ->
                    val at = on(down.position)
                    line = listOf(at.x, at.y)
                    down.consume()
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) break
                        // Every place the finger was at, also between two pictures on the screen.
                        line = line + (change.historical.map { it.position } + change.position).flatMap { on(it).let { p -> listOf(p.x, p.y) } }
                    }
                    drew(Drawn(thinned(line, 2.dp.toPx() / scale), pen.thick * min(page.width, page.height)))
                    line = emptyList()
                    return@awaitEachGesture
                }
                val slack = 14.dp.toPx() / scale
                val before = page.item(chosen)
                val at = on(down.position)
                val pull = before?.let { grabbed(it, at, 26.dp.toPx() / scale, OUT.toPx() / scale) }
                // Something already picked keeps the finger, even under another thing; otherwise the topmost there.
                val target = if (pull != null || before?.touches(at.x, at.y, slack) == true) before else page.at(at.x, at.y, slack)
                var start = target ?: before
                var fingers = listOf(down.id)
                var from = listOf(at)
                var moved = false
                var twice = false
                down.consume()
                while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    event.changes.forEach { it.consume() }
                    if (pressed.isEmpty()) break
                    val now = pressed.take(2)
                    if (now.map { it.id } != fingers) {
                        // A finger came or went: carry on from how things are now, without a jump.
                        start = live ?: start
                        fingers = now.map { it.id }
                        from = now.map { on(it.position) }
                        if (now.size == 2) twice = true
                        continue
                    }
                    val to = now.map { on(it.position) }
                    val base = start ?: continue
                    if (!moved) {
                        if (now.indices.all { (to[it] - from[it]).getDistance() * scale < viewConfiguration.touchSlop / 2 }) continue
                        moved = true
                        if (base.id != chosen) onPick(base.id)
                    }
                    if (now.size == 2) {
                        val line0 = from[1] - from[0]
                        val line1 = to[1] - to[0]
                        val turn = (atan2(line1.y, line1.x) - atan2(line0.y, line0.x)) * 180 / PI.toFloat()
                        val shift = (to[0] + to[1] - from[0] - from[1]) / 2f
                        val next = base.scaled(line1.getDistance() / line0.getDistance().coerceAtLeast(1f))
                        guides = null to null
                        live = Painter.fitted(next.copy(x = base.x + shift.x, y = base.y + shift.y, angle = angled(base.angle + turn)))
                    } else if (pull != null && !twice) {
                        live = Painter.fitted(pulled(base, pull, from[0].x, from[0].y, to[0].x, to[0].y))
                    } else if (target != null || twice) {
                        val step = to[0] - from[0]
                        val s = snapped(base.copy(x = base.x + step.x, y = base.y + step.y), page.width, page.height, 7.dp.toPx() / scale, page.items)
                        guides = s.x to s.y
                        live = s.item
                    }
                }
                live?.let(onChange)
                if (!moved && !twice) {
                    if (target == null) onPick(null)
                    else if (target.id != chosen) onPick(target.id)
                    else if ((target.kind == Kind.TEXT || target.kind == Kind.PHOTO && target.photo.isEmpty()) && pull == null) onEdit(target)
                }
                live = null
                guides = null to null
            }
        },
    ) {
        val area = place(design, size, PAD.toPx())
        val scale = area.width / design.width
        val shown = live?.let(design::with) ?: design
        if (design.background ushr 24 != 255) checks(area)
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.clipRect(area.left, area.top, area.right, area.bottom)
            native.translate(area.left, area.top)
            native.scale(scale, scale)
            Painter.draw(native, shown, photo)
            native.restore()
        }
        guides.first?.let { x -> (area.left + x * scale).let { drawLine(accent, Offset(it, area.top), Offset(it, area.bottom), 1.dp.toPx()) } }
        guides.second?.let { y -> (area.top + y * scale).let { drawLine(accent, Offset(area.left, it), Offset(area.right, it), 1.dp.toPx()) } }
        if (pen != null && line.isNotEmpty()) clipRect(area.left, area.top, area.right, area.bottom) {
            drawPath(Painter.line(line) { x, y -> area.left + x * scale to area.top + y * scale }.asComposePath(), Color(pen.colour).copy(alpha = pen.solid), style = Stroke(pen.thick * min(design.width, design.height) * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        shown.item(picked)?.let { outline(it, area, scale, accent) }
    }
}

/** What a finger draws with: its colour, how much of it shows, and how thick it is, as a part of the page's shorter side. */
data class Pen(val colour: Int, val solid: Float, val thick: Float)

private val PAD = 28.dp
private val OUT = 30.dp

/** Where the page lies on the screen: as big as fits, in the middle. */
private fun place(design: Design, screen: Size, pad: Float): Rect {
    val scale = min((screen.width - 2 * pad) / design.width, (screen.height - 2 * pad) / design.height).coerceAtLeast(1e-4f)
    val w = design.width * scale
    val h = design.height * scale
    return Rect(Offset((screen.width - w) / 2, (screen.height - h) / 2), Size(w, h))
}

/** The handle within [reach] of a finger at [at], the nearest if there are more. On something tiny, its middle is for moving it. */
private fun grabbed(item: Item, at: Offset, reach: Float, out: Float): Handle? {
    val (u, v) = item.local(at.x, at.y)
    val here = Offset(u, v)
    val near = item.handles().map { h -> h to item.handle(h, out).let { (Offset(it.first, it.second) - here).getDistance() } }.minByOrNull { it.second } ?: return null
    return near.first.takeIf { near.second <= reach && (near.first == Handle.TURN || near.second <= here.getDistance() || here.getDistance() > reach) }
}

private fun DrawScope.outline(item: Item, area: Rect, scale: Float, accent: Color) {
    val middle = Offset(area.left + item.x * scale, area.top + item.y * scale)
    val w = item.width * scale
    val h = item.height * scale
    translate(middle.x, middle.y) {
        rotate(item.angle, Offset.Zero) {
            val line = 1.5.dp.toPx()
            drawRect(Color.White, Offset(-w / 2, -h / 2), Size(w, h), style = Stroke(line * 2))
            drawRect(accent, Offset(-w / 2, -h / 2), Size(w, h), style = Stroke(line))
            drawLine(accent, Offset(0f, -h / 2), Offset(0f, -h / 2 - OUT.toPx()), line)
            item.handles().forEach { handle ->
                val (x, y) = item.handle(handle, OUT.toPx() / scale)
                val at = Offset(x * scale, y * scale)
                val r = (if (handle == Handle.RESIZE || handle == Handle.TURN) 8.dp else 6.dp).toPx()
                drawCircle(accent, r + 2.dp.toPx(), at)
                drawCircle(Color.White, r, at)
                if (handle == Handle.TURN) drawArc(accent, -60f, 270f, false, at - Offset(r / 2, r / 2), Size(r, r), style = Stroke(line))
                if (handle == Handle.RESIZE) drawLine(accent, at - Offset(r / 2, r / 2), at + Offset(r / 2, r / 2), line)
            }
        }
    }
}

/** The grey squares that stand for see-through. */
private fun DrawScope.checks(area: Rect) {
    val side = 10.dp.toPx()
    drawRect(Color.White, area.topLeft, area.size)
    var y = 0
    while (y * side < area.height) {
        var x = y % 2
        while (x * side < area.width) {
            val at = Offset(area.left + x * side, area.top + y * side)
            drawRect(Color(0xFFDDDDDD), at, Size(min(side, area.right - at.x), min(side, area.bottom - at.y)))
            x += 2
        }
        y++
    }
}
