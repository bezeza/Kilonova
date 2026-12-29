package com.supernova.launcher

import android.graphics.Rect
import android.view.View
import android.widget.TextView
import androidx.core.view.descendants
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.google.android.material.tabs.TabLayout
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingsAdapter
import com.supernova.launcher.ui.settings.SettingsSearchIndex
import com.supernova.launcher.ui.settings.StylePickerSheet
import com.supernova.launcher.ui.theme.SurfaceId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

// Fork: how long a save may take on a slow emulator.
private const val SAVE_MS = 30_000L

@RunWith(AndroidJUnit4::class)
class SettingsTabsTest {
    @Test
    fun homeLabelOpacityAndResetLeaveTheBackgroundAlone() = runBlocking<Unit> {
        assumeTrue(InstrumentationRegistry.getArguments().getString("supernovaDisposable") == "true")
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val context = instrumentation.targetContext
        val store = context.appGraph.preferences
        val before = store.snapshot()
        // Fork: each tap waits for the sheet to stand still, before it and after; on a slow emulator a button
        // was pressed while the sheet still moved, and the change the test waits for never came.
        fun tap(id: String) {
            device.waitForIdle()
            requireNotNull(device.wait(Until.findObject(By.res(context.packageName, id)), 5000L)).click()
            device.waitForIdle()
        }
        // Fork: a save can take seconds on a slow emulator, so the store is no sign that a tap was lost: the
        // screen is. Tap until it shows the change.
        fun tapUntil(id: String, shown: BySelector) {
            repeat(2) {
                tap(id)
                if (device.wait(Until.hasObject(shown), 2000L)) return
            }
            tap(id)
            assertTrue(id, device.wait(Until.hasObject(shown), 5000L))
        }
        fun value() = By.res(context.packageName, "opacityValue")
        fun percentOf(color: String) =
            context.getString(R.string.opacity_percent, Math.round(color.substring(1, 3).toInt(16) * 100 / 255f))
        // Fork: a slot button can move as the sheet changes height, and the tap misses; tap until it is chosen.
        fun choose(id: String) {
            val chosen = By.res(context.packageName, id).checked(true)
            repeat(2) {
                tap(id)
                if (device.wait(Until.hasObject(chosen), 2000L)) return
            }
            tap(id)
            assertTrue(id, device.wait(Until.hasObject(chosen), 5000L))
        }
        try {
            store.set(Pref.labelColor, "#FF123456")
            ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
                lateinit var model: LauncherViewModel
                scenario.onActivity { activity ->
                    model = ViewModelProvider(activity, LauncherViewModel.Factory(activity.appGraph))[
                        LauncherViewModel::class.java
                    ]
                }
                // Fork: the sheet reads the model's settings as it opens; before they load it saw the old colour.
                withTimeout(5000L) { model.state.first { it.prefs.labelColor == "#FF123456" } }
                scenario.onActivity { StylePickerSheet.show(it, model, SurfaceId.HOME) }
                choose("slotText")
                val full = context.getString(R.string.opacity_percent, 100)
                assertTrue(device.wait(Until.hasObject(value().text(full)), 5000L))
                // Any opacity under full will do: a late tap and its repeat are two steps.
                tapUntil("opacityDown", value().text(Pattern.compile("(?!${Pattern.quote(full)}$).*")))
                device.waitForIdle()
                val percent = requireNotNull(device.findObject(value())).text
                // The last step is the one the screen shows; wait for that one to be saved.
                val stored = withTimeout(SAVE_MS) {
                    store.flow.first { it.labelColor.endsWith("123456") && percentOf(it.labelColor) == percent }
                }.labelColor
                assertTrue(stored, stored != "#FF123456")
                choose("slotSurface")
                choose("slotText")
                // Fork: wait for the sheet to redraw; a slow emulator had not shown it yet.
                assertTrue(device.wait(Until.hasObject(value().text(percent)), 5000L))
                // The sheet may still be changing height here, so this tap can miss too; twice does no harm.
                tapUntil("styleDefault", value().text(full))
                // Fork: seen once on a slow emulator: the screen reset and the store did not; say what it holds.
                val reset = withTimeoutOrNull(SAVE_MS) { store.flow.first { it.labelColor.isEmpty() } }
                    ?: throw AssertionError("the store still holds " + store.snapshot().labelColor)
                assertEquals(before.styleConfig, reset.styleConfig)
                device.pressBack()
            }
        } finally {
            store.set(Pref.labelColor, before.labelColor)
        }
    }

    @Test
    fun homeLabelColorLivesInTheHomeStyleEditor() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val context = instrumentation.targetContext
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val model = ViewModelProvider(activity, LauncherViewModel.Factory(activity.appGraph))[
                    LauncherViewModel::class.java
                ]
                val query = activity.getString(R.string.style_home_label_color)
                val hit = SettingsSearchIndex.build(activity, model).search(query, model.state.value.prefs)
                    .single { it.entry.sectionTitleRes == R.string.style_tab && it.entry.itemLabel == query }
                assertEquals(R.string.settings_section_home, hit.entry.itemTitleRes)
                requireNotNull(activity.findViewById<TabLayout>(R.id.settingsTabs).getTabAt(1)).select()
                val list = activity.findViewById<RecyclerView>(R.id.settingsRecycler)
                val rows = list.adapter as SettingsAdapter
                assertEquals(-1, rows.positionOf(R.string.style_home_label_color))
            }
            // Fork: the surfaces stand below the first screen of Style; scroll once the tab has drawn.
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val list = activity.findViewById<RecyclerView>(R.id.settingsRecycler)
                val row = (list.adapter as SettingsAdapter).positionOf(R.string.settings_section_home)
                (list.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(row, 0)
            }
            // By the row's id: the Style tab's picture above names the home screen too.
            val home = By.res(context.packageName, "settingTitle")
                .text(context.getString(R.string.settings_section_home))
            requireNotNull(device.wait(Until.findObject(home), 5000L)).click()
            val label = By.res(context.packageName, "slotText").text(context.getString(R.string.label_color))
            requireNotNull(device.wait(Until.findObject(label), 5000L)).click()
            assertTrue(device.wait(Until.hasObject(label.checked(true)), 5000L))
            assertTrue(device.hasObject(By.res(context.packageName, "opacitySeek")))
            assertFalse(device.hasObject(By.res(context.packageName, "contrastSeek")))
            device.pressBack()
        }
    }

    @Test
    fun tabLabelsFitAboveTheIndicator() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val tabs = activity.findViewById<TabLayout>(R.id.settingsTabs)
                val labels = tabs.descendants.filterIsInstance<TextView>().filter { it.isShown }.toList()
                assertEquals(2, labels.size)
                for (label in labels) {
                    val available = label.height - label.compoundPaddingTop - label.compoundPaddingBottom
                    assertTrue("Clipped tab: ${label.text}", label.layout.height <= available)
                }
            }
        }
    }

    @Test
    fun scrollingHidesOnlyTheTabsAndScrollingBackRevealsThem() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val list = By.res(instrumentation.targetContext.packageName, "settingsRecycler")
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            for (tab in 0..1) {
                scenario.onActivity { activity ->
                    val tabs = activity.findViewById<TabLayout>(R.id.settingsTabs)
                    requireNotNull(tabs.getTabAt(tab)).select()
                }
                val bounds = requireNotNull(device.wait(Until.findObject(list), 5000L)).visibleBounds
                val x = bounds.centerX()
                val top = bounds.top + bounds.height() / 4
                val bottom = bounds.bottom - bounds.height() / 4
                assertTrue(device.swipe(x, bottom, x, top, 35))
                device.waitForIdle()
                scenario.onActivity { activity ->
                    val tabs = activity.findViewById<View>(R.id.settingsTabs)
                    val search = activity.findViewById<View>(R.id.rootSearch)
                    val viewport = Rect()
                    assertTrue(activity.findViewById<View>(R.id.settingsCoordinator).getGlobalVisibleRect(viewport))
                    val visible = Rect()
                    assertFalse(tabs.getGlobalVisibleRect(visible))
                    assertTrue(search.getGlobalVisibleRect(visible))
                    assertEquals(search.height, visible.height())
                    // The Style tab's picture stays pinned above the search.
                    val picture = Rect()
                    val pinned = activity.findViewById<View>(R.id.previewFrame)
                    val top = if (pinned.isShown && pinned.getGlobalVisibleRect(picture)) picture.bottom else viewport.top
                    assertEquals(top, visible.top)
                }
                assertTrue(device.swipe(x, top, x, bottom, 35))
                device.waitForIdle()
                scenario.onActivity { activity ->
                    assertTrue(activity.findViewById<View>(R.id.settingsTabs).getGlobalVisibleRect(Rect()))
                }
            }
        }
    }

    @Test
    fun swipingAcrossRowsSwitchesTabsInBothDirections() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val context = instrumentation.targetContext
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            val list = device.wait(Until.findObject(By.res(context.packageName, "settingsRecycler")), 5000L)
            val bounds: Rect = requireNotNull(list).visibleBounds
            val start = bounds.left + bounds.width() / 5
            val end = bounds.right - bounds.width() / 5
            val y = bounds.centerY()
            assertTrue(device.swipe(end, y, start, y, 30))
            assertTrue(device.wait(Until.hasObject(By.text(context.getString(R.string.color_palette))), 5000L))
            scenario.onActivity { activity ->
                assertEquals(1, activity.findViewById<TabLayout>(R.id.settingsTabs).selectedTabPosition)
            }
            assertTrue(device.swipe(start, y, end, y, 30))
            assertTrue(device.wait(Until.hasObject(By.text(context.getString(R.string.default_launcher))), 5000L))
            scenario.onActivity { activity ->
                assertEquals(0, activity.findViewById<TabLayout>(R.id.settingsTabs).selectedTabPosition)
            }
        }
    }

    @Test
    fun stylesOpensFromTheHeaderAndSurvivesRecreation() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val tabs = activity.findViewById<TabLayout>(R.id.settingsTabs)
                val rows = activity.findViewById<RecyclerView>(R.id.settingsRecycler).adapter as SettingsAdapter
                assertTrue(tabs.bottom <= activity.findViewById<View>(R.id.rootSearch).top)
                assertTrue(rows.positionOf(R.string.settings_section_icons) >= 0)
                assertEquals(-1, rows.positionOf(R.string.style_tab))
                requireNotNull(tabs.getTabAt(1)).select()
                assertTrue(rows.positionOf(R.string.color_palette) >= 0)
            }
            scenario.recreate()
            scenario.onActivity { activity ->
                val tabs = activity.findViewById<TabLayout>(R.id.settingsTabs)
                val rows = activity.findViewById<RecyclerView>(R.id.settingsRecycler).adapter as SettingsAdapter
                assertEquals(1, tabs.selectedTabPosition)
                assertTrue(rows.positionOf(R.string.color_palette) >= 0)
                requireNotNull(tabs.getTabAt(0)).select()
                assertTrue(rows.positionOf(R.string.default_launcher) >= 0)
            }
        }
    }
}
