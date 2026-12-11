package com.supernova.launcher.fork.icons

import com.supernova.launcher.data.BakedBacking

// A round picture with a small mark of its own in one corner, over the
// disc's edge: Telegram puts its logo on a bot's shortcut that way. Enlarged
// to cover the icon's shape, the disc loses that corner, and the mark with
// it; such a picture is drawn whole instead.
internal object CornerBadge {

    // Whether the corners outside the disc in [box] are clear but one, which
    // holds a mark.
    fun on(pixels: IntArray, size: Int, box: IntArray): Boolean {
        val shares = cornerShares(pixels, size, box)
        val marked = shares.count { it >= MARK_SHARE }
        val clear = shares.count { it <= CLEAR_SHARE }
        return marked == 1 && clear == CORNERS - 1
    }

    // For each corner (top left, top right, bottom left, bottom right), the
    // share of its pixels outside the disc that are solid.
    private fun cornerShares(pixels: IntArray, size: Int, box: IntArray): List<Float> {
        val left = box[BakedBacking.LEFT]
        val top = box[BakedBacking.TOP]
        val right = box[BakedBacking.RIGHT]
        val bottom = box[BakedBacking.BOTTOM]
        val centreX = (left + right) / 2f
        val centreY = (top + bottom) / 2f
        val radiusX = (right - left + 1) / 2f
        val radiusY = (bottom - top + 1) / 2f
        val outside = IntArray(CORNERS)
        val solid = IntArray(CORNERS)
        for (y in top..bottom) {
            for (x in left..right) {
                val dx = (x - centreX) / radiusX
                val dy = (y - centreY) / radiusY
                if (dx * dx + dy * dy <= 1f) continue
                val corner = (if (dx < 0) 0 else 1) + (if (dy < 0) 0 else 2)
                outside[corner]++
                if (pixels[y * size + x] ushr ALPHA_SHIFT >= SOLID_ALPHA) solid[corner]++
            }
        }
        return List(CORNERS) { if (outside[it] == 0) 0f else solid[it].toFloat() / outside[it] }
    }

    private const val CORNERS = 4
    // A mark covers at least this share of its corner; the others are clear
    // but for the disc's antialiased edge.
    private const val MARK_SHARE = 0.08f
    private const val CLEAR_SHARE = 0.04f
    private const val SOLID_ALPHA = 128
    private const val ALPHA_SHIFT = 24
}
