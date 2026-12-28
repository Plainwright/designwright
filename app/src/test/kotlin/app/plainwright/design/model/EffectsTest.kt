package app.plainwright.design.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlinx.serialization.json.Json

class EffectsTest {
    private fun box(id: Int, x: Float, y: Float, w: Float = 200f, h: Float = 100f, angle: Float = 0f) = Item(id, Kind.SHAPE, x, y, w, h, angle)
    private fun near(a: Float, b: Float, by: Float = 0.01f) = assertTrue("$a is not $b", abs(a - b) <= by)

    @Test fun `a design from 0_1_0 opens as it was`() {
        val old = """{"id":"a","name":"Old","format":"SQUARE","items":[{"id":1,"kind":"TEXT","x":5,"y":6,"width":7,"height":8,"text":"Hi"}],"rest":[{"background":-256}]}"""
        val design = Json.decodeFromString(Design.serializer(), old)
        val item = design.items.single()
        assertEquals(Item(1, Kind.TEXT, 5f, 6f, 7f, 8f, text = "Hi"), item)
        assertEquals(1f, item.solid)
        assertNull(item.look.matrix())
        assertEquals(design, Json.decodeFromString(Design.serializer(), Json.encodeToString(Design.serializer(), design)))
    }

    @Test fun `two colours stay with their page`() {
        val d = Design("a", "A", Format.SQUARE, background = 1, second = 2, turn = 90).addPage(0, copy = false)
        assertEquals(2 to 90, d.page(1).second to d.page(1).turn)
        val changed = d.withPage(1, d.page(1).copy(second = 7))
        assertEquals(listOf(2, 7), listOf(changed.page(0).second, changed.page(1).second))
        assertEquals(7, changed.movePage(1, 0).second)
    }

    @Test fun `things click onto each other`() {
        val other = box(2, 300f, 700f)
        val s = snapped(box(1, 803f, 648f), 1080, 1080, 8f, listOf(other))
        assertEquals(null, s.x)
        // Its lower side is at the middle of the other one.
        assertEquals(700f, s.y!!)
        near(650f, s.item.y)
        // Side to side: the left side of one at the right side of the other.
        near(500f, snapped(box(1, 496f, 100f), 1080, 1080, 8f, listOf(other)).item.x)
        // The page's own side.
        near(100f, snapped(box(1, 95f, 300f), 1080, 1080, 8f).item.x)
        // Turned things only have a middle.
        assertNull(snapped(box(1, 95f, 300f, angle = 30f), 1080, 1080, 8f).x)
        assertEquals(540f, snapped(box(1, 545f, 300f, angle = 30f), 1080, 1080, 8f).x!!)
    }

    @Test fun `a locked thing lets the finger past`() {
        val d = Design("a", "A", Format.SQUARE, items = listOf(box(1, 540f, 540f, 1080f, 1080f).copy(locked = true), box(2, 540f, 540f)))
        assertEquals(2, d.at(540f, 540f, 10f)?.id)
        assertNull(d.at(50f, 50f, 10f))
    }

    @Test fun `closer and to the side`() {
        assertEquals(listOf(1000, 750, 3000, 2250), filling(4000, 3000, 4 / 3f, zoom = 2f).toList())
        assertEquals(listOf(0, 1500, 2000, 3000), filling(4000, 3000, 4 / 3f, zoom = 2f, across = -1f, down = 1f).toList())
        for (z in listOf(1f, 1.7f, 4f)) for (a in listOf(-1f, 0.3f, 1f)) filling(123, 77, 0.6f, z, a, -a).let { (l, t, r, b) -> assertTrue(l >= 0 && t >= 0 && r <= 123 && b <= 77 && r > l && b > t) }
    }

    @Test fun `looks`() {
        fun seen(look: Look, r: Float, g: Float, b: Float) = look.matrix()!!.let { m -> (0..2).map { m[it * 5] * r + m[it * 5 + 1] * g + m[it * 5 + 2] * b + m[it * 5 + 4] } }
        seen(Look(Mood.MONO), 200f, 100f, 50f).let { (r, g, b) -> near(r, g); near(g, b) }
        seen(Look(light = 1f), 100f, 100f, 100f).forEach { near(180f, it) }
        seen(Look(contrast = 1f), 127.5f, 127.5f, 127.5f).forEach { near(127.5f, it) }
        // Grey stays grey, however strong the colours.
        seen(Look(colour = 1f), 90f, 90f, 90f).forEach { near(90f, it) }
        seen(Look(Mood.WARM), 128f, 128f, 128f).let { (r, _, b) -> assertTrue(r > b) }
    }

    @Test fun `letters on a circle`() {
        // Half a circle, read from outside.
        val half = Bend.of(1000f, 50f, 10f, 1 / 1.9f)
        near(1000 / PI.toFloat(), half.radius, 0.1f)
        near(180f, half.sweep, 0.1f)
        near(2 * (half.radius + 50), half.width, 0.5f)
        // The top of the letters is the top of the box.
        near(-half.height / 2, half.middle - half.radius - 50, 0.5f)
        val smile = Bend.of(1000f, 50f, 10f, -1 / 1.9f)
        near(smile.height / 2, smile.middle + smile.radius + 10, 0.5f)
        // Hardly bent: about as wide as the line and a little higher than the letters.
        val flat = Bend.of(1000f, 50f, 10f, 0.05f)
        near(1000f, flat.width, 25f)
        assertTrue(flat.height in 60f..110f)
        // A short word inside a circle doesn't fold up.
        assertTrue(Bend.of(100f, 80f, 20f, -1f).radius >= 120f)
        for (i in -20..20) if (i != 0) Bend.of(500f, 40f, 12f, i / 20f).let { assertTrue(it.width > 0 && it.height > 0 && it.sweep <= 345f) }
    }

    @Test fun `drawing line after line`() {
        val d = Design("a", "A", Format.SQUARE)
        val (one, id) = d.drawnOn(null, Drawn(listOf(100f, 100f, 200f, 300f), 10f), 5, 1f)
        val item = one.item(id)!!
        assertEquals(listOf(150f, 200f, 110f, 210f), listOf(item.x, item.y, item.width, item.height))
        val (two, same) = one.drawnOn(id, Drawn(listOf(500f, 100f), 20f), 5, 1f)
        assertEquals(id, same)
        val both = two.item(id)!!
        assertEquals(2, both.strokes.size)
        // The first line is where it was.
        near(100f, both.x - both.width / 2 + both.strokes[0].points[0] * both.width)
        near(300f, both.y - both.height / 2 + both.strokes[0].points[3] * both.height)
        near(10f, both.strokes[0].thick * both.width)
        // Another colour is another drawing.
        assertEquals(2, two.drawnOn(id, Drawn(listOf(1f, 1f), 3f), 6, 1f).first.items.size)
    }

    @Test fun `points that add nothing go`() {
        assertEquals(listOf(0f, 0f, 5f, 0f, 9f, 0f), thinned(listOf(0f, 0f, 1f, 0f, 2f, 0f, 5f, 0f, 7f, 0f, 9f, 0f), 4f))
        assertEquals(listOf(3f, 4f), thinned(listOf(3f, 4f), 4f))
    }
}
