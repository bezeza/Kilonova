package com.supernova.launcher.fork.menus

import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

// "Action icons" with their names under them. The audit of the 1.6 test build found the icons alone unread: an older
// user, a busy doctor and every newcomer could not tell what each did. The name is small, up to two lines, and never
// breaks inside a word; the tap, the ripple and what a screen reader says move to the whole of it.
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
            ellipsize = android.text.TextUtils.TruncateAt.END
            includeFontPadding = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setTextSize(TypedValue.COMPLEX_UNIT_SP, fitting(this, label, width))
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

    // The biggest size, from [MAX_SP] down to [MIN_SP], at which the longest word of [label] fits the width whole:
    // the phone's own sizing broke words in two («Редагуват / и») to keep to two lines.
    private fun fitting(view: TextView, label: CharSequence, width: Int): Float {
        val longest = label.split(' ').maxByOrNull { it.length }.orEmpty()
        val paint = android.text.TextPaint(view.paint)
        val metrics = view.resources.displayMetrics
        return (MAX_SP downTo MIN_SP).firstOrNull { sp ->
            paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp.toFloat(), metrics)
            paint.measureText(longest) <= width
        }?.toFloat() ?: MIN_SP.toFloat()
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
    private const val MIN_WIDTH_DP = 62f
    private const val LABEL_HEIGHT_DP = 26f
    private const val BOTTOM_DP = 4f
    private const val MIN_SP = 8
    private const val MAX_SP = 11
}
