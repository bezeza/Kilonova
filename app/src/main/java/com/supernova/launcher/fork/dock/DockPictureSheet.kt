package com.supernova.launcher.fork.dock

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.fork.ForkExtras
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// The choice for the dock: a sheet of the patterns in the dock's colour, two in a row, then the gallery and none.
internal object DockPictureSheet {

    fun show(context: Context, viewModel: LauncherViewModel) {
        val sheet = Sheets.open(context)
        val prefs = viewModel.state.value.prefs
        val current = ForkExtras.of(prefs).dockPicture
        val color = Styles.resolve(context, prefs).of(SurfaceId.DOCK).surface
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(PAD), dp(PAD), dp(PAD), dp(PAD))
        }
        body.addView(text(context, context.getString(R.string.fork_dock_picture), TITLE_SP))
        DockPattern.entries.chunked(IN_ROW).forEach { row ->
            val line = LinearLayout(context)
            row.forEach { pattern ->
                val card = card(context, pattern, color, pattern.key == current)
                card.setOnClickListener {
                    DockPicture.set(viewModel, pattern.key)
                    sheet.dismiss()
                }
                line.addView(card, cell(dp(PAD / 2)))
            }
            // An odd last one keeps its half.
            repeat(IN_ROW - row.size) { line.addView(View(context), cell(dp(PAD / 2))) }
            body.addView(line)
        }
        body.addView(choice(context, R.string.fork_dock_picture_pick) {
            sheet.dismiss()
            DockPicture.pick(context, viewModel)
        })
        body.addView(choice(context, R.string.fork_dock_picture_none) {
            DockPicture.set(viewModel, "")
            sheet.dismiss()
        })
        sheet.setContentView(ScrollView(context).apply { addView(body) })
        sheet.show()
    }

    private fun cell(margin: Int) =
        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(margin, margin, margin, margin)
        }

    private fun card(context: Context, pattern: DockPattern, color: Int, chosen: Boolean): View {
        val density = context.resources.displayMetrics.density
        val picture = View(context)
        val tile = pattern.tile(context, color)
        picture.background = DockPicture.Fill(tile, FloatArray(CORNERS * 2) { THUMB_RADIUS * density }, OPAQUE, true)
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isSelected = chosen
            isFocusable = true
            addView(picture, LinearLayout.LayoutParams.MATCH_PARENT, (THUMB_HEIGHT * density).toInt())
            val name = context.getString(pattern.label)
            addView(text(context, if (chosen) "✓ $name" else name, LABEL_SP))
        }
    }

    private fun choice(context: Context, label: Int, onClick: () -> Unit): View =
        text(context, context.getString(label), CHOICE_SP).apply {
            val density = context.resources.displayMetrics.density
            minimumHeight = (context.resources.getDimension(R.dimen.touch_min)).toInt()
            gravity = Gravity.CENTER
            setPadding(0, (PAD * density).toInt(), 0, (PAD * density).toInt())
            isFocusable = true
            setOnClickListener { onClick() }
        }

    private fun text(context: Context, words: String, size: Float) = TextView(context).apply {
        text = words
        textSize = size
        gravity = Gravity.CENTER_HORIZONTAL
        setTextColor(context.getColor(R.color.textPrimary))
    }

    private const val CORNERS = 4
    private const val OPAQUE = 255
    private const val IN_ROW = 2
    private const val PAD = 12
    private const val THUMB_HEIGHT = 48
    private const val THUMB_RADIUS = 14
    private const val TITLE_SP = 18f
    private const val LABEL_SP = 13f
    private const val CHOICE_SP = 16f
}
