package com.supernova.launcher.fork.menus

import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.TextViewCompat

// "Action icons" with their names under them. The audit of the 1.6 test build found the icons alone unread: an older
// user, a busy doctor and every newcomer could not tell what each did. The name is small and takes up to two lines;
// the tap, the ripple and what a screen reader says move to the whole of it.
internal object ActionLabel {

    fun wrap(button: View, label: CharSequence, color: Int): View {
        val context = button.context
        val density = context.resources.displayMetrics.density
        val side = button.layoutParams?.width?.takeIf { it > 0 } ?: (FALLBACK_DP * density).toInt()
        val width = maxOf(side, (MIN_WIDTH_DP * density).toInt())
        val name = TextView(context).apply {
            text = label
            setTextColor(color)
            gravity = Gravity.CENTER_HORIZONTAL
            maxLines = 2
            includeFontPadding = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                this, MIN_SP, MAX_SP, 1, TypedValue.COMPLEX_UNIT_SP
            )
            layoutParams = LinearLayout.LayoutParams(width, (LABEL_HEIGHT_DP * density).toInt())
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, 0, 0, (BOTTOM_DP * density).toInt())
            contentDescription = button.contentDescription
            foreground = button.foreground ?: ripple(context)
            button.foreground = null
            button.isClickable = false
            button.isFocusable = false
            button.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setOnClickListener { button.performClick() }
            addView(button)
            addView(name)
            layoutParams = LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
    }

    private fun ripple(context: android.content.Context): android.graphics.drawable.Drawable? {
        val attrs = context.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackgroundBorderless))
        return try {
            attrs.getDrawable(0)
        } finally {
            attrs.recycle()
        }
    }

    private const val FALLBACK_DP = 48f
    private const val MIN_WIDTH_DP = 58f
    private const val LABEL_HEIGHT_DP = 26f
    private const val BOTTOM_DP = 4f
    private const val MIN_SP = 8
    private const val MAX_SP = 11
}
