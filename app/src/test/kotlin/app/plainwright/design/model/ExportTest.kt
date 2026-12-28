package app.plainwright.design.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportTest {
    @Test fun sizes() {
        val d = Design("a", "b", Format.SQUARE)
        assertEquals(1080 to 1080, d.pixels(Large.NORMAL))
        assertEquals(540 to 540, d.pixels(Large.SMALL))
        assertEquals(2160 to 2160, d.pixels(Large.DOUBLE))
        assertEquals(1 to 2000, Design("a", "b", Format.CUSTOM, wide = 1, high = 4000).pixels(Large.SMALL))
    }

    @Test fun noneIsTooLargeForAPhone() {
        for (f in Format.entries) assertTrue("$f", Large.NORMAL in Design("a", "b", f).sizes())
        val huge = Design("a", "b", Format.CUSTOM, wide = 4000, high = 4000)
        assertEquals(listOf(Large.SMALL, Large.NORMAL), huge.sizes())
    }
}
