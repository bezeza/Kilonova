package com.supernova.launcher.fork.drawer

import com.supernova.launcher.fork.drawer.Letters.Script
import com.supernova.launcher.ui.LabelFont
import org.junit.Assert.assertEquals
import org.junit.Test

class LettersSideTest {

    @Test
    fun whenSplitEachAlphabetHasItsOwnSide() {
        LettersSide.entries.filter { it.split }.forEach {
            assertEquals(!it.left(Script.LATIN), it.left(Script.CYRILLIC))
        }
    }

    @Test
    fun theSettingsSurviveSaving() {
        val own = LetterOptions(
            LettersSide.CYRILLIC_RIGHT, 2, 75, 0, LetterPlace.TOP,
            icon = 120, labels = false, radius = 12, tint = IslandTint.NAVY, motion = LetterMotion.CASCADE, low = true,
            full = true, strip = StripStyle.DARK, blur = 4, haptic = LetterHaptic.STRONG,
            size = 120, font = LabelFont.SERIF, colours = true, coloursFirst = true,
            tucked = true, look = TuckedLook.SCROLL, buttonAt = 30,
                flick = FlickSense.LIGHT, compact = true
        )
        assertEquals(own, LetterOptions.decode(own.encode()))
    }

    @Test
    fun whatCannotBeReadIsTheDefault() {
        assertEquals(LetterOptions(), LetterOptions.decode(""))
        assertEquals(LetterOptions(columns = 4), LetterOptions.decode("9,12,x"))
        // What was saved before the newer settings keeps its own and takes their defaults.
        assertEquals(LetterOptions(LettersSide.LEFT, 3, 90, 40), LetterOptions.decode("1,3,90,40,0"))
    }
}
