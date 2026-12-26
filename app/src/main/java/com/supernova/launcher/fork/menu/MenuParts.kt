package com.supernova.launcher.fork.menu

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.ui.FadingTextView
import com.supernova.launcher.ui.MenuIcon
import com.supernova.launcher.ui.dp

private const val REMOVE_ON_DARK = 0xFFFF6B6B.toInt()
private const val REMOVE_ON_LIGHT = 0xFFC62828.toInt()
private const val HEADER_START_DP = 16
private const val HEADER_V_DP = 6
private const val HEADER_ICON_DP = 28
private const val HEADER_GAP_DP = 12
private const val HEADER_TEXT_DP = 180
private const val HEADER_TEXT_SP = 13f
private const val LIGHT_TEXT = 0.5

// Parts of the long-press menu that are the fork's: the header with the app's icon and name, and the colour of a row
// that takes the item away. SupernovaPopupMenu puts them in.
object MenuParts {

    // Red that reads on the menu's surface: a light one when the text is light, so the surface is dark.
    fun removeColor(textColor: Int): Int =
        if (ColorUtils.calculateLuminance(textColor) > LIGHT_TEXT) REMOVE_ON_DARK else REMOVE_ON_LIGHT

    fun header(context: Context, icon: Drawable?, title: CharSequence, textColor: Int): View {
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingRelative(
                context.dp(HEADER_START_DP), context.dp(HEADER_V_DP), context.dp(MenuIcon.ROW_END_DP),
                context.dp(HEADER_V_DP)
            )
            // The menu's pane title already says whose it is.
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        icon?.let {
            val own = it.constantState?.newDrawable()?.mutate() ?: it
            val size = context.dp(HEADER_ICON_DP)
            header.addView(
                ImageView(context).apply { setImageDrawable(own) },
                LinearLayout.LayoutParams(size, size).apply { marginEnd = context.dp(HEADER_GAP_DP) }
            )
        }
        header.addView(
            FadingTextView(context).apply {
                text = title
                maxLines = 1
                maxWidth = context.dp(HEADER_TEXT_DP)
                setTextColor(textColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, HEADER_TEXT_SP)
                typeface = Typeface.DEFAULT_BOLD
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        return header
    }
}
