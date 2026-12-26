package com.supernova.launcher.fork.drawer

import org.junit.Assert.assertEquals
import org.junit.Test

class HueTest {

    private fun icon(vararg parts: Pair<Long, Int>): IntArray =
        parts.flatMap { (color, count) -> List(count) { color.toInt() } }.toIntArray()

    @Test
    fun aPlainIconIsItsColour() {
        assertEquals(Hue.RED, Hue.read(icon(0xFFE53935 to 100)))
        assertEquals(Hue.GREEN, Hue.read(icon(0xFF25D366 to 100)))
        assertEquals(Hue.BLUE, Hue.read(icon(0xFF0088CC to 100)))
        assertEquals(Hue.PURPLE, Hue.read(icon(0xFF7360F2 to 40, 0xFF8E24AA to 60)))
    }

    @Test
    fun aColouredMarkOnWhiteIsNamedByTheMark() {
        assertEquals(Hue.RED, Hue.read(icon(0xFFFFFFFF to 80, 0xFFFF0000 to 20)))
    }

    @Test
    fun viberIsPurpleNotBlue() {
        assertEquals(Hue.PURPLE, Hue.read(icon(0xFF7360F2 to 100)))
    }

    @Test
    fun turquoiseStandsApartFromBlue() {
        assertEquals(Hue.CYAN, Hue.read(icon(0xFF00E5DB to 100)))
    }

    @Test
    fun aBrightMarkOutweighsADullPlate() {
        assertEquals(Hue.GREEN, Hue.read(icon(0xFF004A5C to 70, 0xFF5BB318 to 30)))
    }

    @Test
    fun littleColourLeavesWhiteOrBlack() {
        assertEquals(Hue.WHITE, Hue.read(icon(0xFFFAFAFA to 95, 0xFFFF0000 to 5)))
        assertEquals(Hue.BLACK, Hue.read(icon(0xFF101010 to 70, 0xFFFFFFFF to 30)))
    }

    @Test
    fun seeThroughPixelsDoNotCount() {
        assertEquals(Hue.YELLOW, Hue.read(icon(0x00000000L to 90, 0xFFFDD835 to 10)))
    }

    @Test
    fun eachHueHasACellKeyOfItsOwn() {
        Hue.entries.forEach { assertEquals(it, Hue.of(it.key)) }
        assertEquals(null, Hue.of('A'))
        assertEquals(null, Hue.of('Я'))
    }
}
