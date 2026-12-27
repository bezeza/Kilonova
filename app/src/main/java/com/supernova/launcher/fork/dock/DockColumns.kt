package com.supernova.launcher.fork.dock

import android.view.ViewGroup
import androidx.core.view.children
import kotlin.math.max
import kotlin.math.min

// The dock's slots stand under the grid's columns even with a background, so the two at the ends reach past it.
// Their sides are padded by as much, evenly so the icon stays put, and a long name fades inside the background.
internal object DockColumns {

    // [overflow]: how far an end slot reaches past the background; [room]: the slot's width less its icon.
    fun keepInside(bar: ViewGroup, overflow: Int, room: Int) {
        val side = max(0, min(overflow, room / 2))
        val slots = bar.children.toList()
        slots.forEachIndexed { index, slot ->
            val pad = if (index == 0 || index == slots.lastIndex) side else 0
            if (slot.paddingLeft != pad) slot.setPadding(pad, slot.paddingTop, pad, slot.paddingBottom)
        }
    }
}
