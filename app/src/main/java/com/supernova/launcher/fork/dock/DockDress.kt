package com.supernova.launcher.fork.dock

import android.view.View
import android.view.ViewGroup
import androidx.core.view.updateLayoutParams
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.BottomChrome
import com.supernova.launcher.ui.BottomChrome.BarSlot
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.SearchBarConfig
import kotlin.math.roundToInt

// The dock's background dressed (DockPlate) and, when asked, stretched to hold the search bar above or below it.
internal object DockDress {

    // What the home screen has worked out about the dock. [radii]: as the background has them; [joined]: where
    // the bar is to be held, or null; [pad]: the background's room above and below the icons, in px.
    @Suppress("LongParameterList") // A carrier of the home screen's own numbers, nothing more.
    class Frame(
        val prefs: LauncherPrefs,
        val radii: FloatArray,
        val joined: BarSlot?,
        val chrome: BottomChrome.Result,
        val navInset: Int,
        val dockHeight: Int,
        val pad: Int
    )

    // The slot the dock's plate takes the bar into: none side by side, or with no background to hold it.
    fun joined(prefs: LauncherPrefs, slot: BarSlot?, sideBySide: Boolean): BarSlot? = slot.takeIf {
        prefs.dockJoinSearch && !sideBySide && prefs.dockBgStyle != DockBgStyle.NONE &&
            (it == BarSlot.ABOVE_DOCK || it == BarSlot.BELOW_DOCK)
    }

    // A plate not inset still runs to the sides with the bar in it below.
    fun flush(prefs: LauncherPrefs, joined: BarSlot?): Boolean =
        joined == BarSlot.BELOW_DOCK && !prefs.dockBgPadding && !prefs.dockBgBehindNav

    // [bars]: the search bar and the widget that may stand for it, their margins already set.
    fun dress(dock: View, bars: List<View>, frame: Frame) {
        val prefs = frame.prefs
        val base = dock.background
        val joined = frame.joined.takeIf { base != null }
        val shadow = base != null && prefs.dockShadow
        (dock.parent as ViewGroup).clipChildren = joined == null && !shadow
        if (base == null) return
        val density = dock.resources.displayMetrics.density
        val plate = DockPlate.dress(base, frame.radii, DockPlate.Look(prefs.dockGlass, prefs.dockHousing,
            prefs.dockShadow), density)
        val islands = DockIslands.of(prefs)
        dock.background = if (joined == null) {
            if (islands > 1 && dock is ViewGroup) {
                DockIslands(plate, dock, islands, DockIslands.shapeOf(prefs))
            } else {
                plate
            }
        } else {
            narrow(dock, bars, frame, joined)
            stretch(plate, frame, joined, (BottomChrome.SEARCH_BAR_HEIGHT_DP * density).roundToInt())
        }
    }

    private fun stretch(plate: android.graphics.drawable.Drawable, frame: Frame, joined: BarSlot, barHeight: Int) =
        if (joined == BarSlot.ABOVE_DOCK) {
            val barTop = frame.chrome.barBottom + barHeight
            DockPlate.stretch(plate, barTop + frame.pad - frame.chrome.dockBottom - frame.dockHeight, 0)
        } else {
            // A plate not inset rests on the navigation bar.
            val inset = frame.prefs.dockBgPadding || frame.prefs.dockBgBehindNav
            val floor = if (inset) frame.chrome.barBottom - frame.pad else frame.navInset
            DockPlate.stretch(plate, 0, frame.chrome.dockBottom - floor)
        }

    private fun narrow(dock: View, bars: List<View>, frame: Frame, joined: BarSlot) {
        val density = dock.resources.displayMetrics.density
        val round = SearchBarConfig.decode(frame.prefs.searchBarConfig).desktop.radius
        val corner = frame.radii[if (joined == BarSlot.ABOVE_DOCK) 0 else frame.radii.lastIndex]
        val inset = DockJoin.barInset(corner, round * density, frame.pad.toFloat()).roundToInt()
        val side = dock.layoutParams as ViewGroup.MarginLayoutParams
        bars.forEach { bar ->
            bar.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                leftMargin = leftMargin.coerceAtLeast(side.leftMargin + inset)
                rightMargin = rightMargin.coerceAtLeast(side.rightMargin + inset)
            }
        }
    }
}
