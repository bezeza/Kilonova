package com.supernova.launcher.fork.drawer

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.Animations
import com.supernova.launcher.ui.AppDrawerAdapter
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// The app menu's letter strips (setting "Letters at the side"): a letter brings up an island with the apps under it,
// those in folders too. The island goes with the menu, the tab or a search.
// [newCells]: an app grid's adapter as the menu sets one up, calling back after a tap has opened an app. [dress]
// gives it the menu's icon size and labels as they are now.
@Suppress("TooManyFunctions") // One controller: the strips, the island and the colours share its state.
class DrawerLetters(
    private val container: ViewGroup,
    search: EditText,
    newCells: (opened: () -> Unit) -> AppDrawerAdapter,
    // Icons at [LetterOptions.icon] of the menu's size, names shown or not.
    private val dress: (AppDrawerAdapter, LetterOptions) -> Unit,
    // Saves the letters' options.
    private val save: (LetterOptions) -> Unit,
    // An app's icon, at once or when it has been drawn.
    icon: (LaunchableApp, (Drawable) -> Unit) -> Unit
) {

    private var picked: Char? = null

    // What the strip was switched to, colours or letters; until then the setting decides.
    private var switched: Boolean? = null
    private val byColour: Boolean get() = options.colours && (switched ?: options.coloursFirst)
    private var redrawDue = false
    private val hues = IconHues(icon) { redrawSoon() }
    private val flings = FlingWatch {
        main.comeForScroll()
        second.comeForScroll()
    }

    // The strip the picked letter is on and its height there, to fill the island again when the apps change.
    private var pickedOn: LetterStrip? = null
    private var pickedAt = 0f
    private var tab: Any? = null
    // The alphabet one strip shows, and the one the button last asked for: until then the tab's apps decide.
    private var script = Letters.Script.LATIN
    private var asked: Letters.Script? = null
    private var searching = !search.text.isNullOrEmpty()
    private var prefs: LauncherPrefs? = null
    private var apps: List<LaunchableApp> = emptyList()

    private val cells = newCells { island.postDelayed(::close, LAUNCH_MS) }
    private val island: LetterIsland = LetterIsland(container.context, cells, { close() }, ::tune)
    private val newPreviewCells = { newCells {} }

    // One strip serves alone; the second stands for the Cyrillic letters when the alphabets have a side each.
    private val main: LetterStrip = container.addStrip(::pick, ::switch)
    private val second: LetterStrip = container.addStrip(::pick, ::switch)

    // The island dims its own list only; these dim the rest of the menu with it.
    private val shade = List(2) { ColorDrawable() }

    // The keyboard's height; the strips and the island stand clear of it.
    var keyboard = 0
        set(value) {
            field = value
            place()
        }

    private val options: LetterOptions get() = prefs?.let(LetterOptions::of) ?: LetterOptions()
    private val side: LettersSide get() = options.side

    init {
        island.visibility = View.GONE
        container.addView(island)
        main.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                // A swipe between tabs drags the whole frame: the strips are put back every frame.
                v.viewTreeObserver.addOnPreDrawListener {
                    main.translationX = -container.translationX
                    second.translationX = -container.translationX
                    true
                }
                v.viewTreeObserver.addOnGlobalLayoutListener {
                    if (!container.isShown && picked != null) v.post { close() }
                    // Here, as the tabs' lists come and go with their pages.
                    if (options.tucked && options.look == TuckedLook.SCROLL) {
                        flings.watch(container)
                    }
                }
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        })
        search.doAfterTextChanged {
            searching = !it.isNullOrEmpty()
            // The strips come back with the query erased: nothing else redraws them then.
            if (searching) setHidden(true) else prefs?.let { now -> update(now, tab, apps) }
        }
    }

    // What of the frame's views is the letters' own.
    val views: List<View> get() = listOfNotNull(main, second, island)

    // Redraws the strips for [own], the apps of the tab [selected].
    fun update(current: LauncherPrefs, selected: Any?, own: List<LaunchableApp>) {
        if (selected !== tab) close()
        tab = selected
        prefs = current
        apps = own
        if (!current.drawerLetters || searching) return hide()
        if (byColour) hues.ask(own)
        redraw()
        // An app hidden or removed from the island leaves it too.
        val letter = picked
        val strip = pickedOn
        if (letter != null && strip != null) pick(strip, letter, pickedAt)
    }

    fun setHidden(hidden: Boolean) {
        if (hidden) hide()
    }

    private fun hide() {
        close()
        main.visibility = View.GONE
        second.visibility = View.GONE
        container.clearLists(0, 0)
    }

    // True if there was an island to close.
    fun close(): Boolean {
        if (picked == null) return false
        picked = null
        island.visibility = View.GONE
        container.shadeAround(shade, null)
        container.blurLists(0)
        redraw()
        main.tuck()
        second.tuck()
        return true
    }

    private val style: ResolvedSurface?
        get() = prefs?.let { Styles.resolve(container.context, it).of(SurfaceId.DRAWER) }

    private fun redraw() {
        val look = style ?: return
        val color = if (picked != null) options.overDim(look.text) else look.text
        main.accent = look.accent
        second.accent = look.accent
        main.style = options.strip
        second.style = options.strip
        main.haptic = options.haptic
        second.haptic = options.haptic
        listOf(main, second).forEach {
            it.compact = options.compact
            it.size = options.size
            it.font = options.font
        }
        val names = apps.map { it.label }
        val own = names.map(Letters::of).toSet()
        val alphabet = container.context.getString(R.string.fork_cyrillic_alphabet)
        val full = options.full
        val listed = { of: Letters.Script ->
            if (full) Letters.full(names, of, alphabet) else Letters.present(names, of)
        }
        if (byColour) {
            val found = apps.mapNotNull(hues::get).toSet()
            main.absent = emptySet()
            val back = if (Letters.scripts(names).firstOrNull() == Letters.Script.CYRILLIC) "АЯ" else "AZ"
            main.fill(Hue.entries.filter { it in found }.map { it.key }, picked, listOf(back), color)
            second.visibility = View.GONE
        } else if (side.split) {
            val latin = listed(Letters.Script.LATIN)
            // # once is enough.
            val cyrillic = listed(Letters.Script.CYRILLIC) - Letters.OTHER
            main.absent = latin.toSet() - own
            second.absent = cyrillic.toSet() - own
            main.fill(latin, picked, colourSwitch(), color)
            second.fill(cyrillic, picked, emptyList(), color)
        } else {
            val scripts = Letters.scripts(names)
            val current = asked?.takeIf { it in scripts } ?: scripts.firstOrNull() ?: Letters.Script.LATIN
            script = current
            val other = scripts.firstOrNull { it != current }?.let { if (it == Letters.Script.LATIN) "AZ" else "АЯ" }
            val letters = listed(current)
            main.absent = letters.toSet() - own
            main.fill(letters, picked, colourSwitch() + listOfNotNull(other), color)
            second.visibility = View.GONE
        }
        place()
    }

    private fun colourSwitch() =
        if (options.colours && apps.isNotEmpty()) listOf(LetterStrip.COLOURS) else emptyList()

    // Icons come one by one: one redraw for those of a frame.
    private fun redrawSoon() {
        if (redrawDue) return
        redrawDue = true
        main.post {
            redrawDue = false
            if (byColour && prefs?.drawerLetters == true && !searching) redraw()
        }
    }

    private fun under(letter: Char): List<LaunchableApp> {
        val hue = Hue.of(letter) ?: return apps.filter { Letters.of(it.label) == letter }
        return apps.filter { hues[it] == hue }
    }

    private fun left(strip: LetterStrip): Boolean =
        side.left(if (strip === second) Letters.Script.CYRILLIC else Letters.Script.LATIN)

    // Each strip down its side, over the island's dimming, and the lists moved clear of them.
    private fun place() {
        val width = container.stripWidth(options.compact)
        val edge = container.edge(options.compact)
        // Set here too: a change of the setting alone lays nothing out.
        flings.sense = options.flick
        island.bringToFront()
        val standing = listOf(main, second).filter { it.isVisible }
        val covered = container.coveredBy(keyboard)
        island.updateLayoutParams<FrameLayout.LayoutParams> { bottomMargin = covered }
        // The wave's letters stand out of their strip.
        container.clipChildren = false
        standing.forEach { strip ->
            strip.waves = prefs?.let(Animations::enabled) != false
            strip.inward = if (left(strip)) 1 else -1
            strip.low = options.low
            strip.compact = options.compact
            strip.tucks = options.tucked
            strip.look = options.look
            strip.buttonAt = options.buttonAt
            strip.moved = { at -> save(options.copy(buttonAt = at)) }
            strip.held = { picked != null }
            val gravity = if (left(strip)) Gravity.START else Gravity.END
            val params = strip.layoutParams as? FrameLayout.LayoutParams
            if (params?.gravity != gravity || params.marginStart != edge || params.bottomMargin != covered) {
                val cell = width - edge
                strip.layoutParams = FrameLayout.LayoutParams(cell, ViewGroup.LayoutParams.MATCH_PARENT, gravity)
                    .apply {
                        marginStart = edge
                        marginEnd = edge
                        bottomMargin = covered
                    }
            }
            strip.bringToFront()
        }
        // A strip that tucks away takes no room.
        val beside = if (options.tucked) emptyList() else standing
        container.clearLists(
            if (beside.any(::left)) width else 0,
            if (beside.any { !left(it) }) width else 0
        )
    }

    private fun pick(strip: LetterStrip, letter: Char, y: Float) {
        val look = style ?: return
        val under = under(letter)
        if (under.isEmpty()) {
            close()
            return
        }
        picked = letter
        pickedOn = strip
        pickedAt = y
        redraw()
        dress(cells, options)
        container.blurLists(options.blur)
        container.shadeAround(shade, options.dim)
        val spot = options.place
        // Only an island by the letter has to keep clear of the wave.
        val wave = if (spot != LetterPlace.LETTER) 0
        else (LetterStrip.WAVE_DP * container.resources.displayMetrics.density).toInt()
        val width = container.stripWidth(options.compact)
        val strips = if (side.split && !byColour) 2 else 1
        // A centred island keeps a strip's width off both edges, so that it stays in the middle of the screen.
        val taken = if (spot == LetterPlace.LETTER) strips else 2
        val place = LetterIsland.Place(y, width + wave, left(strip), container.width - width * taken - wave, spot)
        val moves = prefs?.let(Animations::enabled) != false
        val colours = LetterIsland.Look(look.surface, look.text, look.accent, options, moves)
        island.show(letter, under, place, colours)
    }

    // The island's settings over a live preview of it, on the letter it was showing.
    private fun tune() {
        val look = style ?: return
        val letter = picked
        val strip = pickedOn
        if (letter == null || strip == null) return
        val under = under(letter)
        val height = pickedAt
        val alphabet = if (strip === second) Letters.Script.CYRILLIC else script
        // The sheet's preview knows letters only.
        val shownAs = if (Hue.of(letter) == null) letter
        else under.firstOrNull()?.let { Letters.of(it.label) } ?: letter
        val preview = LetterTuneSheet.Preview(
            shownAs, alphabet, under, newPreviewCells(), look, prefs?.let(Animations::enabled) != false, dress
        )
        val now = options
        close()
        // The island comes back, to be seen as it now is.
        LetterTuneSheet.show(container.context, now, preview, save) {
            // The strips may have moved meanwhile.
            val on = if (side.split) strip else main
            if (container.isShown) pick(on, letter, on.middleOf(letter) ?: height)
        }
    }

    private fun switch(to: String) {
        if (to == LetterStrip.COLOURS || byColour) {
            switched = to == LetterStrip.COLOURS
            if (byColour) {
                hues.clear()
                hues.ask(apps)
            }
            if (!close()) redraw()
            return
        }
        asked = if (script == Letters.Script.LATIN) Letters.Script.CYRILLIC else Letters.Script.LATIN
        if (!close()) redraw()
    }

    private companion object {
        // Long enough for the launch to have taken its start from the icon.
        const val LAUNCH_MS = 300L
    }
}

private fun LetterStrip.fill(letters: List<Char>, picked: Char?, others: List<String>, color: Int) {
    val some = letters.isNotEmpty() || others.isNotEmpty()
    val appears = !isVisible && some
    isVisible = some
    if (some) show(letters, picked, others, color)
    // Back after a tab with nothing to letter: it fades in, not pops.
    if (appears) {
        alpha = 0f
        animate().alpha(1f).setDuration(STRIP_FADE_MS).start()
    }
}

private const val STRIP_FADE_MS = 160L

// The search field and the tabs above the lists, and whatever is under them, as dark as the island makes the lists:
// left bright, they stood out as a card of their own. Null takes it off.
private fun View.shadeAround(shade: List<ColorDrawable>, dim: Int?) {
    val menu = parent as? ViewGroup ?: return
    shade.forEach(menu.overlay::remove)
    if (dim == null) return
    val color = Color.argb(dim * OPAQUE / PERCENT, 0, 0, 0)
    shade.first().setBounds(0, 0, menu.width, top)
    shade.last().setBounds(0, bottom, menu.width, menu.height)
    shade.forEach {
        it.color = color
        menu.overlay.add(it)
    }
}

// The lists moved clear of the strips.
private fun ViewGroup.clearLists(start: Int, end: Int) {
    children.filter { it is RecyclerView || it is ViewPager2 }.forEach { list ->
        val margins = list.layoutParams as ViewGroup.MarginLayoutParams
        if (margins.marginStart != start || margins.marginEnd != end) {
            list.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                marginStart = start
                marginEnd = end
            }
        }
    }
}

// The lists behind the island out of focus, where the phone can do it to a view (Android 12 on); the dimming alone
// elsewhere.
private fun ViewGroup.blurLists(dp: Int) {
    children.filter { it is RecyclerView || it is ViewPager2 }.forEach { it.blur(dp) }
}

private const val OPAQUE = 255
private const val PERCENT = 100

// How much of the view's foot a keyboard of [height] lies over.
private fun View.coveredBy(height: Int): Int {
    if (height <= 0) return 0
    val at = IntArray(2)
    getLocationInWindow(at)
    return (at[1] + this.height - (rootView.height - height)).coerceAtLeast(0)
}

// A new strip in the menu, hidden until there are letters for it. [pick] is told which strip the letter is on.
private fun ViewGroup.addStrip(pick: (LetterStrip, Char, Float) -> Unit, switch: (String) -> Unit): LetterStrip {
    lateinit var strip: LetterStrip
    strip = LetterStrip(context, { letter, y -> pick(strip, letter, y) }, switch)
    strip.visibility = View.GONE
    addView(strip)
    return strip
}

// A strip and its gap from the screen's edge: flush against it the letters were hard to hit.
private fun View.stripWidth(compact: Boolean) =
    (LetterStrip.widthDp(compact) * resources.displayMetrics.density).toInt() + edge(compact)

private fun View.edge(compact: Boolean) =
    (LetterStrip.edgeDp(compact) * resources.displayMetrics.density).toInt()
