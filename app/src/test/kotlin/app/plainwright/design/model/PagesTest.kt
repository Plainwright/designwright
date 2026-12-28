package app.plainwright.design.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PagesTest {
    private fun item(id: Int, photo: String = "") = Item(id, Kind.PHOTO, 0f, 0f, 1f, 1f, photo = photo)
    private val one = Design("a", "A", Format.SQUARE, background = 1, items = listOf(item(1, "x")))

    @Test fun pagesComeAndGo() {
        val three = one.addPage(0, copy = false).addPage(1, copy = false).let { it.withPage(2, it.page(2).copy(background = 3, items = listOf(item(1, "y")))) }
        assertEquals(3, three.pages)
        assertEquals(listOf(1, 1, 3), (0..2).map { three.page(it).background })
        assertEquals(setOf("x", "y"), three.photos())
        assertEquals(listOf(3, 1, 1), three.movePage(2, 0).let { d -> (0..2).map { d.page(it).background } })
        assertEquals("y", three.removePage(0).removePage(0).items.single().photo)
        assertEquals(one, one.removePage(0))
        assertEquals(one.items, one.addPage(0, copy = true).page(1).items)
        assertEquals("New", three.withPage(2, three.page(2).copy(name = "New")).name)
        assertEquals(three, three.withPage(0, three.page(0)))
    }

    /** What earlier versions saved has no pages after the first, and opens as it was. */
    @Test fun oldDesignsStillOpen() {
        val old = """{"id":"a","name":"Old","format":"A4","items":[{"id":1,"kind":"TEXT","x":1.0,"y":2.0,"width":3.0,"height":4.0,"text":"Hi"}],"changedAt":5}"""
        val d = Json { ignoreUnknownKeys = true }.decodeFromString<Design>(old)
        assertEquals(1, d.pages)
        assertEquals("Hi", d.page(0).items.single().text)
        val json = Json { encodeDefaults = false }
        val two = d.addPage(0, true)
        assertEquals(two, json.decodeFromString<Design>(json.encodeToString(Design.serializer(), two)))
    }

    @Test fun coloursThereAndBack() {
        for (c in listOf(0xFF7C3AED, 0xFF000000, 0xFFFFFFFF, 0xFF808080, 0xFFFF0000, 0xFF00FFFE, 0xFF123456).map(Long::toInt)) {
            assertEquals(hex(c), hex(Hsv.of(c).argb()))
            assertEquals(c, colourOf("#" + hex(c).lowercase()))
        }
        assertEquals(0xFF7733EE.toInt(), colourOf("73E"))
        assertNull(colourOf("12345"))
        assertNull(colourOf("zzzzzz"))
    }

    @Test fun aBrandKeepsTheNewestFirst() {
        val b = (1..40).fold(Brand()) { b, c -> b.with(c) }
        assertEquals(Brand.MOST_COLOURS, b.colours.size)
        assertEquals(40, b.colours.first())
        assertEquals(30, b.with(30).colours.first())
        val text = Item(1, Kind.TEXT, 0f, 0f, 100f, 10f, size = 100f, bold = true)
        val style = Style.of("Title", text, 1000)
        assertEquals(200f, style.on(text.copy(size = 5f, bold = false), 2000).size, 0.01f)
        assertTrue(style.on(text.copy(bold = false), 2000).bold)
    }
}
