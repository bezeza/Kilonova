package com.supernova.launcher.fork.welcome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Who is shown the card of what is new, and who nothing.
class WelcomePlanTest {

    @Test
    fun nothingBeforeTheFirstRunIsOver() {
        assertNull(WelcomePlan.due(onboardingDone = false, newsSeen = 0))
    }

    @Test
    fun aFreshInstallAndAnUpdateGetTheCardOncePerNews() {
        assertEquals(WelcomePlan.Step.NEWS_CARD, WelcomePlan.due(onboardingDone = true, newsSeen = 0))
        val before = WelcomePlan.NEWS - 1
        assertEquals(WelcomePlan.Step.NEWS_CARD, WelcomePlan.due(onboardingDone = true, newsSeen = before))
        assertNull(WelcomePlan.due(onboardingDone = true, newsSeen = WelcomePlan.NEWS))
    }
}
