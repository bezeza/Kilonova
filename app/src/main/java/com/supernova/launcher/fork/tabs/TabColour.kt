package com.supernova.launcher.fork.tabs

import android.graphics.drawable.GradientDrawable
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LauncherPrefs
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
    private const val WHITE = 0xFFFFFF
    private const val SHINE = 0.22f

    // Where a code says the colour is a glossy one: after its digits.
    const val GLOSS = "g"
    private val SHIFTS = intArrayOf(Byte.SIZE_BITS * 2, Byte.SIZE_BITS, 0)
    private const val BYTE = 0xFF

    // [tag] is the tab's: null for All, its group, or what Work and Private carry, which have no colour.
    fun of(prefs: LauncherPrefs, tag: Any?, usual: Int): Int {
        val rgb = own(DrawerTabOptions.decode(prefs.drawerTabOptions).colours, tag) ?: return usual
        return BUBBLE_ALPHA or rgb
    }

    fun bubbleGloss(prefs: LauncherPrefs, tag: Any?): Boolean =
        glossy(DrawerTabOptions.decode(prefs.drawerTabOptions).colours, tag)

    // The drawer's colour [usual] tinted with the tab's, as see-through as before.
    fun background(prefs: LauncherPrefs, tag: Any?, usual: Int): Int {
        val rgb = own(DrawerTabOptions.decode(prefs.drawerTabOptions).backgrounds, tag)
        if (rgb == null || prefs.drawerTabBar == DrawerTabBar.NONE) return usual
        return (usual and OPAQUE) or mix(usual and RGB, rgb, TINT)
    }

    // [sheet] in the tab's background: flat, or with a shine at the top. Always set as a
    // gradient: GradientDrawable.setColor after one would leave the old shader painting.
    fun paint(sheet: GradientDrawable, prefs: LauncherPrefs, tag: Any?, usual: Int) {
        val color = background(prefs, tag, usual)
        val glossy = glossy(DrawerTabOptions.decode(prefs.drawerTabOptions).backgrounds, tag)
        val top = if (glossy && color != usual) (color and OPAQUE) or mix(color and RGB, WHITE, SHINE) else color
        sheet.colors = intArrayOf(top, color, color, color)
    }

    private fun glossy(colours: Map<String, String>, tag: Any?) = code(colours, tag)?.endsWith(GLOSS) == true

    private fun own(colours: Map<String, String>, tag: Any?) = code(colours, tag)?.let(::parse)

    private fun code(colours: Map<String, String>, tag: Any?): String? {
        val id = if (tag == null) "" else (tag as? DrawerGroup)?.id
        return id?.let { colours[it] }
    }

    // "#rrggbb", with or without the #, glossy or not, as 0xRRGGBB.
    fun parse(text: String): Int? {
        val digits = text.trim().removePrefix("#").removeSuffix(GLOSS)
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
