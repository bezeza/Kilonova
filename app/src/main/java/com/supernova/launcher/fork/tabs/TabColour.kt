package com.supernova.launcher.fork.tabs

import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.fork.finish.Finish
import com.supernova.launcher.fork.finish.FinishShape
import com.supernova.launcher.ui.DrawerTabBar

// A tab's own colours (DrawerTabOptions): the bubble behind its label and the drawer under it.
internal object TabColour {
    private const val OPAQUE = 0xFF shl 24
    private const val RGB = 0xFFFFFF
    private const val HEX = 16
    private const val DIGITS = 6
    private const val BUBBLE_ALPHA = 0x73 shl 24

    // How much of the picked colour goes into the drawer's own: more would hide the labels.
    private const val TINT = 0.35f

    // Between a code's digits and the letter of its finish.
    const val MARK = ':'

    // After a tile's code: the open category is not tinted with the colour.
    const val TILE_ONLY = "!"
    private val SHIFTS = intArrayOf(Byte.SIZE_BITS * 2, Byte.SIZE_BITS, 0)
    private const val BYTE = 0xFF

    // [tag] is the tab's: null for All, its group, or what Work and Private carry, which have no colour.
    fun of(prefs: LauncherPrefs, tag: Any?, usual: Int): Int {
        val rgb = own(DrawerTabOptions.decode(prefs.drawerTabOptions).colours, tag) ?: return usual
        return BUBBLE_ALPHA or rgb
    }

    // The finish of the tab's bubble, null for the launcher's.
    fun bubbleFinish(prefs: LauncherPrefs, tag: Any?): Finish? =
        code(DrawerTabOptions.decode(prefs.drawerTabOptions).colours, tag)?.let(::finish)

    // The drawer's colour [usual] tinted with the tab's, as see-through as before.
    fun background(prefs: LauncherPrefs, tag: Any?, usual: Int): Int {
        val rgb = own(DrawerTabOptions.decode(prefs.drawerTabOptions).backgrounds, tag)
        if (rgb == null || prefs.drawerTabBar == DrawerTabBar.NONE) return usual
        return (usual and OPAQUE) or mix(usual and RGB, rgb, TINT)
    }

    // [sheet] in the tab's background and finish.
    fun paint(sheet: FinishShape, prefs: LauncherPrefs, tag: Any?, usual: Int) {
        val shown = prefs.drawerTabBar != DrawerTabBar.NONE
        sheet.setColor(background(prefs, tag, usual))
        sheet.own = code(DrawerTabOptions.decode(prefs.drawerTabOptions).backgrounds, tag)
            ?.takeIf { shown }?.let(::finish)
    }

    fun finish(code: String): Finish? {
        val letter = code.removeSuffix(TILE_ONLY).substringAfter(MARK, "").singleOrNull()
        return Finish.entries.firstOrNull { it.code == letter }
    }

    private fun own(colours: Map<String, String>, tag: Any?) = code(colours, tag)?.let(::parse)

    private fun code(colours: Map<String, String>, tag: Any?): String? {
        val id = if (tag == null) "" else (tag as? DrawerGroup)?.id
        return id?.let { colours[it] }
    }

    // "#rrggbb", with or without the # and the finish, as 0xRRGGBB.
    fun parse(text: String): Int? {
        val digits = text.trim().removeSuffix(TILE_ONLY).substringBefore(MARK).removePrefix("#")
        return digits.takeIf { it.length == DIGITS }?.toIntOrNull(HEX)?.takeIf { it >= 0 }
    }

    fun hex(rgb: Int): String = "#" + (rgb and RGB).toString(HEX).padStart(DIGITS, '0')

    // [share] of [to] mixed into [from], channel by channel.
    fun mix(from: Int, to: Int, share: Float): Int = SHIFTS.fold(0) { mixed, shift ->
        val a = from shr shift and BYTE
        val b = to shr shift and BYTE
        mixed or ((a + (b - a) * share).toInt() shl shift)
    }
}
