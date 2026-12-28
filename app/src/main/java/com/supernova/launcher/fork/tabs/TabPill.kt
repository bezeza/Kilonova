package com.supernova.launcher.fork.tabs

import android.content.res.ColorStateList
import com.supernova.launcher.fork.finish.FinishShape

// The bubble behind the picked tab. The bar tints it with the tab's colour; a plain
// tint would flatten its finish, so the tint is taken here as the colour to paint.
internal class TabPill(radius: Float) : FinishShape() {
    init {
        cornerRadius = radius
        setColor(android.graphics.Color.WHITE)
    }

    override fun setTintList(tint: ColorStateList?) {
        setColor(tint?.defaultColor ?: return)
    }
}
