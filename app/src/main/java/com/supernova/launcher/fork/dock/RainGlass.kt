// The numbers here are the drawing itself: drop sizes in dp and shades.
@file:Suppress("MagicNumber")

package com.supernova.launcher.fork.dock

import android.graphics.Color
import androidx.core.graphics.ColorUtils
import kotlin.random.Random

// Drops on a window: mist, a few runs and drops, the same on every draw, wrapped round the tile's edges.
internal object RainGlass {

    fun draw(tile: PatternTile) = with(tile) {
        val random = Random(SEED)
        fun light(by: Float) = ColorUtils.blendARGB(base, Color.WHITE, by)
        repeat(MIST) {
            paint.color = light(0.15f + random.nextFloat() * 0.22f)
            val size = dp * (0.4f + random.nextFloat() * 0.5f)
            canvas.drawCircle(random.nextFloat() * w, random.nextFloat() * h, size, paint)
        }
        repeat(RUNS) {
            val x = w * (0.1f + random.nextFloat() * 0.8f)
            val y = h * (0.6f + random.nextFloat() * 0.3f)
            paint.color = light(0.16f)
            canvas.drawRect(x - dp, y - h * (0.2f + random.nextFloat() * 0.3f), x + dp, y, paint)
            drop(tile, x, y, dp * 4.5f)
        }
        repeat(DROPS) {
            val x = random.nextFloat() * w
            val y = random.nextFloat() * h
            val r = dp * (1.5f + random.nextFloat() * 2.5f)
            for (dx in -1..1) {
                for (dy in -1..1) drop(tile, x + dx * w, y + dy * h, r)
            }
        }
    }

    private fun drop(tile: PatternTile, x: Float, y: Float, r: Float) = with(tile) {
        fun oval(cx: Float, cy: Float, rx: Float, ry: Float, color: Int) {
            paint.color = color
            canvas.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, paint)
        }
        oval(x + r * 0.15f, y + r * 0.3f, r, r * 1.15f, Color.argb(110, 0, 0, 0))
        oval(x, y, r, r * 1.15f, ColorUtils.blendARGB(base, Color.WHITE, 0.1f))
        oval(x, y - r * 0.22f, r * 0.86f, r * 0.83f, ColorUtils.blendARGB(base, Color.BLACK, 0.28f))
        oval(x, y + r * 0.45f, r * 0.6f, r * 0.38f, ColorUtils.blendARGB(base, Color.WHITE, 0.45f))
        oval(x - r * 0.35f, y - r * 0.45f, r * 0.2f, r * 0.16f, Color.argb(235, 255, 255, 255))
    }

    private const val SEED = 21
    private const val MIST = 160
    private const val RUNS = 2
    private const val DROPS = 24
}
