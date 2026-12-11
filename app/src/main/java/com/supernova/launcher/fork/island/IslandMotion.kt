package com.supernova.launcher.fork.island

import android.view.animation.Interpolator
import android.view.animation.PathInterpolator

// The island's sizes and times. Measured from how OnePlus's island behaves;
// the ones marked "guess" are not, and wait for a look at the phone.
@Suppress("MagicNumber") // the numbers are the point
object IslandMotion {
    const val CAPSULE_HEIGHT_DP = 30
    const val CAPSULE_MIN_DP = 100
    const val CAPSULE_MAX_DP = 202
    const val OVERSHOOT_DP = 16
    const val STROKE_DP = 1.3f
    const val STROKE_COLOR = 0x40959595
    const val TEXT_SP = 12f
    const val TEXT_COLOR = 0xE6FFFFFF.toInt()
    const val SECOND_GAP_DP = 6 // guess
    const val CARD_RADIUS_DP = 28 // guess
    const val CARD_MAX_WIDTH_DP = 360 // guess
    const val CARD_MARGIN_DP = 12 // guess

    const val DOT_MS = 50L
    const val GROW_MS = 300L
    const val SETTLE_MS = 500L
    const val COLLAPSE_MS = 300L
    const val EXPAND_MS = 500L // guess
    const val RESIZE_MS = 300L // guess

    const val MESSAGE_SHOWN_MS = 5000L // guess
    const val STATUS_SHOWN_MS = 3000L // guess
    const val PAUSED_MEDIA_MS = 10_000L // guess

    val GROW: Interpolator = PathInterpolator(0.3f, 0f, 0.1f, 1f)
    val SETTLE: Interpolator = PathInterpolator(0.33f, 0f, 0.67f, 1f)
}
