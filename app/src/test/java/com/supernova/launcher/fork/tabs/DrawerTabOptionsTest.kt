package com.supernova.launcher.fork.tabs

import com.supernova.launcher.fork.finish.Finish
import org.junit.Assert.assertEquals
import org.junit.Test

class DrawerTabOptionsTest {

    @Test
    fun defaultsAreNotWritten() {
        assertEquals("", DrawerTabOptions.encode(DrawerTabOptions()))
        assertEquals(DrawerTabOptions(), DrawerTabOptions.decode(""))
        assertEquals(DrawerTabOptions(), DrawerTabOptions.decode("not json"))
    }

    @Test
    fun optionsComeBack() {
        val options = DrawerTabOptions("Приложения", 18)
        assertEquals(options, DrawerTabOptions.decode(DrawerTabOptions.encode(options)))
    }

    @Test
    fun anEmojiIsNeverCutInHalf() {
        val name = "x".repeat(DrawerTabOptions.NAME_MAX - 1) + "\uD83C\uDF50"
        assertEquals("x".repeat(DrawerTabOptions.NAME_MAX - 1), DrawerTabOptions.cleanName(name))
    }

    @Test
    fun badValuesAreCleaned() {
        assertEquals(0, DrawerTabOptions.decode("""{"textSize":99}""").textSize)
        assertEquals("a b", DrawerTabOptions.cleanName("  a\nb  "))
        assertEquals(DrawerTabOptions.NAME_MAX, DrawerTabOptions.cleanName("x".repeat(80)).length)
    }

    @Test
    fun eachTabKeepsItsOwnColour() {
        val options = DrawerTabOptions().coloured("", "#ff0000").coloured("games", "#0000ff").backed("games", "#00ff00")
        assertEquals(options, DrawerTabOptions.decode(DrawerTabOptions.encode(options)))
        assertEquals(mapOf("games" to "#0000ff"), options.coloured("", "").colours)
        assertEquals(emptyMap<String, String>(), DrawerTabOptions.decode("""{"colours":{"a":"neon"}}""").colours)
    }

    @Test
    fun aColourCodeIsReadAndMixed() {
        assertEquals(0x1A2B3C, TabColour.parse(" 1A2b3C "))
        val coded = "#1a2b3c:a"
        assertEquals(0x1A2B3C, TabColour.parse(coded))
        assertEquals(Finish.ACRYLIC, TabColour.finish(coded))
        assertEquals(null, TabColour.finish("#1a2b3a"))
        assertEquals(null, TabColour.parse("#12"))
        assertEquals(null, TabColour.parse("-12345"))
        assertEquals("#00000f", TabColour.hex(15))
        assertEquals(0x7F7F7F, TabColour.mix(0, 0xFFFFFF, 0.5f))
    }
}
