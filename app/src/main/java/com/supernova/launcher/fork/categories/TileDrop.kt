package com.supernova.launcher.fork.categories

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.view.View
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.GroupPick
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.WorkspaceGeometry
import com.supernova.launcher.fork.frequent.FrequentTile
import com.supernova.launcher.ui.DragPayload
import com.supernova.launcher.ui.LauncherViewModel

// An app let go on the middle of a category's tile on the home screen joins the category, as an app let go on the
// middle of an icon makes a folder. While the app is held there the tile lights up and says what a drop does; at the
// tile's edge (half a cell along each side) nothing of this happens and the app is placed beside the tile. An icon
// from the home screen goes into the tile and leaves its cell, as it would go into a folder; one from the drawer is
// only added. "Other apps" and Frequent take nothing: their apps are not chosen. WorkspaceDrops asks here first.
internal class TileDrop(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val views: (String) -> List<View>
) {

    private var lit: Pair<View, Drawable>? = null

    // While the drag hovers: true, with the tile lit, when a drop here would add the app to a tile.
    fun hover(payload: DragPayload, page: Int, rawCellX: Float, rawCellY: Float): Boolean {
        val tile = appOf(payload)?.let { targetAt(page, rawCellX, rawCellY) }
        val view = tile?.let { views(it.id).firstOrNull(View::isShown) }
        if (view == null) {
            clear()
            return false
        }
        if (lit?.first !== view) {
            clear()
            val hint = HintDrawable(context, context.getString(R.string.fork_home_tile_drop_add, nameOf(tile)))
            hint.setBounds(0, 0, view.width, view.height)
            view.overlay.add(hint)
            lit = view to hint
        }
        return true
    }

    fun clear() {
        lit?.let { (view, hint) -> view.overlay.remove(hint) }
        lit = null
    }

    // At the drop: true when the app went into a tile, and nothing else is to happen to it.
    fun drop(payload: DragPayload, page: Int, rawCellX: Float, rawCellY: Float): Boolean {
        clear()
        val app = appOf(payload)
        val tile = app?.let { targetAt(page, rawCellX, rawCellY) }
        val groupId = tile?.categoryId
        if (app == null || tile == null || groupId == null) return false
        viewModel.setGroupMembership(groupId, mapOf(GroupPick.App(app) to true))
        (payload as? DragPayload.ExistingItem)?.let { viewModel.removeItem(it.itemId) }
        val message = context.getString(R.string.fork_home_tile_drop_added, app.label, nameOf(tile))
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        return true
    }

    private fun nameOf(tile: LauncherItem): String =
        viewModel.drawerGroups().firstOrNull { it.id == tile.categoryId }?.name ?: tile.label

    // The app being dragged: one from the drawer, or an app's icon from the home screen, a folder or the dock.
    private fun appOf(payload: DragPayload): LaunchableApp? = when (payload) {
        is DragPayload.DrawerApp -> payload.app
        is DragPayload.ExistingItem -> viewModel.state.value.model.items.firstOrNull { it.id == payload.itemId }
            ?.takeIf { it.itemType == ItemType.APP }
            ?.let { item ->
                val pkg = item.packageName
                val cls = item.className
                if (pkg != null && cls != null) LaunchableApp(pkg, cls, item.label, item.userSerial) else null
            }
        else -> null
    }

    // The tile on [page] whose middle the point (in cells) is in, when its category can take an app.
    private fun targetAt(page: Int, rawCellX: Float, rawCellY: Float): LauncherItem? {
        val prefs = viewModel.state.value.prefs
        val groups = viewModel.drawerGroups().map { it.id }.toSet()
        return viewModel.state.value.model.items.firstOrNull { item ->
            item.isCategoryTile && item.container == ContainerType.WORKSPACE && item.page == page &&
                takesApps(item.categoryId, groups) &&
                inMiddle(WorkspaceGeometry.itemRect(item, prefs.gridCols, prefs.gridRows), rawCellX, rawCellY)
        }
    }

    private fun takesApps(categoryId: String?, groups: Set<String>): Boolean =
        categoryId != null && categoryId != OTHER_APPS_ID && !FrequentTile.isFrequent(categoryId) &&
            categoryId in groups

    // A small tile's middle is its centre's own zone, as an icon's.
    private fun inMiddle(r: WorkspaceGeometry.CellRect, x: Float, y: Float): Boolean {
        val insetX = minOf(EDGE, (r.right - r.left) / 2f - CENTRE)
        val insetY = minOf(EDGE, (r.bottom - r.top) / 2f - CENTRE)
        return x > r.left + insetX && x < r.right - insetX && y > r.top + insetY && y < r.bottom - insetY
    }

    // The tile lit, and in its middle a dark pill saying where the app goes.
    private class HintDrawable(context: Context, private val text: String) : Drawable() {
        private val density = context.resources.displayMetrics.density
        private val wash = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WASH }
        private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = RIM_DP * density
            color = RIM
        }
        private val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PILL }
        private val words = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT
            textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, TEXT_SP, context.resources.displayMetrics
            )
            typeface = Typeface.create(Typeface.DEFAULT, TEXT_WEIGHT, false)
        }
        private val box = RectF()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val corner = CORNER_DP * density
            box.set(b)
            canvas.drawRoundRect(box, corner, corner, wash)
            box.inset(rim.strokeWidth / 2, rim.strokeWidth / 2)
            canvas.drawRoundRect(box, corner, corner, rim)
            val pad = PAD_DP * density
            val room = b.width() - TEXT_ROOM * pad
            val shown = TextUtils.ellipsize(text, words, room, TextUtils.TruncateAt.END).toString()
            val w = words.measureText(shown)
            val h = words.fontMetrics.let { it.descent - it.ascent }
            val cx = b.exactCenterX()
            val cy = b.exactCenterY()
            box.set(cx - w / 2 - pad, cy - h / 2 - pad / 2, cx + w / 2 + pad, cy + h / 2 + pad / 2)
            canvas.drawRoundRect(box, box.height() / 2, box.height() / 2, pill)
            canvas.drawText(shown, cx - w / 2, cy - (words.ascent() + words.descent()) / 2, words)
        }

        override fun setAlpha(alpha: Int) = Unit

        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private companion object {
        // Half a cell along each side of a tile places the app beside it; a cell's centre zone, as WorkspaceDrops'.
        const val EDGE = 0.5f
        const val CENTRE = 0.35f

        const val WASH = 0x33FFFFFF
        const val RIM = -0x33000001 // white, 80%
        const val PILL = -0x34000000 // black, 80%
        const val TEXT = -0x1
        const val RIM_DP = 2f
        const val CORNER_DP = 16f
        const val PAD_DP = 10f
        const val TEXT_ROOM = 4
        const val TEXT_SP = 14f
        const val TEXT_WEIGHT = 600
    }
}
