package com.supernova.launcher.fork.wallpaper

import android.graphics.Bitmap
import androidx.core.graphics.scale
import kotlin.math.min
import kotlin.math.roundToInt

// Blur for a picked wallpaper, done to the picture itself, so it needs no
// blur support from the phone's system.
object WallpaperBlur {

    // The radius at full strength, as a share of the picture's shorter side:
    // the preview and the wallpaper, decoded at other sizes, look alike.
    private const val FULL = 0.05f
    // The picture is halved until the radius is about this, which keeps a
    // strong blur quick.
    private const val SMALL_RADIUS = 6
    // Three box blurs in a row come close to a Gaussian one.
    private const val PASSES = 3
    private const val MAX_STRENGTH = 100f
    // A pixel's alpha and colours, eight bits each.
    private const val CHANNELS = 4
    private const val BITS = 8
    private const val MASK = 0xFF

    fun radius(strength: Int, width: Int, height: Int): Int =
        (min(width, height) * FULL * strength / MAX_STRENGTH).roundToInt()

    // The blurred picture, smaller than the source when the blur is strong;
    // the source itself at strength 0. [alive] runs between the steps and
    // throws to drop a blur nobody waits for.
    fun apply(source: Bitmap, strength: Int, alive: () -> Unit = {}): Bitmap {
        var radius = radius(strength, source.width, source.height)
        if (radius < 1) return source
        var small = source
        while (radius >= SMALL_RADIUS * 2 && min(small.width, small.height) > 1) {
            alive()
            val next = small.scale(small.width / 2, small.height / 2)
            if (small !== source) small.recycle()
            small = next
            radius /= 2
        }
        val width = small.width
        val height = small.height
        val pixels = IntArray(width * height)
        small.getPixels(pixels, 0, width, 0, 0, width, height)
        if (small !== source) small.recycle()
        box(pixels, width, height, radius, alive)
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    fun box(pixels: IntArray, width: Int, height: Int, radius: Int, alive: () -> Unit = {}) {
        val row = IntArray(width)
        val column = IntArray(height)
        repeat(PASSES) {
            alive()
            for (y in 0 until height) pass(pixels, row, y * width, 1, radius)
            alive()
            for (x in 0 until width) pass(pixels, column, x, width, radius)
        }
    }

    // A running average along one row or column, `line` long; past an end
    // the end pixel repeats.
    private fun pass(pixels: IntArray, line: IntArray, start: Int, step: Int, radius: Int) {
        for (i in line.indices) line[i] = pixels[start + i * step]
        val sums = IntArray(CHANNELS)
        fun add(pixel: Int, sign: Int) {
            for (c in sums.indices) sums[c] += sign * (pixel ushr c * BITS and MASK)
        }
        for (i in -radius..radius) add(line[i.coerceIn(line.indices)], 1)
        val window = radius * 2 + 1
        for (i in line.indices) {
            var pixel = 0
            for (c in sums.indices) pixel = pixel or (sums[c] / window shl c * BITS)
            pixels[start + i * step] = pixel
            add(line[(i + radius + 1).coerceAtMost(line.lastIndex)], 1)
            add(line[(i - radius).coerceAtLeast(0)], -1)
        }
    }
}
