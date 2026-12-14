package com.supernova.launcher.fork

import android.content.Intent
import android.os.Process
import android.os.SystemClock
import android.os.UserManager
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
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
import java.util.regex.Pattern

// Temporary, on the ci/cat-stack branch only: a check of PRs #237–#240 on a layout shaped like a real one (the
// same categories, sizes, sorts and cells, filled with the emulator's own apps). Not for main. Each check is tried
// on its own and logged under the tag CatStack as CHECK name: PASS / FAIL / NOTE.
@RunWith(AndroidJUnit4::class)
class CategoryStackCheck {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val graph = context.appGraph
    private val serial = context.getSystemService(UserManager::class.java).getSerialNumberForUser(Process.myUserHandle())

    @Test
    fun check() {
        device.executeShellCommand("mkdir -p $DIR")
        log("display ${device.displayWidth}x${device.displayHeight}")
        step("layout") { plantLayout() }
        step("home-page") { homeShots() }
        step("talkback") { talkBack() }
        step("more-count") { moreCount() }
        step("size-labels") { sizeLabels() }
        step("motion") { motion() }
        step("picker-slots") { pickerSlots() }
        step("make-large") { makeLarge() }
        step("big-in-backup") { bigInBackup() }
        step("animations-off") { animationsOff() }
        device.executeShellCommand("sh -c 'echo done > $DIR/done.txt'")
    }

    // Size, sort, cell and large count of each category as on the phone this copies; members are stock apps.
    private class Plan(val name: String, val count: Int, val options: CategoryOptions, val manual: Boolean = false)

    private fun plantLayout() {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = context.packageManager.queryIntentActivities(launcher, 0)
            .filter { it.activityInfo.packageName != appId }
            .sortedBy { it.loadLabel(context.packageManager).toString() }
        log("launchable apps: ${apps.size}")
        fun key(i: Int) = apps[i % apps.size].let { "$serial/${it.activityInfo.packageName}/${it.activityInfo.name}" }
        var next = 0
        fun take(n: Int): Set<String> = (0 until n).map { key(next++) }.toCollection(LinkedHashSet())
        fun o(sort: CategorySort, size: CategorySize, col: Int, row: Int, large: Int = CategoryOptions.LARGE_DEFAULT) =
            CategoryOptions(sort = sort, size = size, large = large, col = col, row = row)
        val d = CategorySort.DRAWER
        val m = CategorySort.MANUAL
        val f = CategorySort.FREQUENCY
        val plan = listOf(
            Plan(MESSENGERS, 10, o(f, CategorySize.STRIP, 0, 0, 4)),
            Plan("Кіно і відео", 20, o(f, CategorySize.NORMAL, 0, 1, 6), manual = true),
            Plan("Ігри", 42, o(m, CategorySize.NORMAL, 2, 1, 6), manual = true),
            Plan(SOCIAL, 10, o(d, CategorySize.NORMAL, 0, 3, 6)),
            Plan("Фото і монтаж", 17, o(d, CategorySize.NORMAL, 2, 3, 6)),
            Plan("Медицина", 17, o(d, CategorySize.SMALL, 0, 5)),
            Plan("Держава і зв’язок", 9, o(d, CategorySize.SMALL, 1, 5)),
            Plan("Системні", 26, o(d, CategorySize.SMALL, 2, 5)),
            Plan("Навчання і читання", 8, o(d, CategorySize.SMALL, 3, 5)),
            Plan("Транспорт", 6, o(d, CategorySize.SMALL, 0, 6)),
            Plan("Покупки", 7, o(m, CategorySize.SMALL, 1, 6, 0), manual = true),
            Plan("Теми і віджети", 30, o(d, CategorySize.SMALL, 2, 6)),
            Plan("Розумний дім", 9, o(d, CategorySize.SMALL, 3, 6)),
            Plan("Інструменти", 39, o(m, CategorySize.NORMAL, 0, 7, 6), manual = true),
            Plan("ШІ", 25, o(d, CategorySize.SMALL, 2, 7)),
            Plan("Годинники", 12, o(d, CategorySize.SMALL, 3, 7)),
            Plan("Музика і аудіо", 15, o(m, CategorySize.SMALL, 0, 9), manual = true),
            Plan("Робота і пошта", 19, o(m, CategorySize.SMALL, 1, 9), manual = true),
            Plan(BANKS, 35, o(d, CategorySize.STRIP, 0, 10)),
            Plan("Мережа і VPN", 16, o(d, CategorySize.STRIP, 0, 11))
        )
        val groups = plan.mapIndexed { i, p ->
            next = i * 3 // each category starts at another app, as real ones differ
            DrawerGroup(
                p.name, take(minOf(p.count, apps.size)), order = i, type = DrawerGroupType.FOLDER,
                id = idOf(i), keepInMain = false, manualOrder = p.manual
            )
        }
        val options = plan.mapIndexed { i, p -> idOf(i) to p.options }.toMap()
        planIds = plan.mapIndexed { i, p -> p.name to idOf(i) }.toMap()
        runBlocking {
            graph.preferences.set(Pref.smartFolders, false)
            graph.preferences.set(Pref.drawerStyle, DrawerStyle.VERTICAL_GRID)
            graph.preferences.set(Pref.categoriesHomePage, true)
            graph.preferences.set(Pref.categoriesShowIcons, false)
            graph.preferences.set(Pref.categoriesLaunchLarge, true)
            graph.preferences.set(Pref.themeMode, ThemeMode.LIGHT)
            graph.preferences.updateDrawerGroups { groups }
            graph.preferences.set(Pref.categoriesOptions, CategoryOptionsStore.encode(options))
        }
        log("planted ${groups.size} categories")
    }

    private var planIds: Map<String, String> = emptyMap()

    private fun idOf(i: Int) = "stack-$i"

    // The home screen, then one page to the right: the categories page.
    private fun categoriesPage() {
        check(launchHome(context, device, WAIT_MS)) { "the home screen didn't draw" }
        settle()
        val w = device.displayWidth
        val y = device.displayHeight / 2
        device.swipe(w * 4 / 5, y, w / 5, y, SWIPE_STEPS)
        settle()
        // A hint over the bottom tiles, and a list left scrolled by the step before: back to the top.
        device.findObject(By.text(Pattern.compile("(?i)got it|зрозуміло|понятно")))?.click()
        // Scrolled in the list itself: a swipe down past its top would be the home screen's own gesture.
        val list = device.findObject(By.scrollable(true).pkg(appId))
        var turns = 0
        while (list != null && turns++ < 8 && list.scroll(Direction.UP, 1f)) Unit
        device.executeShellCommand("cmd statusbar collapse")
        log("page at the top after $turns turns; scrollables: ${device.findObjects(By.scrollable(true).pkg(appId)).map { it.className }}")
        settle()
    }

    private fun homeShots() {
        categoriesPage()
        shot("1-page-top")
        val w = device.displayWidth
        val h = device.displayHeight
        device.swipe(w / 2, h * 3 / 4, w / 2, h / 3, SWIPE_STEPS)
        settle()
        shot("1-page-scrolled")
        repeat(3) { device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, SWIPE_STEPS) }
        settle()
        shot("1-page-bottom")
    }

    private fun talkBack() {
        categoriesPage()
        val category = device.findObjects(By.desc(Pattern.compile("(Категорія|Категория|Category): .*")))
        val folder = device.findObjects(By.desc(Pattern.compile("(Папка|Folder): .*")))
        log("tiles read as category: ${category.size} (${category.take(3).map { it.contentDescription }})")
        log("tiles read as folder: ${folder.size}")
        result("talkback-category", category.isNotEmpty() && folder.isEmpty())
    }

    private fun moreCount() {
        categoriesPage()
        val tile = tileOf(BANKS)
        val plus = device.findObjects(By.text(Pattern.compile("\\+\\d+")))
        log("+N labels: ${plus.map { "${it.text} at ${it.visibleBounds}" }}; banks tile ${tile.visibleBounds}")
        shot("2-more")
        result("more-count", plus.any { tile.visibleBounds.contains(it.visibleBounds) })
    }

    // The labels are kept from screen readers (the icon names the size), so they are checked on the picture.
    private fun sizeLabels() {
        categoriesPage()
        nameOf(SOCIAL).longClick()
        settle()
        shot("3-tile-menu")
        log("tile menu: ${texts()}")
        result("tile-menu-opens", device.hasObject(By.desc(Pattern.compile("(?i).*(2×2|normal|звичайн|обычн).*"))))
        device.pressBack(); settle()
    }

    // The screen opening out of its tile and going back into it, caught while it moves.
    private fun motion() {
        categoriesPage()
        val name = nameOf(SOCIAL)
        name.click()
        SystemClock.sleep(MID_MS)
        device.executeShellCommand("screencap -p $DIR/4-a-opening.png")
        settle()
        shot("4-b-open")
        val open = device.hasObject(By.desc(Pattern.compile("(?i)більше параметрів|больше параметров|more options")))
        result("screen-opens", open)
        device.pressBack()
        SystemClock.sleep(MID_MS / 2)
        device.executeShellCommand("screencap -p $DIR/4-c-closing.png")
        settle()
        shot("4-d-closed")
        result("screen-closes", device.findObject(By.desc(Pattern.compile(".*: " + Pattern.quote(SOCIAL)))) != null)
    }

    // A tile of five large icons asks for five, not three.
    private fun pickerSlots() {
        categoriesPage()
        nameOf(SOCIAL).click()
        settle()
        startPicking()
        shot("5-picking")
        val hint = device.findObjects(By.pkg(appId)).mapNotNull { it.text }.firstOrNull { Regex("\\d+\\D+5").containsMatchIn(it) }
        log("picker hint: $hint; screen: ${texts()}")
        result("picker-five-slots", hint != null)
        device.pressBack(); settle(); device.pressBack(); settle()
    }

    // Long press on an app in a category sorted by launches: "Make large", and it stays first.
    private fun makeLarge() {
        categoriesPage()
        nameOf(MESSENGERS).click()
        settle()
        val labels = appLabels(MESSENGERS)
        val target = labels.lastOrNull() ?: error("no apps on the screen: ${texts()}")
        device.findObject(By.text(target)).longClick()
        settle()
        shot("6-a-app-menu")
        val row = device.findObject(By.text(Pattern.compile("(?i)зробити великою|сделать большой|make large")))
        result("make-large-row", row != null)
        row?.click()
        settle()
        val id = planIds.getValue(MESSENGERS)
        val big = runBlocking { CategoryOptionsStore.decode(graph.preferences.snapshot().categoriesOptions)[id]?.big }
        log("messengers big after the menu: $big (picked $target)")
        result("make-large-saved", !big.isNullOrEmpty())
        shot("6-b-after")
        val first = appLabels(MESSENGERS).firstOrNull()
        log("first app on the screen now: $first")
        result("make-large-leads", first == target)
        device.findObject(By.text(target))?.longClick()
        settle()
        val small = device.hasObject(By.text(Pattern.compile("(?i)зробити малою|сделать маленькой|make small")))
        result("make-small-row", small)
        device.pressBack(); settle(); device.pressBack(); settle()
        categoriesPage()
        shot("6-c-tile")
    }

    // The large icons go into a backup and come back from it.
    private fun bigInBackup() {
        val id = planIds.getValue(MESSENGERS)
        val before = runBlocking { CategoryOptionsStore.decode(graph.preferences.snapshot().categoriesOptions)[id]?.big }
        val raw = runBlocking { graph.repository.exportBackup() }
        log("backup holds a big list: ${raw.contains("big")}")
        runBlocking {
            val opts = CategoryOptionsStore.decode(graph.preferences.snapshot().categoriesOptions).toMutableMap()
            opts.keys.forEach { k -> opts[k] = opts.getValue(k).copy(big = emptyList()) }
            graph.preferences.set(Pref.categoriesOptions, CategoryOptionsStore.encode(opts))
        }
        val result = runBlocking { graph.repository.importBackup(raw, { _, _ -> true }, { _, _ -> false }) }
        val after = runBlocking { CategoryOptionsStore.decode(graph.preferences.snapshot().categoriesOptions)[id]?.big }
        log("import: $result; big before $before, after $after")
        result("big-in-backup", !before.isNullOrEmpty() && before == after)
    }

    // With the system's animations off the screen opens and closes at once, without a crash.
    private fun animationsOff() {
        device.executeShellCommand("settings put global animator_duration_scale 0")
        try {
            categoriesPage()
            nameOf(SOCIAL).click()
            settle()
            shot("7-a-open-no-anim")
            device.pressBack()
            settle()
            shot("7-b-closed-no-anim")
            result("animations-off", device.findObject(By.desc(Pattern.compile(".*: " + Pattern.quote(SOCIAL)))) != null)
        } finally {
            device.executeShellCommand("settings put global animator_duration_scale 1")
        }
    }

    private fun startPicking() {
        val more = device.findObject(By.desc(Pattern.compile("(?i)більше параметрів|больше параметров|more options")))
            ?: error("no ⋮ button: ${texts()}")
        more.click()
        settle()
        val pick = device.findObject(By.text(Pattern.compile("(?i).*(великі іконки|большие значки|большие иконки|large icons).*")))
            ?: error("no pick item: ${texts()}")
        pick.click()
        settle()
    }

    // The tile of [category] by its description, scrolled to where it is shown whole.
    private fun tileOf(category: String): UiObject2 {
        val pattern = Pattern.compile(".*: " + Pattern.quote(category))
        val w = device.displayWidth
        val h = device.displayHeight
        repeat(6) {
            val tile = device.findObject(By.desc(pattern))
            if (tile != null && tile.visibleBounds.height() > h / 20 && tile.visibleBounds.bottom < h * 4 / 5) return tile
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 2, SWIPE_STEPS)
            settle()
        }
        return device.findObject(By.desc(pattern)) ?: error("no tile $category: ${texts()}")
    }

    // The tile's name, which opens the category (its icons launch apps).
    private fun nameOf(category: String): UiObject2 {
        tileOf(category)
        return device.findObject(By.text(category)) ?: tileOf(category)
    }

    private fun appLabels(title: String): List<String> = device.findObjects(By.pkg(appId)).mapNotNull { o ->
        o.text?.takeIf { it.isNotBlank() && it != title && o.visibleBounds.top > device.displayHeight / 6 }
    }.distinct()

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

    private fun result(name: String, pass: Boolean) = log("CHECK $name: ${if (pass) "PASS" else "FAIL"}")

    private fun shot(name: String) {
        device.waitForIdle()
        device.executeShellCommand("screencap -p $DIR/$name.png")
    }

    private fun settle() {
        device.waitForIdle()
        SystemClock.sleep(SETTLE_MS)
    }

    private fun texts(): String = device.findObjects(By.pkg(appId)).flatMap { o ->
        listOfNotNull(o.text?.takeIf { it.isNotBlank() }, o.contentDescription?.takeIf { it.isNotBlank() }?.let { "desc:$it" })
    }.distinct().take(60).joinToString(" | ")

    private fun log(line: String) {
        Log.i(TAG, line)
    }

    private companion object {
        const val TAG = "CatStack"
        const val DIR = "/data/local/tmp/kilonova-shots"
        const val MESSENGERS = "Месенджери"
        const val SOCIAL = "Соцмережі"
        const val BANKS = "Банки й фінанси"
        const val WAIT_MS = 20_000L
        const val SETTLE_MS = 2_000L
        const val MID_MS = 90L
        const val SWIPE_STEPS = 20
    }
}
