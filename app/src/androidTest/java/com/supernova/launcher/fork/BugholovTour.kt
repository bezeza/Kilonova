package com.supernova.launcher.fork

import android.content.Intent
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.supernova.launcher.SettingsActivity
import com.supernova.launcher.appGraph
import com.supernova.launcher.describeScreen
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.theme.ThemeMode
import com.supernova.launcher.finishFirstRun
import com.supernova.launcher.launchHome
import com.supernova.launcher.ui.ScrollEffect
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

// «Баголов», the pre-release bug hunt (docs/testing/bugholov.md): a walk through the launcher as a
// person would take it, with a picture of every stop. It runs only when the argument "bugholov" is
// true, so the ordinary instrumented run skips it. .github/scripts/bugholov.sh sets the screen (size,
// font, dark mode) between runs; "label" names the run, "locale" the app language, and "profile"
// either "power" (the fork's features all on) or "owner" (settings from a file put on a private
// device by hand, never from the repository). Problems are collected, not thrown at once, so one
// broken screen doesn't hide the next.
@RunWith(AndroidJUnit4::class)
class BugholovTour {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val args = InstrumentationRegistry.getArguments()
    private val label = args.getString("label") ?: "run"
    private val problems = mutableListOf<String>()
    private var shotNo = 0
    private val owner = args.getString("profile") == "owner"
    private val power = args.getString("profile") == "power"
    private var effect = LauncherPrefs().scrollEffect

    @Test
    fun tour() {
        assumeTrue("the bug hunt runs only when asked", args.getString("bugholov") == "true")
        assumeTrue("it changes settings: a throwaway device only", args.getString("supernovaDisposable") == "true")
        shell("mkdir -p $DIR/$label")
        finishFirstRun(context)
        if (owner) {
            step("owner-settings") { ownerSettings() }
        } else if (power) {
            step("power-settings") { powerSettings() }
        } else {
            val defaults = LauncherPrefs()
            runBlocking {
                val p = context.appGraph.preferences
                p.set(Pref.scrollEffect, defaults.scrollEffect)
                p.set(Pref.categoriesHomePage, false)
                p.set(Pref.badges, true)
            }
        }
        effect = runBlocking { context.appGraph.preferences.snapshot().scrollEffect }
        args.getString("locale")?.let { tag ->
            instrumentation.runOnMainSync {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
            }
            Thread.sleep(SETTLE_MS)
        }

        step("home") { home() }
        step("drawer") { drawer() }
        step("feed") { feed() }
        step("settings") { settings() }
        step("categories-home") { categoriesHome() }
        step("cube") { cube() }
        step("backup-round-trip") { roundTrip() }

        problems.forEach { Log.w(TAG, "PROBLEM $label: $it") }
        Log.i(TAG, "DONE $label shots=$shotNo problems=${problems.size}")
        assertTrue("problems in $label:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    private fun step(name: String, body: () -> Unit) {
        Log.i(TAG, "STEP $label $name")
        try {
            body()
        } catch (t: Throwable) {
            problems += "$name: ${t.javaClass.simpleName}: ${t.message}"
            shot("$name-FAILED")
            Log.e(TAG, "step $name failed", t)
        }
    }

    private fun home() {
        check(launchHome(context, device, WAIT_MS), "the home screen didn't draw")
        closeDrawerIfOpen()
        device.waitForIdle()
        shot("home")
    }

    private fun drawer() {
        swipeUp()
        if (!device.wait(Until.hasObject(By.res(appId, "drawerSheet")), WAIT_MS)) {
            problems += "drawer: a swipe up didn't open the drawer"
            shot("drawer-not-open")
            return
        }
        Thread.sleep(SETTLE_MS)
        shot("drawer")
        closeDrawerIfOpen()
        check(!device.hasObject(By.res(appId, "drawerSheet")), "Back didn't close the drawer")
    }

    // The Feed is the page left of the first desktop page.
    private fun feed() {
        launchHome(context, device, WAIT_MS)
        closeDrawerIfOpen()
        val w = device.displayWidth
        val y = device.displayHeight / 2
        repeat(PAGES_MAX) { device.swipe(w / 5, y, w * 4 / 5, y, SWIPE_STEPS); Thread.sleep(SWIPE_PAUSE_MS) }
        Thread.sleep(SETTLE_MS)
        shot("feed")
        device.pressBack()
        Thread.sleep(SETTLE_MS)
        shot("feed-after-back")
    }

    private fun settings() {
        context.startActivity(Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        check(device.wait(Until.hasObject(By.res(appId, "settingsCoordinator")), WAIT_MS), "Settings didn't open")
        Thread.sleep(SETTLE_MS)
        shot("settings")
        val seen = linkedSetOf<String>()
        repeat(SCROLLS) {
            val titles = device.findObjects(By.res(appId, "sectionTitle")).mapNotNull { runCatching { it.text }.getOrNull() }
            for (title in titles) {
                if (!seen.add(title)) continue
                val row = device.findObject(By.res(appId, "sectionTitle").text(title)) ?: continue
                row.click()
                Thread.sleep(SETTLE_MS)
                shot("settings-" + seen.size)
                Log.i(TAG, "SECTION $label ${seen.size} $title")
                // "Restart" asks first; its Cancel keeps this test's process alive.
                val cancel = device.findObject(By.res("android", "button2"))
                if (cancel != null) {
                    Log.i(TAG, "SECTION $label «$title» asks first: Cancel")
                    cancel.click()
                    Thread.sleep(SWIPE_PAUSE_MS)
                    continue
                }
                // A row such as "Default launcher" opens a screen of the system's; Back returns.
                val left = !device.hasObject(By.pkg(appId))
                if (left) Log.i(TAG, "SECTION $label «$title» opens ${device.currentPackageName}")
                device.pressBack()
                Thread.sleep(SWIPE_PAUSE_MS)
                if (left && !device.hasObject(By.pkg(appId))) {
                    device.pressBack()
                    Thread.sleep(SWIPE_PAUSE_MS)
                }
                if (!device.hasObject(By.res(appId, "settingsCoordinator"))) {
                    problems += "settings «$title»: Back left Settings"
                    context.startActivity(
                        Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    device.wait(Until.hasObject(By.res(appId, "settingsCoordinator")), WAIT_MS)
                }
            }
            val list = device.findObject(By.res(appId, "settingsRecycler")) ?: return@repeat
            if (!list.scroll(androidx.test.uiautomator.Direction.DOWN, 0.8f)) return@repeat
        }
        Log.i(TAG, "SECTIONS $label ${seen.size}")
        device.pressBack()
    }

    private fun categoriesHome() {
        runBlocking { context.appGraph.preferences.set(Pref.categoriesHomePage, true) }
        launchHome(context, device, WAIT_MS)
        closeDrawerIfOpen()
        val w = device.displayWidth
        val y = device.displayHeight / 2
        repeat(PAGES_MAX) { i ->
            device.swipe(w * 4 / 5, y, w / 5, y, SWIPE_STEPS)
            Thread.sleep(SWIPE_PAUSE_MS)
            shot("pages-$i")
        }
        if (!owner && !power) runBlocking { context.appGraph.preferences.set(Pref.categoriesHomePage, false) }
    }

    // The owner's settings over this emulator's layout, the way a backup import brings them.
    private fun ownerSettings() = runBlocking {
        val repo = context.appGraph.repository
        val raw = Json.parseToJsonElement(repo.exportBackup()).jsonObject
        // Settings only, put there by hand on a private run; never in the repository.
        val file = java.io.File(context.getExternalFilesDir(null), "bugholov-owner-prefs.json")
        check(file.exists(), "no owner settings file at ${file.path}")
        val his = Json.parseToJsonElement(file.readText()).jsonObject
        val merged = JsonObject(raw + ("prefs" to JsonObject(raw.getValue("prefs").jsonObject + his)))
        val result = repo.importBackup(merged.toString(), { _, _ -> true }, { _, _ -> false }, snapshotFirst = false)
        Log.i(TAG, "OWNER $label imported: $result")
        val now = context.appGraph.preferences.snapshot()
        check(now.scrollEffect == ScrollEffect.CUBE && now.categoriesHomePage, "the owner's settings didn't take")
    }

    // What a 4pda power user turns on: the fork's own features together, at once.
    private fun powerSettings() = runBlocking {
        context.appGraph.preferences.setAll(
            listOf(
                PrefWrite(Pref.scrollEffect, ScrollEffect.CUBE),
                PrefWrite(Pref.infiniteScroll, true),
                PrefWrite(Pref.removeEmptyPages, false),
                PrefWrite(Pref.categoriesHomePage, true),
                PrefWrite(Pref.badges, true),
                PrefWrite(Pref.badgeOnCorner, true),
                PrefWrite(Pref.subgrid, true),
                PrefWrite(Pref.folderScreen, true),
                PrefWrite(Pref.autoSortNewApps, true),
                PrefWrite(Pref.dockInfiniteScroll, true),
                PrefWrite(Pref.drawerSort, DrawerSort.MOST_USED),
                PrefWrite(Pref.feedShowCalendar, true),
                PrefWrite(Pref.themeMode, ThemeMode.AUTO)
            )
        )
    }

    // Export, import, export again: the settings and the layout come back as they were.
    private fun roundTrip() = runBlocking {
        val graph = context.appGraph
        val before = graph.preferences.snapshot()
        val first = graph.repository.exportBackup()
        graph.repository.importBackup(first, { _, _ -> true }, { _, _ -> false }, snapshotFirst = false)
        val after = graph.preferences.snapshot()
        assertEquals("settings changed on a round trip", before, after)
        val second = graph.repository.exportBackup()
        val strip = { text: String ->
            JsonObject(Json.parseToJsonElement(text).jsonObject - "exportedAtEpochMs").toString()
        }
        assertEquals("the backup changed on a round trip", strip(first), strip(second))
    }

    private fun cube() {
        runBlocking { context.appGraph.preferences.set(Pref.scrollEffect, ScrollEffect.CUBE) }
        launchHome(context, device, WAIT_MS)
        closeDrawerIfOpen()
        val w = device.displayWidth
        val y = device.displayHeight / 2
        // A held drag turns into a long press (edit mode), so the turn is caught in flight instead:
        // animations ten times slower, a picture just after the finger lifts.
        val scale = shellText("settings get global animator_duration_scale").trim().ifEmpty { "1" }
        shell("settings put global animator_duration_scale $SLOW_ANIMATIONS")
        try {
            // Towards the later desktop pages and back, never into the Feed left of the first
            // page: a swipe that ends on the Feed can land on its "add a widget" button.
            repeat(2) { i ->
                device.swipe(w * 4 / 5, y, w / 5, y, SWIPE_STEPS)
                Thread.sleep(IN_FLIGHT_MS)
                shot("cube-left-$i-turning")
                Thread.sleep(SWIPE_PAUSE_MS * SLOW_ANIMATIONS)
            }
            shot("cube-left-end")
            repeat(2) { i ->
                device.swipe(w / 5, y, w * 4 / 5, y, SWIPE_STEPS)
                Thread.sleep(IN_FLIGHT_MS)
                shot("cube-right-$i-turning")
                Thread.sleep(SWIPE_PAUSE_MS * SLOW_ANIMATIONS)
            }
        } finally {
            shell("settings put global animator_duration_scale ${if (scale == "null") "1" else scale}")
        }
        // With a single desktop page the turns back end on the Feed, the cube's other face;
        // Back returns from it, as it does for a person.
        repeat(2) {
            if (device.hasObject(By.res(appId, "workspacePager"))) return@repeat
            device.pressBack()
            Thread.sleep(SWIPE_PAUSE_MS)
        }
        shot("cube-back-on-first")
        check(
            device.hasObject(By.res(appId, "workspacePager")),
            "the home screen is gone after the cube pages: ${describeScreen(device)}",
        )
        runBlocking { context.appGraph.preferences.set(Pref.scrollEffect, effect) }
    }

    private fun swipeUp() {
        val w = device.displayWidth
        val h = device.displayHeight
        device.swipe(w / 2, h * 4 / 5, w / 2, h / 8, SWIPE_STEPS)
    }

    private fun closeDrawerIfOpen() {
        repeat(2) {
            if (!device.hasObject(By.res(appId, "drawerSheet"))) return
            device.pressBack()
            device.wait(Until.gone(By.res(appId, "drawerSheet")), WAIT_MS)
        }
    }

    private fun check(ok: Boolean, what: String) {
        if (!ok) error(what)
    }

    private fun shot(name: String) {
        shotNo++
        shell("screencap -p $DIR/$label/%02d-$name.png".format(shotNo))
    }

    private fun shell(command: String) {
        shellText(command)
    }

    private fun shellText(command: String): String {
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).use { String(it.readBytes()) }
    }

    private companion object {
        const val TAG = "Bugholov"
        const val DIR = "/data/local/tmp/bugholov"
        const val WAIT_MS = 15_000L
        const val SETTLE_MS = 1_500L
        const val SWIPE_PAUSE_MS = 700L
        const val SWIPE_STEPS = 20
        const val SLOW_ANIMATIONS = 10
        const val IN_FLIGHT_MS = 250L
        const val PAGES_MAX = 3
        const val SCROLLS = 6
    }
}
