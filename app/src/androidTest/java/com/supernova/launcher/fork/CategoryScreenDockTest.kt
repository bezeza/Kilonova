package com.supernova.launcher.fork

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.os.UserManager
import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.supernova.launcher.LauncherActivity
import com.supernova.launcher.R
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.data.Pref
import com.supernova.launcher.launchHome
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// The dock was gone after going home from an app started out of a category (December 2026): the category's screen
// fades the dock and put back what it had found, which in the open drawer was "unseen". Here a category's screen is
// opened in the drawer, Home is pressed, and the dock has to be there.
@RunWith(AndroidJUnit4::class)
class CategoryScreenDockTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val graph = context.appGraph
    private var styleBefore = DrawerStyle.VERTICAL_GRID

    @Before
    fun aCategoryInTheDrawer() {
        assumeTrue("presses on the home screen: emulator only", Build.HARDWARE in setOf("ranchu", "goldfish"))
        val serial = context.getSystemService(UserManager::class.java).getSerialNumberForUser(Process.myUserHandle())
        runBlocking {
            styleBefore = graph.preferences.snapshot().drawerStyle
            graph.preferences.set(Pref.drawerStyle, DrawerStyle.CATEGORIES)
            graph.preferences.updateDrawerGroups { groups ->
                groups.filter { it.id != GROUP_ID } + DrawerGroup(
                    NAME, setOf("$serial/$appId/$SETTINGS_ALIAS"), order = -1,
                    type = DrawerGroupType.FOLDER, id = GROUP_ID, keepInMain = false
                )
            }
        }
        assertTrue("the home screen didn't draw", launchHome(context, device, WAIT_MS))
        device.waitForIdle()
    }

    @After
    fun putBack() {
        runBlocking {
            graph.preferences.updateDrawerGroups { groups -> groups.filter { it.id != GROUP_ID } }
            graph.preferences.set(Pref.drawerStyle, styleBefore)
        }
    }

    @Test
    fun theDockIsBackAfterHomeFromACategory() {
        assertTrue("the dock was not there to begin with", waitFor { dockAlpha() == 1f })
        val x = device.displayWidth / 2
        device.swipe(x, device.displayHeight * 4 / 5, x, device.displayHeight / 8, SWIPE_STEPS)
        assertTrue("the drawer did not open", device.wait(Until.hasObject(By.res(appId, "drawerSheet")), WAIT_MS))
        val tile = device.wait(Until.findObject(By.text(NAME)), WAIT_MS)
        assertTrue("no category tile in the drawer", tile != null)
        tile!!.click()
        SystemClock.sleep(SETTLE_MS)
        context.startActivity(
            Intent(context, LauncherActivity::class.java).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        assertTrue("the drawer stayed", device.wait(Until.gone(By.res(appId, "drawerSheet")), WAIT_MS))
        SystemClock.sleep(SETTLE_MS)
        val alpha = dockAlpha()
        assertTrue("the dock stayed faded: alpha $alpha", alpha == 1f)
    }

    private fun dockAlpha(): Float {
        var alpha = -1f
        instrumentation.runOnMainSync {
            val activity = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED).firstOrNull() as Activity?
            alpha = activity?.findViewById<View>(R.id.dockBar)?.alpha ?: -1f
        }
        return alpha
    }

    private fun waitFor(condition: () -> Boolean): Boolean {
        val end = SystemClock.uptimeMillis() + WAIT_MS
        while (SystemClock.uptimeMillis() < end) {
            if (condition()) return true
            SystemClock.sleep(POLL_MS)
        }
        return condition()
    }

    private companion object {
        const val WAIT_MS = 15_000L
        const val SETTLE_MS = 1_500L
        const val POLL_MS = 100L
        const val SWIPE_STEPS = 20
        const val NAME = "Dock test"
        const val GROUP_ID = "category-screen-dock-test"
        const val SETTINGS_ALIAS = "com.supernova.launcher.SettingsLauncherAlias"
    }
}
