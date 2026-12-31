package com.supernova.launcher.fork

import org.junit.Assert.assertEquals
import org.junit.Test

class ForkExtrasTest {

    @Test
    fun theSwitchesComeBackAsStored() {
        assertEquals(ForkExtras(), ForkExtras.decode(""))
        val some = ForkExtras(noPackPlates = false, compactRecents = true)
        assertEquals(some, ForkExtras.decode(some.encode()))
        val pictured = some.copy(dockPicture = "u1798000000000")
        assertEquals(pictured, ForkExtras.decode(pictured.encode()))
    }

    @Test
    fun theOngoingSwitchSitsAfterTheOtherMarks() {
        val all = ForkExtras(labelDots = true, ongoingBadges = true, dockPicture = "rain")
        assertEquals("00.&rain", all.encode())
        assertEquals(all, ForkExtras.decode(all.encode()))
    }

    @Test
    fun theDateLooksSitBeforeThePicture() {
        val same = ForkExtras(dateLooks = listOf(2, 2, 2), dockPicture = "rain")
        assertEquals("002rain", same.encode())
        assertEquals(same, ForkExtras.decode(same.encode()))
        val apart = same.copy(dateLooks = listOf(0, 3, 1))
        assertEquals("00031rain", apart.encode())
        assertEquals(apart, ForkExtras.decode(apart.encode()))
        assertEquals(ForkExtras(dockPicture = "rain"), ForkExtras.decode("00rain"))
    }

    @Test
    fun theIslandsSitBeforeTheDateLooks() {
        val cut = ForkExtras(dockIslands = 3, dateLooks = listOf(2, 2, 2), dockPicture = "rain")
        assertEquals("00+32rain", cut.encode())
        assertEquals(cut, ForkExtras.decode(cut.encode()))
        assertEquals(ForkExtras(dockIslands = 2), ForkExtras.decode("00+2"))
    }

    @Test
    fun theIslandShapeFollowsTheirCount() {
        val arched = ForkExtras(dockIslands = 2, islandShape = 1, dockPicture = "rain")
        assertEquals("00+2^1rain", arched.encode())
        assertEquals(arched, ForkExtras.decode(arched.encode()))
        val alone = ForkExtras(islandShape = 2, dateLooks = listOf(3, 3, 3))
        assertEquals(alone, ForkExtras.decode(alone.encode()))
    }

    @Test
    fun theFinishFollowsTheIslandShape() {
        val made = ForkExtras(dockIslands = 2, islandShape = 1, finish = 3, dockPicture = "rain")
        assertEquals("00+2^1~3rain", made.encode())
        assertEquals(made, ForkExtras.decode(made.encode()))
        val alone = ForkExtras(finish = 1, dateLooks = listOf(2, 2, 2))
        assertEquals(alone, ForkExtras.decode(alone.encode()))
    }

    @Test
    fun theShineFollowsTheFinishAndTheUsualOneIsNotWritten() {
        val bright = ForkExtras(finish = 3, shine = 2, dockPicture = "rain")
        assertEquals("00~3*2rain", bright.encode())
        assertEquals(bright, ForkExtras.decode(bright.encode()))
        val soft = ForkExtras(shine = 0)
        assertEquals("00*0", soft.encode())
        assertEquals(soft, ForkExtras.decode(soft.encode()))
        assertEquals(1, ForkExtras.decode("00~3rain").shine)
    }

    @Test
    fun theDateStyleAndTheMenuSwitchSurviveWithTheRest() {
        val extras = ForkExtras(
            dockIslands = 2, finish = 1, shine = 2, dateStyle = 3, noLargeInMenu = true, dockFrequent = 2,
            dateLooks = listOf(1, 2, 0), dockPicture = "abc"
        )
        assertEquals(extras, ForkExtras.decode(extras.encode()))
        assertEquals("00!", ForkExtras(noLargeInMenu = true).encode())
    }

    @Test
    fun theDockSwipeSitsBetweenTheFrequentCountAndTheDates() {
        val extras = ForkExtras(dockFrequent = 3, dockSwipeDrawer = true, dateLooks = listOf(2, 2, 2))
        assertEquals("00%3>2", extras.encode())
        assertEquals(extras, ForkExtras.decode(extras.encode()))
    }

    @Test
    fun theEllipsisMarkFollowsTheDocksCount() {
        val extras = ForkExtras(dockFrequent = 2, labelDots = true, dateLooks = listOf(1, 1, 1), dockPicture = "abc")
        assertEquals("00%2.1abc", extras.encode())
        assertEquals(extras, ForkExtras.decode(extras.encode()))
    }
}
