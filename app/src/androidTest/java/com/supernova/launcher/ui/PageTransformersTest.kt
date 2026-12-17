package com.supernova.launcher.ui

import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PageTransformersTest {

    @Test
    fun resetRestoresDefaultCameraDistanceAfterFlip() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val page = View(context)
        val defaultDistance = DEFAULT_CAMERA_DISTANCE_DP * context.resources.displayMetrics.density

        PageTransformers.forEffect(ScrollEffect.FLIP)!!.transformPage(page, 0.25f)
        assertNotEquals(defaultDistance, page.cameraDistance, 0.1f)

        PageTransformers.resetTransforms(page)

        assertEquals(defaultDistance, page.cameraDistance, 0.1f)
    }

    private companion object {
        const val DEFAULT_CAMERA_DISTANCE_DP = 1280f
    }
}
