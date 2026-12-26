package com.supernova.launcher.fork.drawer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PullRuleTest {

    private val rule = PullRule(40f)

    private fun pull(startsAtEnd: Boolean, x: Float, y: Float): Boolean {
        rule.down(startsAtEnd)
        rule.move(0f, 500f, true)
        rule.move(x, y, true)
        return rule.up()
    }

    @Test
    fun aPullFromTheEndOpensSearch() = assertTrue(pull(true, 0f, 440f))

    @Test
    fun aScrollThatRunsIntoTheEndDoesNot() = assertFalse(pull(false, 0f, 300f))

    @Test
    fun aShortPullDoesNot() = assertFalse(pull(true, 0f, 470f))

    @Test
    fun aSidewaysSwipeDoesNot() = assertFalse(pull(true, 200f, 440f))

    @Test
    fun aPullTakenBackDoesNot() {
        rule.down(true)
        rule.move(0f, 500f, true)
        rule.move(0f, 440f, true)
        rule.move(0f, 500f, true)
        assertFalse(rule.up())
    }
}
