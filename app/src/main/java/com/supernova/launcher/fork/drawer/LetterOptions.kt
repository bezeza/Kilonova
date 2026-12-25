package com.supernova.launcher.fork.drawer

import android.graphics.Color
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LabelFont

// What the letters' settings hold, saved as one line of numbers; [opacity], [dim] and [icon] in percent, [radius]
// in dp.
data class LetterOptions(
    val side: LettersSide = LettersSide.RIGHT,
    val columns: Int = 4,
    val opacity: Int = 100,
    val dim: Int = 60,
    val place: LetterPlace = LetterPlace.LETTER,
    val icon: Int = 100,
    val labels: Boolean = true,
    val radius: Int = 24,
    val tint: IslandTint = IslandTint.MENU,
    val motion: LetterMotion = LetterMotion.SMOOTH,
    // The strips stand at the screen's foot, under the thumb, and not in the middle of the height.
    val low: Boolean = false,
    // Every letter of the alphabet stands on the strip, those without apps faint.
    val full: Boolean = false,
    val strip: StripStyle = StripStyle.PLAIN,
    // How far out of focus the lists behind the island are, in dp; phones before Android 12 cannot do it.
    val blur: Int = 12,
    val haptic: LetterHaptic = LetterHaptic.NORMAL,
    // The letters on the strip: their size in percent, and their font.
    val size: Int = 100,
    val font: LabelFont = LabelFont.DEFAULT,
    // The strip can be turned to the icons' colours.
    val colours: Boolean = false,
    // The menu then opens with the colours, the letters behind their switch.
    val coloursFirst: Boolean = false,
    // The strip takes no room of the menu's: a button at the edge, and it comes out to a touch there.
    val tucked: Boolean = false,
    // What a tucked strip leaves in sight.
    val look: TuckedLook = TuckedLook.BUTTON,
    // Where the button was dragged to, in percent of the strip's height; -1 for the middle of the letters.
    val buttonAt: Int = -1,
    val flick: FlickSense = FlickSense.NORMAL,
    // A thin strip of small letters, growing under the finger.
    val compact: Boolean = false
) {
    // The menu's icon scale at the island's own size.
    fun scaled(menu: Float): Float = menu * icon / PERCENT

    // The letters' colour while the island is open: the menu's own [text] is lost on a deep dimming.
    fun overDim(text: Int): Int = if (dim >= DEEP_DIM) Color.WHITE else text

    fun encode(): String = listOf(
        side.ordinal, columns, opacity, dim, place.ordinal,
        icon, if (labels) 1 else 0, radius, tint.ordinal, motion.ordinal, if (low) 1 else 0, if (full) 1 else 0,
        strip.ordinal, blur, haptic.ordinal, size, font.ordinal,
        if (colours) 1 else 0, if (coloursFirst) 1 else 0, if (tucked) 1 else 0,
        look.ordinal, buttonAt, flick.ordinal,
        if (compact) 1 else 0
    ).joinToString(",")

    companion object {
        val COLUMNS = 2..4
        val BUTTON_AT = -1..100
        val OPACITY = 40..100
        val DIM = 0..90
        val ICON = 70..130
        val RADIUS = 8..36
        val BLUR = 0..24
        val SIZE = 70..130
        private const val PERCENT = 100f
        private const val DEEP_DIM = 30

        // Anything missing or unreadable is the default.
        fun decode(saved: String): LetterOptions {
            val numbers = saved.split(",").map { it.toIntOrNull() }.iterator()
            val none = LetterOptions()
            fun next() = if (numbers.hasNext()) numbers.next() else null
            fun next(otherwise: Int, range: IntRange) = next()?.coerceIn(range) ?: otherwise
            fun <T : Enum<T>> next(entries: List<T>, otherwise: T) = entries.getOrNull(next() ?: -1) ?: otherwise
            // In the order [encode] writes them.
            return LetterOptions(
                side = next(LettersSide.entries, none.side),
                columns = next(none.columns, COLUMNS),
                opacity = next(none.opacity, OPACITY),
                dim = next(none.dim, DIM),
                place = next(LetterPlace.entries, none.place),
                icon = next(none.icon, ICON),
                labels = next() != 0,
                radius = next(none.radius, RADIUS),
                tint = next(IslandTint.entries, none.tint),
                motion = next(LetterMotion.entries, none.motion),
                low = next() == 1,
                full = next() == 1,
                strip = next(StripStyle.entries, none.strip),
                blur = next(none.blur, BLUR),
                haptic = next(LetterHaptic.entries, none.haptic),
                size = next(none.size, SIZE),
                font = next(LabelFont.entries, none.font),
                colours = next() == 1,
                coloursFirst = next() == 1,
                tucked = next() == 1,
                look = next(TuckedLook.entries, none.look),
                buttonAt = next(none.buttonAt, BUTTON_AT),
                flick = next(FlickSense.entries, none.flick),
                compact = next() == 1
            )
        }

        fun of(prefs: LauncherPrefs): LetterOptions = decode(prefs.drawerLetterOptions)
    }
}
