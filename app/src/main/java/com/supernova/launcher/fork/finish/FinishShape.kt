package com.supernova.launcher.fork.finish

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import kotlin.math.min

// A surface's background with its finish painted over the fill, as strong as the fill is
// opaque: a clear surface, or one drawn as an outline only, stays as it is.
internal open class FinishShape : GradientDrawable() {
    // A finish of this shape alone, else the launcher's.
    var own: Finish? = null
        set(value) {
            field = value
            invalidateSelf()
        }

    // A brightness of this shape alone, else the launcher's: a sample of another one.
    var ownShine: Shine? = null

    private val shinePart get() = (ownShine ?: Shine.current).part

    // A repeating tile laid over the fill, under the finish.
    var pattern: Bitmap? = null
        set(value) {
            field = value
            tiled.shader = value?.let { BitmapShader(it, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
            invalidateSelf()
        }

    private val tiled = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()

    override fun draw(canvas: Canvas) {
        val finish = own ?: Finish.current
        val strength = Color.alpha(color?.defaultColor ?: 0) * alpha / FULL
        val bare = finish == Finish.MATTE && pattern == null
        if (bare || shape != RECTANGLE || strength == 0) {
            super.draw(canvas)
            return
        }
        rect.set(bounds)
        outline()
        if (finish == Finish.ACRYLIC) {
            // Thick clear plastic: a little of what is behind comes through.
            val layer = canvas.saveLayerAlpha(rect, ACRYLIC_BODY)
            fill(canvas, strength)
            canvas.restoreToCount(layer)
        } else {
            fill(canvas, strength)
        }
        when (finish) {
            Finish.GLOSSY -> gloss(canvas, strength)
            Finish.VINYL -> band(canvas, strength, VINYL_LIGHT)
            Finish.ACRYLIC -> acrylic(canvas, strength)
            Finish.MATTE -> Unit
        }
    }

    private fun fill(canvas: Canvas, strength: Int) {
        super.draw(canvas)
        if (pattern == null) return
        tiled.alpha = strength
        canvas.drawPath(path, tiled)
    }

    private fun outline() {
        val radii = runCatching { cornerRadii }.getOrNull() ?: FloatArray(CORNERS) { cornerRadius }
        // A radius past half the side would fold the path over itself.
        val most = min(rect.width(), rect.height()) / 2
        path.reset()
        path.addRoundRect(rect, FloatArray(CORNERS) { min(radii[it], most) }, Path.Direction.CW)
    }

    // A wet shine: bright down to a line across the top, shade at the bottom. On a tall
    // surface the line stays near the top rather than cutting it in half.
    private fun gloss(canvas: Canvas, strength: Int) {
        val line = min(rect.height() * HALF, rect.width() * SHINE_REACH)
        val edge = line / rect.height()
        // Shade at the foot of a tile or a bar; a sheet as tall as the screen only looks dirty there, and so does
        // a light surface, where the shine over it cannot be seen.
        val pale = ColorUtils.calculateLuminance(color?.defaultColor ?: 0) > PALE
        val foot = if (rect.height() > rect.width() || pale) 0 else shade(strength)
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            intArrayOf(light(GLOSS_TOP, strength), light(GLOSS_LINE, strength), 0, 0, foot),
            floatArrayOf(0f, edge, min(edge + SOFT, HALF + SOFT), 1f - edge / 2, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, paint)
    }

    // One soft streak of light from corner to corner.
    private fun band(canvas: Canvas, strength: Int, peak: Int) {
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(0, light(peak, strength), 0, 0), BAND, Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, paint)
    }

    private fun acrylic(canvas: Canvas, strength: Int) {
        band(canvas, strength, ACRYLIC_LIGHT)
        paint.style = Paint.Style.STROKE
        // Twice as wide and clipped to the shape: a line on the edge would lose its outer half unevenly.
        paint.strokeWidth = RIM_PX * 2
        paint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(light(RIM, strength), light(RIM / RIM_FADE, strength), light(RIM / 2, strength)),
            null, Shader.TileMode.CLAMP
        )
        canvas.withClip(path) { drawPath(path, paint) }
    }

    private fun light(alpha: Int, strength: Int) = Color.argb(shine(alpha, strength), FULL, FULL, FULL)

    // Unlike a light, a shade fades with the fill: on a see-through surface it is a grey smear.
    private fun shade(strength: Int) =
        Color.argb((SHADE * shinePart * strength / FULL).toInt().coerceAtMost(FULL), 0, 0, 0)

    // A see-through surface still shines: a shine fading with the fill could not be told apart on one.
    private fun shine(alpha: Int, strength: Int) =
        (alpha * shinePart * (strength + FULL) / (2 * FULL)).toInt().coerceAtMost(FULL)

    private companion object {
        const val FULL = 255
        const val CORNERS = 8
        const val HALF = 0.5f
        const val SOFT = 0.04f
        const val SHINE_REACH = 0.3f
        const val GLOSS_TOP = 150
        const val GLOSS_LINE = 60
        const val SHADE = 90
        const val PALE = 0.6
        const val VINYL_LIGHT = 90
        const val ACRYLIC_LIGHT = 95
        const val ACRYLIC_BODY = 240
        const val RIM = 220
        const val RIM_FADE = 5
        const val RIM_PX = 6f
        val BAND = floatArrayOf(0.1f, 0.35f, 0.6f, 1f)
    }
}
