package com.supernova.launcher.fork.categories

import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.WorkspaceGeometry
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SupernovaPopupMenu
import com.supernova.launcher.ui.cellSize
import com.supernova.launcher.ui.theme.ThemeEngine

// Resizing a home tile by its corner: while its menu is up the card wears the drawer's arc, and a finger that starts
// there and moves takes the corner. An outline shows the size and the place the tile would get; the lift gives them.
// The touches come from LiveDragController.routeGesture, ahead of the closing of the menu.
internal object HomeTileCorner {

    private const val ARC_RADIUS_DP = 26f
    private const val ARC_GAP_DP = 3f
    private const val ARC_REACH_DP = 32f
    private const val OUTLINE_CORNER_DP = 24f
    private const val OUTLINE_STROKE_DP = 2f
    private const val OUTLINE_FILL_ALPHA = 0x30
    private const val OUTLINE_STROKE_ALPHA = 0xB0
    private const val COLOR_MASK = 0xFFFFFF
    private const val ALPHA_SHIFT = 24

    private class Handle(
        val menu: SupernovaPopupMenu,
        val tile: View,
        val canvas: ViewGroup,
        val viewModel: LauncherViewModel,
        val item: LauncherItem,
        val arc: CornerArc
    ) {
        // Where a finger takes the arc, in the canvas.
        val hit: Rect = (ARC_REACH_DP * tile.resources.displayMetrics.density).toInt().let { reach ->
            val corner = arc.bounds
            Rect(corner.right - reach, corner.bottom - reach, corner.right + reach, corner.bottom + reach)
        }
    }

    private class Drag(val handle: Handle, val downX: Float, val downY: Float) {
        val outline = GradientDrawable()
        var span: Pair<Int, Int> = handle.item.spanX to handle.item.spanY
    }

    // Kept on the window, not here: it holds views, which go with their window.
    private class State {
        var offered: Handle? = null
        var dragging: Drag? = null
    }

    private fun stateOf(root: View): State =
        root.getTag(R.id.fork_tag_tile_corner) as? State
            ?: State().also { root.setTag(R.id.fork_tag_tile_corner, it) }

    // Puts the arc on [tile] for as long as [menu] is up, and keeps the menu clear of it.
    fun offer(menu: SupernovaPopupMenu, tile: View, viewModel: LauncherViewModel, item: LauncherItem) {
        val canvas = tile.parent as? ViewGroup
        val card = (tile as? HomeTileView)?.getChildAt(0)
        if (canvas == null || card == null) return
        val density = tile.resources.displayMetrics.density
        fun px(dp: Float) = (dp * density).toInt()
        val right = tile.left + card.right + px(ARC_GAP_DP)
        val bottom = tile.top + card.bottom + px(ARC_GAP_DP)
        val color = LabelStyler.parseColor(
            viewModel.state.value.prefs.labelColor, tile.context.getColor(R.color.onWallpaper)
        )
        val arc = CornerArc(density, color)
        arc.setBounds(right - px(ARC_RADIUS_DP), bottom - px(ARC_RADIUS_DP), right, bottom)
        canvas.overlay.add(arc)
        val handle = Handle(menu, tile, canvas, viewModel, item, arc)
        val state = stateOf(canvas.rootView)
        state.offered = handle
        keepGestureOff(canvas, listOf(handle.hit))
        val at = IntArray(2)
        canvas.getLocationInWindow(at)
        menu.keepClear = Rect(handle.hit).apply { offset(at[0], at[1]) }
        menu.doOnClosed {
            if (state.dragging?.handle !== handle) {
                canvas.overlay.remove(arc)
                keepGestureOff(canvas, emptyList())
            }
            if (state.offered === handle) state.offered = null
        }
    }

    // The system's Back gesture at the screen's edge does not take a touch on the arc: a wide tile's is right there.
    private fun keepGestureOff(canvas: View, rects: List<Rect>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) canvas.systemGestureExclusionRects = rects
    }

    // True while the touch is the corner's. [root] is the window's.
    fun route(root: View, ev: MotionEvent): Boolean {
        val state = stateOf(root)
        return when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> take(state, ev)
            else -> state.dragging?.also { follow(state, it, ev) } != null
        }
    }

    private fun take(state: State, ev: MotionEvent): Boolean {
        state.dragging?.let { finish(state, it, commit = false) }
        val handle = state.offered?.takeIf { it.menu.isShowing && it.tile.isShown && it.hits(ev) } ?: return false
        state.dragging = Drag(handle, ev.rawX, ev.rawY)
        handle.menu.dismiss()
        // The arc stays under the finger once the menu is gone.
        handle.canvas.overlay.add(handle.arc)
        return true
    }

    private fun Handle.hits(ev: MotionEvent): Boolean {
        val at = IntArray(2)
        canvas.getLocationOnScreen(at)
        return hit.contains(ev.rawX.toInt() - at[0], ev.rawY.toInt() - at[1])
    }

    private fun follow(state: State, drag: Drag, ev: MotionEvent) {
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> aim(drag, ev.rawX - drag.downX, ev.rawY - drag.downY)
            MotionEvent.ACTION_UP -> finish(state, drag, commit = true)
            MotionEvent.ACTION_CANCEL -> finish(state, drag, commit = false)
        }
    }

    // The cells the corner has been taken to, and the place it would have, as an outline.
    private fun aim(drag: Drag, dx: Float, dy: Float) {
        val handle = drag.handle
        val prefs = handle.viewModel.state.value.prefs
        val cellWidth = cellSize(handle.canvas.width, prefs.gridCols).coerceAtLeast(1)
        val cellHeight = cellSize(handle.canvas.height, prefs.gridRows).coerceAtLeast(1)
        val span = TileResize.cellsFor(
            handle.item.spanX + dx / cellWidth,
            handle.item.spanY + dy / cellHeight,
            prefs.gridCols,
            prefs.gridRows
        )
        if (span == drag.span) return
        val shown = WorkspaceGeometry.fitted(handle.viewModel.state.value.model, prefs.gridCols, prefs.gridRows)
        val from = shown.items.firstOrNull { it.id == handle.item.id }
        // Grown into a widget or another tile, the outline stays at the last size that fits.
        val to = HomeTiles.resizedInPlace(shown, handle.item.id, span, prefs.gridCols, prefs.gridRows)
            ?.items?.firstOrNull { it.id == handle.item.id } ?: return
        drag.span = span
        handle.canvas.overlay.remove(drag.outline)
        if (from != null && to != null) {
            paint(drag, ThemeEngine.accentColor(handle.tile.context, prefs.accentColor))
            val left = handle.tile.left + (to.cellX - from.cellX) * cellWidth
            val top = handle.tile.top + (to.cellY - from.cellY) * cellHeight
            drag.outline.setBounds(left, top, left + to.spanX * cellWidth, top + to.spanY * cellHeight)
            handle.canvas.overlay.add(drag.outline)
        }
        handle.canvas.invalidate()
    }

    private fun paint(drag: Drag, accent: Int) {
        val density = drag.handle.tile.resources.displayMetrics.density
        drag.outline.cornerRadius = OUTLINE_CORNER_DP * density
        drag.outline.setColor((accent and COLOR_MASK) or (OUTLINE_FILL_ALPHA shl ALPHA_SHIFT))
        drag.outline.setStroke(
            (OUTLINE_STROKE_DP * density).toInt(),
            (accent and COLOR_MASK) or (OUTLINE_STROKE_ALPHA shl ALPHA_SHIFT)
        )
    }

    private fun finish(state: State, drag: Drag, commit: Boolean) {
        val handle = drag.handle
        state.dragging = null
        handle.canvas.overlay.remove(drag.outline)
        handle.canvas.overlay.remove(handle.arc)
        keepGestureOff(handle.canvas, emptyList())
        handle.canvas.invalidate()
        val changed = drag.span != handle.item.spanX to handle.item.spanY
        if (commit && changed && !handle.viewModel.setCategoryTileSize(handle.item.id, drag.span)) {
            Toast.makeText(handle.tile.context, R.string.no_room_on_page, Toast.LENGTH_SHORT).show()
        }
    }
}
