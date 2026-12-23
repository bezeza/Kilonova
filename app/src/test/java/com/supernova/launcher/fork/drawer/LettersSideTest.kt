package com.supernova.launcher.fork.drawer

import com.supernova.launcher.fork.drawer.Letters.Script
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
        val own = LetterOptions(LettersSide.CYRILLIC_RIGHT, 4, 75, 0, LetterPlace.TOP)
        assertEquals(own, LetterOptions.decode(own.encode()))
    }

    @Test
    fun whatCannotBeReadIsTheDefault() {
        assertEquals(LetterOptions(), LetterOptions.decode(""))
        assertEquals(LetterOptions(columns = 4), LetterOptions.decode("9,12,x"))
    }
}
