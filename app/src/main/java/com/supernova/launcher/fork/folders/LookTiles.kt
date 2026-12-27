package com.supernova.launcher.fork.folders

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.color.MaterialColors
import com.supernova.launcher.R

// Folder icon looks picked from pictures, as Nova does: a picture per look
// with its name under it, the picked one ringed.
internal object LookTiles {
    private const val PICTURE_DP = 48
    private const val LABEL_SP = 12f
    private const val PAD_DP = 6
    private const val RING_DP = 2
    private const val CORNER_DP = 14
    private const val LARGE_FONT = 1.1f
    private const val HUGE_FONT = 1.5f
    private const val COLUMNS = 4
    private const val LARGE_FONT_COLUMNS = 3
    private const val HUGE_FONT_COLUMNS = 2
    private const val LABEL_LINES = 3

    class Tile(val label: String, val picture: View)

    fun fill(grid: GridLayout, tiles: List<Tile>, selected: Int, onPick: (Int) -> Unit) {
        grid.removeAllViews()
        // With large system text four names a row are cut short.
        val scale = grid.resources.configuration.fontScale
        grid.columnCount = when {
            scale >= HUGE_FONT -> HUGE_FONT_COLUMNS
            scale > LARGE_FONT -> LARGE_FONT_COLUMNS
            else -> COLUMNS
        }
        tiles.forEachIndexed { index, tile ->
            val cell = cell(grid.context, tile)
            cell.isSelected = index == selected
            tile.picture.isSelected = index == selected
            cell.setOnClickListener { onPick(index) }
            grid.addView(
                cell,
                GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f)
                ).apply { width = 0 }
            )
        }
    }

    // The ring round a picture that doesn't draw its own.
    fun ring(view: View) {
        val density = view.resources.displayMetrics.density
        view.background = android.graphics.drawable.StateListDrawable().apply {
            addState(
                intArrayOf(android.R.attr.state_selected),
                GradientDrawable().apply {
                    cornerRadius = CORNER_DP * density
                    setStroke(
                        (RING_DP * density).toInt(),
                        MaterialColors.getColor(view, androidx.appcompat.R.attr.colorPrimary)
                    )
                }
            )
        }
        val pad = (PAD_DP * density).toInt()
        view.setPadding(pad, pad, pad, pad)
    }

    private fun cell(context: Context, tile: Tile): View {
        val density = context.resources.displayMetrics.density
        val side = (PICTURE_DP * density).toInt()
        val pad = (PAD_DP * density).toInt()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, pad, 0, pad)
            contentDescription = tile.label
            (tile.picture.parent as? android.view.ViewGroup)?.removeView(tile.picture)
            addView(tile.picture, LinearLayout.LayoutParams(side, side))
            addView(
                TextView(context).apply {
                    text = tile.label
                    textSize = LABEL_SP
                    gravity = Gravity.CENTER_HORIZONTAL
                    maxLines = LABEL_LINES
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(context.getColor(R.color.textSecondary))
                }
            )
        }
    }
}
