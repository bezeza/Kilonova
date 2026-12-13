package com.supernova.launcher.fork

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Process
import android.os.SystemClock
import android.os.UserManager
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.Pref
import com.supernova.launcher.launchHome
import com.supernova.launcher.notification.SupernovaNotificationListener
import com.supernova.launcher.ui.DrawerStyle
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

// Temporary, on a CI branch only: pictures of PRs #216-#223 together on a phone-sized emulator (the drawer's
// Categories style, the notification stack in an icon's menu, the badge of a filled small icon). Not for main.
// Every step is tried on its own and logged under the tag StackShots, so one that fails doesn't hide the rest.
@RunWith(AndroidJUnit4::class)
class StackShots {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val graph = context.appGraph
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val user = Process.myUserHandle().hashCode()
    private val report = StringBuilder()
    private val settingsAlias = "com.supernova.launcher.SettingsLauncherAlias"

    @Test
    fun shoot() {
        val part = InstrumentationRegistry.getArguments().getString("part") ?: "all"
        device.executeShellCommand("mkdir -p $DIR")
        device.executeShellCommand(
            "cmd notification allow_listener $appId/com.supernova.launcher.notification.SupernovaNotificationListener"
        )
        instrumentation.uiAutomation.grantRuntimePermission(appId, Manifest.permission.POST_NOTIFICATIONS)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Shots", NotificationManager.IMPORTANCE_DEFAULT))
        log("display ${device.displayWidth}x${device.displayHeight}, listener=${SupernovaNotificationListener.isEnabled(context)}, part=$part")
        step("layout") { plantLayout() }
        if (part == "categories") step("categories") { categories() }
        if (part == "all") {
            step("categories") { categories() }
            step("stack") { stack() }
        }
        if (part != "categories") step("dot") { dot() }
        if (part == "all") step("landscape") { landscape() }
        Log.i(TAG, report.toString())
        device.executeShellCommand("sh -c 'echo done > $DIR/done.txt'")
    }

    private fun plantLayout() {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = context.packageManager.queryIntentActivities(launcher, 0)
            .filter { it.activityInfo.packageName != appId }
            .sortedBy { it.loadLabel(context.packageManager).toString() }
        log("launchable apps: " + apps.joinToString { it.loadLabel(context.packageManager).toString() })
        fun item(id: String, i: Int, container: ContainerType, x: Int, y: Int, rank: Int) = apps[i].let {
            LauncherItem(
                id = id, itemType = ItemType.APP, container = container, cellX = x, cellY = y, rank = rank,
                label = it.loadLabel(context.packageManager).toString(),
                packageName = it.activityInfo.packageName, className = it.activityInfo.name
            )
        }
        val home = mutableListOf(
            LauncherItem(
                id = "shot-settings", itemType = ItemType.APP, cellX = 1, cellY = 3,
                label = "Supernova Settings", packageName = appId, className = settingsAlias
            )
        )
        apps.indices.take(3).filter { it + 4 < apps.size }.forEach { home += item("shot-home-$it", it + 4, ContainerType.WORKSPACE, it, 1, 0) }
        apps.indices.take(4).forEach { home += item("shot-dock-$it", it, ContainerType.DOCK, 0, 0, it) }
        runBlocking {
            graph.repository.replantDefaultLayout(home)
            graph.preferences.set(Pref.badges, true)
            graph.preferences.set(Pref.badgeStyle, "NUMERIC")
            graph.preferences.set(Pref.popupNotifications, true)
            graph.preferences.set(Pref.popupNotificationCard, true)
            graph.preferences.set(Pref.smartFolders, false)
        }
        // Two folders for the Categories drawer, with half the apps each.
        val serial = context.getSystemService(UserManager::class.java).getSerialNumberForUser(Process.myUserHandle())
        fun key(i: Int) = "$serial/${apps[i].activityInfo.packageName}/${apps[i].activityInfo.name}"
        val half = apps.size / 2
        runBlocking {
            graph.preferences.updateDrawerGroups {
                listOf(
                    DrawerGroup(CAT_A, (0 until half).map(::key).toSet(), order = 0, type = DrawerGroupType.FOLDER, id = "shot-a", keepInMain = false),
                    DrawerGroup(CAT_B, (half until apps.size).map(::key).toSet(), order = 1, type = DrawerGroupType.FOLDER, id = "shot-b", keepInMain = false)
                )
            }
        }
    }

    private fun home() {
        check(launchHome(context, device, WAIT_MS)) { "the home screen didn't draw" }
        if (device.hasObject(By.res(appId, "drawerSheet"))) {
            device.pressBack()
            device.wait(Until.gone(By.res(appId, "drawerSheet")), WAIT_MS)
        }
        settle()
    }

    private fun openDrawer() {
        val w = device.displayWidth
        val h = device.displayHeight
        device.swipe(w / 2, h * 4 / 5, w / 2, h / 8, SWIPE_STEPS)
        check(device.wait(Until.hasObject(By.res(appId, "drawerSheet")), WAIT_MS)) { "the drawer didn't open" }
        settle()
    }

    private fun categories() {
        runBlocking { graph.preferences.set(Pref.drawerStyle, DrawerStyle.CATEGORIES) }
        home()
        shot("01-home")
        openDrawer()
        device.findObject(By.text(Pattern.compile("(?i)got it|зрозуміло|понятно")))?.click()
        settle()
        shot("02-drawer-categories")
        val w = device.displayWidth
        val h = device.displayHeight
        device.swipe(w / 2, h * 3 / 4, w / 2, h * 2 / 5, SWIPE_STEPS * 2)
        settle()
        shot("02b-drawer-scrolled")
        val tile = device.findObject(By.text(CAT_A)) ?: error("no tile named $CAT_A: ${texts()}")
        log("tile label $CAT_A at ${tile.visibleBounds}")
        tile.click()
        settle()
        shot("03-category-open")
        device.pressBack()
        settle()
        shot("04-category-closed")
        device.pressBack()
        settle()
    }

    private fun stack() {
        runBlocking { graph.preferences.set(Pref.drawerStyle, DrawerStyle.VERTICAL_GRID) }
        (1..3).forEach { manager.notify(BASE_ID + it, notification("Повідомлення $it", "Текст повідомлення $it")) }
        manager.notify(BASE_ID, notification("Плеєр", "Грає музика", ongoing = true))
        val counted = waitFor { SupernovaNotificationListener.countFor(appId, user) == 3 }
        log("posted 3 + 1 ongoing: badge count=${SupernovaNotificationListener.countFor(appId, user)} (want 3, waited ok=$counted), " +
            "card rows=${SupernovaNotificationListener.allPreviewsFor(appId, user).size}")
        home()
        shot("05-home-badge-3")
        val icon = settingsIcon()
        icon.longClick()
        settle()
        shot("06-menu-stack")
        val showAll = string("fork_popup_notifications_show_all")
        val count = device.findObject(By.desc(showAll)) ?: error("no '$showAll' chip: ${texts()}")
        count.click()
        settle()
        shot("07-menu-list")
        val row = device.findObject(By.desc(Pattern.compile("Повідомлення 2.*")))
        if (row == null) {
            log("no row for 'Повідомлення 2': ${texts()}")
        } else {
            val b = row.visibleBounds
            device.swipe(b.left + b.width() / 6, b.centerY(), b.right - 4, b.centerY(), SWIPE_STEPS)
            settle()
            log("after swiping one: badge count=${SupernovaNotificationListener.countFor(appId, user)} (want 2)")
            shot("08-after-swipe")
        }
        val clearCd = string("fork_popup_notifications_clear_cd")
        val clear = device.findObject(By.desc(clearCd)) ?: error("no '$clearCd' button: ${texts()}")
        clear.click()
        SystemClock.sleep(SHORT_MS)
        shot("09-clear-armed")
        log("armed button text: '${device.findObject(By.desc(clearCd))?.text}'")
        device.findObject(By.desc(clearCd))?.click()
        settle()
        shot("10-after-clear-all")
        log("after clear all: badge count=${SupernovaNotificationListener.countFor(appId, user)} (want 0), " +
            "still shown=${SupernovaNotificationListener.allPreviewsFor(appId, user).map { it.title }}")
        device.pressBack()
        home()
        shot("11-home-after-clear")
        manager.cancelAll()
    }

    private fun dot() {
        manager.cancelAll()
        runBlocking { graph.preferences.set(Pref.badgeStyle, "DYNAMIC") }
        val solid = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        manager.notify(BASE_ID + 10, notification("Залита іконка", "Без аватара", small = Icon.createWithBitmap(solid)))
        waitFor { SupernovaNotificationListener.countFor(appId, user) > 0 }
        home()
        shot("12-dynamic-solid-icon")
        crop("12-dynamic-solid-icon")
        manager.cancelAll()
        waitFor { SupernovaNotificationListener.countFor(appId, user) == 0 }
        manager.notify(BASE_ID + 11, notification("Силует", "Без аватара"))
        waitFor { SupernovaNotificationListener.countFor(appId, user) > 0 }
        home()
        shot("13-dynamic-silhouette")
        crop("13-dynamic-silhouette")
        manager.cancelAll()
    }

    private fun landscape() {
        runBlocking {
            graph.preferences.set(Pref.drawerStyle, DrawerStyle.CATEGORIES)
            graph.preferences.set(Pref.homeOrientation, "LANDSCAPE")
        }
        home()
        SystemClock.sleep(SHORT_MS)
        openDrawer()
        shot("14-landscape-categories")
        device.pressBack()
        runBlocking { graph.preferences.set(Pref.homeOrientation, "") }
    }

    private fun settingsIcon(): UiObject2 {
        val label = runCatching {
            context.packageManager.getActivityInfo(ComponentName(appId, settingsAlias), 0)
                .loadLabel(context.packageManager).toString()
        }.getOrDefault("Supernova Settings")
        val pattern = Pattern.compile("(?i).*(${Pattern.quote(label)}|Supernova Settings).*")
        return device.findObject(By.text(pattern)) ?: device.findObject(By.desc(pattern))
            ?: error("no icon for '$label': ${texts()}")
    }

    // Where the Settings icon is, also in a separate file: the composites zoom in on it.
    private fun crop(name: String) {
        val b = runCatching { settingsIcon().visibleBounds }.getOrNull() ?: return
        log("$name icon bounds=${b.left},${b.top},${b.right},${b.bottom}")
    }

    private fun notification(title: String, text: String, ongoing: Boolean = false, small: Icon? = null): Notification =
        Notification.Builder(context, CHANNEL).apply {
            if (small != null) setSmallIcon(small) else setSmallIcon(android.R.drawable.ic_dialog_info)
            setContentTitle(title)
            setContentText(text)
            setOngoing(ongoing)
        }.build()

    private fun step(name: String, block: () -> Unit) {
        try {
            block()
            log("STEP $name: ok")
        } catch (t: Throwable) {
            log("STEP $name: FAILED ${t.javaClass.simpleName}: ${t.message}")
            runCatching { shot("fail-$name") }
            runCatching { device.pressBack(); device.pressBack() }
        }
    }

    private fun shot(name: String) {
        device.waitForIdle()
        device.executeShellCommand("screencap -p $DIR/$name.png")
        log("shot $name")
    }

    // By name: main's build, shot for comparison, doesn't have these strings.
    private fun string(name: String): String =
        listOf(appId, "com.supernova.launcher").map { context.resources.getIdentifier(name, "string", it) }
            .firstOrNull { it != 0 }?.let(context::getString) ?: error("no string $name")

    private fun settle() {
        device.waitForIdle()
        SystemClock.sleep(SETTLE_MS)
    }

    private fun texts(): String = device.findObjects(By.pkg(appId)).flatMap { o ->
        listOfNotNull(o.text?.takeIf { it.isNotBlank() }, o.contentDescription?.takeIf { it.isNotBlank() }?.let { "desc:$it" })
    }.distinct().take(60).joinToString(" | ")

    private fun waitFor(condition: () -> Boolean): Boolean {
        val end = SystemClock.uptimeMillis() + WAIT_MS
        while (SystemClock.uptimeMillis() < end) {
            if (condition()) return true
            SystemClock.sleep(POLL_MS)
        }
        return condition()
    }

    private fun log(line: String) {
        report.append(line).append('\n')
        Log.i(TAG, line)
    }

    private companion object {
        const val TAG = "StackShots"
        const val DIR = "/data/local/tmp/kilonova-shots"
        const val CHANNEL = "shots"
        const val BASE_ID = 8100
        const val CAT_A = "Робота"
        const val CAT_B = "Інше"
        const val WAIT_MS = 20_000L
        const val POLL_MS = 150L
        const val SETTLE_MS = 2_000L
        const val SHORT_MS = 700L
        const val SWIPE_STEPS = 20
        const val ICON_PX = 96
    }
}
