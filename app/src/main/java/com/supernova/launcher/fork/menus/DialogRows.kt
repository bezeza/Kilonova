package com.supernova.launcher.fork.menus

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp

private const val ROW_DP = 56
private const val SIDE_DP = 24
private const val ICON_DP = 22
private const val GAP_DP = 16
private const val DOT_DP = 22
private const val SAMPLE_DP = 40
private const val TITLE_SP = 16f
private const val VALUE_SP = 13f
private const val OPAQUE = 0xFF shl 24

// A row of a list in a dialog, in the look of the launcher's own menus: an icon, the name, under it what is set
// now, a colour as a dot, and a tick on the choice that stands.
internal class DialogRow(
    val title: CharSequence,
    @DrawableRes val icon: Int = 0,
    val value: CharSequence? = null,
    @ColorInt val dot: Int? = null,
    val picked: Boolean = false,
    // A picture of the choice itself, in the icon's place.
    val sample: Drawable? = null
)

// As setItems: a tap closes the dialog and gives the row's place.
internal fun MaterialAlertDialogBuilder.setRows(
    rows: List<DialogRow>,
    onPick: (Int) -> Unit
): MaterialAlertDialogBuilder = setAdapter(Rows(context, rows)) { _, which -> onPick(which) }

private class Rows(private val context: Context, private val rows: List<DialogRow>) : BaseAdapter() {

    override fun getCount() = rows.size

    override fun getItem(position: Int) = rows[position]

    override fun getItemId(position: Int) = position.toLong()

    // Made anew: a dialog's list is a handful of rows.
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val row = rows[position]
        val strong = MaterialColors.getColor(parent, com.google.android.material.R.attr.colorOnSurface)
        val view = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = context.dp(ROW_DP)
            setPadding(context.dp(SIDE_DP), 0, context.dp(SIDE_DP), 0)
            isSelected = row.picked
        }
        if (row.icon != 0) view.addView(picture(row.icon, strong), spaced(ICON_DP, end = GAP_DP))
        row.sample?.let {
            view.addView(View(context).apply { background = it }, spaced(SAMPLE_DP, end = GAP_DP))
        }
        view.addView(texts(row, strong), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.dot?.let { view.addView(dot(it, strong), spaced(DOT_DP, start = GAP_DP)) }
        if (row.picked) {
            val accent = MaterialColors.getColor(parent, androidx.appcompat.R.attr.colorPrimary)
            view.addView(picture(R.drawable.ic_check, accent), spaced(ICON_DP, start = GAP_DP))
        }
        return view
    }

    private fun texts(row: DialogRow, strong: Int) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(line(row.title, TITLE_SP, strong))
        row.value?.let {
            val muted = com.google.android.material.R.attr.colorOnSurfaceVariant
            val soft = MaterialColors.getColor(context, muted, strong)
            addView(line(it, VALUE_SP, soft))
        }
    }

    private fun line(words: CharSequence, sp: Float, colour: Int) = TextView(context).apply {
        text = words
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(colour)
    }

    private fun picture(icon: Int, tint: Int) = ImageView(context).apply {
        setImageResource(icon)
        imageTintList = ColorStateList.valueOf(tint)
    }

    private fun dot(colour: Int, ring: Int) = View(context).apply {
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(colour or OPAQUE)
            setStroke(context.dp(1), ring)
        }
    }

    private fun spaced(side: Int, start: Int = 0, end: Int = 0) =
        LinearLayout.LayoutParams(context.dp(side), context.dp(side)).apply {
            marginStart = context.dp(start)
            marginEnd = context.dp(end)
        }
}
