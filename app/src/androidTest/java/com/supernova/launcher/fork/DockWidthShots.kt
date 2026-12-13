package com.supernova.launcher.fork

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.Pref
import com.supernova.launcher.launchHome
import com.supernova.launcher.ui.DockBgStyle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Temporary, on a CI branch only: pictures of the dock on a 1920x1080 screen
// (a TV box's), with "spread evenly" off and on, for PR #225. Not for main.
@RunWith(AndroidJUnit4::class)
class DockWidthShots {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext

    @Test
    fun shootTheDock() {
        val graph = context.appGraph
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = context.packageManager.queryIntentActivities(launcher, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .sortedBy { it.loadLabel(context.packageManager).toString() }
            .take(DOCK_APPS)
        val dock = apps.mapIndexed { i, app ->
            LauncherItem(
                id = "shot-dock-$i",
                itemType = ItemType.APP,
                container = ContainerType.DOCK,
                rank = i,
                label = app.loadLabel(context.packageManager).toString(),
                packageName = app.activityInfo.packageName,
                className = app.activityInfo.name
            )
        }
        runBlocking {
            graph.repository.replantDefaultLayout(dock)
            graph.preferences.set(Pref.homeOrientation, "LANDSCAPE")
            graph.preferences.set(Pref.dockBgOpacity, BG_OPACITY)
        }
        device.executeShellCommand("mkdir -p $DIR")
        val report = StringBuilder()
        report.append("display ${device.displayWidth}x${device.displayHeight}, ")
            .append("sw ${context.resources.configuration.smallestScreenWidthDp}dp, dock apps ${dock.size}\n")
        // Without a background, and with one kept off the edges: the two
        // looks where the dock had its own width (a full-bleed slab never did).
        val looks = listOf(
            "nobg" to (DockBgStyle.NONE to false),
            "bg-margins" to (DockBgStyle.ROUNDED to true)
        )
        for ((name, look) in looks) {
            for (spread in listOf(false, true)) {
                runBlocking {
                    graph.preferences.set(Pref.dockBgStyle, look.first)
                    graph.preferences.set(Pref.dockBgPadding, look.second)
                    graph.preferences.set(Pref.dockSpread, spread)
                }
                assertTrue("the home screen didn't draw", launchHome(context, device, WAIT_MS))
                Thread.sleep(SETTLE_MS)
                device.waitForIdle()
                val bounds = device.findObject(By.res(context.packageName, "dockBar"))?.visibleBounds
                report.append("$name spread=$spread dockBar=$bounds width=${bounds?.width()}\n")
                device.executeShellCommand("screencap -p $DIR/$name-spread-$spread.png")
            }
        }
        android.util.Log.i("DockWidthShots", report.toString())
    }

    private companion object {
        const val DIR = "/data/local/tmp/kilonova-shots"
        const val DOCK_APPS = 5
        const val BG_OPACITY = 0.6f
        const val WAIT_MS = 20_000L
        const val SETTLE_MS = 3_000L
    }
}
