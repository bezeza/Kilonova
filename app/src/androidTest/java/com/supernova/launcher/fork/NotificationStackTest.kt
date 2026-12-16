package com.supernova.launcher.fork

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.os.Process
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.notification.SupernovaNotificationListener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

// The notification stack's two rules on a real listener: an ongoing notification neither badges nor shows in the
// card, and clearing the rest takes the badge out. Needs the launcher's notification access:
//
//   adb shell cmd notification allow_listener \
//       io.github.bezeza.kilonova.debug/com.supernova.launcher.notification.SupernovaNotificationListener
//
// Pass `-e keep true` to leave the notifications up (for looking at the card by hand).
@RunWith(AndroidJUnit4::class)
class NotificationStackTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val user = Process.myUserHandle().hashCode()

    @Test
    fun ongoingOnesAreLeftOutAndClearingTheRestPutsTheBadgeOut() {
        assumeTrue("emulator only", Build.HARDWARE in setOf("ranchu", "goldfish"))
        assumeTrue("needs the launcher's notification access", SupernovaNotificationListener.isEnabled(context))
        // Android 13 brought the permission; before it, posting needs none.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation.grantRuntimePermission(appId, Manifest.permission.POST_NOTIFICATIONS)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Stack test", NotificationManager.IMPORTANCE_LOW))
        val keep = InstrumentationRegistry.getArguments().getString("keep") == "true"
        try {
            (1..3).forEach { manager.notify(BASE_ID + it, notification("Title $it", ongoing = false)) }
            manager.notify(BASE_ID, notification("Player", ongoing = true))
            assertTrue("the three did not count", waitFor { SupernovaNotificationListener.countFor(appId, user) == 3 })
            val shown = SupernovaNotificationListener.allPreviewsFor(appId, user)
            assertEquals("the card left the ongoing one out", 3, shown.count { it.clearKey != null })
            shown.mapNotNull { it.clearKey }.forEach(SupernovaNotificationListener::clear)
            assertTrue("the badge stayed", waitFor { SupernovaNotificationListener.countFor(appId, user) == 0 })
        } finally {
            if (!keep) (0..3).forEach { manager.cancel(BASE_ID + it) }
        }
        if (keep) {
            (1..3).forEach { manager.notify(BASE_ID + it, notification("Title $it", ongoing = false)) }
        }
    }

    private fun notification(title: String, ongoing: Boolean): Notification =
        Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText("Text of $title")
            .setOngoing(ongoing)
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
        const val CHANNEL = "stack-test"
        const val BASE_ID = 7500
    }
}
