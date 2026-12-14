package com.supernova.launcher.ui

import android.graphics.Bitmap

// Fork: whether a notification's small icon is a silhouette a Dynamic badge can show.
// The shade tints the small icon white, which is right for a shape on a transparent
// background; an app whose small icon is a filled square (or a photo with no cut-out)
// came out as a plain white square, so such a notification gets the dot instead.
object GlyphCoverage {

    // A silhouette covers some of the icon's square, not all of it and not none.
    private const val MIN_COVERED = 0.02f
    private const val MAX_COVERED = 0.85f

    fun isSilhouette(mask: Bitmap): Boolean {
        val pixels = IntArray(mask.width * mask.height)
        mask.getPixels(pixels, 0, mask.width, 0, 0, mask.width, mask.height)
        return isSilhouette(pixels)
    }

    // ARGB pixels of the icon drawn on a transparent bitmap.
    fun isSilhouette(pixels: IntArray): Boolean {
        if (pixels.isEmpty()) return false
        val covered = pixels.count { (it ushr ALPHA_SHIFT) > ALPHA_VISIBLE } / pixels.size.toFloat()
        return covered in MIN_COVERED..MAX_COVERED
    }

    private const val ALPHA_SHIFT = 24
    private const val ALPHA_VISIBLE = 16
}
