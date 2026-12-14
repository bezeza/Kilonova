package com.supernova.launcher.fork

import android.app.Activity
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.os.UserManager
import android.view.View
import android.view.ViewGroup
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.google.android.material.tabs.TabLayout
import com.supernova.launcher.R
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.launchHome
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.DrawerTabBar
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

// Temporary, ci/drawer-tabs-shots only: the All tab's top row and a tab's first row, with Rows 6 and on Auto,
// light and dark. Logs where each first icon starts on screen and saves screenshots.
@RunWith(AndroidJUnit4::class)
class DrawerTabsHeightShots {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val graph = context.appGraph
    private val tag = InstrumentationRegistry.getArguments().getString("shotTag") ?: "uk"
    private lateinit var before: LauncherPrefs

    @Before
    fun setUp() {
        assumeTrue("emulator only", Build.HARDWARE in setOf("ranchu", "goldfish"))
        runBlocking { before = graph.preferences.snapshot() }
    }

    @After
    fun putBack() {
        device.executeShellCommand("cmd uimode night no")
        runBlocking {
            graph.preferences.updateDrawerGroups { groups -> groups.filter { it.id != GROUP_ID } }
            graph.preferences.set(Pref.drawerStyle, before.drawerStyle)
            graph.preferences.set(Pref.drawerColumns, before.drawerColumns)
            graph.preferences.set(Pref.drawerRows, before.drawerRows)
            graph.preferences.set(Pref.drawerTabBar, before.drawerTabBar)
            graph.preferences.set(Pref.drawerFrequentRow, before.drawerFrequentRow)
            graph.preferences.set(Pref.drawerSortButtons, before.drawerSortButtons)
        }
    }

    @Test
    fun firstRowsStartAtOneHeight() {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val serial = context.getSystemService(UserManager::class.java).getSerialNumberForUser(Process.myUserHandle())
        val keys = launcherApps.getActivityList(null, Process.myUserHandle())
            .filter { it.componentName.packageName != appId }
            .map { "$serial/${it.componentName.packageName}/${it.componentName.className}" }
            .sorted()
        assumeTrue("needs apps", keys.size >= 4)
        runBlocking {
            graph.preferences.set(Pref.drawerStyle, DrawerStyle.VERTICAL_GRID)
            graph.preferences.set(Pref.drawerColumns, 5)
            graph.preferences.set(Pref.drawerTabBar, DrawerTabBar.TOP)
            graph.preferences.set(Pref.drawerFrequentRow, true)
            graph.preferences.set(Pref.drawerSortButtons, false)
            keys.take(3).forEach { graph.preferences.recordLaunch(it) }
            graph.preferences.updateDrawerGroups { groups ->
                groups.filter { it.id != GROUP_ID } + DrawerGroup(
                    GROUP_NAME, keys.takeLast(minOf(keys.size, 10)).toSet(), order = groups.size,
                    type = DrawerGroupType.TAB, id = GROUP_ID, keepInMain = true
                )
            }
        }
        // The first run only records the launches: the top row reads them from the next start on.
        // The first start also sets the first-run defaults over these, so the warm-up starts the home screen once.
        if (tag == "warm") {
            launchHome(context, device, WAIT_MS)
            SystemClock.sleep(SETTLE_MS)
            return
        }
        val report = StringBuilder()
        var worst = 0
        for (rows in listOf(6, 0)) {
            for (night in listOf(false, true)) {
                if (tag != "uk" && night) continue
                device.executeShellCommand("cmd uimode night ${if (night) "yes" else "no"}")
                runBlocking { graph.preferences.set(Pref.drawerRows, rows) }
                SystemClock.sleep(SETTLE_MS)
                assertTrue("home didn't draw", launchHome(context, device, WAIT_MS))
                closeDrawer()
                val w = device.displayWidth
                val h = device.displayHeight
                device.swipe(w / 2, h * 4 / 5, w / 2, h / 8, SWIPE_STEPS)
                assertTrue("drawer didn't open", device.wait(Until.hasObject(By.res(appId, "drawerSheet")), WAIT_MS))
                val name = "$tag-rows$rows-${if (night) "dark" else "light"}"
                selectTab(0)
                val all = waitForTop { topRowIconTop() }
                shot("$name-1-all")
                selectTab(-1)
                val other = waitForTop { gridIconTop() }
                shot("$name-2-tab")
                val line = "$name: all top row icon y=$all, tab first icon y=$other, diff=${other - all}"
                android.util.Log.i(LOG, line)
                report.appendLine(line)
                if (all > 0 && other > 0) worst = maxOf(worst, abs(other - all))
                closeDrawer()
            }
        }
        assertTrue(report.toString(), worst <= TOLERANCE_PX)
    }

    private fun closeDrawer() {
        if (device.hasObject(By.res(appId, "drawerSheet"))) {
            device.pressBack()
            device.wait(Until.gone(By.res(appId, "drawerSheet")), WAIT_MS)
        }
        device.waitForIdle()
    }

    // index -1: the test's own tab.
    private fun selectTab(index: Int) {
        instrumentation.runOnMainSync {
            val tabs = activity()?.findViewById<TabLayout>(R.id.drawerTabs) ?: return@runOnMainSync
            val tab = if (index >= 0) {
                tabs.getTabAt(index)
            } else {
                (0 until tabs.tabCount).mapNotNull { tabs.getTabAt(it) }
                    .firstOrNull { it.text?.toString()?.contains(GROUP_NAME) == true || it.contentDescription?.toString()?.contains(GROUP_NAME) == true }
                    ?: tabs.getTabAt(tabs.tabCount - 1)
            }
            // A tap on the tab that shows opens its menu.
            if (tab != null && !tab.isSelected) tab.select()
        }
        SystemClock.sleep(SETTLE_MS)
        device.waitForIdle()
    }

    private fun waitForTop(read: () -> Int): Int {
        var last = -1
        val end = SystemClock.uptimeMillis() + WAIT_MS
        while (SystemClock.uptimeMillis() < end) {
            val now = read()
            if (now > 0 && now == last) return now
            last = now
            SystemClock.sleep(POLL_MS)
        }
        return last
    }

    private fun topRowIconTop(): Int = onMain { activity ->
        val row = activity.findViewById<View>(R.id.drawerFrequentRow) ?: return@onMain -1
        iconTops(row).minOrNull() ?: -1
    }

    private fun gridIconTop(): Int = onMain { activity ->
        val recycler = activity.findViewById<View>(R.id.drawerRecycler) ?: return@onMain -1
        iconTops(recycler).minOrNull() ?: -1
    }

    private fun iconTops(root: View): List<Int> = descendants(root)
        .filter { it.id == R.id.appIcon && it.isShown && it.height > 0 }
        .map { view -> IntArray(2).also { view.getLocationOnScreen(it) }[1] }

    private fun onMain(read: (Activity) -> Int): Int {
        var result = -1
        instrumentation.runOnMainSync { activity()?.let { result = read(it) } }
        return result
    }

    private fun activity(): Activity? = ActivityLifecycleMonitorRegistry.getInstance()
        .getActivitiesInStage(Stage.RESUMED).firstOrNull()

    private fun descendants(view: View): List<View> {
        val all = mutableListOf(view)
        if (view is ViewGroup) (0 until view.childCount).forEach { all += descendants(view.getChildAt(it)) }
        return all
    }

    private fun shot(name: String) {
        device.executeShellCommand("mkdir -p /data/local/tmp/kilonova-shots")
        device.executeShellCommand("screencap -p /data/local/tmp/kilonova-shots/$name.png")
    }

    private companion object {
        const val WAIT_MS = 15_000L
        const val SETTLE_MS = 1_200L
        const val POLL_MS = 200L
        const val SWIPE_STEPS = 20
        const val TOLERANCE_PX = 2
        const val LOG = "TabsHeight"
        const val GROUP_ID = "drawer-tabs-height-test"
        const val GROUP_NAME = "Ігри"
    }
}
