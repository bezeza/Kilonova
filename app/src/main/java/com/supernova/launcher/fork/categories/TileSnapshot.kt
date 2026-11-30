package com.supernova.launcher.fork.categories

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.core.graphics.createBitmap

// The tiles as they last showed, as a picture: the drawer's swipe has no live list to ride in beside the finger
// when the tab it comes to is the tiles (they are not on the screen then), so it draws this. Taken as the tiles are
// left; the one bitmap is reused while the size stays.
internal class TileSnapshot {

    var last: Bitmap? = null
        private set

    // Takes the picture of [view] if it is on the screen; otherwise the last one stays.
    fun take(view: View) {
        if (view.visibility != View.VISIBLE || view.width <= 0 || view.height <= 0) return
        val bitmap = last?.takeIf { it.width == view.width && it.height == view.height }
            ?: createBitmap(view.width, view.height)
        bitmap.eraseColor(Color.TRANSPARENT)
        view.draw(Canvas(bitmap))
        last = bitmap
    }

    // For a style the tiles are not part of: the memory goes back.
    fun drop() {
        last = null
    }
}
