package com.supernova.launcher.fork.welcome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeLocalesTest {

    @Test
    fun aLanguageTakenIsReported() {
        var given = ""
        assertTrue(SafeLocales.apply("uk") { given = it })
        assertEquals("uk", given)
    }

    @Test
    fun aRefusalDoesNotCrash() {
        assertFalse(SafeLocales.apply("uk") { error("Can't change activity type once set") })
    }
}
