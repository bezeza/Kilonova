package com.supernova.launcher.fork.tabs

import android.content.Context
import android.content.DialogInterface
import android.graphics.drawable.GradientDrawable
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.fork.finish.Finish

// A colour to the digit: the wheel and its brightness, the code to type, and the finish.
// [tile]: a category's colour, which can also tint the screen it opens into.
internal class ColourPicker private constructor(private val context: Context, now: String, private val tile: Boolean) {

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
    private var onColour: (Boolean) -> Unit = {}
    private val finishes = RadioGroup(context)
    private val behind = CheckBox(context).apply { setText(R.string.fork_tile_behind) }
    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(PAD_DP), px(GAP_DP), px(PAD_DP), 0)
    }

    init {
        content.addView(field)
        addCode()
        addFinish(TabColour.finish(now) ?: Finish.current)
        behind.isChecked = !now.endsWith(TabColour.TILE_ONLY)
        if (tile) content.addView(behind)
        TabColour.parse(now)?.let(field::show)
    }

    // The picked code with its finish, or null while what is typed is no colour.
    private fun picked(): String? = TabColour.parse(code.text.toString())?.let {
        // The launcher's own finish is not written, so the colour follows it when it changes.
        val finish = Finish.entries[chosen()]
        val made = if (finish == Finish.current) "" else "${TabColour.MARK}${finish.code}"
        TabColour.hex(it) + made + if (tile && !behind.isChecked) TabColour.TILE_ONLY else ""
    }

    private fun chosen() = finishes.indexOfChild(finishes.findViewById(finishes.checkedRadioButtonId))

    private fun addCode() {
        val typed = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        typed.addView(sample, LinearLayout.LayoutParams(px(DOT_DP), px(DOT_DP)).apply { marginEnd = px(PAD_DP) })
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
        sample.background = rgb?.let(::circle)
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
            if (TabColour.parse(code.text.toString()) == null) code.error = ask()
        }
        content.addView(finishes)
    }

    private fun circle(rgb: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(rgb or OPAQUE)
        setStroke(px(1), RING)
    }

    private fun px(dp: Int) = (dp * context.resources.displayMetrics.density).toInt()

    companion object {
        private const val OPAQUE = 0xFF shl 24
        private const val RING = 0x80808080.toInt()
        private const val DOT_DP = 34
        private const val GAP_DP = 5
        private const val PAD_DP = 20
        private const val CODE_LENGTH = 7
        private const val DIGITS = 6
        private const val OFF_ALPHA = 0.4f
        // [now] is a colour's code or "" for none; [picked] gets the same.
        fun show(context: Context, title: String, now: String, tile: Boolean = false, picked: (String) -> Unit) {
            val picker = ColourPicker(context, now, tile)
            val dialog = MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(ScrollView(context).apply { addView(picker.content) })
                .setPositiveButton(R.string.ok) { _, _ -> picker.picked()?.let(picked) }
                .setNeutralButton(R.string.fork_tint_none) { _, _ -> picked("") }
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
