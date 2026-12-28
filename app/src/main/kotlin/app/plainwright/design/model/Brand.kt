package app.plainwright.design.model

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A way to write text that was saved under a name. [size] is a share of the page's width. */
@Serializable
data class Style(val name: String, val face: Face, val font: String, val bold: Boolean, val italic: Boolean, val colour: Int, val size: Float) {
    fun on(item: Item, page: Int): Item = item.copy(face = face, font = font, bold = bold, italic = italic, colour = colour, size = (size * page).coerceIn(Item.LETTERS))

    companion object {
        fun of(name: String, item: Item, page: Int) = Style(name, item.face, item.font, item.bold, item.italic, item.colour, item.size / page)
    }
}

/** What someone uses again and again: their colours, their logos, by file name, and their ways to write. */
@Serializable
data class Brand(val colours: List<Int> = emptyList(), val logos: List<String> = emptyList(), val styles: List<Style> = emptyList()) {
    /** The newest first. One that is there already comes to the front. */
    fun with(colour: Int) = copy(colours = (listOf(colour) + (colours - colour)).take(MOST_COLOURS))

    fun with(style: Style) = copy(styles = styles.filterNot { it.name == style.name } + style)

    companion object {
        const val MOST_COLOURS = 24
    }
}

/** A colour by its place on the wheel, from 0 to 360, and how strong and how light it is, from 0 to 1. */
data class Hsv(val hue: Float, val strong: Float, val light: Float) {
    fun argb(): Int {
        val c = light * strong
        val x = c * (1 - abs(hue / 60 % 2 - 1))
        val m = light - c
        val (r, g, b) = when ((hue / 60).toInt() % 6) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun part(v: Float) = ((v + m) * 255).roundToInt().coerceIn(0, 255)
        return 0xFF shl 24 or (part(r) shl 16) or (part(g) shl 8) or part(b)
    }

    companion object {
        fun of(colour: Int): Hsv {
            val r = (colour shr 16 and 255) / 255f
            val g = (colour shr 8 and 255) / 255f
            val b = (colour and 255) / 255f
            val top = max(r, max(g, b))
            val span = top - min(r, min(g, b))
            val hue = when {
                span == 0f -> 0f
                top == r -> 60 * (((g - b) / span + 6) % 6)
                top == g -> 60 * ((b - r) / span + 2)
                else -> 60 * ((r - g) / span + 4)
            }
            return Hsv(hue, if (top == 0f) 0f else span / top, top)
        }
    }
}

/** "7C3AED". */
fun hex(colour: Int): String = (colour and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')

/** Reads "#7c3aed", "7C3AED" or the short "73E"; null for anything else. */
fun colourOf(text: String): Int? {
    val t = text.trim().removePrefix("#")
    val full = if (t.length == 3) t.map { "$it$it" }.joinToString("") else t
    return full.takeIf { it.length == 6 }?.toIntOrNull(16)?.let { 0xFF shl 24 or it }
}
