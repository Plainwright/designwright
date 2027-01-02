package app.plainwright.design.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * A line of letters on a part of a circle: how far the feet of the letters are from its middle, how much of the circle they take in degrees,
 * and the box all of it fits in. [middle] is where the middle of the circle is, seen from the middle of that box, downwards.
 */
data class Bend(val radius: Float, val sweep: Float, val width: Float, val height: Float, val middle: Float) {
    companion object {
        /**
         * For a line [length] long whose letters stand [up] above their feet and hang [down] below them. [by] goes from -1, a full circle read from
         * inside like a smile, to 1, a full circle read from outside like a rainbow.
         */
        fun of(length: Float, up: Float, down: Float, by: Float): Bend {
            val angle = max(abs(by).coerceAtMost(1f) * 1.9f * PI.toFloat(), 0.05f)
            // Inside a circle the letters come together at the top; this keeps them apart.
            val radius = max(length / angle, if (by < 0) up * 1.6f else 0f)
            val sweep = length / radius
            val outer = radius + if (by > 0) up else down
            val inner = radius - if (by > 0) down else up
            val half = sweep / 2
            val width = 2 * outer * if (half >= PI / 2) 1f else sin(half)
            val height = outer - (if (half >= PI / 2) outer else inner) * cos(half)
            return Bend(radius, sweep * 180 / PI.toFloat(), width, height, if (by > 0) outer - height / 2 else height / 2 - outer)
        }
    }
}
