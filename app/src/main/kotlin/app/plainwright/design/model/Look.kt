package app.plainwright.design.model

import kotlin.math.pow
import kotlinx.serialization.Serializable

/** A ready-made way for a photo to look. */
@Serializable enum class Mood { NONE, VIVID, WARM, COOL, FADED, SEPIA, MONO }

/**
 * What was done to a photo on the page; the photo itself never changes. [light], [contrast] and [colour] go from -1 to 1. It shows [zoom]
 * times closer than it has to, moved to a side by [across] and [down], from -1 to 1.
 */
@Serializable
data class Look(
    val mood: Mood = Mood.NONE,
    val light: Float = 0f,
    val contrast: Float = 0f,
    val colour: Float = 0f,
    val flip: Boolean = false,
    val zoom: Float = 1f,
    val across: Float = 0f,
    val down: Float = 0f,
) {
    /** What the colours of the photo are multiplied by: four rows of five numbers, as Android wants them. Null when they stay as they are. */
    fun matrix(): FloatArray? {
        if (mood == Mood.NONE && light == 0f && contrast == 0f && colour == 0f) return null
        val gain = 2f.pow(contrast)
        val tone = scaled(gain, gain, gain, 127.5f * (1 - gain) + light * 80)
        return listOf(mood(), saturated(1 + colour), tone).reduce { first, next -> after(next, first) }
    }

    private fun mood(): FloatArray = when (mood) {
        Mood.NONE -> scaled(1f, 1f, 1f, 0f)
        Mood.VIVID -> after(scaled(1.12f, 1.12f, 1.12f, -12f), saturated(1.35f))
        Mood.WARM -> floatArrayOf(1.1f, 0.03f, 0f, 0f, 6f, 0f, 1.02f, 0f, 0f, 2f, 0f, 0f, 0.86f, 0f, -4f, 0f, 0f, 0f, 1f, 0f)
        Mood.COOL -> floatArrayOf(0.88f, 0f, 0f, 0f, -2f, 0f, 1f, 0.02f, 0f, 2f, 0f, 0.04f, 1.12f, 0f, 6f, 0f, 0f, 0f, 1f, 0f)
        Mood.FADED -> after(scaled(0.78f, 0.78f, 0.78f, 44f), saturated(0.7f))
        Mood.SEPIA -> floatArrayOf(0.393f, 0.769f, 0.189f, 0f, 0f, 0.349f, 0.686f, 0.168f, 0f, 0f, 0.272f, 0.534f, 0.131f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
        Mood.MONO -> saturated(0f)
    }

    companion object {
        private fun scaled(r: Float, g: Float, b: Float, add: Float) = floatArrayOf(r, 0f, 0f, 0f, add, 0f, g, 0f, 0f, add, 0f, 0f, b, 0f, add, 0f, 0f, 0f, 1f, 0f)

        /** 0 is grey, 1 as it was, and more is stronger. */
        private fun saturated(by: Float): FloatArray {
            val r = 0.213f * (1 - by)
            val g = 0.715f * (1 - by)
            val b = 0.072f * (1 - by)
            return floatArrayOf(r + by, g, b, 0f, 0f, r, g + by, b, 0f, 0f, r, g, b + by, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
        }

        /** One matrix that does [first] and then [next]. */
        private fun after(next: FloatArray, first: FloatArray) = FloatArray(20) { i ->
            val row = i / 5
            val column = i % 5
            var sum = if (column == 4) next[row * 5 + 4] else 0f
            for (k in 0 until 4) sum += next[row * 5 + k] * first[k * 5 + column]
            sum
        }
    }
}
