package com.supernova.launcher.fork

import com.supernova.launcher.AppLanguage
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

// A translation missing from localeFilters is left out of the APK without a word.
class ForkLocaleFiltersTest {

    private val build = listOf(File("build.gradle.kts"), File("app/build.gradle.kts"))
        .first { it.isFile && "localeFilters" in it.readText() }

    @Test
    fun `every language in the picker stays in the APK`() {
        val list = build.readText().substringAfter("localeFilters += listOf(").substringBefore(")")
        val kept = Regex("\"([^\"]+)\"").findAll(list).map { it.groupValues[1] }.toSet()
        // en-US is res/values, kept as "en"; pt-BR is written pt-rBR.
        val wanted = AppLanguage.LANGUAGES.map { it.tag.replace("en-US", "en").replace("-", "-r") }
        assertEquals(emptyList<String>(), wanted.filterNot { it in kept })
    }
}
