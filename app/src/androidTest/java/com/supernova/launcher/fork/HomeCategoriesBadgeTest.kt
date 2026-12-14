package com.supernova.launcher.fork

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.graphics.Rect
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.os.UserManager
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.supernova.launcher.R
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.categories.CategoryTileCard
import com.supernova.launcher.launchHome
import com.supernova.launcher.notification.SupernovaNotificationListener
import com.supernova.launcher.ui.BadgeDrawable
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// The categories page of the home screen showed a notification badge that stayed after the notification went,
// until the launcher restarted (December 2026): a badge change redrew the drawer's categories only while the
// drawer was open, and that page is on show while it is closed. Here a category holding the launcher's own
// Settings icon is on that page, a notification is posted and cancelled, and the badge has to come and go.
// The test turns on the launcher's notification access itself (the emulator is a fresh one) and puts back what
// it changed.
@RunWith(AndroidJUnit4::class)
class HomeCategoriesBadgeTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val graph = context.appGraph
    private val manager = context.getSystemService(NotificationManager::class.java)
    private var badgesBefore = false
    private var pageBefore = false

    @Before
    fun aCategoryOnTheHomeScreen() {
        assumeTrue("presses on the home screen: emulator only", Build.HARDWARE in setOf("ranchu", "goldfish"))
        device.executeShellCommand("cmd notification allow_listener $appId/$LISTENER")
        assumeTrue("needs the launcher's notification access", waitFor { SupernovaNotificationListener.isEnabled(context) })
        instrumentation.uiAutomation.grantRuntimePermission(appId, Manifest.permission.POST_NOTIFICATIONS)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Badge test", NotificationManager.IMPORTANCE_LOW))
        val serial = context.getSystemService(UserManager::class.java).getSerialNumberForUser(Process.myUserHandle())
        runBlocking {
            val prefs = graph.preferences.snapshot()
            badgesBefore = prefs.badges
            pageBefore = prefs.categoriesHomePage
            graph.preferences.set(Pref.badges, true)
            graph.preferences.set(Pref.categoriesHomePage, true)
            graph.preferences.updateDrawerGroups { groups ->
                groups.filter { it.id != GROUP_ID } + DrawerGroup(
                    "Badge test", setOf("$serial/$appId/$SETTINGS_ALIAS"), order = groups.size,
                    type = DrawerGroupType.FOLDER, id = GROUP_ID, keepInMain = false
                )
            }
        }
        assertTrue("the home screen didn't draw", launchHome(context, device, WAIT_MS))
        if (device.hasObject(By.res(appId, "drawerSheet"))) {
            device.pressBack()
            device.wait(Until.gone(By.res(appId, "drawerSheet")), WAIT_MS)
        }
        device.waitForIdle()
    }

    @After
    fun putBack() {
        manager.cancel(NOTIFICATION_ID)
        runBlocking {
            graph.preferences.updateDrawerGroups { groups -> groups.filter { it.id != GROUP_ID } }
            graph.preferences.set(Pref.categoriesHomePage, pageBefore)
            graph.preferences.set(Pref.badges, badgesBefore)
        }
    }

    @Test
    fun aBadgeOnTheCategoriesPageGoesOutWithItsNotification() {
        assertTrue("the categories page didn't come up", turnToCategoriesPage())
        shot("0-page")
        val user = Process.myUserHandle().hashCode()
        manager.notify(NOTIFICATION_ID, notification())
        assertTrue("no badge for the posted notification", waitFor { SupernovaNotificationListener.countFor(appId, user) > 0 })
        val came = waitFor { badgesOnPage() > 0 }
        shot("1-posted")
        android.util.Log.i("CatsBadge", "after post: count=${SupernovaNotificationListener.countFor(appId, user)} badges on page=${badgesOnPage()}")
        assertTrue("the category's icon took no badge", came)
        manager.cancel(NOTIFICATION_ID)
        assertTrue("the badge went out of the count", waitFor { SupernovaNotificationListener.countFor(appId, user) == 0 })
        val went = waitFor { badgesOnPage() == 0 }
        shot("2-cancelled")
        android.util.Log.i("CatsBadge", "after cancel: count=${SupernovaNotificationListener.countFor(appId, user)} badges on page=${badgesOnPage()}")
        assertTrue("the badge stayed on the categories page", went)
    }

    // The page is the pager's last; with no looping it is to the right of the first page, else it may be either side.
    private fun turnToCategoriesPage(): Boolean {
        val w = device.displayWidth
        val y = device.displayHeight / 2
        listOf(true, false, false).forEach { left ->
            if (waitFor(SHORT_WAIT_MS) { cardsOnPage() > 0 }) return true
            if (left) device.swipe(w * 4 / 5, y, w / 5, y, SWIPE_STEPS) else device.swipe(w / 5, y, w * 4 / 5, y, SWIPE_STEPS)
            device.waitForIdle()
        }
        return waitFor { cardsOnPage() > 0 }
    }

    private fun shot(name: String) {
        device.executeShellCommand("mkdir -p /data/local/tmp/kilonova-shots")
        device.executeShellCommand("screencap -p /data/local/tmp/kilonova-shots/$name.png")
    }

    private fun cardsOnPage(): Int = onPage { views -> views.count { it is CategoryTileCard } }

    // Icons on the shown category tiles of the home screen whose drawable carries a badge.
    private fun badgesOnPage(): Int = onPage { views ->
        views.filterIsInstance<CategoryTileCard>().sumOf { card ->
            descendants(card).count { it is ImageView && it.drawable is BadgeDrawable }
        }
    }

    private fun onPage(count: (List<View>) -> Int): Int {
        var result = 0
        instrumentation.runOnMainSync {
            val activity = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED).firstOrNull() as Activity? ?: return@runOnMainSync
            val pager = activity.findViewById<View>(R.id.workspacePager) ?: return@runOnMainSync
            // On the screen, not only attached: the pager keeps the page beside the shown one laid out too.
            result = count(descendants(pager).filter { it.isShown && it.getGlobalVisibleRect(Rect()) })
        }
        return result
    }

    private fun descendants(view: View): List<View> {
        val all = mutableListOf(view)
        if (view is ViewGroup) (0 until view.childCount).forEach { all += descendants(view.getChildAt(it)) }
        return all
    }

    private fun notification(): Notification =
        Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Badge test")
            .setContentText("Cancelled by the test")
            .build()

    private fun waitFor(waitMs: Long = WAIT_MS, condition: () -> Boolean): Boolean {
        val end = SystemClock.uptimeMillis() + waitMs
        while (SystemClock.uptimeMillis() < end) {
            if (condition()) return true
            SystemClock.sleep(POLL_MS)
        }
        return condition()
    }

    private companion object {
        const val WAIT_MS = 15_000L
        const val SHORT_WAIT_MS = 2_000L
        const val POLL_MS = 100L
        const val SWIPE_STEPS = 20
        const val CHANNEL = "home-categories-badge-test"
        const val NOTIFICATION_ID = 7431
        const val GROUP_ID = "home-categories-badge-test"
        const val SETTINGS_ALIAS = "com.supernova.launcher.SettingsLauncherAlias"
        const val LISTENER = "com.supernova.launcher.notification.SupernovaNotificationListener"
    }
}
