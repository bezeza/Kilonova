package com.supernova.launcher

import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.ParcelFileDescriptor
import android.provider.Settings
import androidx.core.view.WindowInsetsControllerCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fixture.ConfigurableWidget
import com.supernova.launcher.ui.DesktopSearchBarConfig
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.StatusBarIcons
import com.supernova.launcher.ui.WidgetController
import com.supernova.launcher.widget.SupernovaWidgetHost
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class LauncherSystemTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)
    private val workspace = By.res(context.packageName, "workspacePager")

    @Before
    fun onDisposableEmulator() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("supernovaDisposable") == "true")
        // Fork: run first, these found the first-run wizard, or the stock
        // launcher's "isn't responding" dialog, where the home screen should be.
        finishFirstRun(context)
        hideErrorDialogs(device)
    }

    @Test
    fun homeButtonReturnsFromAnotherApp() {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val previous = context.packageManager.resolveActivity(home, 0)?.activityInfo?.let {
            ComponentName(it.packageName, it.name).flattenToString()
        }
        val launcher = ComponentName(context, LauncherActivity::class.java).flattenToString()
        try {
            assertTrue(shell("cmd package set-home-activity $launcher").contains("Success"))
            assertShown(openSettings())
            device.pressHome()
            assertShown(device.wait(Until.hasObject(workspace), WAIT_MS) || pressHomeAgain())
        } finally {
            if (previous != null && previous != launcher) shell("cmd package set-home-activity $previous")
        }
    }

    // Fork: a new home app restarts the stock one (and the Google app's window
    // with it); Settings opened meanwhile came up, yet UiAutomator didn't see
    // its window in ten seconds (CI, 2026-12-12). Settle first, then once more.
    private fun openSettings(): Boolean {
        val settings = By.pkg("com.android.settings")
        repeat(SETTINGS_TRIES) {
            device.waitForIdle()
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            if (device.wait(Until.hasObject(settings), WAIT_MS)) return true
            dismissNotResponding(device)
        }
        return false
    }

    // Fork: what was on screen goes into the failure, read after the wait.
    private fun assertShown(shown: Boolean) {
        assertTrue(if (shown) "" else describeScreen(device), shown)
    }

    // Fork: once more past a dialog that covered the home screen.
    private fun pressHomeAgain(): Boolean {
        dismissNotResponding(device)
        device.pressHome()
        return device.wait(Until.hasObject(workspace), WAIT_MS)
    }

    @Test
    fun automaticStatusIconsFollowWallpaperChanges() = runBlocking {
        val store = context.appGraph.preferences
        val before = store.snapshot()
        val wallpaper = WallpaperManager.getInstance(context)
        val image = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        try {
            store.set(Pref.darkStatusIcons, StatusBarIcons.WALLPAPER)
            store.set(Pref.showScrims, false)
            store.set(Pref.transparentStatus, true)
            store.set(Pref.hideStatusBar, false)
            context.startActivity(Intent(context, LauncherActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            assertTrue(device.wait(Until.hasObject(workspace), WAIT_MS))
            for (color in listOf(Color.WHITE, Color.BLACK)) {
                image.eraseColor(color)
                wallpaper.setBitmap(image, null, false, WallpaperManager.FLAG_SYSTEM)
                withTimeout(WAIT_MS) {
                    var darkIcons: Boolean? = null
                    while (darkIcons != (color == Color.WHITE)) {
                        delay(100)
                        val launcher = resumedLauncher()
                        instrumentation.runOnMainSync {
                            val window = launcher.window
                            darkIcons = WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars
                        }
                    }
                }
            }
        } finally {
            image.recycle()
            store.set(Pref.showScrims, before.showScrims)
            store.set(Pref.hideStatusBar, before.hideStatusBar)
            store.set(Pref.transparentStatus, before.transparentStatus)
            store.set(Pref.darkStatusIcons, before.darkStatusIcons)
        }
    }

    @Test
    fun widgetConfigurationResultSurvivesLauncherRecreation() = runBlocking {
        val store = context.appGraph.preferences
        val before = store.snapshot()
        val host = SupernovaWidgetHost(context, SupernovaWidgetHost.HOST_ID)
        val originalIds = host.appWidgetIds.toSet()
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(instrumentation.context.packageName, ConfigurableWidget::class.java.name)
        val info = manager.installedProviders.single { it.provider == provider }
        // Fork: Android 9's button shows its text in capitals, so the match ignores case.
        val finish = By.text(Pattern.compile("Finish widget configuration", Pattern.CASE_INSENSITIVE))
        shell("appwidget grantbind --package ${context.packageName} --user 0")
        try {
            val bar = DesktopSearchBarConfig(placement = "TOP")
            store.set(Pref.searchBarConfig, SearchBarConfig(bar).encode())
            assertShown(launchHome(context, device, WAIT_MS)) // Fork
            val original = resumedLauncher()
            instrumentation.runOnMainSync { original.widgets.bind(info, WidgetController.Target.SearchBar) }
            val done = checkNotNull(device.wait(Until.findObject(finish), WAIT_MS)) {
                "widget setup did not open: ${describeScreen(device)}" // Fork: what was there instead
            }
            instrumentation.runOnMainSync { original.recreate() }
            done.click()
            assertShown(device.wait(Until.hasObject(workspace), WAIT_MS))
            val replacement = resumedLauncher()
            assertNotSame(original, replacement)
            withTimeout(WAIT_MS) {
                while (store.snapshot().searchBarWidgetProvider != provider.flattenToString()) delay(50)
            }
            val saved = store.snapshot().searchBarWidgetId
            assertTrue(saved !in originalIds && manager.getAppWidgetInfo(saved)?.provider == provider)
            withTimeout(WAIT_MS) {
                while (manager.getAppWidgetOptions(saved).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) !in 1..56) {
                    delay(50)
                }
            }
        } finally {
            store.set(Pref.searchBarConfig, before.searchBarConfig)
            store.setSearchBarWidget(before.searchBarWidgetId, before.searchBarWidgetProvider)
            host.appWidgetIds.filterNot(originalIds::contains).forEach(host::deleteAppWidgetId)
            shell("appwidget revokebind --package ${context.packageName} --user 0")
        }
    }

    private fun resumedLauncher(): LauncherActivity {
        var activity: LauncherActivity? = null
        instrumentation.runOnMainSync {
            activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>().singleOrNull()
        }
        return checkNotNull(activity) { "Launcher is not resumed" }
    }

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
            .bufferedReader().use { it.readText() }

    private companion object {
        const val WAIT_MS = 10_000L
        const val SETTINGS_TRIES = 2
    }
}
