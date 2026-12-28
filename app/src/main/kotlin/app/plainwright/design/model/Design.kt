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

@Serializable enum class Kind { TEXT, SHAPE, PHOTO }

@Serializable enum class Figure { RECTANGLE, ROUNDED, OVAL, TRIANGLE, STAR, LINE }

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

/** A page after the first one. */
@Serializable
data class Sheet(val background: Int = -1, val items: List<Item> = emptyList())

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
) {
    val pages: Int get() = 1 + rest.size

    /** Page [i] as a design of its own. */
    fun page(i: Int): Design = rest.getOrNull(i - 1)?.let { copy(background = it.background, items = it.items, rest = emptyList()) } ?: copy(rest = emptyList())

    /** With [page], as [page] returned it and then changed, back in its place. */
    fun withPage(i: Int, page: Design): Design =
        if (i <= 0) page.copy(rest = rest) else copy(name = page.name, rest = rest.mapIndexed { k, s -> if (k == i - 1) Sheet(page.background, page.items) else s })

    private fun sheets() = listOf(Sheet(background, items)) + rest

    private fun with(sheets: List<Sheet>) = copy(background = sheets[0].background, items = sheets[0].items, rest = sheets.drop(1))

    /** A new page after page [i]: an empty one in the same colour, or a [copy] of it. */
    fun addPage(i: Int, copy: Boolean): Design = if (pages >= MOST_PAGES) this else with(sheets().toMutableList().apply { add(i + 1, if (copy) this[i] else Sheet(this[i].background)) })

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
    fun at(px: Float, py: Float, slack: Float): Item? = items.lastOrNull { it.touches(px, py, 0f) } ?: items.lastOrNull { it.touches(px, py, slack) }
}

const val MOST_PAGES = 30

/** The sides a page of someone's own size may have. */
val SIDES = 100..4000

/**
 * The part of a [width] by [height] photo that fills a box whose width is [shape] times its height: left, top, right and bottom. It is as
 * much of the photo as can be, from its middle.
 */
fun filling(width: Int, height: Int, shape: Float): IntArray {
    val w = min(width.toFloat(), height * shape).roundToInt().coerceIn(1, width)
    val h = min(height.toFloat(), width / shape).roundToInt().coerceIn(1, height)
    val left = (width - w) / 2
    val top = (height - h) / 2
    return intArrayOf(left, top, left + w, top + h)
}

/** An item where the finger wants it, and which middle lines of the page it clicked onto. */
data class Snapped(val item: Item, val across: Boolean, val down: Boolean)

/** Holds [item] to the middle of a [width] by [height] page when it comes within [reach] of it. */
fun snapped(item: Item, width: Int, height: Int, reach: Float): Snapped {
    val across = abs(item.x - width / 2f) <= reach
    val down = abs(item.y - height / 2f) <= reach
    return Snapped(item.copy(x = if (across) width / 2f else item.x, y = if (down) height / 2f else item.y), across, down)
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
    Kind.TEXT -> listOf(Handle.RESIZE, Handle.TURN, Handle.WIDTH)
    Kind.PHOTO, Kind.SHAPE -> Handle.entries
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
