package com.supernova.launcher.fork

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.os.Process
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.supernova.launcher.LauncherActivity
import com.supernova.launcher.fork.categories.CategoryTileCard
import com.supernova.launcher.notification.SupernovaNotificationListener
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Two things the home screen got wrong in December 2026: a category tile cut the badge off its icon, and a
// badge stayed lit after its notification went. Each is held here on an emulator. (The third, a long press that
// drifted a little turning the page, is not: it needs a home screen of more than one page to be told apart, and
// the fixture's has one.) The badge test needs the launcher's notification access:
//
//   adb shell cmd notification allow_listener \
//       io.github.bezeza.kilonova.debug/com.supernova.launcher.notification.SupernovaNotificationListener
//
// Run them the way SmokeTest's header says, never with connectedDebugAndroidTest.
@RunWith(AndroidJUnit4::class)
class HomeBadgeTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName

    @Before
    fun onAnEmulatorsHomeScreen() {
        assumeTrue("presses on the home screen: emulator only", Build.HARDWARE in setOf("ranchu", "goldfish"))
        context.startActivity(
            Intent(context, LauncherActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        assertTrue("the home screen didn't draw", device.wait(Until.hasObject(By.res(appId, "workspacePager")), WAIT_MS))
        device.waitForIdle()
        // Started while already in front, the launcher takes this as the home button pressed again, which
        // may open the drawer (SmokeTest does the same).
        if (device.hasObject(By.res(appId, "drawerSheet"))) {
            device.pressBack()
            device.wait(Until.gone(By.res(appId, "drawerSheet")), WAIT_MS)
        }
        leaveEditMode()
    }

    @After
    fun leaveEditMode() {
        repeat(MAX_BACKS) {
            if (!device.hasObject(By.res(appId, EDIT_SHEET))) return
            device.pressBack()
            device.waitForIdle()
        }
    }

    // A badge sits on its icon's corner and its outline runs past the icon's square: the card must not clip it.
    @Test
    fun aCategoryTileDoesNotClipItsIcons() {
        var clips = true
        instrumentation.runOnMainSync { clips = CategoryTileCard(context).clipChildren }
        assertFalse("the tile card clips its icons, and with them their badges", clips)
    }

    @Test
    fun aBadgeGoesOutWhenItsNotificationIsCancelled() {
        // Granted here, as HomeCategoriesBadgeTest does: a fresh emulator has it off, and the
        // test was skipped there (Android 9 reports that skip as a failure).
        device.executeShellCommand("cmd notification allow_listener $appId/$LISTENER")
        assumeTrue("needs the launcher's notification access", waitFor { SupernovaNotificationListener.isEnabled(context) })
        // Android 13 brought the permission; before it, posting needs none.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation.grantRuntimePermission(appId, Manifest.permission.POST_NOTIFICATIONS)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Badge test", NotificationManager.IMPORTANCE_LOW))
        val user = Process.myUserHandle().hashCode()
        try {
            manager.notify(NOTIFICATION_ID, notification())
            assertTrue("no badge for the posted notification", waitFor { SupernovaNotificationListener.countFor(appId, user) > 0 })
            manager.cancel(NOTIFICATION_ID)
            assertTrue("the badge stayed lit after the notification was cancelled", waitFor { SupernovaNotificationListener.countFor(appId, user) == 0 })
        } finally {
            manager.cancel(NOTIFICATION_ID)
        }
    }

    private fun notification(): Notification =
        Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Badge test")
            .setContentText("Cancelled by the test")
            .build()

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
        const val POLL_MS = 100L
        const val MAX_BACKS = 3
        const val EDIT_SHEET = "editWidgetSheet"
        const val CHANNEL = "badge-test"
        const val LISTENER = "com.supernova.launcher.notification.SupernovaNotificationListener"
        const val NOTIFICATION_ID = 7421
    }
}
