package com.supernova.launcher.fork.drawer

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.children
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.ResolvedSurface

// The letter strips on the App menu settings page's picture of the menu: a few letters, as the settings have them.
object LetterPreview {

    private const val HEIGHT = 190
    private val LATIN = listOf('A', 'B', 'C', 'D', 'E', Letters.OTHER)
    private val CYRILLIC = listOf('А', 'Б', 'В', 'Г', 'Д', 'Е')

    // [list]: the frame holding the picture's apps, which move clear of the strips.
    fun addTo(list: FrameLayout, prefs: LauncherPrefs, style: ResolvedSurface) {
        if (!prefs.drawerLetters) return
        val options = LetterOptions.of(prefs)
        val density = list.resources.displayMetrics.density
        val width = (LetterStrip.widthDp(options.compact) * density).toInt()
        val edge = (LetterStrip.edgeDp(options.compact) * density).toInt()
        // Which side each strip is on, and its letters: one strip, or one for each alphabet.
        val strips = if (options.side.split) {
            listOf(
                options.side.left(Letters.Script.LATIN) to LATIN,
                options.side.left(Letters.Script.CYRILLIC) to CYRILLIC
            )
        } else {
            listOf(options.side.left(Letters.Script.LATIN) to LATIN)
        }
        list.minimumHeight = (HEIGHT * density).toInt()
        list.children.forEach { app ->
            val margins = app.layoutParams as ViewGroup.MarginLayoutParams
            margins.marginStart = if (!options.tucked && strips.any { it.first }) width + edge else 0
            margins.marginEnd = if (!options.tucked && strips.any { !it.first }) width + edge else 0
        }
        strips.forEach { (left, letters) ->
            val strip = picture(list, options, letters, left, style)
            val gravity = if (left) Gravity.START else Gravity.END
            list.addView(
                strip,
                FrameLayout.LayoutParams(width, (HEIGHT * density).toInt(), gravity)
                    .apply { if (left) marginStart = edge else marginEnd = edge }
            )
        }
    }

    private fun picture(
        list: FrameLayout,
        options: LetterOptions,
        letters: List<Char>,
        left: Boolean,
        style: ResolvedSurface
    ): LetterStrip {
        val strip = LetterStrip(list.context, { _, _ -> }, {})
        strip.compact = options.compact
        strip.style = options.strip
        strip.size = options.size
        strip.font = options.font
        strip.low = options.low
        strip.accent = style.accent
        // The picture shows what a hidden strip leaves in sight; one that comes on a flick is drawn whole.
        strip.tucks = options.tucked && options.look != TuckedLook.SCROLL
        strip.look = options.look
        strip.buttonAt = options.buttonAt
        strip.inward = if (left) 1 else -1
        strip.absent = if (options.full) setOf(letters[letters.size / 2]) else emptySet()
        strip.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        strip.show(letters, null, emptyList(), style.text)
        return strip
    }
}
