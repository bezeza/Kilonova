package com.supernova.launcher.fork.dock

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.TextViewCompat
import com.supernova.launcher.R
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SurfaceOpacity
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShapes

// The dock's looks as a sheet of small pictures, three in a row: a tap sets the look and closes the sheet.
internal object DockStyleSheet {

    fun show(context: Context, viewModel: LauncherViewModel) {
        val sheet = com.supernova.launcher.ui.Sheets.open(context)
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val current = DockStyle.of(viewModel.state.value.prefs)
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(PAD), dp(PAD), dp(PAD), dp(PAD))
        }
        body.addView(text(context, R.string.fork_dock_look, TITLE_SP))
        DockStyle.entries.chunked(IN_ROW).forEach { row ->
            val line = LinearLayout(context)
            row.forEach { style ->
                val card = card(context, style, style == current)
                card.setOnClickListener {
                    viewModel.setAll(style.writes())
                    if (style != DockStyle.NONE) SurfaceOpacity.set(viewModel, SurfaceId.DOCK, style.percent)
                    sheet.dismiss()
                }
                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                params.setMargins(dp(GAP), dp(GAP), dp(GAP), dp(GAP))
                line.addView(card, params)
            }
            body.addView(line)
        }
        sheet.setContentView(body)
        sheet.show()
    }

    private fun card(context: Context, style: DockStyle, chosen: Boolean): View {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(GAP), dp(PAD), dp(GAP), dp(GAP))
            background = GradientDrawable().apply {
                cornerRadius = dp(CARD_RADIUS).toFloat()
                val accent = context.getColor(R.color.textPrimary)
                setStroke(dp(if (chosen) CHOSEN_EDGE else EDGE), if (chosen) accent else accent and FAINT)
            }
            isSelected = chosen
            isFocusable = true
            addView(picture(context, style), LinearLayout.LayoutParams(dp(PICTURE_W), dp(PICTURE_H)))
            addView(label(context, style.label))
        }
    }

    // A card's name on one line, smaller where a large font would break the word in two.
    private fun label(context: Context, name: Int): TextView {
        val view = text(context, name, LABEL_SP)
        view.maxLines = 1
        val metrics = context.resources.displayMetrics
        val height = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, LABEL_SP * LINE, metrics).toInt()
        view.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height)
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
            view, LABEL_MIN_SP, LABEL_SP.toInt(), 1, TypedValue.COMPLEX_UNIT_SP
        )
        return view
    }

    // A scrap of wallpaper with a dock of four dots at its foot, drawn as the look draws the real one.
    private fun picture(context: Context, style: DockStyle): View {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val frame = FrameLayout(context)
        frame.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, WALLPAPER).apply {
            cornerRadius = dp(GAP * 2).toFloat()
        }
        val dots = LinearLayout(context).apply { gravity = Gravity.CENTER }
        DOTS.forEach { color ->
            val dot = View(context)
            dot.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
            }
            val params = LinearLayout.LayoutParams(dp(DOT), dp(DOT))
            params.marginStart = dp(GAP / 2)
            params.marginEnd = dp(GAP / 2)
            dots.addView(dot, params)
        }
        if (style != DockStyle.NONE) dots.background = plate(context, style)
        val inset = if (style.inset) dp(GAP) else 0
        val params = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(PLATE_H), Gravity.BOTTOM)
        params.setMargins(inset, 0, inset, inset)
        frame.addView(dots, params)
        return frame
    }

    private fun plate(context: Context, style: DockStyle): android.graphics.drawable.Drawable {
        val density = context.resources.displayMetrics.density
        val radius = style.radius.coerceAtMost(PLATE_H / 2) * density
        val bottom = if (style.inset) radius else 0f
        val radii = floatArrayOf(radius, radius, bottom, bottom)
        val color = Color.argb(style.percent * OPAQUE / PERCENT, 0, 0, 0)
        val look = DockPlate.Look(style == DockStyle.GLASS, style == DockStyle.HOUSING, shadow = false)
        return DockPlate.dress(SurfaceShapes.background(color, radii, radius), radii, look, density)
    }

    private fun text(context: Context, label: Int, size: Float) = TextView(context).apply {
        setText(label)
        textSize = size
        gravity = Gravity.CENTER_HORIZONTAL
        setTextColor(context.getColor(R.color.textPrimary))
    }

    private val WALLPAPER = intArrayOf(0xFF4A6178.toInt(), 0xFF222B3A.toInt())
    private val DOTS = intArrayOf(0xFFE07040.toInt(), 0xFF3F9C8C.toInt(), 0xFF5B78AD.toInt(), 0xFFD99A38.toInt())

    private const val IN_ROW = 3
    private const val EDGE = 1
    private const val CHOSEN_EDGE = 2
    private const val PAD = 12
    private const val GAP = 4
    private const val CARD_RADIUS = 16
    private const val PICTURE_W = 88
    private const val PICTURE_H = 52
    private const val PLATE_H = 22
    private const val DOT = 10
    private const val TITLE_SP = 18f
    private const val LABEL_SP = 13f
    private const val LABEL_MIN_SP = 8
    private const val LINE = 1.5f
    private const val OPAQUE = 255
    private const val PERCENT = 100
    private const val FAINT = 0x33FFFFFF
}
