package com.supernova.launcher.fork.motion

import android.graphics.Rect
import android.view.View

/** Puts the settings preview's mini window where the Spring launch has it, [ms] after a tap on [icon]. */
internal fun View.springFrom(icon: Rect, ms: Long) {
    val from = WindowPose.at(
        icon.left.toFloat(), icon.top.toFloat(), icon.width().toFloat(), icon.height().toFloat(),
        WindowPose.Look(radius = 0f, alpha = 0f)
    )
    val full = WindowPose.at(0f, 0f, width.toFloat(), height.toFloat(), WindowPose.Look(radius = 0f, alpha = 1f))
    val pose = WindowSprings(from, full, ForkMotion.OPEN).pose(ms / SECOND_MS)
    scaleX = pose.width / width
    scaleY = pose.height / height
    translationX = pose.left
    translationY = pose.top
    alpha = pose.alpha
}

private const val SECOND_MS = 1000f
