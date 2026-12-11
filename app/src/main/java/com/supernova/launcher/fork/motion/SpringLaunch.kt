package com.supernova.launcher.fork.motion

import android.animation.TimeAnimator
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.RoundedCorner
import android.view.View
import android.view.ViewGroup
import kotlin.math.roundToInt

/**
 * The Spring launch: a window in the app's color grows out of its icon over the whole [root], then the app fades
 * in over it. A launcher can't move another app's window (only the system's own may), so this one is drawn on the
 * root's overlay. LaunchPrelude owns it and passes its calls on.
 */
class SpringLaunch(private val root: ViewGroup) {

    private var run: Run? = null
    private val clearLater = Runnable { clear() }

    val isBusy: Boolean get() = run != null

    /** [rect] is [icon]'s in the root's coordinates, [snapshot] its picture; [onOpened] is to start the app. */
    fun open(icon: View, rect: RectF, snapshot: Bitmap, look: Look, onOpened: () -> Unit) {
        clear()
        run = Run(icon, rect, snapshot, look, onOpened).also { it.open() }
    }

    class Look(val color: Int, val durationScale: Float)

    /** Home, pressed before the app was asked for: the window goes back into its icon. */
    fun cancelPending() {
        run?.goBack()
    }

    fun clear() {
        root.removeCallbacks(clearLater)
        run?.stop()
        run = null
    }

    private inner class Run(
        private val icon: View,
        rect: RectF,
        snapshot: Bitmap,
        private val look: Look,
        private val onOpened: () -> Unit
    ) {
        private val iconAlpha = icon.alpha
        private val closed = WindowPose.at(
            rect.left, rect.top, rect.width(), rect.height(),
            WindowPose.Look(rect.width() * ForkMotion.ICON_RADIUS, alpha = 0f)
        )
        private val full = WindowPose.at(
            0f, 0f, root.width.toFloat(), root.height.toFloat(), WindowPose.Look(screenRadius(), alpha = 1f)
        )
        private val window = WindowDrawable(snapshot, look.color, closed)
        private val animator = TimeAnimator()
        private var springs = WindowSprings(closed, full, ForkMotion.OPEN, look.durationScale)
        private var seconds = 0f
        private var goingBack = false
        private var launched = false

        fun open() {
            window.setBounds(0, 0, root.width, root.height)
            root.overlay.add(window)
            icon.alpha = 0f
            animator.setTimeListener { _, total, _ -> frame(total / MS) }
            animator.start()
        }

        fun goBack() {
            if (launched || goingBack) return
            goingBack = true
            springs = WindowSprings(
                window.pose, closed, ForkMotion.CLOSE, look.durationScale, springs.speeds(seconds)
            )
            seconds = 0f
            // The clock anew: the springs count from their own start.
            animator.cancel()
            animator.start()
        }

        fun stop() {
            animator.cancel()
            animator.setTimeListener(null)
            root.overlay.remove(window)
            icon.alpha = iconAlpha
        }

        private fun frame(now: Float) {
            seconds = now
            if (!springs.settled(now)) {
                window.pose = springs.pose(now)
            } else if (goingBack) {
                clear()
            } else {
                window.pose = full
                animator.cancel()
                launched = true
                // An app that never hides the launcher mustn't leave it painted over.
                root.postDelayed(clearLater, COVER_HOLD_MS)
                onOpened()
            }
        }
    }

    private fun screenRadius(): Float {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0f
        return root.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() ?: 0f
    }

    // The icon's picture fades out as the window's color fades in over it.
    private class WindowDrawable(private val icon: Bitmap, color: Int, start: WindowPose) : Drawable() {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        private val picture = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val box = RectF()

        var pose = start
            set(value) {
                field = value
                invalidateSelf()
            }

        override fun draw(canvas: Canvas) {
            val pose = pose
            val iconHeight = pose.width * icon.height / icon.width
            val iconTop = pose.top + (pose.height - iconHeight) / 2f
            box.set(pose.left, iconTop, pose.left + pose.width, iconTop + iconHeight)
            picture.alpha = ((1f - pose.alpha) * OPAQUE).roundToInt()
            canvas.drawBitmap(icon, null, box, picture)
            box.set(pose.left, pose.top, pose.left + pose.width, pose.top + pose.height)
            fill.alpha = (pose.alpha * OPAQUE).roundToInt()
            canvas.drawRoundRect(box, pose.radius, pose.radius, fill)
        }

        override fun setAlpha(alpha: Int) = Unit

        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private companion object {
        const val COVER_HOLD_MS = 1000L
        const val MS = 1000f
        const val OPAQUE = 255
    }
}
