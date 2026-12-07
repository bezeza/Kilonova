package com.supernova.launcher.fork.categories

import android.content.Context
import androidx.appcompat.widget.AppCompatImageView

// An icon on a tile that launches its app. One that takes no taps of its own is pressed along with the card, and
// then only the card gives.
internal class JellyIcon(context: Context) : AppCompatImageView(context) {

    override fun setPressed(pressed: Boolean) {
        val changed = pressed != isPressed
        super.setPressed(pressed)
        if (changed && (isClickable || !pressed)) Jelly.icon(this, pressed)
    }
}
