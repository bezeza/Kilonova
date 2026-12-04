package com.supernova.launcher.fork.tabs

import org.junit.Assert.assertEquals
import org.junit.Test

class TabHeaderTest {

    @Test
    fun theHeaderIsTheButtonOrTheGap() {
        assertEquals(TabHeader.SORT_DP, TabHeader.expectedDp(sortButtons = true))
        assertEquals(TabHeader.GAP_DP, TabHeader.expectedDp(sortButtons = false))
    }
}
