package com.supernova.launcher.fork.finish

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.PreviewKind
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

private const val TEXT_SP = 11f
private const val RADIUS_DP = 10f
private const val GAP_DP = 4
private const val PART_DP = 34
private const val MIN_SCREEN_DP = 600
private const val EDGE_ALPHA = 90
private const val SEE_THROUGH = 128

// The Style tab's picture: a home screen and an app menu in miniature, each part in its own
// surface's colour and finish, named as the row below that changes it.
internal class StyleMap(private val context: Context, private val prefs: LauncherPrefs) {
    private val styles = Styles.resolve(context, prefs)

    // A home screen and an app menu side by side, under them what belongs to neither: the Feed's cards and Settings.
    fun view(): View = column(
        pair(home(), drawer()),
        pair(part(R.string.style_cards, SurfaceId.CARDS), part(R.string.settings, SurfaceId.SETTINGS))
    )

    // Over the wallpaper the card shows.
    private fun home() = column(
        part(R.string.desktop_search_bar, SurfaceId.SEARCH_BAR),
        part(R.string.settings_section_folders, SurfaceId.FOLDER),
        label(R.string.settings_section_home, LabelStyler.parseColor(prefs.labelColor)).apply {
            setShadowLayer(dp(2).toFloat(), 0f, 0f, Color.BLACK)
        },
        part(R.string.settings_section_dock, SurfaceId.DOCK)
    )

    private fun drawer(): View {
        val surface = styles.of(SurfaceId.DRAWER)
        return column(
            part(R.string.drawer_search_bar, SurfaceId.DRAWER_SEARCH_BAR),
            label(R.string.settings_section_drawer, surface.text),
            label(R.string.settings_section_drawer, Color.TRANSPARENT).apply { visibility = View.INVISIBLE },
            part(R.string.style_popup, SurfaceId.POPUP)
        ).apply { background = shape(surface.surface, surface.text) }
    }

    private fun column(vararg parts: View) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(GAP_DP), 0, dp(GAP_DP), dp(GAP_DP))
        parts.forEach { part ->
            val height = if (part is TextView) dp(PART_DP) else LinearLayout.LayoutParams.WRAP_CONTENT
            addView(part, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height).apply {
                topMargin = dp(GAP_DP)
            })
        }
    }

    private fun pair(first: View, second: View) = LinearLayout(context).apply {
        listOf(first, second).forEach {
            val height = if (it is TextView) dp(PART_DP) else LinearLayout.LayoutParams.WRAP_CONTENT
            addView(it, LinearLayout.LayoutParams(0, height, 1f).apply {
                marginStart = dp(GAP_DP)
                marginEnd = dp(GAP_DP)
            })
        }
    }

    private fun part(title: Int, id: SurfaceId): TextView {
        val surface = styles.of(id)
        // A part you can see the wallpaper through takes white text with a shadow.
        val clear = Color.alpha(surface.surface) < SEE_THROUGH && id != SurfaceId.DRAWER_SEARCH_BAR &&
            id != SurfaceId.POPUP && id != SurfaceId.SETTINGS
        return label(title, if (clear) Color.WHITE else surface.text).apply {
            if (clear) setShadowLayer(dp(2).toFloat(), 0f, 0f, Color.BLACK)
            background = shape(surface.surface, surface.text)
        }
    }

    private fun label(title: Int, colour: Int) = TextView(context).apply {
        setText(title)
        setTextColor(colour)
        textSize = TEXT_SP
        gravity = Gravity.CENTER
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        setPadding(dp(GAP_DP), 0, dp(GAP_DP), 0)
    }

    private fun shape(fill: Int, edge: Int): GradientDrawable = FinishShape().apply {
        setColor(fill)
        cornerRadius = dp(RADIUS_DP.toInt()).toFloat()
        // So a clear part still shows where it is.
        setStroke(dp(1), ColorUtils.setAlphaComponent(edge, EDGE_ALPHA))
    }

    private fun dp(value: Int) = context.dp(value)

    companion object {
        // On a short screen (a phone held sideways) the picture would leave no room for the rows under it.
        fun fits(context: Context, kind: PreviewKind) =
            kind != PreviewKind.STYLE || context.resources.configuration.screenHeightDp >= MIN_SCREEN_DP
    }
}
