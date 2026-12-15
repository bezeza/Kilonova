package com.supernova.launcher.fork

import android.os.SystemClock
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
import com.supernova.launcher.finishFirstRun
import com.supernova.launcher.launchHome
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

// Temporary, on ci/folder-video only: one icon dragged onto another and held there until the folder opens, then
// moved inside the card and let go, while the workflow records the screen. Only for looking at what moves.
@RunWith(AndroidJUnit4::class)
class FolderDragVideo {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext

    @Test
    fun restOnAnIconAndGoOnInTheFolder() {
        finishFirstRun(context)
        launchHome(context, device, WAIT_MS)
        device.waitForIdle()
        addSomeIcons()
        SystemClock.sleep(PAUSE_MS)
        device.waitForIdle()
        val model = runBlocking { context.appGraph.repository.modelFlow.first() }
        val icons = model.items.filter {
            it.container == ContainerType.WORKSPACE && it.page == model.defaultPage &&
                it.itemType == ItemType.APP && it.label.isNotBlank()
        }.mapNotNull { item ->
            device.wait(Until.findObject(By.desc(item.label)), WAIT_MS)?.visibleCenter
        }
        android.util.Log.i(TAG, "icons on the main page: ${icons.size}")
        if (icons.size < 2) return
        val from = icons[0]
        val onto = icons[1]
        SystemClock.sleep(PAUSE_MS)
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
        fun glide(x0: Float, y0: Float, x1: Float, y1: Float, ms: Long) {
            val steps = (ms / FRAME_MS).toInt().coerceAtLeast(1)
            for (i in 1..steps) {
                send(MotionEvent.ACTION_MOVE, x0 + (x1 - x0) * i / steps, y0 + (y1 - y0) * i / steps)
                SystemClock.sleep(FRAME_MS)
            }
        }
        val fx = from.x.toFloat()
        val fy = from.y.toFloat()
        val tx = onto.x.toFloat()
        val ty = onto.y.toFloat()
        android.util.Log.i(TAG, "drag from $from onto $onto")
        send(MotionEvent.ACTION_DOWN, fx, fy)
        hold(fx, fy, LONG_PRESS_MS)
        glide(fx, fy, tx, ty, GLIDE_MS)
        android.util.Log.i(TAG, "resting at ${SystemClock.uptimeMillis() - down} ms")
        hold(tx, ty, REST_MS)
        android.util.Log.i(TAG, "moving inside at ${SystemClock.uptimeMillis() - down} ms")
        glide(tx, ty, tx + INSIDE_DX, ty + INSIDE_DY, GLIDE_MS)
        hold(tx + INSIDE_DX, ty + INSIDE_DY, SETTLE_MS)
        send(MotionEvent.ACTION_UP, tx + INSIDE_DX, ty + INSIDE_DY)
        android.util.Log.i(TAG, "let go at ${SystemClock.uptimeMillis() - down} ms")
        SystemClock.sleep(PAUSE_MS)
        val after = runBlocking { context.appGraph.repository.modelFlow.first() }
        val folders = after.items.count { it.itemType == ItemType.FOLDER }
        android.util.Log.i(TAG, "folders after: $folders (before ${model.items.count { it.itemType == ItemType.FOLDER }})")
    }

    // A fresh install has one icon on its main page; the gesture needs two more to rest on.
    private fun addSomeIcons() = runBlocking {
        val graph = context.appGraph
        val prefs = graph.preferences.snapshot()
        val placed = graph.repository.modelFlow.first().items.map { it.packageName }.toSet()
        val launcher = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        val apps = context.packageManager.queryIntentActivities(launcher, 0)
            .filter { it.activityInfo.packageName !in placed && it.activityInfo.packageName != context.packageName }
            .take(3)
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
            android.util.Log.i(TAG, "added ${app.label} at $cell")
        }
    }

    private companion object {
        const val TAG = "FolderVideo"
        const val WAIT_MS = 15_000L
        const val PAUSE_MS = 1500L
        const val FRAME_MS = 16L
        const val LONG_PRESS_MS = 800L
        const val GLIDE_MS = 500L
        const val REST_MS = 2500L
        const val SETTLE_MS = 1200L
        const val INSIDE_DX = 60f
        const val INSIDE_DY = 120f
    }
}
