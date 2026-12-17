package com.supernova.launcher.ui

import android.graphics.Rect
import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PageTransformersContractTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun everyEffectCanBeResetToTheUntransformedPageState() {
        for (effect in ScrollEffect.entries.filterNot { it == ScrollEffect.NONE }) {
            val page = View(context)
            page.layout(0, 0, PAGE_WIDTH, PAGE_HEIGHT)
            // Compare against a fresh View so the assertion documents the
            // platform default, not any state left by a previous effect.
            val defaultCameraDistance = View(context).cameraDistance

            PageTransformers.forEffect(effect)!!.transformPage(page, POSITION)
            PageTransformers.resetTransforms(page)

            assertEquals("$effect translationX", 0f, page.translationX, EPSILON)
            assertEquals("$effect translationY", 0f, page.translationY, EPSILON)
            assertEquals("$effect translationZ", 0f, page.translationZ, EPSILON)
            assertEquals("$effect scaleX", 1f, page.scaleX, EPSILON)
            assertEquals("$effect scaleY", 1f, page.scaleY, EPSILON)
            assertEquals("$effect rotation", 0f, page.rotation, EPSILON)
            assertEquals("$effect rotationX", 0f, page.rotationX, EPSILON)
            assertEquals("$effect rotationY", 0f, page.rotationY, EPSILON)
            assertEquals("$effect alpha", 1f, page.alpha, EPSILON)
            assertEquals("$effect cameraDistance", defaultCameraDistance, page.cameraDistance, EPSILON)
            assertEquals("$effect pivotX", PAGE_WIDTH / 2f, page.pivotX, EPSILON)
            assertEquals("$effect pivotY", PAGE_HEIGHT / 2f, page.pivotY, EPSILON)
            assertNull("$effect clipBounds", page.clipBounds)
        }
    }

    @Test
    fun offscreenPageIsResetAndMadeInvisible() {
        val page = View(context).apply {
            layout(0, 0, PAGE_WIDTH, PAGE_HEIGHT)
            rotationX = 37f
            rotationY = -42f
            clipBounds = Rect(0, 0, PAGE_WIDTH / 2, PAGE_HEIGHT)
        }

        PageTransformers.forEffect(ScrollEffect.FLIP)!!.transformPage(page, 1f)

        assertEquals(0f, page.translationX, EPSILON)
        assertEquals(0f, page.translationY, EPSILON)
        assertEquals(1f, page.scaleX, EPSILON)
        assertEquals(1f, page.scaleY, EPSILON)
        assertEquals(0f, page.rotationX, EPSILON)
        assertEquals(0f, page.rotationY, EPSILON)
        assertEquals(0f, page.alpha, EPSILON)
        assertNull(page.clipBounds)
    }

    private companion object {
        const val PAGE_WIDTH = 400
        const val PAGE_HEIGHT = 800
        const val POSITION = 0.35f
        const val EPSILON = 0.001f
    }
}
