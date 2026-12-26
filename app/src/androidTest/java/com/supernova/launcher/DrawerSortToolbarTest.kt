package com.supernova.launcher

import android.graphics.Rect
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.tabs.DrawerTabLabels
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.settings.EnumLabels
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DrawerSortToolbarTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val graph = context.appGraph
    private val prefs = graph.preferences

    @Test
    fun sortToolbarStaysAboveAppsAcrossAllAndGamesAndCollapsesWhenDisabled() {
        // This test deliberately changes settings. The disposable runner also checks emulator hardware.
        assumeTrue(InstrumentationRegistry.getArguments().getString("supernovaDisposable") == "true")
        finishFirstRun(context)
        // Starting the debug launcher seeds its first-run Categories style.
        // Launch before configuring the fixture so that seed cannot overwrite the grid under test.
        val home = launchHome(context, device, WAIT_MS)
        assertTrue("Could not open launcher: ${if (home) "" else describeScreen(device)}", home)
        instrumentation.waitForIdleSync()
        val original = runBlocking { prefs.snapshot() }
        val all = DrawerTabLabels.all(context, original)
        val apps = graph.catalog.listLaunchableApps()
            .filter { !it.work && !it.privateSpace && it.label.isNotBlank() }
            .distinctBy { it.label }
        assertTrue("The emulator needs at least three launchable apps", apps.size >= 3)
        val games = apps.take(2)
        val gameLabels = games.map { it.label }.toSet()
        val fixture = DrawerGroup(
            name = GAMES,
            members = games.map { "${it.userSerial}/${it.packageName}/${it.className}" }.toSet(),
            keepInMain = true,
            id = "test-drawer-sort-games"
        )

        try {
            runBlocking {
                prefs.updateDrawerGroups { listOf(fixture) }
                prefs.set(Pref.drawerTabBar, DrawerTabBar.TOP)
                prefs.set(Pref.drawerHideAllTab, false)
                prefs.set(Pref.drawerDefaultTab, "")
                prefs.set(Pref.drawerStyle, DrawerStyle.VERTICAL_GRID)
                prefs.set(Pref.drawerColumns, TEST_COLUMNS)
                prefs.set(Pref.drawerAutoKeyboard, false)
                prefs.set(Pref.drawerFrequentRow, false)
                prefs.set(Pref.drawerSort, DrawerSort.ALPHA)
                prefs.set(Pref.drawerSortButtons, true)
            }
            openDrawer()
            selectTab(all)
            await("All did not render any app cells") { cells().isNotEmpty() }
            val allOn = assertToolbarAboveApps(DrawerSort.ALPHA)

            selectTab(GAMES)
            await("Games should show exactly the fixture apps") { cellLabels().toSet() == gameLabels }
            val gamesOn = assertToolbarAboveApps(DrawerSort.ALPHA)
            assertEquals("The toolbar moved between All and Games", allOn.button, gamesOn.button)

            val before = cellLabels()
            find(sortButton(DrawerSort.ALPHA)).click()
            find(By.text(context.getString(EnumLabels.of(DrawerSort.ALPHA_REVERSE)))).click()
            await("Choosing reverse alphabetical sort must reverse the Games cells") {
                cellLabels() == before.reversed()
            }
            assertToolbarAboveApps(DrawerSort.ALPHA_REVERSE)

            selectTab(all)
            await("All did not return") { cells().isNotEmpty() }
            assertEquals(allOn.button, assertToolbarAboveApps(DrawerSort.ALPHA_REVERSE).button)
            closeDrawer()

            runBlocking { prefs.set(Pref.drawerSortButtons, false) }
            openDrawer()
            selectTab(all)
            await("All did not display with sorting controls off") { cells().isNotEmpty() }
            assertToolbarCollapsed(allOn.firstRowGap)

            selectTab(GAMES)
            await("Games must preserve the chosen order with the button off") { cellLabels() == before.reversed() }
            assertToolbarCollapsed(gamesOn.firstRowGap)

            selectTab(all)
            await("All did not return with sorting controls off") { cells().isNotEmpty() }
            assertToolbarCollapsed(allOn.firstRowGap)
            if (InstrumentationRegistry.getArguments().getString("drawerScreenshots") == "true") {
                captureBottomTabs(all, before.reversed())
            }
        } finally {
            if (device.hasObject(res("drawerSheet"))) device.pressBack()
            runBlocking {
                prefs.updateDrawerGroups { original.drawerGroups.mapNotNull(DrawerGroup::decode) }
                prefs.set(Pref.drawerTabBar, original.drawerTabBar)
                prefs.set(Pref.drawerHideAllTab, original.drawerHideAllTab)
                prefs.set(Pref.drawerDefaultTab, original.drawerDefaultTab)
                prefs.set(Pref.drawerStyle, original.drawerStyle)
                prefs.set(Pref.drawerColumns, original.drawerColumns)
                prefs.set(Pref.drawerAutoKeyboard, original.drawerAutoKeyboard)
                prefs.set(Pref.drawerFrequentRow, original.drawerFrequentRow)
                prefs.set(Pref.drawerSort, original.drawerSort)
                prefs.set(Pref.drawerSortButtons, original.drawerSortButtons)
            }
        }
    }

    private fun captureBottomTabs(all: String, games: List<String>) {
        closeDrawer()
        runBlocking {
            prefs.set(Pref.drawerTabBar, DrawerTabBar.BOTTOM)
            prefs.set(Pref.drawerSortButtons, true)
        }
        openDrawer()
        selectTab(all)
        await("The All tab must show icons above the bottom tabs") {
            val tabs = device.findObject(res("drawerTabs"))?.visibleBounds ?: return@await false
            val rows = cells()
            rows.isNotEmpty() && rows.first().bounds.bottom <= tabs.top
        }
        captureWithSort("all-sort-on")

        selectTab(GAMES)
        await("Games must preserve the chosen sort order with bottom tabs") { cellLabels() == games }
        captureWithSort("games-sort-on")
        closeDrawer()

        runBlocking { prefs.set(Pref.drawerSortButtons, false) }
        openDrawer()
        selectTab(GAMES)
        await("Games should keep its order after hiding the control") {
            cellLabels() == games && DrawerSort.entries.none { device.hasObject(sortButton(it)) }
        }
        saveScreenshot("games-sort-off")
    }

    private fun captureWithSort(name: String) {
        val button = find(sortButton(DrawerSort.ALPHA_REVERSE)).visibleBounds
        val firstRowTop = cells().minOf { it.bounds.top }
        assertTrue("The sort control must not overlap the first app row", button.bottom <= firstRowTop)
        saveScreenshot(name)
    }

    private fun saveScreenshot(name: String) {
        // Save through the emulator shell, outside the app that Gradle uninstalls.
        val output = "/data/local/tmp/drawer-$name.png"
        device.executeShellCommand("screencap -p $output")
        val bytes = device.executeShellCommand("wc -c $output")
            .trim().substringBefore(' ').toLongOrNull()
        check(bytes != null && bytes > 0) { "Could not capture $output" }
    }

    private fun openDrawer() {
        // Leave an already visible drawer alone. Otherwise reuse the same
        // launch and first-run recovery as the other emulator UI tests.
        if (!device.hasObject(res("drawerSheet")) && !device.hasObject(res("workspacePager"))) {
            val home = launchHome(context, device, WAIT_MS)
            assertTrue("Could not open launcher: ${if (home) "" else describeScreen(device)}", home)
        }
        if (!device.hasObject(res("drawerSheet"))) {
            val width = device.displayWidth
            val height = device.displayHeight
            device.swipe(width / 2, height * 4 / 5, width / 2, height / 8, SWIPE_STEPS)
        }
        find(res("drawerSheet"))
        device.waitForIdle()
    }

    private fun closeDrawer() {
        device.pressBack()
        assertTrue("The drawer did not close", device.wait(Until.gone(res("drawerSheet")), WAIT_MS))
    }

    private fun selectTab(label: String) {
        val tab = By.desc(label)
        if (!device.hasObject(By.desc(label).selected(true))) find(tab).click()
        find(By.desc(label).selected(true))
        device.waitForIdle()
    }

    private fun assertToolbarAboveApps(order: DrawerSort): Geometry {
        // The bar narrows on the layout pass after the button moves in.
        await("The tab bar did not stop short of the sort button") {
            val bar = device.findObject(res("drawerTabs"))?.visibleBounds
            val control = device.findObject(sortButton(order))?.visibleBounds
            bar != null && control != null && bar.right <= control.left + 1
        }
        val button = find(sortButton(order)).visibleBounds
        val tabs = find(res("drawerTabs")).visibleBounds
        val firstRowTop = cells().minOf { it.bounds.top }
        assertTrue("The sort control must sit at the end of the tab bar: tabs $tabs, button $button", tabs.right <= button.left + 1)
        assertTrue("The sort control must be level with the tabs: tabs $tabs, button $button", button.centerY() in tabs.top..tabs.bottom)
        assertTrue("The sort control must not overlap the first app row", button.bottom <= firstRowTop)
        return Geometry(button, firstRowTop - tabs.bottom)
    }

    // The strip folds away with an animation, and with animations on (the pre-release check runs
    // them) a slow Android 9 emulator read the rows before it had gone: wait for it to settle.
    private fun assertToolbarCollapsed(enabledGap: Int) {
        await("Sort action still visible when disabled") {
            DrawerSort.entries.none { device.hasObject(sortButton(it)) }
        }
        var gap = Int.MAX_VALUE
        val settled = runCatching {
            await("rows settle") {
                val firstRowTop = cells().minOfOrNull { it.bounds.top }
                val tabsBottom = device.findObject(res("drawerTabs"))?.visibleBounds?.bottom
                if (firstRowTop != null && tabsBottom != null) gap = firstRowTop - tabsBottom
                gap <= enabledGap
            }
        }.isSuccess
        assertTrue("Disabling sort must not leave a row behind: gap $gap, with the strip $enabledGap", settled)
    }

    // RecyclerView's accessibility tree can omit cells on a headless emulator.
    // Read the attached, drawn views directly; keep every interaction through UiAutomator.
    private fun cells(): List<Cell> {
        var cells = emptyList<Cell>()
        instrumentation.runOnMainSync {
            val home = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>()
                .firstOrNull() ?: return@runOnMainSync
            val recycler = home.findViewById<RecyclerView>(R.id.drawerRecycler) ?: return@runOnMainSync
            val screen = IntArray(2).also(recycler::getLocationOnScreen)
            val window = IntArray(2).also(recycler::getLocationInWindow)
            cells = (0 until recycler.childCount).mapNotNull { index ->
                val child = recycler.getChildAt(index)
                val label = child.contentDescription?.toString()?.takeIf { it.isNotBlank() }
                    ?: child.findViewById<TextView>(R.id.appLabel)?.text?.toString()?.takeIf { it.isNotBlank() }
                val bounds = Rect()
                if (label != null && child.isShown && child.getGlobalVisibleRect(bounds)) {
                    bounds.offset(screen[0] - window[0], screen[1] - window[1])
                    Cell(label, bounds)
                } else {
                    null
                }
            }.sortedWith(compareBy({ it.bounds.top }, { it.bounds.left }))
        }
        return cells
    }

    private fun cellLabels(): List<String> = cells().map { it.label }

    private fun sortButton(order: DrawerSort): BySelector =
        By.desc(context.getString(R.string.drawer_sort_apps_desc, context.getString(EnumLabels.of(order))))

    private fun res(name: String): BySelector = By.res(appId, name)

    private fun find(selector: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(selector), WAIT_MS)) { "Missing on screen: ${selector}" }

    private fun await(message: String, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + WAIT_MS
        do {
            device.waitForIdle()
            if (condition()) return
            SystemClock.sleep(POLL_MS)
        } while (SystemClock.uptimeMillis() < deadline)
        error("$message; visible drawer cells: ${cellLabels()}; ${drawerState()}")
    }

    private fun drawerState(): String {
        var state = "no resumed LauncherActivity"
        instrumentation.runOnMainSync {
            val home = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>()
                .firstOrNull() ?: return@runOnMainSync
            val sheet = home.findViewById<ViewGroup>(R.id.drawerSheet)
            val recycler = home.findViewById<RecyclerView>(R.id.drawerRecycler)
            val pager = home.findViewById<View>(R.id.drawerPager)
            fun summary(view: View): String {
                val bounds = Rect()
                val visible = view.getGlobalVisibleRect(bounds)
                return "${view.javaClass.simpleName} ${view.width}x${view.height} " +
                    "visibility=${view.visibility} shown=${view.isShown} global=$visible:$bounds"
            }
            val rows = recycler?.let { list ->
                (0 until list.childCount).take(6).joinToString { index ->
                    val child = list.getChildAt(index)
                    "${summary(child)} desc=${child.contentDescription} " +
                        "label=${child.findViewById<TextView>(R.id.appLabel)?.text}"
                }
            }
            val layout = sheet?.let { view ->
                (0 until view.childCount).joinToString { summary(view.getChildAt(it)) }
            }
            state = "sheet=${sheet?.let(::summary)}; children=[$layout]; " +
                "list=${recycler?.let(::summary)} items=${recycler?.adapter?.itemCount} " +
                "attached=${recycler?.childCount} rows=[$rows]; pager=${pager?.let(::summary)}"
        }
        return state
    }

    private data class Cell(val label: String, val bounds: Rect)

    private data class Geometry(val button: Rect, val firstRowGap: Int)

    private companion object {
        const val GAMES = "Games"
        const val TEST_COLUMNS = 4
        const val SWIPE_STEPS = 20
        const val WAIT_MS = 10_000L
        const val POLL_MS = 100L
    }
}
