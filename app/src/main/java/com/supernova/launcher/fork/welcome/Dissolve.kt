package com.supernova.launcher.fork.welcome

import android.animation.ObjectAnimator
import android.view.View
import androidx.core.animation.doOnEnd
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.drawToBitmap

// What the view showed fades out over what `change` makes of it, instead of the picture jumping.
internal object Dissolve {
    private const val MS = 260L
    private const val OPAQUE = 255

    fun over(view: View, change: () -> Unit) {
        if (!view.isLaidOut || view.width <= 0 || view.height <= 0) {
            change()
            return
        }
        val before = view.drawToBitmap().toDrawable(view.resources)
        before.setBounds(0, 0, view.width, view.height)
        change()
        view.overlay.add(before)
        ObjectAnimator.ofInt(before, "alpha", OPAQUE, 0).apply {
            duration = MS
            doOnEnd { view.overlay.remove(before) }
            start()
        }
    }
}
