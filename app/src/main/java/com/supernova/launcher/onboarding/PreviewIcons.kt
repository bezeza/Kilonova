package com.supernova.launcher.onboarding

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.data.CustomShapeSpec
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.IconRenderer
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.data.ReshapeLegacy
import com.supernova.launcher.fork.welcome.ShapedStandIn
import com.supernova.launcher.fork.welcome.ThemedPreview
import com.supernova.launcher.runLogged
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher

// The first run's own renders of the preview's icons. A shape or a finish
// tapped re-renders every app's icon in the launcher, and a glass icon
// takes tens of milliseconds, so the preview waited most of a second for
// its handful. Here each option on the step is drawn ahead (prefetch), with
// a renderer and a lock of its own, so a tap shows icons already drawn.
//
// It draws what the launcher would for a fresh install: an app's own icon
// in the shape, glass, reshape, shadow and (Fork) themed colours chosen.
// Icon packs it leaves to the launcher (handles), which reads them.
internal class PreviewIcons(private val context: Context, private val source: (component: String) -> Drawable?) {

    private data class Look(
        val shape: IconShape,
        val custom: String,
        val glass: PaneGlass?,
        val reshape: ReshapeLegacy,
        val shadow: Boolean,
        val themed: Pair<Int, Int>?, // Fork: the themed plate and glyph
        val autogen: Boolean
    )

    private val renderer = IconRenderer(context)
    private val sources = ConcurrentHashMap<String, Drawable>()
    private val missing = ConcurrentHashMap.newKeySet<String>()
    private val rendered = ConcurrentHashMap<Pair<String, Look>, Drawable>()

    // Fork: the preview's icons draw on a thread of their own. A tap also sets the launcher redrawing every app's
    // icon, and in the shared pool the few the preview needs waited their turn behind all of them. The thread ends
    // when there is nothing to draw.
    companion object {
        private const val IDLE_SECONDS = 10L

        val thread: CoroutineDispatcher = ThreadPoolExecutor(
            1, 1, IDLE_SECONDS, TimeUnit.SECONDS, LinkedBlockingQueue()
        ) { task -> Thread(task, "preview-icons").apply { priority = Thread.NORM_PRIORITY + 2 } }
            .apply { allowCoreThreadTimeOut(true) }
            .asCoroutineDispatcher()
    }

    fun handles(prefs: LauncherPrefs): Boolean = prefs.iconPack.isEmpty()

    // Each component's icon in prefs' look, keyed by component; null until
    // every one of them has been drawn.
    fun cached(components: Collection<String>, prefs: LauncherPrefs): Map<String, Drawable>? {
        val look = lookOf(prefs)
        val wanted = components.filterNot { it in missing }
        val icons = wanted.mapNotNull { component -> rendered[component to look]?.let { component to it } }.toMap()
        return icons.takeIf { handles(prefs) && it.size == wanted.size }
    }

    // Fork: each item's icon for prefs' look right now, keyed by item id: the drawn one, else the app's own cut to
    // the shape on the spot, so a tap never shows the shape before it.
    fun shown(components: Map<String, String>, prefs: LauncherPrefs): Map<String, Drawable> {
        if (!handles(prefs)) return emptyMap()
        val look = lookOf(prefs)
        val custom = CustomShapeSpec.decode(look.custom)
        return components.mapNotNull { (id, component) ->
            (rendered[component to look] ?: standIn(component, look, custom))?.let { id to it }
        }.toMap()
    }

    // A copy: the drawing thread sets bounds on the one it holds.
    private fun standIn(component: String, look: Look, custom: CustomShapeSpec?): Drawable? {
        val raw = sources[component] ?: source(component)?.also { sources[component] = it }
        val copy = raw?.constantState?.newDrawable()?.mutate() ?: return null
        return ShapedStandIn(themed(copy, look)) { size -> look.shape.pathFor(size, custom) }
    }

    private fun themed(icon: Drawable, look: Look): Drawable =
        runLogged("tint a preview icon") { ThemedPreview.apply(context, icon, look.themed, look.autogen) }
            .getOrDefault(icon)

    // Draws whatever is not drawn yet, off the main thread. `keepGoing`
    // stops it between icons (a step left, a tap that goes first).
    @Synchronized
    fun render(components: Collection<String>, prefs: LauncherPrefs, keepGoing: () -> Boolean = { true }) {
        if (!handles(prefs)) return
        val look = lookOf(prefs)
        renderer.reshapeLegacy = look.reshape
        // Onboarding never changes it, so the look leaves it out.
        renderer.normalizeSize = prefs.iconNormalization
        renderer.shadow = look.shadow
        val custom = CustomShapeSpec.decode(look.custom)
        for (component in components) {
            if (!keepGoing()) return
            if (!rendered.containsKey(component to look) && component !in missing) draw(component, look, custom)
        }
    }

    private fun draw(component: String, look: Look, custom: CustomShapeSpec?) {
        val raw = sources[component] ?: source(component)?.also { sources[component] = it }
        if (raw == null) {
            missing += component
            return
        }
        // Fork: a copy, as the main thread tints and draws the one kept
        val own = raw.constantState?.newDrawable()?.mutate() ?: raw
        val icon = runLogged("render a preview icon") {
            renderer.render(themed(own, look), shape = look.shape, customShape = custom, glass = look.glass)
        }.getOrNull()
        // Fork: one that fails to draw is left to the launcher, or cached() would wait for it for ever.
        if (icon == null) missing += component else rendered[component to look] = icon
    }

    private fun lookOf(prefs: LauncherPrefs) = Look(
        prefs.iconShape,
        prefs.iconShapeCustom,
        GlassPrefs.icons(prefs),
        ReshapeLegacy.fromPrefs(prefs),
        prefs.iconShadow,
        ThemedPreview.colors(context, prefs),
        prefs.themedIconsAutogen
    )
}
