package com.supernova.launcher.fork.island

import com.supernova.launcher.fork.island.IslandSorting.Facts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IslandSortingTest {

    @Test
    fun aRunningCallShowsAndAMissedOneDoesNot() {
        assertEquals(IslandKind.CALL, IslandSorting.kindOf(Facts(ongoing = true, call = true, clock = true)))
        assertNull(IslandSorting.kindOf(Facts(call = true)))
    }

    @Test
    fun onlyAMessageThatAlertsAndIsNotTheUsersOwnShows() {
        assertEquals(IslandKind.MESSAGE, IslandSorting.kindOf(Facts(message = true)))
        assertNull(IslandSorting.kindOf(Facts(message = true, alerts = false)))
        assertNull(IslandSorting.kindOf(Facts(message = true, ownMessage = true)))
        assertNull(IslandSorting.kindOf(Facts(message = true, groupSummary = true)))
    }

    @Test
    fun downloadsAndTimersShowWhileTheyRun() {
        assertEquals(IslandKind.PROGRESS, IslandSorting.kindOf(Facts(ongoing = true, progress = true)))
        assertEquals(IslandKind.PROGRESS, IslandSorting.kindOf(Facts(ongoing = true, clock = true)))
        assertNull(IslandSorting.kindOf(Facts(progress = true)))
    }

    @Test
    fun aPlayersNotificationAndPlainOnesAreLeftOut() {
        assertNull(IslandSorting.kindOf(Facts(ongoing = true, media = true, progress = true)))
        assertNull(IslandSorting.kindOf(Facts()))
        assertNull(IslandSorting.kindOf(Facts(ongoing = true)))
    }

    @Test
    fun percentIsOfTheWholeAndNeverPastIt() {
        assertEquals(42, IslandSorting.percent(42, 100))
        assertEquals(69, IslandSorting.percent(1_500_000_000, Int.MAX_VALUE))
        assertEquals(100, IslandSorting.percent(7, 5))
        assertNull(IslandSorting.percent(3, 0))
    }
}
