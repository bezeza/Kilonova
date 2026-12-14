package com.supernova.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.UiDevice
import com.supernova.launcher.ui.PermissionPrompts
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

// Temporary, ci branch only: the accessibility prompt shown over the home screen, as a gesture
// bound to Recents shows it, with and without the activity rebuilt.
@RunWith(AndroidJUnit4::class)
class AccessibilityPromptProbe {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext

    private fun showOnLauncher(): Throwable? {
        var error: Throwable? = null
        instrumentation.runOnMainSync {
            val activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>().single()
            android.util.Log.i("Probe", "theme colorPrimary resolves: " + activity.theme.resolveAttribute(
                androidx.appcompat.R.attr.colorPrimary, android.util.TypedValue(), true))
            error = runCatching { PermissionPrompts.explainAccessibility(activity) }.exceptionOrNull()
        }
        device.pressBack()
        return error
    }

    @Test
    fun promptOverAFreshHome() {
        finishFirstRun(context)
        launchHome(context, device, 15_000)
        assertNull("fresh: ${showOnLauncher()}", showOnLauncher())
    }

    @Test
    fun promptAfterTheActivityIsRebuilt() {
        finishFirstRun(context)
        launchHome(context, device, 15_000)
        instrumentation.runOnMainSync {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>().single().recreate()
        }
        Thread.sleep(3000)
        val e = showOnLauncher()
        assertNull("rebuilt: ${e?.stackTraceToString()?.take(1500)}", e)
    }

    @Test
    fun promptInNightMode() {
        finishFirstRun(context)
        device.executeShellCommand("cmd uimode night yes")
        Thread.sleep(2000)
        launchHome(context, device, 15_000)
        val e = showOnLauncher()
        device.executeShellCommand("cmd uimode night no")
        assertNull("night: ${e?.stackTraceToString()?.take(1500)}", e)
    }
}
