package com.supernova.launcher.fork.tabs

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
        val options = DrawerTabOptions().coloured("", "red").coloured("games", "blue")
        assertEquals(options, DrawerTabOptions.decode(DrawerTabOptions.encode(options)))
        assertEquals(mapOf("games" to "blue"), options.coloured("", "").colours)
        assertEquals(emptyMap<String, String>(), DrawerTabOptions.decode("""{"colours":{"a":"neon"}}""").colours)
    }
}
