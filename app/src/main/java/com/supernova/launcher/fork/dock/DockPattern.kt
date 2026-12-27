// The numbers here are the drawings themselves: sizes in dp and shades of one tile each.
@file:Suppress("MagicNumber")

package com.supernova.launcher.fork.dock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.annotation.StringRes
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import com.supernova.launcher.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val HALF = 0.5f
private const val QUARTER = 0.25f
private const val HEX_R = 9f
private const val SIDES = 6
private const val TURN = 6
private const val HEX_ROW = 1.5f
private const val HEX_HEIGHT = 3f
private const val STEPS = 24
private const val INK = 0.24f

// What a pattern draws on: one tile, its size in pixels, the screen's density and the dock's colour.
internal class PatternTile(val canvas: Canvas, val paint: Paint, val w: Float, val h: Float, val dp: Float,
    val base: Int)

// The patterns the dock's background can carry, each drawn as one tile that repeats: no picture in the app.
// [key] is what ForkExtras.dockPicture holds for one; [wide] and [high] are the tile's size in dp.
internal enum class DockPattern(val key: String, @StringRes val label: Int, private val wide: Float,
    private val high: Float) {
    HONEYCOMB("honey", R.string.fork_dock_pattern_honey, HEX_R * 1.7320508f, HEX_R * HEX_HEIGHT) {
        override fun PatternTile.draw() {
            line(paint, dp * THIN_DP)
            val r = h / HEX_HEIGHT
            listOf(0f to 0f, w to 0f, w * HALF to r * HEX_ROW, 0f to h, w to h).forEach { (cx, cy) ->
                val path = Path()
                repeat(SIDES) { side ->
                    val angle = (side + HALF) * 2 * PI.toFloat() / TURN
                    val x = cx + r * cos(angle)
                    val y = cy + r * sin(angle)
                    if (side == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                canvas.drawPath(path, paint)
            }
        }
    },
    WAVES("waves", R.string.fork_dock_pattern_waves, 30f, 12f) {
        override fun PatternTile.draw() {
            line(paint, dp * THICK_DP)
            val path = Path()
            for (step in -1..STEPS + 1) {
                val x = w * step / STEPS
                val y = h * HALF + h * QUARTER * sin(2 * PI.toFloat() * step / STEPS)
                if (step < 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, paint)
        }
    },
    SCALES("scales", R.string.fork_dock_pattern_scales, 24f, 12f) {
        override fun PatternTile.draw() {
            val ink = paint.color
            val r = w * HALF
            paint.strokeWidth = dp * THIN_DP
            for (row in -2..4) {
                val shift = if (row % 2 == 0) 0f else r
                for (column in -1..1) {
                    val x = shift + column * w
                    val y = row * r * HALF
                    paint.style = Paint.Style.FILL
                    paint.color = base
                    canvas.drawCircle(x, y, r, paint)
                    paint.style = Paint.Style.STROKE
                    paint.color = ink
                    listOf(1f, 0.7f, 0.4f).forEach { canvas.drawCircle(x, y, r * it, paint) }
                }
            }
        }
    },
    CUBES("cubes", R.string.fork_dock_pattern_cubes, HEX_R * 1.7320508f, HEX_R * HEX_HEIGHT) {
        override fun PatternTile.draw() {
            val light = paint.color
            val dark = ColorUtils.blendARGB(base, Color.BLACK, 0.3f)
            val r = h / HEX_HEIGHT
            listOf(0f to 0f, w to 0f, w * HALF to r * HEX_ROW, 0f to h, w to h).forEach { (cx, cy) ->
                paint.color = light
                val (left, right) = cx - w * HALF to cx + w * HALF
                face(canvas, paint, cx, cy, left to cy - r * HALF, cx to cy - r, right to cy - r * HALF)
                paint.color = dark
                face(canvas, paint, cx, cy, cx to cy + r, left to cy + r * HALF, left to cy - r * HALF)
            }
        }
    },
    HOUNDSTOOTH("tooth", R.string.fork_dock_pattern_tooth, 16f, 16f) {
        override fun PatternTile.draw() {
            paint.isAntiAlias = false
            val cell = w / 8
            for (y in 0 until 8) {
                for (x in 0 until 8) {
                    val on = when {
                        x < 4 && y < 4 -> true
                        x < 4 || y < 4 -> (x + y) % 4 < 2
                        else -> false
                    }
                    if (on) canvas.drawRect(x * cell, y * cell, (x + 1) * cell, (y + 1) * cell, paint)
                }
            }
        }
    },
    TARTAN("tartan", R.string.fork_dock_pattern_tartan, 32f, 32f) {
        override fun PatternTile.draw() {
            listOf(Triple(3f, 9f, 110), Triple(17f, 2f, 190), Triple(22f, 2f, 190)).forEach { (from, wide, alpha) ->
                paint.alpha = alpha
                canvas.drawRect(from * dp, 0f, (from + wide) * dp, h, paint)
                canvas.drawRect(0f, from * dp, w, (from + wide) * dp, paint)
            }
        }
    },
    RAIN("rain", R.string.fork_dock_pattern_rain, 160f, 96f) {
        override fun PatternTile.draw() =
            RainGlass.draw(this)
    };

    protected abstract fun PatternTile.draw()

    protected fun line(paint: Paint, width: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width
        paint.strokeJoin = Paint.Join.ROUND
    }

    protected fun face(canvas: Canvas, paint: Paint, x: Float, y: Float, vararg corners: Pair<Float, Float>) {
        val path = Path()
        path.moveTo(x, y)
        corners.forEach { path.lineTo(it.first, it.second) }
        path.close()
        canvas.drawPath(path, paint)
    }

    // One tile in [color], the marks a shade lighter on a dark colour and darker on a light one.
    fun tile(context: Context, color: Int): Bitmap {
        val dp = context.resources.displayMetrics.density
        val w = (wide * dp).roundToInt()
        val h = (high * dp).roundToInt()
        val base = ColorUtils.setAlphaComponent(color, OPAQUE)
        val towards = if (ColorUtils.calculateLuminance(base) < HALF) Color.WHITE else Color.BLACK
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = ColorUtils.blendARGB(base, towards, INK)
        val tile = createBitmap(w, h)
        val canvas = Canvas(tile)
        canvas.drawColor(base)
        PatternTile(canvas, paint, w.toFloat(), h.toFloat(), dp, base).draw()
        return tile
    }

    protected companion object {
        const val THICK_DP = 2.5f
        const val THIN_DP = 1.25f
        private const val OPAQUE = 255
    }
}
