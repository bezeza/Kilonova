package com.supernova.launcher.fork.categories

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherRepository
import com.supernova.launcher.data.NestedFolders
import com.supernova.launcher.data.WorkspaceGeometry
import com.supernova.launcher.data.isLargeIcon
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTilesTest {

    private fun app(id: String, x: Int = 0, y: Int = 0, page: Int = 0) =
        LauncherItem(id = id, itemType = ItemType.APP, page = page, cellX = x, cellY = y)

    private fun tile(id: String = "t", category: String = "work") = LauncherItem(
        id = id, itemType = ItemType.FOLDER, spanX = 2, spanY = 2, categoryId = category
    )

    private fun add(model: LauncherModel, page: Int = 0, cols: Int = 4, rows: Int = 4) =
        HomeTiles.added(model, HomeTiles.tile("new", "work", "Work"), cols, rows, page)

    private fun LauncherModel.added() = items.single { it.id == "new" }

    @Test
    fun aTileTakesTwoByTwoOnThePageAskedFor() {
        val model = LauncherModel(items = listOf(app("a", page = 1)), pageCount = 2)
        val item = add(model, page = 1)!!.added()
        assertEquals(1, item.page)
        assertEquals(2 to 2, item.spanX to item.spanY)
        assertEquals("work", item.categoryId)
        assertTrue(item.isCategoryTile)
        assertTrue("clear of the app in the corner", item.cellX >= 1 || item.cellY >= 1)
    }

    @Test
    fun aNewTileHasTheLayoutOfTheDrawersTile() {
        val options = """{"work":{"large":6},"games":{"large":0},"mail":{"large":3}}"""
        fun large(category: String) = HomeTiles.tile("new", category, "x", options).tileLarge

        assertEquals(CategoryOptions.ONE_AND_FIVE, large("work"))
        assertEquals(0, large("games"))
        assertNull(large("mail"))
        assertNull(large("never set up"))
    }

    @Test
    fun aFullPageSendsTheTileToANewOne() {
        val full = (0 until 4).flatMap { x -> (0 until 4).map { y -> app("a$x$y", x, y) } }
        val result = add(LauncherModel(items = full))!!
        assertEquals(1, result.added().page)
        assertEquals(2, result.pageCount)
    }

    @Test
    fun noPlaceAtAllOrAGridTooSmallGivesNothing() {
        val full = (0 until LauncherRepository.MAX_PAGES).flatMap { page ->
            (0 until 2).flatMap { x -> (0 until 2).map { y -> app("a$page$x$y", x, y, page) } }
        }
        assertNull(add(LauncherModel(items = full, pageCount = LauncherRepository.MAX_PAGES), cols = 2, rows = 2))
        assertNull(add(LauncherModel(), cols = 1))
    }

    @Test
    fun anEmptyTileIsNotAnEmptyFolderToRemove() {
        val emptyFolder = LauncherItem(id = "f", itemType = ItemType.FOLDER)
        assertEquals(listOf(tile()), NestedFolders.withEmptyFoldersRemoved(listOf(tile(), emptyFolder)))
    }

    @Test
    fun nothingGoesIntoATileAndATileGoesIntoNothing() {
        val folder = LauncherItem(id = "f", itemType = ItemType.FOLDER)
        val items = listOf(tile(), folder, app("a"))
        assertFalse(NestedFolders.canHold(items, "t", app("a")))
        assertFalse(NestedFolders.canHold(items, "f", tile()))
        assertTrue(NestedFolders.canHold(items, "f", app("a")))
    }

    @Test
    fun aTileStaysOutOfTheDock() {
        val model = LauncherModel(items = listOf(tile()))
        val moved = LauncherRepository.movedToDock(model, "t", 0)
        assertEquals(ContainerType.WORKSPACE, moved.items.single().container)
    }

    @Test
    fun anItemStoredBeforeTilesReadsWithNoCategory() {
        val old = Json.decodeFromString<LauncherItem>("""{"id":"f","itemType":"FOLDER"}""")
        assertNull(old.categoryId)
        assertFalse(old.isCategoryTile)
        val kept = Json.decodeFromString<LauncherItem>(Json.encodeToString(LauncherItem.serializer(), tile()))
        assertEquals("work", kept.categoryId)
    }

    @Test
    fun aDeletedCategoryGivesItsTilesBackOnUndo() {
        val categories = DeletedCategories<LauncherItem>()
        assertTrue(categories.gone(setOf("work"), setOf("work")).isEmpty())
        assertTrue(categories.returned(setOf("work")).isEmpty())
        assertEquals(setOf("work"), categories.gone(emptySet(), setOf("work")))
        categories.keep("work", HomeTiles.of(listOf(tile(), tile("u", "play")), setOf("work")))
        assertTrue(categories.returned(emptySet()).isEmpty())
        assertTrue(categories.gone(setOf("work"), emptySet()).isEmpty())
        assertEquals(listOf(tile()), categories.returned(setOf("work")))
        assertTrue("only once", categories.returned(setOf("work")).isEmpty())
    }

    @Test
    fun orphanTilesGoAsTheLauncherStarts() {
        val items = listOf(tile(), tile("u", "gone"), app("a"), LauncherItem(id = "f", itemType = ItemType.FOLDER))
        assertEquals(setOf("work", "gone"), HomeTiles.categoriesOf(items))
        val orphans = DeletedCategories<LauncherItem>().gone(setOf("work"), HomeTiles.categoriesOf(items))
        assertEquals(listOf("u"), HomeTiles.of(items, orphans).map { it.id })
    }

    @Test
    fun afterTheStartATileOfACategoryNeverSeenWaitsForTheNextOne() {
        val categories = DeletedCategories<LauncherItem>()
        categories.gone(setOf("a"), emptySet())
        categories.returned(setOf("a"))
        assertTrue(categories.gone(setOf("a"), setOf("restored")).isEmpty())
    }

    private fun widened(vararg items: LauncherItem, cols: Int = 4, rows: Int = 4) =
        HomeTiles.resized(LauncherModel(items = items.toList()), "t", CategorySize.WIDE, cols, rows)

    private fun LauncherModel.item(id: String) = items.single { it.id == id }

    @Test
    fun aTileWidensInPlaceAndComesBack() {
        val wide = widened(tile().copy(cellX = 2))!!
        assertEquals(4 to 2, wide.item("t").let { it.spanX to it.spanY })
        assertEquals("pulled inside the grid", 0, wide.item("t").cellX)
        val back = HomeTiles.resized(wide, "t", CategorySize.NORMAL, 4, 4)!!
        assertEquals(2 to 2, back.item("t").let { it.spanX to it.spanY })
    }

    @Test
    fun aWideningTilePushesTheNeighbourAside() {
        val wide = widened(tile(), app("a", x = 3, y = 0))!!
        assertEquals(4, wide.item("t").spanX)
        assertTrue("the app is below the tile now", wide.item("a").cellY >= 2)
    }

    @Test
    fun noWideTileWithoutRoomOrColumns() {
        val below = (0 until 4).map { app("a$it", it, 2) }.toTypedArray()
        assertNull(widened(tile(), app("x", 2, 0), app("y", 2, 1), app("z", 3, 0), app("w", 3, 1), *below, rows = 3))
        assertNull(widened(tile(), cols = 3))
        assertNull(HomeTiles.resized(LauncherModel(items = listOf(app("t"))), "t", CategorySize.WIDE, 4, 4))
    }

    @Test
    fun aWideTileNarrowsOnAGridItDoesNotFit() {
        val model = widened(tile())!!
        val shown = WorkspaceGeometry.fitted(model, 3, 4).item("t")
        assertEquals(3, shown.spanX)
        assertEquals(4, WorkspaceGeometry.fitted(model, 5, 4).item("t").spanX)
    }

    @Test
    fun theFrequentTileIsNoOrphanWhileFrequentIsOn() {
        val items = listOf(tile("f", "fork:frequent"))
        val named = HomeTiles.categoriesOf(items)
        assertTrue(DeletedCategories<LauncherItem>().gone(HomeTiles.live(setOf("work"), true), named).isEmpty())
        val off = DeletedCategories<LauncherItem>().gone(HomeTiles.live(setOf("work"), false), named)
        assertEquals(listOf("f"), HomeTiles.of(items, off).map { it.id })
    }

    @Test
    fun everySizeIsReadBackFromTheCellsItTakes() {
        val model = LauncherModel(items = listOf(tile()))
        for (size in CategorySize.entries) {
            val sized = HomeTiles.resized(model, "t", size, 5, 5)!!.item("t")
            assertEquals(size, HomeTiles.sizeOf(sized))
        }
    }

    @Test
    fun onlySizesTheGridHasRoomForAreOffered() {
        assertEquals(
            setOf(CategorySize.SMALL, CategorySize.HALF, CategorySize.NORMAL),
            HomeTiles.sizesOn(3, 3).toSet()
        )
        assertEquals(CategorySize.entries.toSet(), HomeTiles.sizesOn(4, 4).toSet())
    }

    @Test
    fun aStripNarrowsToTheGridAndTheLargeCountIsKept() {
        val strip = HomeTiles.resized(LauncherModel(items = listOf(tile().copy(tileLarge = 5))), "t",
            CategorySize.STRIP, 5, 5)!!
        assertEquals(5, HomeTiles.optionsOf(strip.item("t")).large)
        assertEquals(3, WorkspaceGeometry.fitted(strip, 3, 5).item("t").spanX)
    }

    // A page of [cols] x [rows] cells, all taken by icons but the [free] ones.
    private fun icons(cols: Int, rows: Int, vararg free: Pair<Int, Int>) =
        (0 until cols).flatMap { x -> (0 until rows).map { y -> x to y } }
            .filter { it !in free }
            .map { (x, y) -> app("a$x$y", x, y) }

    private fun LauncherModel.overlapping(): List<String> {
        val cells = items.flatMap { item ->
            (item.cellX until item.cellX + item.spanX).flatMap { x ->
                (item.cellY until item.cellY + item.spanY).map { y -> Triple(item.page, x, y) to item.id }
            }
        }
        return cells.groupBy({ it.first }, { it.second }).values.filter { it.size > 1 }.flatten()
    }

    @Test
    fun aTileWithNoRoomForItsSizeShrinksRatherThanLieOverIcons() {
        // Two cells side by side are all that is left: the 2x2 tile, set on a wider grid, takes them as 2x1.
        val wide = tile().copy(cellX = 2, cellY = 2)
        val model = LauncherModel(items = icons(3, 3, 0 to 2, 1 to 2) + wide)
        val shown = WorkspaceGeometry.fitted(model, 3, 3)
        assertEquals(2 to 1, shown.item("t").let { it.spanX to it.spanY })
        assertEquals(emptyList<String>(), shown.overlapping())
        assertEquals("the stored size stays", 2, model.item("t").spanY)
    }

    @Test
    fun aMisfitTileGivesWayToTheIconsThatCannotShrink() {
        // The tile comes first in reading order and would take the cells the last icon needs.
        val wide = HomeTiles.resized(LauncherModel(items = listOf(tile())), "t", CategorySize.WIDE, 4, 4)!!.items
        val model = LauncherModel(items = wide + icons(3, 3, 0 to 0, 1 to 0, 0 to 1, 1 to 1) + app("z", 3, 3))
        val shown = WorkspaceGeometry.fitted(model, 3, 3)
        assertEquals(emptyList<String>(), shown.overlapping())
    }

    @Test
    fun aTileOnAPageWithoutASingleFreeCellStaysAsItWas() {
        val stuck = tile().copy(cellX = 3, cellY = 3)
        val model = LauncherModel(items = icons(3, 3) + stuck)
        assertEquals(stuck, WorkspaceGeometry.fitted(model, 3, 3).item("t"))
    }

    @Test
    fun aTileTakesAnyCellsTheGridHolds() {
        val model = LauncherModel(items = listOf(tile()))
        val whole = HomeTiles.resizedTo(model, "t", 3 to 6, 3, 6)!!.item("t")
        assertEquals(3 to 6, whole.spanX to whole.spanY)
        assertNull(HomeTiles.presetOf(whole))
        assertEquals(3, HomeTiles.optionsOf(whole).large)
        assertNull(HomeTiles.resizedTo(model, "t", 4 to 1, 3, 6))
        assertNull(HomeTiles.resizedTo(model, "t", 0 to 1, 3, 6))
    }

    @Test
    fun aThinTileHasNoLargeIconsUnlessAskedAndStillTakesItsCells() {
        val thin = HomeTiles.resizedTo(LauncherModel(items = listOf(tile())), "t", 1 to 3, 4, 4)!!.item("t")
        assertEquals(0, HomeTiles.optionsOf(thin).large)
        assertEquals(2, HomeTiles.optionsOf(thin.copy(tileLarge = 2)).large)
        assertTrue(thin.isLargeIcon)
        assertFalse(app("a").copy(spanY = 3).isLargeIcon)
    }

    private fun widget(id: String, x: Int, y: Int) =
        LauncherItem(id = id, itemType = ItemType.WIDGET, cellX = x, cellY = y, spanX = 2, spanY = 2)

    @Test
    fun aCornerPushesIconsAsideButStopsAtAWidget() {
        val grown = HomeTiles.resizedInPlace(LauncherModel(items = listOf(tile(), app("a", 2, 0))), "t", 3 to 2, 4, 4)!!
        assertEquals(3 to 2, grown.item("t").let { it.spanX to it.spanY })
        assertEquals("in its place", 0 to 0, grown.item("t").let { it.cellX to it.cellY })
        assertTrue("the app is out of the way", grown.item("a").cellX >= 3 || grown.item("a").cellY >= 2)
        val walled = LauncherModel(items = listOf(tile(), widget("w", 2, 0)))
        assertNull(HomeTiles.resizedInPlace(walled, "t", 3 to 2, 4, 4))
        assertNull(HomeTiles.resizedInPlace(LauncherModel(items = listOf(tile(), tile("u").copy(cellX = 2))), "t",
            3 to 2, 4, 4))
    }

    @Test
    fun anIconGoesAroundATileRatherThanPushIt() {
        val model = LauncherModel(items = listOf(tile(), app("a", 3, 3), app("b", 2, 0)))
        assertNull(WorkspaceGeometry.solveReorder(model, 0, WorkspaceGeometry.cellRect(1, 1, 1, 1), 4, 4, setOf("a")))
        val moves = WorkspaceGeometry.solveReorder(model, 0, WorkspaceGeometry.cellRect(2, 0, 1, 1), 4, 4, setOf("a"))!!
        assertTrue("the icon in the way moves", moves.any { it.itemId == "b" })
        assertTrue("the tile stays", moves.none { it.itemId == "t" })
    }

    @Test
    fun aTileOnTheMovePushesIconsButNotAWidget() {
        val icons = LauncherModel(items = listOf(tile(), app("a", 2, 2)))
        assertTrue(WorkspaceGeometry.solveReorder(icons, 0, WorkspaceGeometry.cellRect(2, 2, 2, 2), 4, 4, setOf("t"))!!
            .any { it.itemId == "a" })
        val widgets = LauncherModel(items = listOf(tile(), widget("w", 2, 2)))
        assertNull(WorkspaceGeometry.solveReorder(widgets, 0, WorkspaceGeometry.cellRect(1, 2, 2, 2), 4, 4, setOf("t")))
    }
}
