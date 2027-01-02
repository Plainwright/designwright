package app.plainwright.design.model

import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** What a page is for. [points] is its width on paper, in points of 1/72 inch, for the PDF; [scale] is how much finer than the page a picture of it is. */
enum class Format(val width: Int, val height: Int, val points: Float, val scale: Int) {
    SQUARE(1080, 1080, 540f, 1), PORTRAIT(1080, 1350, 540f, 1), STORY(1080, 1920, 540f, 1),
    A4(1240, 1754, 595f, 2), A4_WIDE(1754, 1240, 842f, 2), CARD(1240, 874, 420f, 2), SLIDE(1920, 1080, 960f, 1),
    FLYER(874, 1240, 420f, 2), BUSINESS(1004, 650, 241f, 1), LOGO(1000, 1000, 500f, 1), WALLPAPER(1080, 2340, 540f, 1),

    /** A page of its own size, which the design carries. */
    CUSTOM(1080, 1080, 540f, 1),
}

@Serializable enum class Kind { TEXT, SHAPE, PHOTO, DRAWING }

@Serializable enum class Figure { RECTANGLE, ROUNDED, OVAL, TRIANGLE, STAR, LINE, HEART, DIAMOND, HEXAGON, PILL, ARROW, BUBBLE, BURST, CROSS }

/** The kinds of letters every Android phone has. */
@Serializable enum class Face { SANS, SERIF, NARROW, MONO, CASUAL, SCRIPT }

@Serializable enum class Side { LEFT, MIDDLE, RIGHT }

/** One thing on the page. ([x], [y]) is its middle, in page units; [angle] is in degrees, clockwise. Colours are ARGB. */
@Serializable
data class Item(
    val id: Int,
    val kind: Kind,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val angle: Float = 0f,
    val colour: Int = INK,
    val text: String = "",
    /** The height of the letters. */
    val size: Float = 96f,
    val face: Face = Face.SANS,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val side: Side = Side.MIDDLE,
    val figure: Figure = Figure.RECTANGLE,
    /** The file of a photo, next to the design. Empty for a place in a template where a photo goes. It fills its box, whose shape is [figure]. */
    val photo: String = "",
    /** The file of letters someone added, instead of [face]. */
    val font: String = "",
    /** How much of it shows, from 0 to 1. */
    val solid: Float = 1f,
    /** A second colour that [colour] goes over into, or 0 for none; [turn] is which way, in degrees: 0 is downwards, 90 to the right. */
    val second: Int = 0,
    val turn: Int = 0,
    /** A soft shadow, from 0 for none to 1. */
    val shadow: Float = 0f,
    /** A line around it, from 0 for none to 1, in [edge]. */
    val outline: Float = 0f,
    val edge: Int = -1,
    /** For letters: room between them, as a part of their height; room between lines; and how far the line bends, from -1 to 1. */
    val spacing: Float = 0f,
    val leading: Float = 1.05f,
    val bend: Float = 0f,
    /** A colour behind the letters, or 0 for none. */
    val behind: Int = 0,
    /** What was done to a photo. */
    val look: Look = Look(),
    /** For a drawing: its lines, each within the box from 0 to 1. */
    val strokes: List<Stroke> = emptyList(),
    /** Held in its place: a finger on the page goes past it. */
    val locked: Boolean = false,
) {
    /** Where a spot on the page is as seen from this item: from its middle, and straightened. */
    fun local(px: Float, py: Float): Pair<Float, Float> {
        val a = -angle * PI / 180
        val dx = px - x
        val dy = py - y
        return (dx * cos(a) - dy * sin(a)).toFloat() to (dx * sin(a) + dy * cos(a)).toFloat()
    }

    /** Whether a finger at that spot touches it, with [slack] around it so that thin things can be picked too. */
    fun touches(px: Float, py: Float, slack: Float): Boolean {
        val (u, v) = local(px, py)
        return abs(u) <= max(width / 2, slack) && abs(v) <= max(height / 2, slack)
    }

    /** Bigger or smaller all over, letters included. */
    fun scaled(by: Float): Item {
        val least = 12f / min(max(width, height), Float.MAX_VALUE)
        val k = by.coerceIn(least, 8000f / max(width, height)).let { if (kind == Kind.TEXT) it.coerceIn(LETTERS.start / size, LETTERS.endInclusive / size) else it }
        return copy(width = width * k, height = height * k, size = size * k)
    }

    companion object {
        const val INK = 0xFF15130F.toInt()
        val LETTERS = 12f..900f
    }
}

/** A page after the first one. [second] and [turn] are as for an [Item]. */
@Serializable
data class Sheet(val background: Int = -1, val items: List<Item> = emptyList(), val second: Int = 0, val turn: Int = 0)

/** A page and what is on it, the lowest first; and in [rest] the pages after it. */
@Serializable
data class Design(
    val id: String,
    val name: String,
    val format: Format,
    val background: Int = -1,
    val items: List<Item> = emptyList(),
    val changedAt: Long = 0,
    /** The size of a [Format.CUSTOM] page. */
    val wide: Int = 0,
    val high: Int = 0,
    val rest: List<Sheet> = emptyList(),
    /** A second colour of the background, as for an [Item]. */
    val second: Int = 0,
    val turn: Int = 0,
) {
    val pages: Int get() = 1 + rest.size

    /** Page [i] as a design of its own. */
    fun page(i: Int): Design = rest.getOrNull(i - 1)?.let { copy(background = it.background, items = it.items, rest = emptyList(), second = it.second, turn = it.turn) } ?: copy(rest = emptyList())

    /** With [page], as [page] returned it and then changed, back in its place. */
    fun withPage(i: Int, page: Design): Design =
        if (i <= 0) page.copy(rest = rest) else copy(name = page.name, rest = rest.mapIndexed { k, s -> if (k == i - 1) Sheet(page.background, page.items, page.second, page.turn) else s })

    private fun sheets() = listOf(Sheet(background, items, second, turn)) + rest

    private fun with(sheets: List<Sheet>) = copy(background = sheets[0].background, items = sheets[0].items, rest = sheets.drop(1), second = sheets[0].second, turn = sheets[0].turn)

    /** A new page after page [i]: an empty one in the same colour, or a [copy] of it. */
    fun addPage(i: Int, copy: Boolean): Design = if (pages >= MOST_PAGES) this else with(sheets().toMutableList().apply { add(i + 1, if (copy) this[i] else this[i].copy(items = emptyList())) })

    /** The last page stays. */
    fun removePage(i: Int): Design = if (pages == 1) this else with(sheets().filterIndexed { k, _ -> k != i })

    fun movePage(i: Int, to: Int): Design = if (to !in 0 until pages) this else with(sheets().toMutableList().apply { add(to, removeAt(i)) })

    /** The photos of all pages. */
    fun photos(): Set<String> = sheets().flatMap(Sheet::items).map(Item::photo).filter(String::isNotEmpty).toSet()

    val width: Int get() = if (format == Format.CUSTOM && wide > 0) wide else format.width
    val height: Int get() = if (format == Format.CUSTOM && high > 0) high else format.height

    /** Its width on paper, in points. */
    val points: Float get() = if (format == Format.CUSTOM) width / 2f else format.points

    fun item(id: Int?): Item? = items.firstOrNull { it.id == id }

    fun nextId(): Int = (items.maxOfOrNull(Item::id) ?: 0) + 1

    fun with(item: Item): Design = copy(items = if (items.any { it.id == item.id }) items.map { if (it.id == item.id) item else it } else items + item)

    fun without(id: Int): Design = copy(items = items.filterNot { it.id == id })

    /** One place up, or down, among the things on the page. */
    fun moved(id: Int, up: Boolean): Design {
        val from = items.indexOfFirst { it.id == id }
        val to = from + if (up) 1 else -1
        if (from < 0 || to !in items.indices) return this
        return copy(items = items.toMutableList().apply { add(to, removeAt(from)) })
    }

    /** The topmost thing under a finger. */
    fun at(px: Float, py: Float, slack: Float): Item? = items.filterNot(Item::locked).let { free -> free.lastOrNull { it.touches(px, py, 0f) } ?: free.lastOrNull { it.touches(px, py, slack) } }
}

const val MOST_PAGES = 30

/** The sides a page of someone's own size may have. */
val SIDES = 100..4000

/**
 * The part of a [width] by [height] photo that fills a box whose width is [shape] times its height: left, top, right and bottom. It is as
 * much of the photo as can be, from its middle, or [zoom] times closer; [across] and [down] move it to a side, from -1 to 1.
 */
fun filling(width: Int, height: Int, shape: Float, zoom: Float = 1f, across: Float = 0f, down: Float = 0f): IntArray {
    val closer = max(zoom, 1f)
    val w = (min(width.toFloat(), height * shape) / closer).roundToInt().coerceIn(1, width)
    val h = (min(height.toFloat(), width / shape) / closer).roundToInt().coerceIn(1, height)
    val left = ((width - w) / 2f * (1 + across.coerceIn(-1f, 1f))).toInt()
    val top = ((height - h) / 2f * (1 + down.coerceIn(-1f, 1f))).toInt()
    return intArrayOf(left, top, left + w, top + h)
}

/** An item where the finger wants it, and the lines it clicked onto: [x] is one from top to bottom, [y] one from side to side. */
data class Snapped(val item: Item, val x: Float?, val y: Float?) {
    val across: Boolean get() = x != null
    val down: Boolean get() = y != null
}

/**
 * Holds [item] to a line of a [width] by [height] page when it comes within [reach] of it: the middle of the page and its sides, and the
 * middles and sides of the [others]. Its own middle and sides are what is held there. Things that are turned only have a middle.
 */
fun snapped(item: Item, width: Int, height: Int, reach: Float, others: List<Item> = emptyList()): Snapped {
    fun straight(i: Item) = abs(i.angle % 180) < 0.5f
    fun best(own: List<Float>, lines: List<Float>): Pair<Float, Float>? =
        // The first of equally near ones: a middle before a side.
        lines.flatMap { line -> own.map { line to line - it } }.minByOrNull { abs(it.second) }?.takeIf { abs(it.second) <= reach }
    val near = others.filter { it.id != item.id }
    val x = best(
        if (straight(item)) listOf(item.x, item.x - item.width / 2, item.x + item.width / 2) else listOf(item.x),
        listOf(width / 2f, 0f, width.toFloat()) + near.flatMap { if (straight(it)) listOf(it.x, it.x - it.width / 2, it.x + it.width / 2) else listOf(it.x) },
    )
    val y = best(
        if (straight(item)) listOf(item.y, item.y - item.height / 2, item.y + item.height / 2) else listOf(item.y),
        listOf(height / 2f, 0f, height.toFloat()) + near.flatMap { if (straight(it)) listOf(it.y, it.y - it.height / 2, it.y + it.height / 2) else listOf(it.y) },
    )
    return Snapped(item.copy(x = item.x + (x?.second ?: 0f), y = item.y + (y?.second ?: 0f)), x?.first, y?.first)
}

/** An angle from -180 to 180, held to the nearest eighth of a turn when it is within [reach] degrees of it. */
fun angled(angle: Float, reach: Float = 4f): Float {
    val a = (angle % 360 + 540) % 360 - 180
    val near = (a / 45).roundToInt() * 45f
    return if (abs(a - near) <= reach) (if (near == -180f) 180f else near) else a
}

/** What can be pulled on the thing that is picked. */
enum class Handle { RESIZE, TURN, WIDTH, HEIGHT }

/** The handles a thing has. Letters get their height from their size. A photo fills whatever shape its box is pulled to. */
fun Item.handles(): List<Handle> = when (kind) {
    // A bent line is as wide as its letters make it.
    Kind.TEXT -> if (bend != 0f) listOf(Handle.RESIZE, Handle.TURN) else listOf(Handle.RESIZE, Handle.TURN, Handle.WIDTH)
    Kind.PHOTO, Kind.SHAPE, Kind.DRAWING -> Handle.entries
}

/** Where a handle sits, seen from the middle of the item. [out] is how far the turning handle stands off. */
fun Item.handle(handle: Handle, out: Float): Pair<Float, Float> = when (handle) {
    // Below the corner of something flat, such as one line of text, or it would cover the handle for the width.
    Handle.RESIZE -> width / 2 to max(height / 2, out * 0.8f)
    Handle.TURN -> 0f to -height / 2 - out
    Handle.WIDTH -> width / 2 to 0f
    Handle.HEIGHT -> 0f to height / 2
}

/** [start] after [handle] was pulled from one spot on the page to another. The left or top side stays when only one side is pulled. */
fun pulled(start: Item, handle: Handle, fromX: Float, fromY: Float, toX: Float, toY: Float): Item {
    val (u0, v0) = start.local(fromX, fromY)
    val (u1, v1) = start.local(toX, toY)
    val a = start.angle * PI / 180
    return when (handle) {
        Handle.RESIZE -> start.scaled(hypot(u1, v1) / max(hypot(u0, v0), 1f))
        Handle.TURN -> {
            val turn = Math.toDegrees(kotlin.math.atan2((toY - start.y).toDouble(), (toX - start.x).toDouble()) - kotlin.math.atan2((fromY - start.y).toDouble(), (fromX - start.x).toDouble()))
            start.copy(angle = angled(start.angle + turn.toFloat()))
        }
        Handle.WIDTH -> {
            val w = (start.width + u1 - u0).coerceIn(if (start.kind == Kind.TEXT) start.size else 8f, 8000f)
            val d = (w - start.width) / 2
            start.copy(width = w, x = start.x + (d * cos(a)).toFloat(), y = start.y + (d * sin(a)).toFloat())
        }
        Handle.HEIGHT -> {
            val h = (start.height + v1 - v0).coerceIn(4f, 8000f)
            val d = (h - start.height) / 2
            start.copy(height = h, x = start.x - (d * sin(a)).toFloat(), y = start.y + (d * cos(a)).toFloat())
        }
    }
}
