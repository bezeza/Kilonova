package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoriesPreviewTest {

    @Test
    fun `a phone keeps tiles as wide as before, a wide short screen gets small ones`() {
        assertEquals(400, CategoriesPreview.widthDp(900))
        assertEquals(270, CategoriesPreview.widthDp(540))
    }
}
