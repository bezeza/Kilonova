package com.supernova.launcher.fork.categories

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.core.view.children
import androidx.core.view.isVisible

// While a tile's menu is up, everything but the tile goes soft and faint, so the eye has the tile and its menu.
// Android 12 and newer; before it nothing changes. The corner's arc lies in the list's overlay, so it stays sharp.
// Where the phone has turned blur off (battery saver, a developer option, a phone that can't), the rest only goes
// faint, as upstream's Background blur (WindowBlur) leaves the wallpaper sharp there. Both can be on at once: the
// window's blur is the compositor's, behind the window, and this is the views' own, inside it.
internal class TileFocus {

    private val softened = mutableListOf<View>()

    // Softens what stands beside [tile], beside the list it is in, and so on up to the window's content.
    fun on(tile: View) {
        off()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        var view = tile
        while (view.id != android.R.id.content) {
            val parent = view.parent as? ViewGroup ?: break
            parent.children.filter { it !== view && it.isVisible }.forEach(::soften)
            view = parent
        }
    }

    fun off() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) softened.forEach { it.setRenderEffect(null) }
        softened.clear()
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun soften(view: View) {
        val radius = BLUR_DP * view.resources.displayMetrics.density
        val faint = ColorMatrixColorFilter(ColorMatrix().apply { setScale(1f, 1f, 1f, FAINT_ALPHA) })
        val canBlur = view.context.getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true
        view.setRenderEffect(
            if (canBlur) {
                val blur = RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
                RenderEffect.createColorFilterEffect(faint, blur)
            } else {
                RenderEffect.createColorFilterEffect(faint)
            }
        )
        softened.add(view)
    }

    private companion object {
        const val BLUR_DP = 8f
        const val FAINT_ALPHA = 0.5f
    }
}
