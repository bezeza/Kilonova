package com.supernova.launcher.fork.drawer

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.children
import com.supernova.launcher.R
import com.supernova.launcher.SettingsActivity
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.AppDrawerAdapter
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.theme.ResolvedSurface

// The island's settings, under the island itself: every change shows in it at once.
internal class LetterTuneSheet private constructor(
    private val context: Context,
    private var options: LetterOptions,
    private val preview: Preview,
    private val save: (LetterOptions) -> Unit
) {

    // What the preview island is made of. [dress]: the menu's own, for the icons' size and names.
    class Preview(
        val letter: Char,
        val apps: List<LaunchableApp>,
        val cells: AppDrawerAdapter,
        val style: ResolvedSurface,
        val moves: Boolean,
        val dress: (AppDrawerAdapter, LetterOptions) -> Unit
    )

    private val density = context.resources.displayMetrics.density
    private val island = LetterIsland(context, preview.cells, {}, {})
    private val text = context.getColor(R.color.textPrimary)

    private fun dp(value: Int) = (value * density).toInt()

    private fun redraw() {
        preview.dress(preview.cells, options)
        val style = preview.style
        val look = LetterIsland.Look(style.surface, style.text, style.accent, options, preview.moves)
        val width = context.resources.displayMetrics.widthPixels - dp(PAD) * 2
        // Without the dimming: it would darken the preview's own backdrop only.
        val shown = LetterIsland.Look(style.surface, style.text, style.accent, options.copy(dim = 0), preview.moves)
        island.show(preview.letter, preview.apps, LetterIsland.Place(0f, 0, false, width, LetterPlace.TOP),
            if (options.dim > 0) shown else look)
    }

    private fun change(to: LetterOptions) {
        options = to
        save(to)
        redraw()
    }

    // The island is taken out and brought back, to show how it comes.
    private fun replay() {
        island.visibility = ViewGroup.GONE
        redraw()
    }

    private fun content(dismiss: () -> Unit): LinearLayout {
        val controls = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        with(controls) {
            chips(R.string.fork_motion, LetterMotion.entries.map { it.label }, options.motion.ordinal) {
                options = options.copy(motion = LetterMotion.entries[it])
                save(options)
                replay()
            }
            chips(R.string.fork_tint, IslandTint.entries.map { it.label }, options.tint.ordinal) {
                change(options.copy(tint = IslandTint.entries[it]))
            }
            slider(R.string.fork_island_columns, LetterOptions.COLUMNS, options.columns) {
                change(options.copy(columns = it))
            }
            slider(R.string.fork_island_icon, LetterOptions.ICON, options.icon) { change(options.copy(icon = it)) }
            slider(R.string.fork_island_radius, LetterOptions.RADIUS, options.radius) {
                change(options.copy(radius = it))
            }
            slider(R.string.fork_island_opacity, LetterOptions.OPACITY, options.opacity) {
                change(options.copy(opacity = it))
            }
            slider(R.string.fork_island_dim, LetterOptions.DIM, options.dim) { change(options.copy(dim = it)) }
            chips(R.string.fork_island_names, listOf(R.string.fork_names_on, R.string.fork_names_off),
                if (options.labels) 0 else 1) { change(options.copy(labels = it == 0)) }
            addView(chip(context.getString(R.string.fork_letters_all_settings), false) {
                dismiss()
                context.startActivity(
                    Intent(context, SettingsActivity::class.java)
                        .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.settings_section_drawer)
                        .putExtra(SettingsActivity.EXTRA_HIGHLIGHT_TITLE_RES, R.string.fork_letters_side)
                )
            }, below(dp(GAP), ViewGroup.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER_HORIZONTAL })
        }
        val stage = FrameLayout(context).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, WALLPAPER).apply {
                cornerRadius = dp(PAD).toFloat()
            }
            clipToOutline = true
            addView(island)
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(PAD), dp(PAD), dp(PAD), dp(PAD))
            addView(stage, LinearLayout.LayoutParams.MATCH_PARENT, dp(STAGE))
            addView(ScrollView(context).apply { addView(controls) },
                LinearLayout.LayoutParams.MATCH_PARENT, dp(CONTROLS))
        }
    }

    private fun label(value: String) = TextView(context).apply {
        this.text = value
        textSize = LABEL_SP
        setTextColor(this@LetterTuneSheet.text)
    }

    private fun chip(value: String, chosen: Boolean, pick: () -> Unit) = label(value).apply {
        setPadding(dp(PAD), dp(GAP), dp(PAD), dp(GAP))
        minHeight = dp(TOUCH)
        gravity = Gravity.CENTER
        background = chipPlate(chosen)
        isSelected = chosen
        setOnClickListener { pick() }
    }

    private fun chipPlate(chosen: Boolean) = GradientDrawable().apply {
        cornerRadius = dp(TOUCH).toFloat()
        setColor(if (chosen) preview.style.accent and RGB or CHOSEN else 0)
        setStroke(dp(1), text and RGB or if (chosen) SOLID else CHOSEN)
    }

    private fun LinearLayout.chips(title: Int, names: List<Int>, current: Int, pick: (Int) -> Unit) {
        addView(label(context.getString(title)), below(dp(GAP)))
        val row = LinearLayout(context)
        names.forEachIndexed { index, name ->
            val view = chip(context.getString(name), index == current) {
                row.children.forEachIndexed { at, other ->
                    other.isSelected = at == index
                    other.background = chipPlate(at == index)
                }
                pick(index)
            }
            row.addView(view, below(dp(GAP), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(GAP) })
        }
        addView(HorizontalScrollView(context).apply { addView(row) })
    }

    private fun LinearLayout.slider(title: Int, range: IntRange, current: Int, set: (Int) -> Unit) {
        val name = context.getString(title)
        val caption = label("$name: $current")
        addView(caption, below(dp(GAP)))
        val bar = SeekBar(context).apply {
            max = range.last - range.first
            progress = current - range.first
            minimumHeight = dp(TOUCH)
            contentDescription = name
        }
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                caption.text = listOf(name, range.first + progress).joinToString(": ")
                set(range.first + progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })
        addView(bar, below(dp(GAP)))
    }

    companion object {
        fun show(context: Context, options: LetterOptions, preview: Preview, save: (LetterOptions) -> Unit) {
            val sheet = Sheets.open(context)
            val tune = LetterTuneSheet(context, options, preview, save)
            sheet.setContentView(tune.content(sheet::dismiss))
            // A drag on a slider or the controls must not pull the sheet away.
            sheet.behavior.isDraggable = false
            tune.redraw()
            sheet.show()
        }

        private val WALLPAPER = intArrayOf(0xFF4A6178.toInt(), Color.rgb(0x22, 0x2B, 0x3A))
        private const val PAD = 16
        private const val GAP = 6
        private const val TOUCH = 40
        private const val STAGE = 250
        private const val CONTROLS = 300
        private const val LABEL_SP = 14f
        private const val RGB = 0x00FFFFFF
        private const val CHOSEN = 0x66000000
        private const val SOLID = -0x1000000
    }
}

// Stacked with [gap] above.
private fun below(gap: Int, width: Int = ViewGroup.LayoutParams.MATCH_PARENT) =
    LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = gap }
