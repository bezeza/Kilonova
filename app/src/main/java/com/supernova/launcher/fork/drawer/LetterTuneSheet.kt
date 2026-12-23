package com.supernova.launcher.fork.drawer

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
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
    @Suppress("LongParameterList") // Everything the preview island is made of.
    class Preview(
        val letter: Char,
        // The letter's alphabet, for the side it is on.
        val script: Letters.Script,
        val apps: List<LaunchableApp>,
        val cells: AppDrawerAdapter,
        val style: ResolvedSurface,
        val moves: Boolean,
        val dress: (AppDrawerAdapter, LetterOptions) -> Unit
    )

    private val density = context.resources.displayMetrics.density
    private val island = LetterIsland(context, preview.cells, {}, {})
    private val controls = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    private fun dp(value: Int) = (value * density).toInt()

    // Both no taller than a screen on its side has room for.
    private val stageHeight =
        minOf(dp(STAGE), context.resources.displayMetrics.heightPixels * STAGE_PARTS / SCREEN_PARTS)
    private val controlsHeight =
        minOf(dp(CONTROLS), context.resources.displayMetrics.heightPixels - stageHeight - dp(SPARE))

    // The island as [shown] has it, standing in the preview where it would in the menu.
    private fun redraw(shown: LetterOptions = options) {
        preview.dress(preview.cells, shown)
        val style = preview.style
        val look = LetterIsland.Look(style.surface, style.text, style.accent, shown, preview.moves)
        val width = context.resources.displayMetrics.widthPixels - dp(PAD) * 2
        val left = shown.side.left(preview.script)
        val place = LetterIsland.Place(stageHeight / 2f, 0, left, width, shown.place)
        island.show(preview.letter, preview.apps, place, look)
    }

    private fun change(to: LetterOptions) {
        options = to
        save(to)
        redraw()
    }

    // The island is taken out and brought back small, to then grow: how it comes and how it changes.
    private fun animate(motion: LetterMotion) {
        options = options.copy(motion = motion)
        save(options)
        island.visibility = View.GONE
        if (motion == LetterMotion.SMOOTH || motion == LetterMotion.SPRING) {
            redraw(options.copy(icon = LetterOptions.ICON.first, columns = LetterOptions.COLUMNS.first))
            island.postDelayed({ redraw() }, GROW_AFTER_MS)
        } else {
            redraw()
        }
    }

    private fun fill(dismiss: () -> Unit) {
        controls.removeAllViews()
        val views = TuneViews(controls, preview.style.accent)
        views.chips(R.string.fork_motion, LetterMotion.entries.map { it.label }, options.motion.ordinal) {
            animate(LetterMotion.entries[it])
        }
        views.chips(R.string.fork_tint, IslandTint.entries.map { it.label }, options.tint.ordinal) {
            change(options.copy(tint = IslandTint.entries[it]))
        }
        views.chips(R.string.fork_island_place, DrawerLetterRows.PLACES, options.place.ordinal) {
            change(options.copy(place = LetterPlace.entries[it]))
        }
        views.chips(R.string.fork_letters_side, DrawerLetterRows.SIDES, options.side.ordinal) {
            change(options.copy(side = LettersSide.entries[it]))
        }
        views.chips(R.string.fork_letters_height, listOf(R.string.fork_height_middle, R.string.fork_height_low),
            if (options.low) 1 else 0) { change(options.copy(low = it == 1)) }
        views.chips(R.string.fork_letters_which, listOf(R.string.fork_which_own, R.string.fork_which_full),
            if (options.full) 1 else 0) { change(options.copy(full = it == 1)) }
        sliders(views)
        views.chips(R.string.fork_island_names, listOf(R.string.fork_names_on, R.string.fork_names_off),
            if (options.labels) 0 else 1) { change(options.copy(labels = it == 0)) }
        // The look goes back to how it came; where it stands stays as chosen.
        views.button(R.string.fork_island_reset) {
            val kept = LetterOptions(side = options.side, place = options.place, low = options.low)
            change(kept.copy(full = options.full))
            fill(dismiss)
        }
        views.button(R.string.fork_letters_all_settings) {
            dismiss()
            context.startActivity(
                Intent(context, SettingsActivity::class.java)
                    .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.settings_section_drawer)
                    .putExtra(SettingsActivity.EXTRA_HIGHLIGHT_TITLE_RES, R.string.fork_letters_side)
            )
        }
    }

    private fun sliders(views: TuneViews) {
        views.slider(R.string.fork_island_columns, LetterOptions.COLUMNS, options.columns) {
            change(options.copy(columns = it))
        }
        views.slider(R.string.fork_island_icon, LetterOptions.ICON, options.icon) { change(options.copy(icon = it)) }
        views.slider(R.string.fork_island_radius, LetterOptions.RADIUS, options.radius) {
            change(options.copy(radius = it))
        }
        views.slider(R.string.fork_island_opacity, LetterOptions.OPACITY, options.opacity, "%") {
            change(options.copy(opacity = it))
        }
        views.slider(R.string.fork_island_dim, LetterOptions.DIM, options.dim, "%") {
            change(options.copy(dim = it))
        }
    }

    private fun content(dismiss: () -> Unit): LinearLayout {
        fill(dismiss)
        // A picture only: a tap on it must not open an app.
        val stage = object : FrameLayout(context) {
            override fun onInterceptTouchEvent(event: MotionEvent) = true
        }.apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, WALLPAPER).apply {
                cornerRadius = dp(PAD).toFloat()
            }
            clipToOutline = true
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            addView(island)
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(PAD), dp(PAD), dp(PAD), dp(PAD))
            addView(stage, LinearLayout.LayoutParams.MATCH_PARENT, stageHeight)
            addView(ScrollView(context).apply { addView(controls) },
                LinearLayout.LayoutParams.MATCH_PARENT, controlsHeight)
        }
    }

    companion object {
        // [closed]: the user left the window by back or a tap outside.
        fun show(
            context: Context,
            options: LetterOptions,
            preview: Preview,
            save: (LetterOptions) -> Unit,
            closed: () -> Unit
        ) {
            val sheet = Sheets.open(context)
            val tune = LetterTuneSheet(context, options, preview, save)
            sheet.setContentView(tune.content(sheet::dismiss))
            sheet.setOnCancelListener { closed() }
            // A drag on a slider or the controls must not pull the sheet away.
            sheet.behavior.isDraggable = false
            tune.redraw()
            sheet.show()
        }

        private val WALLPAPER = intArrayOf(0xFF4A6178.toInt(), Color.rgb(0x22, 0x2B, 0x3A))
        private const val PAD = 16
        private const val STAGE = 250
        private const val STAGE_PARTS = 2
        private const val SCREEN_PARTS = 5
        private const val CONTROLS = 300
        private const val SPARE = 96
        private const val GROW_AFTER_MS = 400L
    }
}
