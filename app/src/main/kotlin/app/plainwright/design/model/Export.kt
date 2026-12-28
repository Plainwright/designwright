package app.plainwright.design.model

import kotlin.math.roundToInt

/** How large a picture of a page is made. */
enum class Large(val times: Float) { SMALL(0.5f), NORMAL(1f), DOUBLE(2f) }

/** The most pixels a picture may have: about what a phone can hold in its memory at once. */
private const val MOST = 40_000_000L

/** How many pixels of the picture one pixel of the page becomes. */
fun Design.scale(large: Large): Float = format.scale * large.times

/** The width and height of the picture. */
fun Design.pixels(large: Large): Pair<Int, Int> = (width * scale(large)).roundToInt().coerceAtLeast(1) to (height * scale(large)).roundToInt().coerceAtLeast(1)

/** The sizes this phone can make of a page; the normal one always. */
fun Design.sizes(): List<Large> = Large.entries.filter { l -> l == Large.NORMAL || pixels(l).let { (w, h) -> w.toLong() * h <= MOST } }
