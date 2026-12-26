package com.supernova.launcher.fork.drawer

import com.supernova.launcher.fork.drawer.Letters.Script
import org.junit.Assert.assertEquals
import org.junit.Test

class LettersTest {

    private val names = listOf("Яндекс", "telegram", " Éclair", "1Password", "Ёж", "Есть", "Інстаграм", "Дія")

    @Test
    fun anAppStandsUnderItsFirstLetter() {
        assertEquals(listOf('Я', 'T', 'E', '#', 'Е', 'Е', 'І', 'Д'), names.map(Letters::of))
    }

    @Test
    fun eachAlphabetHasItsOwnLettersInOrder() {
        assertEquals(listOf('E', 'T', '#'), Letters.present(names, Script.LATIN))
        assertEquals(listOf('Д', 'Е', 'І', 'Я', '#'), Letters.present(names, Script.CYRILLIC))
    }

    @Test
    fun ukrainianLettersStandInTheirPlaces() {
        val own = listOf("Юла", "Їжа", "Ґудзик", "Єдиний", "Інше", "Гараж", "Ехо")
        assertEquals(listOf('Г', 'Ґ', 'Е', 'Є', 'І', 'Ї', 'Ю'), Letters.present(own, Script.CYRILLIC))
    }

    @Test
    fun onlyAlphabetsInUseAreOffered() {
        assertEquals(listOf(Script.LATIN), Letters.scripts(listOf("Maps", "2048")))
    }

    @Test
    fun theAlphabetOfMoreAppsComesFirst() {
        assertEquals(listOf(Script.CYRILLIC, Script.LATIN), Letters.scripts(names))
        assertEquals(listOf(Script.LATIN, Script.CYRILLIC), Letters.scripts(listOf("Дія", "Maps", "Viber")))
        assertEquals(listOf(Script.LATIN, Script.CYRILLIC), Letters.scripts(listOf("Дія", "Maps")))
    }
}
