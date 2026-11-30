package com.supernova.launcher.fork.categories

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherRepository
import com.supernova.launcher.data.WorkspaceGeometry
import com.supernova.launcher.fork.frequent.FrequentTile

// A drawer category's tile on the home screen: a FOLDER item with no members of its own, naming the category in
// categoryId. It takes the 2x2 cells of a large icon, so placing and dragging it is what large icons already do, or
// 4x2 when made wide. Nothing goes into it and it stays on the pages. Plain, for tests.
val LauncherItem.isCategoryTile: Boolean
    get() = itemType == ItemType.FOLDER && categoryId != null

internal object HomeTiles {

    const val SPAN = 2
    const val WIDE_SPAN = 4

    // The tile [itemId] made 4x2 or 2x2 again: in its place where that is free, else with the neighbours pushed
    // aside, else at the nearest free place of its page. Null when there is none, or no such tile.
    fun resized(current: LauncherModel, itemId: String, wide: Boolean, cols: Int, rows: Int): LauncherModel? {
        val item = current.items.firstOrNull { it.id == itemId && it.isCategoryTile }
        val span = if (wide) WIDE_SPAN else SPAN
        return item?.takeIf { cols >= span && rows >= SPAN }?.let { placed(current, it, span, cols, rows) }
    }

    private fun placed(
        current: LauncherModel,
        item: LauncherItem,
        span: Int,
        cols: Int,
        rows: Int
    ): LauncherModel? {
        val x = item.cellX.coerceIn(0, cols - span)
        val y = item.cellY.coerceIn(0, rows - SPAN)
        val exclude = setOf(item.id)
        val area = WorkspaceGeometry.cellRect(x, y, span, SPAN)
        val free = WorkspaceGeometry.isAreaFree(current, item.page, area, cols, rows, exclude)
        val pushed = if (free) {
            null
        } else {
            WorkspaceGeometry.solveReorder(current, item.page, area, cols, rows, exclude)
                ?.let { moves -> LauncherRepository.applyDisplacement(current, moves, item.id, cols, rows) }
        }
        val spot = if (free || pushed != null) {
            x to y
        } else {
            WorkspaceGeometry.nearestFreeCell(
                current, item.page, x + span / 2f, y + SPAN / 2f, span, SPAN, cols, rows, exclude
            )
        }
        val model = pushed ?: current
        return spot?.let { (cellX, cellY) ->
            val (wx, wy) = WorkspaceGeometry.cellCenteredPosition(cellX, cellY, cols, rows, span to SPAN)
            model.copy(
                items = model.items.map {
                    if (it.id != item.id) {
                        it
                    } else {
                        it.copy(cellX = cellX, cellY = cellY, spanX = span, workspaceX = wx, workspaceY = wy)
                    }
                }
            )
        }
    }

    // The width a tile has on a grid of [cols] columns: a wide one on a grid too narrow for it is 2x2 there.
    fun spanOn(item: LauncherItem, cols: Int): Int =
        if (item.isCategoryTile && item.spanX > cols) SPAN else item.spanX

    // A tile of the category, not yet in a place.
    fun tile(itemId: String, categoryId: String, label: String): LauncherItem = LauncherItem(
        id = itemId,
        itemType = ItemType.FOLDER,
        container = ContainerType.WORKSPACE,
        spanX = SPAN,
        spanY = SPAN,
        label = label,
        categoryId = categoryId
    )

    // [current] with [tile] added: on the page asked for, else the first page with room, else a new page after the
    // last. Null when there is no such place (or the grid is too small for a tile).
    fun added(current: LauncherModel, tile: LauncherItem, cols: Int, rows: Int, startPage: Int): LauncherModel? {
        if (cols < SPAN || rows < SPAN) return null
        val lastUsed = current.items.filter { it.container == ContainerType.WORKSPACE }.maxOfOrNull { it.page } ?: -1
        val shown = maxOf(1, current.pageCount, lastUsed + 1)
        val pages = listOf(startPage.coerceIn(0, shown - 1)) + (0 until shown)
        val spot = pages.firstNotNullOfOrNull { page ->
            WorkspaceGeometry.findFreeCell(current, page, SPAN, SPAN, cols, rows)?.let { page to it }
        } ?: (shown to (0 to 0)).takeIf { shown < LauncherRepository.MAX_PAGES }
        return spot?.let { (page, cell) ->
            val (x, y) = WorkspaceGeometry.cellCenteredPosition(cell.first, cell.second, cols, rows, SPAN to SPAN)
            val placed = tile.copy(
                page = page,
                cellX = cell.first,
                cellY = cell.second,
                workspaceX = x,
                workspaceY = y
            )
            current.copy(items = current.items + placed, pageCount = maxOf(current.pageCount, page + 1))
        }
    }

    // The categories a tile can show: the folders, and Frequent while it is on (it is no folder).
    fun live(folderIds: Set<String>, frequentOn: Boolean): Set<String> =
        if (frequentOn) folderIds + FrequentTile.ID else folderIds

    // The categories the tiles name.
    fun categoriesOf(items: List<LauncherItem>): Set<String> =
        items.filter { it.isCategoryTile }.mapNotNullTo(HashSet()) { it.categoryId }

    // The tiles of these categories.
    fun of(items: List<LauncherItem>, categoryIds: Set<String>): List<LauncherItem> =
        items.filter { it.isCategoryTile && it.categoryId in categoryIds }
}
