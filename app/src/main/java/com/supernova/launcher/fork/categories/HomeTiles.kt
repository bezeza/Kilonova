package com.supernova.launcher.fork.categories

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherRepository
import com.supernova.launcher.data.WorkspaceGeometry
import com.supernova.launcher.fork.frequent.FrequentTile

// A drawer category's tile on the home screen: a FOLDER item with no members of its own, naming the category in
// categoryId. It starts on the 2x2 cells of a large icon, so placing and dragging it is what large icons already do,
// and takes the cells of any of the drawer's tile sizes. Nothing goes into it and it stays on the pages. Plain, for
// tests.
val LauncherItem.isCategoryTile: Boolean
    get() = itemType == ItemType.FOLDER && categoryId != null

@Suppress("TooManyFunctions") // Small pure rules of one thing, each tested on its own.
internal object HomeTiles {

    const val SPAN = 2

    // The drawer's size of these cells; null for cells of the tile's own, as a corner can make them.
    fun presetOf(item: LauncherItem): CategorySize? = CategorySize.entries.firstOrNull {
        CellFlow.footprint(it).let { cells -> cells.w == item.spanX && cells.h == item.spanY }
    }

    // The size a tile counts as: cells of its own count as a normal one (its menu's layouts).
    fun sizeOf(item: LauncherItem): CategorySize = presetOf(item) ?: CategorySize.NORMAL

    // The sizes a grid of [cols] x [rows] has room for.
    fun sizesOn(cols: Int, rows: Int): List<CategorySize> =
        CategorySize.entries.filter { CellFlow.footprint(it).let { cells -> cells.w <= cols && cells.h <= rows } }

    // The tile's size and its choice of large icons, as the drawer's tiles keep them.
    fun optionsOf(item: LauncherItem): CategoryOptions {
        // A home tile's icons are all one size unless large ones are asked for: a normal tile, and one of its own
        // cells that is one wide or one high. The other sizes read their default as their own usual layout.
        val size = sizeOf(item)
        val thin = presetOf(item) == null && minOf(item.spanX, item.spanY) < SPAN
        val large = item.tileLarge ?: if (thin || size == CategorySize.NORMAL) 0 else CategoryOptions.LARGE_DEFAULT
        return CategoryOptions(size = size, large = large)
    }

    // The tile [itemId] given [size], as [resizedTo] does with its cells.
    fun resized(current: LauncherModel, itemId: String, size: CategorySize, cols: Int, rows: Int): LauncherModel? =
        CellFlow.footprint(size).let { resizedTo(current, itemId, it.w to it.h, cols, rows) }

    // The tile [itemId] given [span] cells, any number the grid holds: in its place where that is free, else with the
    // neighbours pushed aside, else at the nearest free place of its page. Null when there is none, or no such tile.
    fun resizedTo(
        current: LauncherModel,
        itemId: String,
        span: Pair<Int, Int>,
        cols: Int,
        rows: Int
    ): LauncherModel? {
        val item = current.items.firstOrNull { it.id == itemId && it.isCategoryTile }
        return item?.takeIf { span.first in 1..cols && span.second in 1..rows }
            ?.let { placed(current, it, span, cols, rows) }
    }

    // The tile [itemId] given [span] cells where it stands, with the icons in the way pushed aside. Null where a
    // widget or another tile is in the way (neither is pushed by a tile), so that a corner dragged into them stops.
    fun resizedInPlace(
        current: LauncherModel,
        itemId: String,
        span: Pair<Int, Int>,
        cols: Int,
        rows: Int
    ): LauncherModel? {
        val item = current.items.firstOrNull { it.id == itemId && it.isCategoryTile }
        return item?.takeIf { span.first in 1..cols && span.second in 1..rows }
            ?.let { inPlace(current, it, span, cols, rows) }
    }

    private fun placed(
        current: LauncherModel,
        item: LauncherItem,
        span: Pair<Int, Int>,
        cols: Int,
        rows: Int
    ): LauncherModel? = inPlace(current, item, span, cols, rows) ?: run {
        val (spanX, spanY) = span
        val x = item.cellX.coerceIn(0, cols - spanX)
        val y = item.cellY.coerceIn(0, rows - spanY)
        WorkspaceGeometry.nearestFreeCell(
            current, item.page, x + spanX / 2f, y + spanY / 2f, spanX, spanY, cols, rows, setOf(item.id)
        )?.let { cell -> moved(current, item.id, cell, span, cols to rows) }
    }

    // In its own place, kept inside the grid: free there, or free once the icons in the way are pushed aside.
    private fun inPlace(
        current: LauncherModel,
        item: LauncherItem,
        span: Pair<Int, Int>,
        cols: Int,
        rows: Int
    ): LauncherModel? {
        val (spanX, spanY) = span
        val x = item.cellX.coerceIn(0, cols - spanX)
        val y = item.cellY.coerceIn(0, rows - spanY)
        val exclude = setOf(item.id)
        val area = WorkspaceGeometry.cellRect(x, y, spanX, spanY)
        val model = if (WorkspaceGeometry.isAreaFree(current, item.page, area, cols, rows, exclude)) {
            current
        } else {
            WorkspaceGeometry.solveReorder(current, item.page, area, cols, rows, exclude)
                ?.let { moves -> LauncherRepository.applyDisplacement(current, moves, item.id, cols, rows) }
        }
        return model?.let { moved(it, item.id, x to y, span, cols to rows) }
    }

    private fun moved(
        model: LauncherModel,
        itemId: String,
        cell: Pair<Int, Int>,
        span: Pair<Int, Int>,
        grid: Pair<Int, Int>
    ): LauncherModel {
        val (cellX, cellY) = cell
        val (wx, wy) = WorkspaceGeometry.cellCenteredPosition(cellX, cellY, grid.first, grid.second, span)
        return model.copy(
            items = model.items.map {
                if (it.id != itemId) {
                    it
                } else {
                    it.copy(
                        cellX = cellX, cellY = cellY, spanX = span.first, spanY = span.second,
                        workspaceX = wx, workspaceY = wy
                    )
                }
            }
        )
    }

    // The width a tile has on a grid of [cols] columns: one too wide for it takes them all.
    fun spanOn(item: LauncherItem, cols: Int): Int =
        if (item.isCategoryTile) minOf(item.spanX, cols) else item.spanX

    // The cells to try for an item on a grid of [cols] columns, best first: its own (narrowed, spanOn), and for a
    // tile then every smaller rectangle, the largest first, so that one with no room shrinks instead of lying over
    // others.
    fun shapesOn(item: LauncherItem, cols: Int): List<Pair<Int, Int>> {
        val own = spanOn(item, cols) to item.spanY
        if (!item.isCategoryTile) return listOf(own)
        return (own.first downTo 1).flatMap { w -> (own.second downTo 1).map { h -> w to h } }
            .sortedByDescending { (w, h) -> w * h }
    }

    // A tile of the category, not yet in a place, with the layout the drawer's tile of it has ([options] is the
    // drawer's preference). The default is not written, so that a thin tile still has no large icons.
    fun tile(itemId: String, categoryId: String, label: String, options: String = ""): LauncherItem = LauncherItem(
        id = itemId,
        itemType = ItemType.FOLDER,
        container = ContainerType.WORKSPACE,
        spanX = SPAN,
        spanY = SPAN,
        label = label,
        categoryId = categoryId,
        tileLarge = CategoryOptionsStore.decode(options)[categoryId]?.large
            ?.takeIf { it != CategoryOptions.LARGE_DEFAULT }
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
