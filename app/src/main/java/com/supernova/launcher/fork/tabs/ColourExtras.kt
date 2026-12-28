package com.supernova.launcher.fork.tabs

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.fork.dock.DockPattern

// What a tile's or a folder's colour has beside the colour: its opacity, and for a tile a pattern and whether the
// open category takes the colour too.
@SuppressLint("ViewConstructor") // Made in code only.
internal class ColourExtras(context: Context, now: String, kind: ColourKind, changed: () -> Unit) :
    LinearLayout(context) {

    private var opacity = ColourCode.opacity(now)
    var pattern: DockPattern? = ColourCode.pattern(now)
        private set
    private val behind = CheckBox(context).apply { setText(R.string.fork_tile_behind) }
    val tileOnly get() = behind.parent != null && !behind.isChecked

    // As written: null while the slider was never moved.
    val written get() = opacity
    val shown get() = opacity ?: USUAL

    init {
        orientation = VERTICAL
        if (kind != ColourKind.TAB) addOpacity(changed)
        if (kind == ColourKind.TILE) {
            addPattern(changed)
            behind.isChecked = !now.endsWith(TabColour.TILE_ONLY)
            addView(behind)
        }
    }

    private fun addOpacity(changed: () -> Unit) {
        val label = TextView(context).apply {
            setPadding((INSET_DP * resources.displayMetrics.density).toInt(), 0, 0, 0)
        }
        fun show() {
            label.text = context.getString(R.string.fork_colour_opacity, shown)
        }
        val slider = SeekBar(context).apply {
            max = ColourCode.FULL - LEAST
            progress = shown - LEAST
            contentDescription = context.getString(R.string.fork_colour_opacity, shown)
        }
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                opacity = progress + LEAST
                show()
                changed()
            }
            override fun onStartTrackingTouch(bar: SeekBar) = Unit
            override fun onStopTrackingTouch(bar: SeekBar) = Unit
        })
        show()
        addView(label)
        addView(slider)
    }

    private fun addPattern(changed: () -> Unit) {
        val row = TextView(context).apply {
            minHeight = (ROW_DP * resources.displayMetrics.density).toInt()
            setPadding((INSET_DP * resources.displayMetrics.density).toInt(), 0, 0, 0)
        }
        val names = listOf(context.getString(R.string.fork_pattern_none)) +
            DockPattern.entries.map { context.getString(it.label) }
        fun show() {
            row.text = context.getString(R.string.fork_colour_pattern, names[pattern?.let { it.ordinal + 1 } ?: 0])
        }
        row.gravity = android.view.Gravity.CENTER_VERTICAL
        row.setOnClickListener { _: View ->
            MaterialAlertDialogBuilder(context)
                .setSingleChoiceItems(names.toTypedArray(), pattern?.let { it.ordinal + 1 } ?: 0) { dialog, which ->
                    pattern = DockPattern.entries.getOrNull(which - 1)
                    dialog.dismiss()
                    show()
                    changed()
                }
                .show()
        }
        show()
        addView(row)
    }

    private companion object {
        const val USUAL = 45
        const val LEAST = 10
        const val ROW_DP = 40
        const val INSET_DP = 6
    }
}
