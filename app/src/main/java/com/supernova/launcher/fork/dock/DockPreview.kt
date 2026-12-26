package com.supernova.launcher.fork.dock

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.BottomChrome
import com.supernova.launcher.ui.BottomChrome.BarSlot
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.SearchBarView
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import kotlin.math.roundToInt

// The settings preview of a dock that holds the search bar.
internal object DockPreview {

    // The room the home screen leaves between the plate's side and the bar.
    private const val SIDE_DP = 6
    private const val PAD_DP = 8

    // [bar] alone, or with the search bar above or below it where the dock's background holds them both.
    fun plate(context: Context, prefs: LauncherPrefs, bar: View, slot: BarSlot?): View {
        val joined = DockDress.joined(prefs, slot, sideBySide = false) ?: return bar
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).roundToInt()
        val config = SearchBarConfig.decode(prefs.searchBarConfig).desktop
        val search = SearchBarView(context).apply {
            apply(config, Styles.resolve(context, prefs).of(SurfaceId.SEARCH_BAR))
        }
        val inset = DockJoin.barInset(
            prefs.dockBgRadius * density, config.radius * density, PAD_DP * density
        ).roundToInt().coerceAtLeast(dp(SIDE_DP))
        val height = dp(BottomChrome.SEARCH_BAR_HEIGHT_DP)
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height).apply {
            setMargins(inset, dp(PAD_DP), inset, dp(PAD_DP))
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            if (joined == BarSlot.ABOVE_DOCK) addView(search, params)
            addView(bar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT))
            if (joined == BarSlot.BELOW_DOCK) addView(search, params)
        }
    }
}
