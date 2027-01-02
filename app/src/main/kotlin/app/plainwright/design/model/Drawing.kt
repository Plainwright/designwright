package app.plainwright.design.model

import kotlin.math.max
import kotlinx.serialization.Serializable

/** One line of a drawing: x and y by turns, from 0 to 1 within the box, and how thick it is, as a part of the box's width. */
@Serializable
data class Stroke(val points: List<Float>, val thick: Float)

/** A line as it was drawn, in page units. */
class Drawn(val points: List<Float>, val thick: Float)

/** The lines of a drawing where they are on the page. It must not be turned. */
private fun Item.drawn(): List<Drawn> = strokes.map { s ->
    Drawn(s.points.mapIndexed { i, v -> if (i % 2 == 0) x - width / 2 + v * width else y - height / 2 + v * height }, s.thick * width)
}

/** A drawing of these [lines], in a box that just holds them. */
fun drawing(id: Int, lines: List<Drawn>, colour: Int, solid: Float): Item {
    var left = Float.MAX_VALUE
    var top = Float.MAX_VALUE
    var right = -Float.MAX_VALUE
    var bottom = -Float.MAX_VALUE
    for (line in lines) line.points.forEachIndexed { i, v ->
        val r = line.thick / 2
        if (i % 2 == 0) { left = minOf(left, v - r); right = max(right, v + r) } else { top = minOf(top, v - r); bottom = max(bottom, v + r) }
    }
    val w = max(right - left, 1f)
    val h = max(bottom - top, 1f)
    return Item(
        id, Kind.DRAWING, (left + right) / 2, (top + bottom) / 2, w, h, colour = colour, solid = solid,
        strokes = lines.map { l -> Stroke(l.points.mapIndexed { i, v -> if (i % 2 == 0) (v - left) / w else (v - top) / h }, l.thick / w) },
    )
}

/** With one more [line]: part of the drawing [on] when that has the same colour and wasn't turned since, else a new one on top. */
fun Design.drawnOn(on: Int?, line: Drawn, colour: Int, solid: Float): Pair<Design, Int> {
    val old = item(on)?.takeIf { it.kind == Kind.DRAWING && it.colour == colour && it.solid == solid && it.angle == 0f && it.second == 0 && it.strokes.size < 400 }
    val new = drawing(old?.id ?: nextId(), old?.drawn().orEmpty() + line, colour, solid)
    val kept = if (old == null) new else new.copy(shadow = old.shadow, outline = old.outline, edge = old.edge)
    return with(kept) to new.id
}

/** [points] without the ones that add nothing to see: closer than [least] to the last one. The first and the last one stay. */
fun thinned(points: List<Float>, least: Float): List<Float> {
    val out = ArrayList<Float>()
    for (i in 0 until points.size - 1 step 2) {
        val n = out.size
        val far = n < 2 || (points[i] - out[n - 2]).let { it * it } + (points[i + 1] - out[n - 1]).let { it * it } >= least * least
        if (far) { out += points[i]; out += points[i + 1] }
    }
    if (points.size >= 4 && (out[out.size - 2] != points[points.size - 2] || out[out.size - 1] != points[points.size - 1])) { out += points[points.size - 2]; out += points[points.size - 1] }
    return out
}
