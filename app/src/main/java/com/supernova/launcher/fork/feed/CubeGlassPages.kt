package com.supernova.launcher.fork.feed

import android.graphics.Outline
import android.graphics.Rect
import android.view.View
import android.view.ViewOutlineProvider
import java.util.WeakHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// The Feed's cube turns its two faces as frosted glass (FeedCube); the home pages' own Cube does the same, so the
// turn from a page to the categories reads as one cube with the turn from the Feed. A page is a face while it
// swings: see-through, with the glass plate behind its content and its outer corners rounded, all gone at rest.
internal object CubeGlassPages {
    private class Face(val glass: CubeGlass) {
        var radius = 0f
        val outline = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                val reach = radius.toInt()
                // The hinge side reaches past the page, so only the outer corners are round.
                if (glass.roundLeft) {
                    outline.setRoundRect(0, 0, view.width + reach, view.height, radius)
                } else {
                    outline.setRoundRect(-reach, 0, view.width, view.height, radius)
                }
                outline.alpha = 0f
            }
        }
    }

    private val faces = WeakHashMap<View, Face>()
    private val rect = Rect()

    // [position]: the page's place in the pager, -1..1, as a page transformer is given it.
    fun show(page: View, position: Float) {
        val turn = abs(position)
        val shown = sin(PI * turn).toFloat()
        if (shown <= 0f) {
            clear(page)
            return
        }
        val face = faces.getOrPut(page) { Face(CubeGlass(position < 0f)) }
        val density = page.resources.displayMetrics.density
        face.glass.roundLeft = position < 0f
        // Square again over the last of the way in to rest, as the Feed's faces are.
        face.radius = FeedCube.PLATE_RADIUS_DP * density * (1f - FeedCube.release(1f - turn))
        rect.set(0, 0, page.width, page.height)
        face.glass.show(page, rect, face.radius, shown, density)
        if (page.outlineProvider !== face.outline) {
            page.outlineProvider = face.outline
            page.clipToOutline = true
        }
        page.invalidateOutline()
        page.alpha *= 1f - FeedCube.GLASS * shown
    }

    // Puts the page's background and outline back; a page that never turned has nothing to put back.
    fun clear(page: View) {
        val face = faces.remove(page) ?: return
        face.glass.remove(page)
        page.outlineProvider = ViewOutlineProvider.BACKGROUND
        page.clipToOutline = false
    }
}
