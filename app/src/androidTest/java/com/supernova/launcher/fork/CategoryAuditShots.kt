package com.supernova.launcher.fork

import android.content.Intent
import android.os.Process
import android.os.SystemClock
import android.os.UserManager
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.categories.CategoryOptions
import com.supernova.launcher.fork.categories.CategoryOptionsStore
import com.supernova.launcher.fork.categories.CategorySize
import com.supernova.launcher.fork.categories.CategorySort
import com.supernova.launcher.launchHome
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.theme.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.util.regex.Pattern

// Temporary, on the ci/cat-audit branch only: pictures of the Categories style for an audit (light, dark, big
// font, small and wide screens, the large-icon picker) and a backup round trip of the chosen large icons.
// Not for main. Every step is tried on its own and logged under the tag CatAudit.
@RunWith(AndroidJUnit4::class)
class CategoryAuditShots {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val graph = context.appGraph
    private val report = StringBuilder()
    private var prefix = "uk"

    @Test
    fun shoot() {
        val part = InstrumentationRegistry.getArguments().getString("part") ?: "all"
        prefix = part
        device.executeShellCommand("mkdir -p $DIR")
        log("display ${device.displayWidth}x${device.displayHeight}, part=$part")
        step("layout") { plantLayout() }
        if (part == "ru") {
            step("ru-drawer") { drawer("ru") }
            step("ru-picker") { picker("ru", MUSIC) }
        } else if (part == "flow") {
            step("tile-menu") { tileMenu() }
            step("picker-strip") { picker("4-strip", MUSIC) }
            step("picker-half") { picker("4b-half", WORK) }
            step("backup") { backupRoundTrip() }
        } else {
            step("light") { drawer("1-light") }
            step("home-page") { homePage("2-home") }
            step("tile-menu") { tileMenu() }
            step("picker-strip") { picker("4-strip", MUSIC) }
            step("backup") { backupRoundTrip() }
            step("dark") { runBlocking { graph.preferences.set(Pref.themeMode, ThemeMode.DARK) }; drawer("6-dark") }
            runBlocking { graph.preferences.set(Pref.themeMode, ThemeMode.LIGHT) }
            step("font") { withShell("settings put system font_scale 1.3", "settings put system font_scale 1.0") { drawer("7-font130") } }
            step("small") { withShell("wm size 720x1280;wm density 320", "wm size reset;wm density reset") { drawer("8-small") } }
            step("wide") { withShell("wm size 1600x2560;wm density 320", "wm size reset;wm density reset") { drawer("9-wide") } }
        }
        Log.i(TAG, report.toString())
        device.executeShellCommand("sh -c 'echo done > $DIR/done-$part.txt'")
    }

    private fun plantLayout() {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = context.packageManager.queryIntentActivities(launcher, 0)
            .filter { it.activityInfo.packageName != appId }
            .sortedBy { it.loadLabel(context.packageManager).toString() }
        log("launchable apps (${apps.size}): " + apps.joinToString { it.loadLabel(context.packageManager).toString() })
        val serial = context.getSystemService(UserManager::class.java).getSerialNumberForUser(Process.myUserHandle())
        fun key(i: Int) = apps[i % apps.size].let { "$serial/${it.activityInfo.packageName}/${it.activityInfo.name}" }
        var next = 0
        fun take(n: Int): Set<String> = (0 until n).map { key(next++) }.toCollection(LinkedHashSet())
        val plan = listOf(
            Triple(MUSIC, 6, CategoryOptions(size = CategorySize.STRIP, large = 5)),
            Triple(MESSENGERS, 7, CategoryOptions(size = CategorySize.STRIP, large = 5)),
            Triple(WORK, 2, CategoryOptions(size = CategorySize.HALF)),
            Triple(SOCIAL, 8, CategoryOptions(size = CategorySize.NORMAL, large = 3)),
            Triple(TOOLS, 9, CategoryOptions(size = CategorySize.NORMAL, large = CategoryOptions.ONE_AND_FIVE)),
            Triple("Держава і зв’язок", 3, CategoryOptions(size = CategorySize.SMALL)),
            Triple("Навчання і читання", 4, CategoryOptions(size = CategorySize.SMALL)),
            Triple("ШІ", 2, CategoryOptions(size = CategorySize.SMALL)),
            Triple("Годинники", 2, CategoryOptions(size = CategorySize.SMALL)),
            Triple("Банки й фінанси", 5, CategoryOptions(size = CategorySize.STRIP, large = 4)),
            Triple("Нотатки", 1, CategoryOptions())
        )
        val groups = plan.mapIndexed { i, (name, n, _) ->
            DrawerGroup(name, take(n), order = i, type = DrawerGroupType.FOLDER, id = "audit-$i", keepInMain = false)
        }
        val options = plan.mapIndexed { i, (_, _, o) -> "audit-$i" to o }.toMap()
        runBlocking {
            graph.preferences.set(Pref.smartFolders, false)
            graph.preferences.set(Pref.drawerStyle, DrawerStyle.CATEGORIES)
            graph.preferences.set(Pref.categoriesHomePage, true)
            graph.preferences.set(Pref.themeMode, ThemeMode.LIGHT)
            graph.preferences.updateDrawerGroups { groups }
            graph.preferences.set(Pref.categoriesOptions, CategoryOptionsStore.encode(options))
        }
        logGroups("planted")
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
        device.findObject(By.text(Pattern.compile("(?i)got it|зрозуміло|понятно|ок")))?.click()
        settle()
    }

    private fun drawer(name: String) {
        home()
        openDrawer()
        shot("$name-a-top")
        dump("$name-a-top")
        val w = device.displayWidth
        val h = device.displayHeight
        device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, SWIPE_STEPS * 2)
        settle()
        shot("$name-b-mid")
        repeat(3) { device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, SWIPE_STEPS) }
        settle()
        shot("$name-c-bottom")
        dump("$name-c-bottom")
        device.pressBack()
        settle()
    }

    private fun homePage(name: String) {
        home()
        val w = device.displayWidth
        val y = device.displayHeight / 2
        device.swipe(w * 4 / 5, y, w / 5, y, SWIPE_STEPS)
        settle()
        shot("$name-right")
        home()
        device.swipe(w / 5, y, w * 4 / 5, y, SWIPE_STEPS)
        settle()
        shot("$name-left")
    }

    private fun tileMenu() {
        home()
        openDrawer()
        tileOf(WORK).longClick()
        settle()
        shot("3-tile-longpress")
        dump("3-tile-longpress")
        val options = device.findObject(By.text(Pattern.compile("(?i).*(налаштування|параметри|options|настройки).*")))
        if (options != null) {
            log("tile menu item: ${options.text}")
            options.click()
            settle()
            shot("3b-tile-options")
            dump("3b-tile-options")
        } else {
            log("no options item in the tile menu: ${texts()}")
        }
        device.pressBack(); settle(); device.pressBack(); settle()
    }

    // Opens [category], its ⋮ menu, "Choose large icons", shoots the hint, then backs out.
    private fun picker(name: String, category: String) {
        openCategory(category)
        shot("$name-a-open")
        dump("$name-a-open")
        startPicking()
        shot("$name-b-picking")
        log("$name hint: ${texts()}")
        device.pressBack(); settle(); device.pressBack(); settle(); device.pressBack(); settle()
    }

    private fun openCategory(category: String) {
        home()
        openDrawer()
        tileOf(category).click()
        settle()
    }

    // A category's tile by its description ("Folder: name"), scrolled to where it is shown whole.
    private fun tileOf(category: String): androidx.test.uiautomator.UiObject2 {
        val pattern = Pattern.compile(".*: " + Pattern.quote(category))
        val w = device.displayWidth
        val h = device.displayHeight
        repeat(6) {
            val tile = device.findObject(By.desc(pattern))
            if (tile != null && tile.visibleBounds.height() > h / 12 && tile.visibleBounds.bottom < h * 9 / 10) return tile
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 2, SWIPE_STEPS)
            settle()
        }
        return device.findObject(By.desc(pattern)) ?: error("no tile $category: ${texts()}")
    }

    private fun startPicking() {
        val more = device.findObject(By.desc(Pattern.compile("(?i)більше параметрів|больше параметров|more options")))
            ?: error("no ⋮ button: ${texts()}")
        more.click()
        settle()
        shot("$prefix-menu-${SystemClock.uptimeMillis() % 1000}")
        val pick = device.findObject(By.text(Pattern.compile("(?i).*(великі іконки|большие значки|большие иконки|large icons).*")))
            ?: error("no pick item: ${texts()}")
        pick.click()
        settle()
    }

    // The large icons chosen in the category screen, then a backup taken, the order scrambled, the backup restored.
    private fun backupRoundTrip() {
        openCategory(SOCIAL)
        startPicking()
        shot("5-a-picking")
        val labels = appLabelsOnScreen()
        log("labels on the category screen: $labels")
        val chosen = labels.takeLast(3).reversed()
        chosen.forEach { label ->
            device.findObject(By.text(label))?.click() ?: log("no app label $label")
            SystemClock.sleep(SHORT_MS)
        }
        settle()
        shot("5-b-picked")
        log("picked: $chosen")
        device.pressBack(); settle(); device.pressBack(); settle()
        logGroups("after picking")
        openCategory(SOCIAL)
        shot("5-c-social-after-pick")
        device.pressBack(); settle(); device.pressBack(); settle()
        val raw = runBlocking { graph.repository.exportBackup() }
        val social = Regex("${SOCIAL}\\|[^\"]*").find(raw)?.value
        log("backup holds social group: $social")
        log("backup holds options: ${Regex("categories_?[oO]ptions[^,}]*").findAll(raw).map { it.value }.toList()}")
        device.executeShellCommand("sh -c 'echo > $DIR/backup-len-${raw.length}.txt'")
        runBlocking {
            graph.preferences.updateDrawerGroups { groups ->
                groups.map { if (it.name == SOCIAL) it.copy(members = it.members.sorted().toCollection(LinkedHashSet()), manualOrder = false) else it }
            }
            val opts = CategoryOptionsStore.decode(graph.preferences.snapshot().categoriesOptions).toMutableMap()
            opts.keys.forEach { k -> opts[k] = opts.getValue(k).copy(sort = CategorySort.DRAWER) }
            graph.preferences.set(Pref.categoriesOptions, CategoryOptionsStore.encode(opts))
        }
        logGroups("scrambled")
        val result = runBlocking { graph.repository.importBackup(raw, { _, _ -> true }, { _, _ -> false }) }
        log("import result: $result")
        logGroups("restored")
        home()
        openCategory(SOCIAL)
        shot("5-d-social-after-restore")
        device.pressBack(); settle(); device.pressBack(); settle()
    }

    private fun appLabelsOnScreen(): List<String> {
        val skip = setOf(SOCIAL)
        return device.findObjects(By.pkg(appId)).mapNotNull { o ->
            o.text?.takeIf { it.isNotBlank() && it !in skip && o.visibleBounds.top > device.displayHeight / 6 }
        }.distinct()
    }

    private fun logGroups(stage: String) = runBlocking {
        val prefs = graph.preferences.snapshot()
        prefs.drawerGroups.mapNotNull { DrawerGroup.decode(it) }.sortedBy { it.order }.forEach { g ->
            log("$stage group ${g.name} manual=${g.manualOrder} members=${g.members.map { it.substringAfterLast('/').substringAfterLast('.') }}")
        }
        log("$stage options ${prefs.categoriesOptions}")
    }

    private fun withShell(on: String, off: String, block: () -> Unit) {
        on.split(';').forEach { device.executeShellCommand(it) }
        SystemClock.sleep(SETTLE_MS)
        try {
            block()
        } finally {
            off.split(';').forEach { device.executeShellCommand(it) }
            SystemClock.sleep(SETTLE_MS)
        }
    }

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
        device.executeShellCommand("screencap -p $DIR/$prefix-$name.png")
        log("shot $prefix-$name")
    }

    private fun dump(name: String) {
        val out = ByteArrayOutputStream()
        runCatching { device.dumpWindowHierarchy(out) }
        val file = java.io.File(context.getExternalFilesDir(null), "$prefix-$name.xml")
        runCatching { file.writeBytes(out.toByteArray()) }
        device.executeShellCommand("cp ${file.absolutePath} $DIR/")
    }

    private fun settle() {
        device.waitForIdle()
        SystemClock.sleep(SETTLE_MS)
    }

    private fun texts(): String = device.findObjects(By.pkg(appId)).flatMap { o ->
        listOfNotNull(o.text?.takeIf { it.isNotBlank() }, o.contentDescription?.takeIf { it.isNotBlank() }?.let { "desc:$it" })
    }.distinct().take(80).joinToString(" | ")

    private fun log(line: String) {
        report.append(line).append('\n')
        Log.i(TAG, line)
    }

    private companion object {
        const val TAG = "CatAudit"
        const val DIR = "/data/local/tmp/kilonova-shots"
        const val MUSIC = "Музика"
        const val MESSENGERS = "Месенджери"
        const val WORK = "Робота"
        const val SOCIAL = "Соцмережі"
        const val TOOLS = "Інструменти"
        const val WAIT_MS = 20_000L
        const val SETTLE_MS = 2_000L
        const val SHORT_MS = 600L
        const val SWIPE_STEPS = 20
    }
}
