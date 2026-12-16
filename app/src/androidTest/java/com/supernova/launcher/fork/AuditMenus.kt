package com.supernova.launcher.fork

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.Pref
import com.supernova.launcher.finishFirstRun
import com.supernova.launcher.launchHome
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

// Temporary, on ci/audit-menus only: pictures of the 1.6 icon menu (action icons on and off), the drop onto an icon
// that opens the folder, the folder's card and menu, the uninstall row and the drawer's menu, for an audit. Not main.
@RunWith(AndroidJUnit4::class)
class AuditMenus {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val label = InstrumentationRegistry.getArguments().getString("label") ?: "run"
    private var shotNo = 0

    @Test
    fun walk() {
        shell("mkdir -p $DIR/$label")
        finishFirstRun(context)
        launchHome(context, device, WAIT_MS)
        device.waitForIdle()
        addSomeIcons()
        SystemClock.sleep(PAUSE_MS)
        shot("home")
        step("menu-icons") { menuOf(0, actionIcons = true) }
        step("menu-list") { menuOf(0, actionIcons = false) }
        step("folder") { folderGesture() }
        step("folder-card") { openFolder(longPress = false) }
        step("folder-menu") { openFolder(longPress = true) }
        step("uninstall") { uninstallRow() }
        step("drawer") { drawerMenu() }
        Log.i(TAG, "DONE $label shots=$shotNo")
    }

    private fun step(name: String, body: () -> Unit) {
        runCatching(body).onFailure {
            Log.i(TAG, "FAILED $label $name: $it")
            shot("$name-FAILED")
        }
        repeat(3) { device.pressBack(); SystemClock.sleep(SHORT_MS) }
        launchHome(context, device, WAIT_MS)
        SystemClock.sleep(SHORT_MS)
    }

    private fun icons(): List<Pair<String, android.graphics.Point>> {
        val model = runBlocking { context.appGraph.repository.modelFlow.first() }
        return model.items.filter {
            it.container == ContainerType.WORKSPACE && it.page == model.defaultPage && it.label.isNotBlank() &&
                it.itemType == ItemType.APP
        }.sortedBy { it.cellY * 100 + it.cellX }.mapNotNull { item ->
            device.wait(Until.findObject(By.desc(item.label)), WAIT_MS)?.visibleCenter?.let { item.label to it }
        }
    }

    private fun menuOf(index: Int, actionIcons: Boolean) {
        runBlocking { context.appGraph.preferences.set(Pref.popupActionIcons, actionIcons) }
        SystemClock.sleep(PAUSE_MS)
        val (name, at) = icons()[index]
        press(at, LONG_PRESS_MS)
        SystemClock.sleep(PAUSE_MS)
        shot(if (actionIcons) "menu-icons" else "menu-list")
        Log.i(TAG, "MENU $label ${if (actionIcons) "icons" else "list"} of $name: ${texts()}")
    }

    private fun folderGesture() {
        val all = icons()
        if (all.size < 2) error("fewer than two icons")
        val from = all[all.size - 2].second
        val onto = all[all.size - 1].second
        val down = SystemClock.uptimeMillis()
        fun send(action: Int, x: Float, y: Float) {
            val ev = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
            ev.source = InputDevice.SOURCE_TOUCHSCREEN
            instrumentation.uiAutomation.injectInputEvent(ev, true)
            ev.recycle()
        }
        fun hold(x: Float, y: Float, ms: Long) {
            val until = SystemClock.uptimeMillis() + ms
            while (SystemClock.uptimeMillis() < until) {
                send(MotionEvent.ACTION_MOVE, x, y)
                SystemClock.sleep(FRAME_MS)
            }
        }
        fun glide(x0: Float, y0: Float, x1: Float, y1: Float) {
            val steps = (GLIDE_MS / FRAME_MS).toInt()
            for (i in 1..steps) {
                send(MotionEvent.ACTION_MOVE, x0 + (x1 - x0) * i / steps, y0 + (y1 - y0) * i / steps)
                SystemClock.sleep(FRAME_MS)
            }
        }
        val fx = from.x.toFloat()
        val fy = from.y.toFloat()
        val tx = onto.x.toFloat()
        val ty = onto.y.toFloat()
        send(MotionEvent.ACTION_DOWN, fx, fy)
        hold(fx, fy, LONG_PRESS_MS)
        glide(fx, fy, tx, ty)
        hold(tx, ty, REST_MS)
        shot("folder-held")
        Log.i(TAG, "HELD $label: ${texts()}")
        glide(tx, ty, tx + INSIDE_DX, ty + INSIDE_DY)
        hold(tx + INSIDE_DX, ty + INSIDE_DY, SHORT_MS)
        shot("folder-inside")
        send(MotionEvent.ACTION_UP, tx + INSIDE_DX, ty + INSIDE_DY)
        SystemClock.sleep(PAUSE_MS)
        shot("folder-after")
        val folders = runBlocking { context.appGraph.repository.modelFlow.first() }.items
            .count { it.itemType == ItemType.FOLDER }
        Log.i(TAG, "FOLDER $label folders=$folders")
    }

    private fun openFolder(longPress: Boolean) {
        val model = runBlocking { context.appGraph.repository.modelFlow.first() }
        val folder = model.items.firstOrNull { it.itemType == ItemType.FOLDER } ?: error("no folder")
        val at = device.wait(Until.findObject(By.desc(folder.label)), WAIT_MS)?.visibleCenter
            ?: error("folder «${folder.label}» not on screen")
        press(at, if (longPress) LONG_PRESS_MS else TAP_MS)
        SystemClock.sleep(PAUSE_MS)
        shot(if (longPress) "folder-menu" else "folder-card")
        Log.i(TAG, "FOLDER-${if (longPress) "MENU" else "CARD"} $label: ${texts()}")
    }

    private fun uninstallRow() {
        runBlocking { context.appGraph.preferences.set(Pref.popupActionIcons, false) }
        SystemClock.sleep(PAUSE_MS)
        val app = icons().firstOrNull() ?: error("no app")
        press(app.second, LONG_PRESS_MS)
        SystemClock.sleep(PAUSE_MS)
        val words = listOf("Видалити з системи", "Удалить из системы", "Uninstall from the system")
        val row = words.firstNotNullOfOrNull { device.findObject(By.text(it)) } ?: error("no uninstall row: ${texts()}")
        row.click()
        SystemClock.sleep(PAUSE_MS)
        shot("uninstall-asks")
        Log.i(TAG, "UNINSTALL $label ${app.first}: ${texts()}")
    }

    private fun drawerMenu() {
        val w = device.displayWidth
        val h = device.displayHeight
        device.swipe(w / 2, h * 4 / 5, w / 2, h / 8, SWIPE_STEPS)
        device.wait(Until.hasObject(By.res(appId, "drawerSheet")), WAIT_MS)
        SystemClock.sleep(PAUSE_MS)
        shot("drawer")
        val tile = device.findObjects(By.res(appId, "appLabel")).firstOrNull() ?: error("no drawer tile")
        press(tile.visibleCenter, LONG_PRESS_MS)
        SystemClock.sleep(PAUSE_MS)
        shot("drawer-menu")
        Log.i(TAG, "DRAWER-MENU $label: ${texts()}")
    }

    private fun press(at: android.graphics.Point, ms: Long) {
        val down = SystemClock.uptimeMillis()
        fun send(action: Int) {
            val ev = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, at.x.toFloat(), at.y.toFloat(), 0)
            ev.source = InputDevice.SOURCE_TOUCHSCREEN
            instrumentation.uiAutomation.injectInputEvent(ev, true)
            ev.recycle()
        }
        send(MotionEvent.ACTION_DOWN)
        SystemClock.sleep(ms)
        send(MotionEvent.ACTION_UP)
    }

    private fun texts(): String {
        val tree = ByteArrayOutputStream().also { device.dumpWindowHierarchy(it) }.toString(Charsets.UTF_8.name())
        val words = Regex("(?:text|content-desc)=\"([^\"]+)\"").findAll(tree).map { it.groupValues[1] }
        return words.distinct().take(MAX_TEXTS).joinToString(" | ")
    }

    private fun addSomeIcons() = runBlocking {
        val graph = context.appGraph
        val prefs = graph.preferences.snapshot()
        val placed = graph.repository.modelFlow.first().items.map { it.packageName }.toSet()
        val launcher = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        val apps = context.packageManager.queryIntentActivities(launcher, 0)
            .filter { it.activityInfo.packageName !in placed && it.activityInfo.packageName != context.packageName }
            .take(ICONS)
        for (info in apps) {
            val model = graph.repository.modelFlow.first()
            val page = model.defaultPage
            val cell = com.supernova.launcher.data.WorkspaceGeometry.findFreeCell(
                model, page, 1, 1, prefs.gridCols, prefs.gridRows
            ) ?: break
            val app = com.supernova.launcher.data.LaunchableApp(
                info.activityInfo.packageName, info.activityInfo.name,
                info.loadLabel(context.packageManager).toString()
            )
            graph.repository.addAppToWorkspace(app, page, cell.first, cell.second, prefs.gridCols, prefs.gridRows)
        }
    }

    private fun shot(name: String) {
        shotNo++
        shell("screencap -p $DIR/$label/%02d-$name.png".format(shotNo))
    }

    private fun shell(command: String) {
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(command)
        ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
    }

    private companion object {
        const val TAG = "AuditMenus"
        const val DIR = "/data/local/tmp/audit"
        const val WAIT_MS = 15_000L
        const val PAUSE_MS = 1500L
        const val SHORT_MS = 600L
        const val FRAME_MS = 16L
        const val TAP_MS = 60L
        const val LONG_PRESS_MS = 800L
        const val GLIDE_MS = 500L
        const val REST_MS = 2000L
        const val INSIDE_DX = 60f
        const val INSIDE_DY = 120f
        const val SWIPE_STEPS = 20
        const val ICONS = 4
        const val MAX_TEXTS = 60
    }
}
