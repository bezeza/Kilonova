package com.supernova.launcher

import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
            await("All should show more than the two fixture apps") { cells().size > games.size }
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
            await("All did not return") { cells().size > games.size }
            assertEquals(allOn.button, assertToolbarAboveApps(DrawerSort.ALPHA_REVERSE).button)
            closeDrawer()

            runBlocking { prefs.set(Pref.drawerSortButtons, false) }
            openDrawer()
            selectTab(all)
            await("All did not display with sorting controls off") { cells().size > games.size }
            assertToolbarCollapsed(allOn.firstRowGap)

            selectTab(GAMES)
            await("Games must preserve the chosen order with the button off") { cellLabels() == before.reversed() }
            assertToolbarCollapsed(gamesOn.firstRowGap)

            selectTab(all)
            await("All did not return with sorting controls off") { cells().size > games.size }
            assertToolbarCollapsed(allOn.firstRowGap)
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

    private fun openDrawer() {
        context.startActivity(
            Intent(context, LauncherActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        find(res("workspacePager"))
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
        val button = find(sortButton(order)).visibleBounds
        val tabsBottom = find(res("drawerTabs")).visibleBounds.bottom
        val firstRowTop = cells().minOf { it.visibleBounds.top }
        assertTrue("The sort control must be below the tabs", tabsBottom <= button.top)
        assertTrue("The sort control must not overlap the first app row", button.bottom <= firstRowTop)
        return Geometry(button, firstRowTop - tabsBottom)
    }

    private fun assertToolbarCollapsed(enabledGap: Int) {
        assertTrue("Sort action still visible when disabled", DrawerSort.entries.none { device.hasObject(sortButton(it)) })
        val firstRowTop = cells().minOf { it.visibleBounds.top }
        val tabsBottom = find(res("drawerTabs")).visibleBounds.bottom
        assertTrue("Disabling sort should reclaim the toolbar space", firstRowTop - tabsBottom < enabledGap)
    }

    private fun cells(): List<UiObject2> = device.findObject(res("drawerRecycler"))?.children
        .orEmpty().filter { !it.contentDescription.isNullOrBlank() }
        .sortedWith(compareBy({ it.visibleBounds.top }, { it.visibleBounds.left }))

    private fun cellLabels(): List<String> = cells().mapNotNull { it.contentDescription }

    private fun sortButton(order: DrawerSort): BySelector =
        By.desc(context.getString(R.string.drawer_sort_apps_desc, context.getString(EnumLabels.of(order))))

    private fun res(name: String): BySelector = By.res(appId, name)

    private fun find(selector: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(selector), WAIT_MS)) { "Missing on screen: ${selector}" }

    private fun await(message: String, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + WAIT_MS
        do {
            device.waitForIdle()
            if (runCatching(condition).getOrDefault(false)) return
            SystemClock.sleep(POLL_MS)
        } while (SystemClock.uptimeMillis() < deadline)
        error(message)
    }

    private data class Geometry(val button: Rect, val firstRowGap: Int)

    private companion object {
        const val GAMES = "Games"
        const val TEST_COLUMNS = 4
        const val SWIPE_STEPS = 20
        const val WAIT_MS = 5_000L
        const val POLL_MS = 100L
    }
}
