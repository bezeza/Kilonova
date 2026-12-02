package com.supernova.launcher.fork.memory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Being hidden costs nothing; real pressure trims, harder as it worsens.
class TrimPolicyTest {

    @Test
    fun theLauncherBeingHiddenKeepsEveryIcon() {
        assertEquals(1f, TrimPolicy.keepFraction(20), 0f)
    }

    @Test
    fun aMildRunningWarningDoesNotTrim() {
        assertEquals(1f, TrimPolicy.keepFraction(5), 0f)
    }

    @Test
    fun runningLowKeepsHalfAndCriticalKeepsAQuarter() {
        assertEquals(0.5f, TrimPolicy.keepFraction(10), 0f)
        assertEquals(0.25f, TrimPolicy.keepFraction(15), 0f)
    }

    @Test
    fun aCachedProcessIsTrimmedHarderAtEachStep() {
        assertEquals(0.5f, TrimPolicy.keepFraction(40), 0f)
        assertEquals(0.25f, TrimPolicy.keepFraction(60), 0f)
        assertEquals(0f, TrimPolicy.keepFraction(80), 0f)
    }

    @Test
    fun levelsBetweenTheNamedOnesTakeTheLowerStep() {
        assertEquals(0.5f, TrimPolicy.keepFraction(12), 0f)
        assertEquals(1f, TrimPolicy.keepFraction(30), 0f)
        assertEquals(0.5f, TrimPolicy.keepFraction(50), 0f)
    }

    @Test
    fun nothingEverKeepsMoreThanTheWholeCacheOrLessThanNone() {
        for (level in 0..100) assertTrue(TrimPolicy.keepFraction(level) in 0f..1f)
    }
}
