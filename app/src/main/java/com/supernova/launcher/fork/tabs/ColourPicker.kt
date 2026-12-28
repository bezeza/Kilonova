package com.supernova.launcher.fork.tabs

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.fork.categories.TileTint
import kotlin.math.abs

// A colour to the digit: ready ones, the shades of the picked one, its code to type, matte or glossy.
internal class ColourPicker private constructor(private val context: Context, now: String) {

    private val code = EditText(context).apply {
        setText(now.removeSuffix(TabColour.GLOSS))
        hint = "#RRGGBB"
        isSingleLine = true
        filters = arrayOf<InputFilter>(InputFilter.LengthFilter(CODE_LENGTH))
    }
    private val sample = View(context)
    private val shades = LinearLayout(context).apply { gravity = Gravity.CENTER }
    private val matte = radio(R.string.fork_colour_matte)
    private val glossy = radio(R.string.fork_colour_glossy)
    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(PAD_DP), px(GAP_DP), px(PAD_DP), 0)
    }

    init {
        addSwatches()
        content.addView(shades)
        addCode()
        addFinish(now.endsWith(TabColour.GLOSS))
        TabColour.parse(now)?.let(::shadesOf)
    }

    // The picked code with its finish, or null while what is typed is no colour.
    private fun picked(): String? = TabColour.parse(code.text.toString())?.let {
        TabColour.hex(it) + if (glossy.isChecked) TabColour.GLOSS else ""
    }

    private fun addSwatches() {
        (TileTint.all.map { it.rgb } + listOf(WHITE, BLACK)).chunked(PER_ROW).forEach { row ->
            val line = LinearLayout(context).apply { gravity = Gravity.CENTER }
            row.forEach { rgb ->
                line.addView(
                    dot(rgb) {
                        code.setText(TabColour.hex(rgb))
                        shadesOf(rgb)
                    }
                )
            }
            content.addView(line)
        }
    }

    private fun shadesOf(rgb: Int) {
        shades.removeAllViews()
        SHADES.forEach { step ->
            val shade = TabColour.mix(rgb, if (step < 0) BLACK else WHITE, abs(step))
            shades.addView(dot(shade) { code.setText(TabColour.hex(shade)) })
        }
    }

    private fun addCode() {
        val typed = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        typed.addView(sample, LinearLayout.LayoutParams(px(DOT_DP), px(DOT_DP)).apply { marginEnd = px(PAD_DP) })
        typed.addView(code, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(typed)
        code.doAfterTextChanged { showSample() }
        showSample()
    }

    private fun showSample() {
        sample.background = TabColour.parse(code.text.toString())?.let(::circle)
    }

    private fun addFinish(isGlossy: Boolean) {
        val group = RadioGroup(context).apply { orientation = LinearLayout.HORIZONTAL }
        group.addView(matte)
        group.addView(glossy)
        group.check(if (isGlossy) glossy.id else matte.id)
        content.addView(group)
    }

    private fun radio(text: Int) = RadioButton(context).apply {
        id = View.generateViewId()
        setText(text)
        setPadding(0, 0, px(PAD_DP), 0)
    }

    private fun dot(rgb: Int, tap: () -> Unit) = View(context).apply {
        background = circle(rgb)
        contentDescription = TabColour.hex(rgb)
        layoutParams = LinearLayout.LayoutParams(px(DOT_DP), px(DOT_DP)).apply {
            setMargins(px(GAP_DP), px(GAP_DP), px(GAP_DP), px(GAP_DP))
        }
        setOnClickListener { tap() }
    }

    private fun circle(rgb: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(rgb or OPAQUE)
        setStroke(px(1), RING)
    }

    private fun px(dp: Int) = (dp * context.resources.displayMetrics.density).toInt()

    companion object {
        private const val OPAQUE = 0xFF shl 24
        private const val WHITE = 0xFFFFFF
        private const val BLACK = 0
        private const val RING = 0x80808080.toInt()
        private const val PER_ROW = 6
        private const val DOT_DP = 34
        private const val GAP_DP = 5
        private const val PAD_DP = 20
        private const val CODE_LENGTH = 7

        @Suppress("MagicNumber") // Toward black below zero, toward white above.
        private val SHADES = floatArrayOf(-0.6f, -0.4f, -0.2f, 0f, 0.2f, 0.4f, 0.6f)

        // [now] is a colour's code or "" for none; [picked] gets the same.
        fun show(context: Context, title: String, now: String, picked: (String) -> Unit) {
            val picker = ColourPicker(context, now)
            MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(picker.content)
                .setPositiveButton(R.string.ok) { _, _ -> picker.picked()?.let(picked) }
                .setNeutralButton(R.string.fork_tint_none) { _, _ -> picked("") }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }
}
