package com.supernova.launcher.fork.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowSpringsTest {

    private val icon = WindowPose.at(800f, 2000f, 150f, 150f, WindowPose.Look(40f, 0f))
    private val full = WindowPose.at(0f, 0f, 1080f, 2400f, WindowPose.Look(0f, 1f))

    // Every millisecond of a second.
    private val times = (0..1000).map { it / 1000f }

    private fun settleMs(springs: WindowSprings) = times.indexOfFirst(springs::settled)

    @Test
    fun theWindowGoesFromTheIconToTheScreen() {
        val springs = WindowSprings(icon, full, ForkMotion.OPEN)
        val start = springs.pose(0f)
        assertEquals(800f, start.left, 0.01f)
        assertEquals(2000f, start.top, 0.01f)
        assertEquals(150f, start.height, 0.01f)
        val end = springs.pose(1f)
        assertEquals(0f, end.left, 0.5f)
        assertEquals(0f, end.top, 0.5f)
        assertEquals(2400f, end.height, 1f)
        assertEquals(1f, end.alpha, 0.01f)
    }

    @Test
    fun noPartBounces() {
        val springs = WindowSprings(icon, full, ForkMotion.OPEN)
        WindowPart.entries.forEach { part ->
            val rising = full[part] > icon[part]
            times.map { springs.pose(it)[part] }.zipWithNext { a, b ->
                assertTrue("$part turned back", if (rising) b >= a - 0.01f else b <= a + 0.01f)
            }
        }
    }

    @Test
    fun partsRunOnTheirOwnSprings() {
        val springs = WindowSprings(icon, full, SpringSet(geometry = 390f, alpha = 1000f))
        val pose = springs.pose(0.1f)
        val grown = (pose.width - icon.width) / (full.width - icon.width)
        assertTrue(pose.alpha > grown + 0.1f)
    }

    @Test
    fun theFastSettingTakesHalfTheTime() {
        val relaxed = settleMs(WindowSprings(icon, full, ForkMotion.OPEN))
        val fast = settleMs(WindowSprings(icon, full, ForkMotion.OPEN, durationScale = 0.5f))
        assertEquals(relaxed / 2f, fast.toFloat(), 2f)
        // Not so long that the app feels late.
        assertTrue("$relaxed ms", relaxed in 200..300)
    }

    @Test
    fun calledOffHalfwayItGoesOnFromWhereItIsAndEndsInTheIcon() {
        val open = WindowSprings(icon, full, ForkMotion.OPEN)
        val midway = open.pose(0.06f)
        val back = WindowSprings(midway, icon, ForkMotion.CLOSE, speeds = open.speeds(0.06f))
        assertEquals(midway.width, back.pose(0f).width, 0.01f)
        // Still growing at first: no jolt.
        assertTrue(back.pose(0.005f).width > midway.width)
        // And never smaller than the icon.
        times.forEach { assertTrue(back.pose(it).width >= icon.width - 0.01f) }
        assertEquals(icon.width, back.pose(1f).width, 0.5f)
    }

    @Test
    fun aSpringWithNowhereToGoIsSettled() {
        assertTrue(CalmSpring(5f, 5f, 1000f).settled(0f))
        assertFalse(CalmSpring(0f, 5f, 1000f).settled(0f))
    }
}
