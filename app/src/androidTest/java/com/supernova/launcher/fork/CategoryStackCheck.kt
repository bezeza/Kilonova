package com.supernova.launcher.fork

import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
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

// Temporary, on the ci/cat-stack branch only: a check of PRs #237–#248 on a layout shaped like a real one (the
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
        step("open-button") { openButton() }
        step("strip-six") { stripSix() }
        step("tile-tint") { tileTint() }
        step("new-button") { newButton() }
        step("empty-home") { emptyHome() }
        step("frequent-row") { frequentRow() }
        step("big-choice") { bigChoice() }
        step("home-strip") { homeStrip() }
        step("empty-drawer") { emptyDrawer() }
        device.executeShellCommand("sh -c 'echo done > $DIR/done.txt'")
    }

    // Temporary audit walk: the same layout, then each screen a new user meets, in the app's language, shot for
    // people to look at. Shots are named with the tag the run is given (ru / uk).
    @Test
    fun audit() {
        val tag = InstrumentationRegistry.getArguments().getString("tag") ?: "x"
        device.executeShellCommand("mkdir -p $DIR")
        step("layout") { plantLayout() }
        for (icons in listOf(false, true)) {
            val t = "$tag-" + (if (icons) "icons" else "rows")
            runBlocking { graph.preferences.set(Pref.popupActionIcons, icons) }
            step("$t-page") { categoriesPage(); shot("$t-01-page") }
            step("$t-tile-menu") { categoriesPage(); tileOf(GAMES).longClick(); settle(); shot("$t-02-tile-menu"); device.pressBack(); settle() }
            step("$t-strip-menu") { categoriesPage(); tileOf(MESSENGERS).longClick(); settle(); shot("$t-03-strip-menu"); device.pressBack(); settle() }
            step("$t-name-apps") { categoriesPage(); tileOf(GAMES).longClick(); settle(); tapRow(NAME_APPS); shot("$t-04-name-apps"); device.pressBack(); settle(); device.pressBack(); settle() }
            step("$t-open") {
                categoriesPage(); nameOf(GAMES).click(); settle(); shot("$t-05-open")
                device.findObject(By.desc(MORE))?.click(); settle(); shot("$t-06-more")
                tapRow(OPTIONS); shot("$t-07-options"); device.pressBack(); settle(); device.pressBack(); settle()
            }
            step("$t-app-in-category") {
                categoriesPage(); nameOf(GAMES).click(); settle()
                appLabels(GAMES).firstOrNull()?.let { device.findObject(By.text(it))?.longClick() }; settle()
                shot("$t-08-app-in-category"); device.pressBack(); settle(); device.pressBack(); settle()
            }
            step("$t-home-app") { homeApp("$t-09-home-app") }
        }
        step("$tag-to-home") {
            categoriesPage(); tileOf(GAMES).longClick(); settle(); tapRow(TO_HOME)
            check(launchHome(context, device, WAIT_MS)) { "no home" }; settle(); shot("$tag-10-home-after-add")
            val w = device.displayWidth; val y = device.displayHeight / 2
            device.swipe(w / 5, y, w * 4 / 5, y, SWIPE_STEPS); settle(); shot("$tag-11-home-page-left")
            device.findObject(By.desc(Pattern.compile(".*" + Pattern.quote(GAMES) + ".*")))?.longClick(); settle()
            shot("$tag-12-home-tile-menu"); device.pressBack(); settle()
        }
        step("$tag-drawer") {
            check(launchHome(context, device, WAIT_MS)) { "no home" }; settle()
            val w = device.displayWidth; val h = device.displayHeight
            device.swipe(w / 2, h * 9 / 10, w / 2, h / 5, SWIPE_STEPS); settle(); shot("$tag-13-drawer")
            device.pressBack(); settle()
        }
        // Big text, as an older user has it.
        device.executeShellCommand("settings put system font_scale 1.3")
        try {
            step("$tag-big-text") {
                categoriesPage(); shot("$tag-14-big-text-page")
                tileOf(GAMES).longClick(); settle(); shot("$tag-15-big-text-tile-menu"); device.pressBack(); settle()
                homeApp("$tag-16-big-text-home-app")
            }
        } finally {
            device.executeShellCommand("settings put system font_scale 1.0")
        }
        // A small phone.
        device.executeShellCommand("wm size 720x1280")
        device.executeShellCommand("wm density 300")
        try {
            step("$tag-small") {
                SystemClock.sleep(3_000)
                categoriesPage(); shot("$tag-17-small-page")
                tileOf(GAMES).longClick(); settle(); shot("$tag-18-small-tile-menu"); device.pressBack(); settle()
                homeApp("$tag-19-small-home-app")
            }
        } finally {
            device.executeShellCommand("wm size reset")
            device.executeShellCommand("wm density reset")
        }
        device.executeShellCommand("sh -c 'echo done > $DIR/done-$tag.txt'")
    }

    // An app on the home screen, long-pressed.
    private fun homeApp(name: String) {
        check(launchHome(context, device, WAIT_MS)) { "no home" }
        settle()
        val pager = device.findObject(By.res(appId, "workspacePager")) ?: error("no pager")
        val label = pager.findObjects(By.clazz("android.widget.TextView")).firstOrNull { !it.text.isNullOrBlank() }
            ?: error("no app on home: ${texts()}")
        log("home app: ${label.text}")
        label.longClick()
        settle()
        shot(name)
        device.pressBack()
        settle()
    }

    // A menu row by its words, or by its icon's description when the menu shows icons only.
    private fun tapRow(pattern: Pattern) {
        val row = device.findObject(By.text(pattern)) ?: device.findObject(By.desc(pattern))
            ?: error("no row $pattern: ${texts()}")
        row.click()
        settle()
    }

    // Size, sort, cell and large count of each category as on the phone this copies; members are stock apps.
    private class Plan(val name: String, val count: Int, val options: CategoryOptions, val manual: Boolean = false)

    private fun white() = runCatching {
        val bitmap = Bitmap.createBitmap(WALL, WALL, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        WallpaperManager.getInstance(context).setBitmap(bitmap)
        log("wallpaper set to white")
    }.onFailure { log("NOTE wallpaper not set: ${it.message}") }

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
            Plan("Медицина", 17, o(d, CategorySize.SMALL, 0, 5).copy(tint = "blue")),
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
            Plan(WORK, 2, o(m, CategorySize.SMALL, 1, 9), manual = true),
            Plan(BANKS, 35, o(d, CategorySize.STRIP, 0, 10, CategoryOptions.STRIP_SIX)),
            Plan(VPN, 2, o(d, CategorySize.STRIP, 0, 11)),
            Plan(EMPTY, 0, o(d, CategorySize.NORMAL, 0, 12)),
            Plan(BIG, 20, o(d, CategorySize.WIDE, 0, 14, CategoryOptions.BIG_BASE + 1))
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
        white()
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
        toTop()
    }

    // The page keeps where it was scrolled; back to its top.
    private fun toTop() {
        val w = device.displayWidth
        val h = device.displayHeight
        repeat(6) { device.swipe(w / 2, h / 4, w / 2, h * 3 / 4, SWIPE_STEPS) }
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

    private fun sizeLabels() {
        categoriesPage()
        nameOf(SOCIAL).longClick()
        settle()
        shot("3-tile-menu")
        val labels = listOf("2×2", "4×2", "1×1", "4×4", "2×4", "4×1", "2×1").filter { device.hasObject(By.text(it)) }
        log("size labels shown: $labels")
        result("size-labels", labels.size >= 5)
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

    // A strip of two apps in four places opens from its spare place; a full strip has no such button.
    private fun openButton() {
        categoriesPage()
        val messengers = tileOf(MESSENGERS).visibleBounds
        result("open-button-not-on-full-row", device.findObjects(By.desc(OPEN)).none { messengers.contains(it.visibleBounds) })
        val vpn = tileOf(VPN).visibleBounds
        val buttons = device.findObjects(By.desc(OPEN))
        log("open buttons: ${buttons.map { it.visibleBounds }}; vpn tile $vpn")
        shot("8-a-open-button")
        val own = buttons.firstOrNull { vpn.contains(it.visibleBounds) }
        result("open-button-shown", own != null)
        tileOf(VPN)
        device.findObjects(By.desc(OPEN)).firstOrNull()?.click() ?: error("no open button")
        settle()
        shot("8-b-opened-by-button")
        result("open-button-opens", device.hasObject(By.desc(MORE)))
        device.pressBack(); settle()
    }

    // The banks strip, set to six, offers six in its menu.
    private fun stripSix() {
        categoriesPage()
        val tile = tileOf(BANKS)
        shot("9-a-strip-six")
        tile.longClick()
        settle()
        shot("9-b-strip-menu")
        val texts = texts()
        log("strip menu: $texts")
        val six = device.findObject(By.text(Pattern.compile(".*(смузі|полосе|strip): 6.*")))
        if (six == null) {
            device.findObject(By.text(Pattern.compile("(?i)налаштування категорії|настройки категории|category settings")))?.click()
            settle()
            shot("9-c-strip-options")
            log("options: ${texts()}")
        }
        result("strip-six-offered", six != null || device.hasObject(By.text(Pattern.compile(".*: 6$"))))
        device.pressBack(); settle()
    }

    // A tile of its own colour; its options name the colour.
    private fun tileTint() {
        categoriesPage()
        tileOf("Медицина").longClick()
        settle()
        device.findObject(By.text(Pattern.compile("(?i)налаштування категорії|настройки категории|category settings")))
            ?.click() ?: error("no options row: ${texts()}")
        settle()
        shot("10-a-tint-options")
        val row = device.findObject(By.text(Pattern.compile("(?i)(колір плитки|цвет плитки|tile colou?r).*")))
        log("tint row: ${row?.text}")
        result("tint-row", Regex("(?i)синій|синий|blue").containsMatchIn(row?.text.orEmpty()))
        device.pressBack(); settle()
        categoriesPage()
        tileOf("Медицина")
        shot("10-b-tinted-tile")
    }

    // The "+ New category" button is narrower than the page.
    private fun newButton() {
        categoriesPage()
        val w = device.displayWidth
        val h = device.displayHeight
        var button: UiObject2? = null
        repeat(8) {
            button = device.findObject(By.text(Pattern.compile(".*(Нова категорія|Новая категория|New category).*")))
            if (button != null) return@repeat
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, SWIPE_STEPS)
            settle()
        }
        shot("11-new-button")
        val b = button?.visibleBounds
        log("new button: $b of width $w")
        result("new-button-narrow", b != null && b.width() < w * 2 / 3)
    }

    // An empty category: on the home page it has no tile (no content); in the drawer it takes one cell.
    private fun emptyHome() {
        categoriesPage()
        val w = device.displayWidth
        val h = device.displayHeight
        repeat(6) { device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, SWIPE_STEPS) }
        settle()
        shot("12-empty-home")
        val tile = device.findObject(By.desc(Pattern.compile(".*: " + Pattern.quote(EMPTY))))
        log("NOTE empty category on the home page: ${tile?.visibleBounds ?: "no tile"}")
    }

    // Frequent with nothing counted yet: its note in one row, not a big empty square.
    private fun frequentRow() {
        categoriesPage()
        val tile = device.findObject(By.desc(Pattern.compile(".*: (Часто|Frequent).*")))
        val b = tile?.visibleBounds
        log("frequent tile: $b")
        shot("14-frequent")
        result("frequent-one-row", b != null && b.height() < device.displayWidth / 3)
    }

    private fun emptyDrawer() {
        runBlocking { graph.preferences.set(Pref.drawerStyle, DrawerStyle.CATEGORIES) }
        check(launchHome(context, device, WAIT_MS)) { "the home screen didn't draw" }
        settle()
        val w = device.displayWidth
        val h = device.displayHeight
        device.swipe(w / 2, h * 4 / 5, w / 2, h / 5, SWIPE_STEPS)
        settle()
        shot("13-a-drawer")
        var tile: UiObject2? = null
        repeat(8) {
            tile = device.findObject(By.desc(Pattern.compile(".*: " + Pattern.quote(EMPTY))))
            if (tile != null) return@repeat
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, SWIPE_STEPS)
            settle()
        }
        shot("13-b-drawer-empty")
        val b = tile?.visibleBounds
        val note = device.findObject(By.text(Pattern.compile("Порожньо|Пусто|Empty")))
        log("empty tile in the drawer: $b; note: ${note?.visibleBounds}")
        if (b == null) log("NOTE no empty tile in the drawer either") else result("empty-one-cell", b.width() < w / 3)
        device.pressBack(); settle()
        runBlocking { graph.preferences.set(Pref.drawerStyle, DrawerStyle.VERTICAL_GRID) }
    }

    // A wide tile with one large icon offers none, one and two, and takes two from the menu.
    private fun bigChoice() {
        categoriesPage()
        val tile = tileOf(BIG)
        log("big tile: ${tile.visibleBounds}")
        shot("15-a-wide-one-large")
        tile.longClick()
        settle()
        shot("15-b-wide-menu")
        val pattern = Pattern.compile("(?i)(великих іконок|больших значков|large icons): 2")
        val two = device.findObject(By.desc(pattern))
        val none = device.hasObject(By.desc(Pattern.compile("(?i)без великих іконок|без больших значков|no large icons")))
        log("wide menu: ${texts()}")
        result("big-choice-offered", two != null && none)
        two?.click()
        settle()
        val id = planIds.getValue(BIG)
        val large = runBlocking { CategoryOptionsStore.decode(graph.preferences.snapshot().categoriesOptions)[id]?.large }
        log("wide tile large after the menu: $large")
        result("big-choice-saved", large == CategoryOptions.BIG_BASE + 2)
        device.pressBack(); settle()
        categoriesPage()
        tileOf(BIG)
        shot("15-c-wide-two-large")
    }

    // The strip of six put on the home screen shows six places there too, not four.
    private fun homeStrip() {
        categoriesPage()
        tileOf(BANKS).longClick()
        settle()
        val add = device.findObject(By.text(Pattern.compile("(?i)(плиткою на головний|плиткой на главный|tile to home|додати на головний|добавить на главный|add to home).*")))
        log("add row: ${add != null}")
        add?.click()
        settle()
        check(launchHome(context, device, WAIT_MS)) { "the home screen didn't draw" }
        settle()
        shot("16-home-strip")
        val tile = device.findObject(By.desc(Pattern.compile(".*" + Pattern.quote(BANKS) + ".*")))
        val b = tile?.visibleBounds
        log("home strip: $b")
        val inside = if (b == null) emptyList() else device.findObjects(By.pkg(appId)).filter { o ->
            val r = o.visibleBounds
            o != tile && b.contains(r) && r.width() in 1 until b.width() / 3 && r.height() > b.height() / 4
        }
        log("home strip places: ${inside.size} ${inside.map { it.contentDescription ?: it.text }}")
        result("home-strip-six", inside.size >= 6)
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
        const val WORK = "Робота і пошта"
        const val VPN = "Мережа і VPN"
        const val EMPTY = "Порожня"
        const val BIG = "Великі плитки"
        const val GAMES = "Ігри"
        val NAME_APPS: Pattern = Pattern.compile("(?i)(назва й застосунки|название и приложения|name and apps)")
        val OPTIONS: Pattern = Pattern.compile("(?i)(налаштування категорії|настройки категории|category settings)")
        val TO_HOME: Pattern = Pattern.compile("(?i)(плиткою на головний|плиткой на главный|tile to home|додати на головний|добавить на главный|add to home).*")
        const val WALL = 64
        val OPEN: Pattern = Pattern.compile("(?i)відкрити категорію|открыть категорию|open category")
        val MORE: Pattern = Pattern.compile("(?i)більше параметрів|больше параметров|more options")
        const val WAIT_MS = 20_000L
        const val SETTLE_MS = 2_000L
        const val MID_MS = 90L
        const val SWIPE_STEPS = 20
    }
}
