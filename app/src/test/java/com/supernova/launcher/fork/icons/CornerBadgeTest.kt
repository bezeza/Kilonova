package com.supernova.launcher.fork.icons

import com.supernova.launcher.data.PictureFrame
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Telegram's bot shortcut: an avatar disc with the app's logo over its
// bottom right edge (15 dp at 2 dp from the corner of 58 dp).
class CornerBadgeTest {

    private val size = 116
    private val solid = 0xFF336699.toInt()

    private fun picture(paint: (x: Int, y: Int) -> Boolean): IntArray =
        IntArray(size * size) { if (paint(it % size, it / size)) solid else 0 }

    private fun inDisc(x: Int, y: Int, centreX: Float, centreY: Float, radius: Float): Boolean {
        val dx = x + 0.5f - centreX
        val dy = y + 0.5f - centreY
        return dx * dx + dy * dy <= radius * radius
    }

    private fun avatar(x: Int, y: Int) = inDisc(x, y, size / 2f, size / 2f, size / 2f)

    private fun logo(x: Int, y: Int): Boolean {
        val radius = size * BADGE / 2f
        val centre = size - size * INSET - radius
        return inDisc(x, y, centre, centre, radius)
    }

    private fun box(pixels: IntArray): IntArray {
        val box = PictureFrame.frame(pixels, size)
        assertNotNull(box)
        return box!!
    }

    @Test
    fun anAvatarWithALogoInOneCornerIsMarked() {
        val pixels = picture { x, y -> avatar(x, y) || logo(x, y) }
        assertTrue(CornerBadge.on(pixels, size, box(pixels)))
    }

    @Test
    fun aPlainAvatarIsNot() {
        val pixels = picture { x, y -> avatar(x, y) }
        assertFalse(CornerBadge.on(pixels, size, box(pixels)))
    }

    @Test
    fun aRoundedSquareIsNot() {
        val corner = size * 0.2f
        val pixels = picture { x, y ->
            val cx = x.toFloat().coerceIn(corner, size - corner)
            val cy = y.toFloat().coerceIn(corner, size - corner)
            inDisc(x, y, cx, cy, corner)
        }
        assertFalse(CornerBadge.on(pixels, size, box(pixels)))
    }

    @Test
    fun aSquarePhotoIsNot() {
        val pixels = picture { _, _ -> true }
        assertFalse(CornerBadge.on(pixels, size, box(pixels)))
    }

    private companion object {
        const val BADGE = 15f / 58f
        const val INSET = 2f / 58f
    }
}
