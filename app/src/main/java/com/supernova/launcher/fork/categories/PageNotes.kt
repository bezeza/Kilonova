package com.supernova.launcher.fork.categories

import android.content.Context
import android.view.View
import com.supernova.launcher.R

// The plate on a category's screen that says for a moment that the large icons are chosen.
internal class PageNotes(context: Context) {

    private val bar: PickBar = PickBar(context, R.string.fork_hint_ok) {}.apply {
        setButtonShown(false)
        visibility = View.GONE
    }

    val view: View get() = bar

    private val done = Runnable { bar.visibility = View.GONE }

    fun setLook(accent: Int) = bar.setLook(accent)

    fun announceChosen() {
        hide()
        bar.setMessage(bar.context.getString(R.string.fork_pick_large_done))
        bar.visibility = View.VISIBLE
        bar.postDelayed(done, ANNOUNCE_MS)
    }

    fun hide() {
        bar.removeCallbacks(done)
        bar.visibility = View.GONE
    }

    private companion object {
        const val ANNOUNCE_MS = 2500L
    }
}
