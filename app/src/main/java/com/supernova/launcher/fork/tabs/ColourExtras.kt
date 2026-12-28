package com.supernova.launcher.fork.tabs

import com.supernova.launcher.fork.menus.setRows
import com.supernova.launcher.fork.menus.DialogRow
import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.fork.categories.TileTint
import com.supernova.launcher.fork.dock.DockPattern
import com.supernova.launcher.fork.finish.Finish
import com.supernova.launcher.fork.finish.FinishShape
private const val NO_COLOUR = 0x808080
private const val OPAQUE = 0xFF shl 24
private const val SWATCH_CORNER_DP = 8

// What a tile's or a folder's colour has beside the colour: its opacity, and for a tile a pattern and whether the
// open category takes the colour too.
@SuppressLint("ViewConstructor") // Made in code only.
internal class ColourExtras(context: Context, now: String, kind: ColourKind, changed: () -> Unit) :
    LinearLayout(context) {

    // The colour picked so far, for the samples of the patterns.
    var rgb = TabColour.parse(now) ?: NO_COLOUR

    private var opacity = ColourCode.opacity(now)
    var pattern: DockPattern? = ColourCode.pattern(now)
        private set
    // What is written for the open category: nothing (the tile's colour), its own colour, or TILE_ONLY for none.
    var behind = if (now.endsWith(TabColour.TILE_ONLY)) {
        TabColour.TILE_ONLY
    } else {
        ColourCode.back(now)?.let(ColourCode::backCode).orEmpty()
    }
        private set

    // The usual opacity is stronger with a pattern, so the slider follows the choice of one.
    private var showOpacity = {}

    // As written: null while the slider was never moved.
    val written get() = opacity
    val shown get() = opacity ?: ColourCode.usualPercent(pattern != null)

    init {
        orientation = VERTICAL
        if (kind == ColourKind.TILE || kind == ColourKind.FOLDER) addOpacity(changed)
        if (kind == ColourKind.TILE) {
            addPattern(changed)
            addBehind()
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
        showOpacity = {
            show()
            slider.progress = shown - LEAST
        }
        show()
        addView(label)
        addView(slider)
    }

    private fun addBehind() {
        val row = row()
        val choices = listOf(R.string.fork_behind_same, R.string.fork_behind_own, R.string.fork_behind_none)
            .map(context::getString)
        fun chosen() = when {
            behind == TabColour.TILE_ONLY -> 2
            behind.isEmpty() -> 0
            else -> 1
        }
        fun show() {
            val own = ColourCode.back(behind)?.let { TileTint.name(context, it) ?: TabColour.hex(it) }
            row.text = context.getString(R.string.fork_behind, own ?: choices[chosen()])
        }
        row.setOnClickListener {
            MaterialAlertDialogBuilder(context)
                .setRows(choices.mapIndexed { i, name -> DialogRow(name, picked = i == chosen()) }) { which ->
                    if (which == 1) pickBehind(::show) else behind = if (which == 0) "" else TabColour.TILE_ONLY
                    show()
                }
                .show()
        }
        show()
        addView(row)
    }

    private fun pickBehind(done: () -> Unit) {
        val title = context.getString(R.string.fork_behind_own).trimEnd('…')
        val now = ColourCode.back(behind)?.let(TabColour::hex).orEmpty()
        ColourPicker.show(context, title, now, ColourKind.BACK) { picked ->
            behind = TabColour.parse(picked)?.let(ColourCode::backCode).orEmpty()
            done()
        }
    }

    private fun row() = TextView(context).apply {
        minHeight = (ROW_DP * resources.displayMetrics.density).toInt()
        gravity = android.view.Gravity.CENTER_VERTICAL
        setPadding((INSET_DP * resources.displayMetrics.density).toInt(), 0, 0, 0)
    }

    // [at] 0 is no pattern, then the patterns in order: each with a swatch of it on the colour.
    private fun patternRow(at: Int, name: String): DialogRow {
        val density = resources.displayMetrics.density
        val swatch = FinishShape().apply {
            cornerRadius = SWATCH_CORNER_DP * density
            setColor(rgb or OPAQUE)
            own = Finish.MATTE
            pattern = DockPattern.entries.getOrNull(at - 1)?.tile(context, rgb or OPAQUE)
        }
        return DialogRow(name, picked = at == (pattern?.ordinal ?: -1) + 1, sample = swatch)
    }

    private fun addPattern(changed: () -> Unit) {
        val row = row()
        val names = listOf(context.getString(R.string.fork_pattern_none)) +
            DockPattern.entries.map { context.getString(it.label) }
        fun show() {
            row.text = context.getString(R.string.fork_colour_pattern, names[pattern?.let { it.ordinal + 1 } ?: 0])
        }
        row.setOnClickListener { _: View ->
            MaterialAlertDialogBuilder(context)
                .setRows(names.mapIndexed(::patternRow)) { which ->
                    pattern = DockPattern.entries.getOrNull(which - 1)
                    show()
                    showOpacity()
                    changed()
                }
                .show()
        }
        show()
        addView(row)
    }

    private companion object {
        const val LEAST = 10
        const val ROW_DP = 40
        const val INSET_DP = 6
    }
}
