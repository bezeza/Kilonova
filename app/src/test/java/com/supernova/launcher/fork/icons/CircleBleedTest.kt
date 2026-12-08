package com.supernova.launcher.fork.icons

import com.supernova.launcher.data.IconShape
import org.junit.Assert.assertEquals
import org.junit.Test

class CircleBleedTest {

    @Test
    fun onlyTheCircleReachesAsFarAsTheSystemMask() {
        assertEquals(0.25f, CircleBleed.of(IconShape.CIRCLE, 0.12f), 0f)
        assertEquals(0.12f, CircleBleed.of(IconShape.SQUIRCLE, 0.12f), 0f)
        assertEquals("", CircleBleed.cacheMark(IconShape.SQUARE))
        assertEquals("+full", CircleBleed.cacheMark(IconShape.CIRCLE))
    }
}
