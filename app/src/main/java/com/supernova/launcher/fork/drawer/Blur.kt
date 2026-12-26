package com.supernova.launcher.fork.drawer

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View

// The view out of focus by [dp], sharp at 0; only Android 12 on can.
internal fun View.blur(dp: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val radius = dp * resources.displayMetrics.density
    val effect = if (dp > 0) RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP) else null
    setRenderEffect(effect)
}
