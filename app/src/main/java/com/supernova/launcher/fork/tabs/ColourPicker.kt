package com.supernova.launcher.fork.tabs

import android.content.Context
import android.content.DialogInterface
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import androidx.core.view.isGone
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.fork.finish.Finish
import com.supernova.launcher.fork.finish.FinishShape

// Whose colour is picked: a tab's has the finish only, a tile's everything, a folder's its opacity, an open
// category's own nothing beside.
internal enum class ColourKind { TAB, TILE, FOLDER, BACK }

// A colour to the digit: ready dots, the wheel and its brightness, the code to type, a square showing the outcome,
// and what its kind has beside.
internal class ColourPicker private constructor(
    private val context: Context,
    now: String,
    private val kind: ColourKind
) {

    private val code = EditText(context).apply {
        setText(TabColour.parse(now)?.let(TabColour::hex).orEmpty())
        hint = "#RRGGBB"
        isSingleLine = true
        filters = arrayOf<InputFilter>(InputFilter.LengthFilter(CODE_LENGTH))
    }
    private val sample = View(context)
    // Set while the wheel writes the code, which must not move the wheel back.
    private var writing = false
    private val field = ColourField(context) {
        writing = true
        code.setText(TabColour.hex(it))
        writing = false
    }
    private val dots = ColourDots(context) {
        field.show(it)
        code.setText(TabColour.hex(it))
    }
    private val extras = ColourExtras(context, now, kind) { showSample() }
    private var onColour: (Boolean) -> Unit = {}
    private val finishes = RadioGroup(context)
    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(PAD_DP), px(GAP_DP), px(PAD_DP), 0)
    }

    init {
        content.addView(dots)
        content.addView(field)
        addFinish(TabColour.finish(now) ?: Finish.current)
        finishes.isGone = kind == ColourKind.FOLDER || kind == ColourKind.BACK
        addCode()
        content.addView(finishes)
        content.addView(extras)
        TabColour.parse(now)?.let(field::show)
    }

    // The picked code with its finish, or null while what is typed is no colour.
    private fun picked(): String? = TabColour.parse(code.text.toString())?.let {
        // The launcher's own finish is not written, so the colour follows it when it changes.
        val finish = Finish.entries[chosen()]
        val made = finish.takeUnless { own -> own == Finish.current || finishes.isGone }
        ColourCode.write(it, made, extras.written, extras.pattern, extras.behind)
    }

    private fun chosen() = finishes.indexOfChild(finishes.findViewById(finishes.checkedRadioButtonId))

    private fun addCode() {
        val typed = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        typed.addView(sample, LinearLayout.LayoutParams(px(SQUARE_DP), px(SQUARE_DP)).apply { marginEnd = px(PAD_DP) })
        typed.addView(code, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(typed)
        code.doAfterTextChanged {
            if (!writing) TabColour.parse(it.toString())?.let(field::show)
            showSample()
        }
        showSample()
    }

    // The sample and whether there is a colour to say OK to.
    private fun showSample() {
        val typed = code.text.toString()
        val rgb = TabColour.parse(typed)
        rgb?.let { extras.rgb = it }
        sample.background = rgb?.let(::square)
        dots.mark(rgb)
        code.error = if (rgb == null && typed.removePrefix("#").length >= DIGITS) ask() else null
        onColour(rgb != null)
    }

    private fun ask() = context.getString(R.string.fork_pick_colour)

    private fun addFinish(chosen: Finish) {
        Finish.entries.forEach { finish ->
            val button = RadioButton(context).apply {
                id = View.generateViewId()
                setText(finish.label)
            }
            finishes.addView(button)
            if (finish == chosen) finishes.check(button.id)
        }
        // A finish is a colour's: without one, say what is missing.
        finishes.setOnCheckedChangeListener { _, _ ->
            if (TabColour.parse(code.text.toString()) == null) code.error = ask() else showSample()
        }
    }

    // The colour as it will lie: with its finish, pattern and opacity.
    private fun square(rgb: Int) = FinishShape().apply {
        cornerRadius = px(CORNER_DP).toFloat()
        val solid = kind == ColourKind.TAB || kind == ColourKind.BACK
        val alpha = if (solid) ColourCode.FULL else extras.shown
        setColor((rgb and RGB) or (alpha * BYTE / ColourCode.FULL shl ALPHA_SHIFT))
        setStroke(px(1), RING)
        own = Finish.entries.getOrNull(chosen())
        pattern = extras.pattern?.tile(context, rgb)
    }

    private fun px(dp: Int) = (dp * context.resources.displayMetrics.density).toInt()

    companion object {
        private const val RGB = 0xFFFFFF
        private const val BYTE = 0xFF
        private const val ALPHA_SHIFT = 24
        private const val SQUARE_DP = 72
        private const val CORNER_DP = 12
        private const val RING = 0x80808080.toInt()
        private const val GAP_DP = 5
        private const val PAD_DP = 20
        private const val CODE_LENGTH = 7
        private const val DIGITS = 6
        private const val OFF_ALPHA = 0.4f
        // [now] is a colour's code or "" for none; [picked] gets the same.
        fun show(
            context: Context,
            title: String,
            now: String,
            kind: ColourKind = ColourKind.TAB,
            picked: (String) -> Unit
        ) {
            val picker = ColourPicker(context, now, kind)
            val dialog = MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(ScrollView(context).apply { addView(picker.content) })
                .setPositiveButton(R.string.ok) { _, _ -> picker.picked()?.let(picked) }
                .setNeutralButton(if (kind == ColourKind.BACK) R.string.fork_behind_same else R.string.fork_tint_none) {
                        _, _ ->
                    picked("")
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
            picker.onColour = { known ->
                val ok = dialog.getButton(DialogInterface.BUTTON_POSITIVE)
                ok.isEnabled = known
                // The theme's button colour has no look of its own for off.
                ok.alpha = if (known) 1f else OFF_ALPHA
            }
            picker.showSample()
        }
    }
}
