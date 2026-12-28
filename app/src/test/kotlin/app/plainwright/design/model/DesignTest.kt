package app.plainwright.design.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class DesignTest {
    private fun box(id: Int, x: Float = 100f, y: Float = 100f, w: Float = 80f, h: Float = 40f, angle: Float = 0f) = Item(id, Kind.SHAPE, x, y, w, h, angle)
    private val empty = Design("a", "Poster", Format.SQUARE)

    @Test fun theTopmostIsPicked() {
        val d = empty.with(box(1)).with(box(2, x = 120f))
        assertEquals(2, d.at(120f, 100f, 0f)!!.id)
        assertEquals(1, d.at(65f, 100f, 0f)!!.id)
        assertNull(d.at(500f, 500f, 10f))
        // Just beside it still counts.
        assertEquals(1, d.at(58f, 100f, 60f)!!.id)
    }

    @Test fun aTurnedThingIsTouchedWhereItIsSeen() {
        val upright = box(1, angle = 90f)
        assertTrue(upright.touches(100f, 135f, 0f))
        assertTrue(!upright.touches(135f, 100f, 0f))
    }

    @Test fun orderMovesOneStep() {
        val d = empty.with(box(1)).with(box(2)).with(box(3))
        assertEquals(listOf(2, 1, 3), d.moved(1, up = true).items.map(Item::id))
        assertEquals(listOf(1, 3, 2), d.moved(3, up = false).items.map(Item::id))
        assertSame(d, d.moved(3, up = true))
        assertEquals(4, d.nextId())
        assertEquals(listOf(1, 3), d.without(2).items.map(Item::id))
    }

    @Test fun clicksOntoTheMiddle() {
        val s = snapped(box(1, x = 545f, y = 300f), 1080, 1080, 8f)
        assertEquals(540f, s.item.x)
        assertEquals(300f, s.item.y)
        assertTrue(s.across && !s.down)
    }

    @Test fun anglesClickOntoEighths() {
        assertEquals(listOf(0f, 45f, 90f, 180f, 20f), listOf(angled(2f), angled(43f), angled(91f), angled(-179f), angled(20f)))
        assertEquals(-90f, angled(270f))
        assertEquals(10f, angled(730f))
    }

    /** Pulling one side leaves the other where it was, however the thing is turned. */
    @Test fun theOtherSideStays() {
        val random = Random(4)
        repeat(500) {
            val item = box(1, angle = random.nextFloat() * 360 - 180)
            val wide = pulled(item, Handle.WIDTH, 0f, 0f, random.nextFloat() * 300 - 150, random.nextFloat() * 300 - 150)
            val left = { i: Item -> val a = Math.toRadians(i.angle.toDouble()); (i.x - i.width / 2 * Math.cos(a)) to (i.y - i.width / 2 * Math.sin(a)) }
            assertEquals(left(item).first, left(wide).first, 0.01)
            assertEquals(left(item).second, left(wide).second, 0.01)
            assertTrue(wide.width >= 8f)
            val top = { i: Item -> val a = Math.toRadians(i.angle.toDouble()); (i.x + i.height / 2 * Math.sin(a)) to (i.y - i.height / 2 * Math.cos(a)) }
            val tall = pulled(item, Handle.HEIGHT, 0f, 0f, random.nextFloat() * 300 - 150, random.nextFloat() * 300 - 150)
            assertEquals(top(item).first, top(tall).first, 0.01)
            assertEquals(top(item).second, top(tall).second, 0.01)
        }
    }

    @Test fun theCornerScalesAroundTheMiddle() {
        val big = pulled(box(1), Handle.RESIZE, 140f, 120f, 180f, 140f)
        assertEquals(160f, big.width, 0.1f)
        assertEquals(80f, big.height, 0.1f)
        assertEquals(100f to 100f, big.x to big.y)
        assertTrue(abs(pulled(box(1), Handle.TURN, 100f, 0f, 200f, 100f).angle - 90f) < 0.01f)
    }

    @Test fun nothingGetsLostInSize() {
        assertTrue(box(1).scaled(0f).width >= 12f)
        assertTrue(box(1).scaled(1e9f).width <= 8000f)
        val text = Item(1, Kind.TEXT, 0f, 0f, 300f, 100f, text = "Hi", size = 100f)
        assertEquals(Item.LETTERS.endInclusive, text.scaled(500f).size, 0.1f)
        assertEquals(Item.LETTERS.start, text.scaled(0.0001f).size, 0.6f)
    }

    @Test fun survivesBeingSaved() {
        val d = empty.with(box(1, angle = 12f)).with(Item(2, Kind.TEXT, 5f, 6f, 7f, 8f, text = "ሰላም \"Hi\"\n2", face = Face.SERIF, bold = true, side = Side.LEFT))
        val json = Json { ignoreUnknownKeys = true }
        assertEquals(d, json.decodeFromString<Design>(json.encodeToString(Design.serializer(), d)))
        // A page from a later version, with something this one doesn't know, still opens.
        assertEquals("x", json.decodeFromString<Design>("""{"id":"x","name":"n","format":"A4","later":[1]}""").id)
    }

    @Test fun aPhotoFillsItsBox() {
        assertEquals(listOf(500, 0, 3500, 3000), filling(4000, 3000, 1f).toList())
        assertEquals(listOf(0, 375, 4000, 2625), filling(4000, 3000, 16 / 9f).toList())
        val (l, t, r, b) = filling(10, 9000, 50f)
        assertTrue(l == 0 && r == 10 && b - t == 1)
    }

    @Test fun aPageOfItsOwnSize() {
        val d = Design("a", "b", Format.CUSTOM, wide = 1200, high = 300)
        assertEquals(1200 to 300, d.width to d.height)
        assertEquals(1080 to 1080, Design("a", "b", Format.SQUARE, wide = 5, high = 5).let { it.width to it.height })
        assertEquals(600f, d.points)
    }

    /** Letters are measured on the phone; here a rough guess, wide on the safe side, has to do. */
    @Test fun templatesFitTheirPages() {
        assertEquals(TEMPLATES.size, TEMPLATES.map(Template::id).toSet().size)
        assertTrue(Purpose.entries.all { p -> TEMPLATES.any { it.purpose == p } })
        val fit = { i: Item ->
            val perLine = (i.width / (i.size * 0.56f)).toInt().coerceAtLeast(1)
            i.copy(height = i.text.split('\n').sumOf { (it.length + perLine - 1) / perLine } * i.size * 1.2f)
        }
        val wrong = mutableListOf<String>()
        for (template in TEMPLATES) {
            val whole = template.design("id", "Name", fit)
            for (d in (0 until whole.pages).map(whole::page)) {
            assertEquals(d.items.size, d.items.map(Item::id).toSet().size)
            val texts = d.items.filter { it.kind == Kind.TEXT }
            for (i in texts) {
                if (!(i.y - i.height / 2 >= 0 && i.y + i.height / 2 <= d.height * 1.001f && i.x - i.width / 2 >= -0.5f && i.x + i.width / 2 <= d.width + 0.5f)) wrong += "${template.id}: ${i.text} leaves the page"
                i.text.split('\n', ' ').forEach { word -> if (word.length * i.size * 0.5f > i.width * 1.25f) wrong += "${template.id}: $word is too wide" }
                // A single mark fills only the top of its box, so it may hang over what is below.
                for (o in texts) if (o.id > i.id && i.side == o.side && i.text.length > 1) {
                    val apart = minOf(i.y + i.height / 2, o.y + o.height / 2) - maxOf(i.y - i.height / 2, o.y - o.height / 2)
                    val beside = minOf(i.x + i.width / 2, o.x + o.width / 2) <= maxOf(i.x - i.width / 2, o.x - o.width / 2)
                    if (!beside && apart > i.size * 0.35f) wrong += "${template.id}: ${i.text} and ${o.text} overlap by $apart"
                }
            }
            }
        }
        assertEquals(emptyList<String>(), wrong)
    }
}
