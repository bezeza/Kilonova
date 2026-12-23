package com.supernova.launcher.fork.drawer

import com.supernova.launcher.data.LauncherPrefs

// What the letters' settings hold, saved as one line of numbers; [opacity] and [dim] in percent.
data class LetterOptions(
    val side: LettersSide = LettersSide.RIGHT,
    val columns: Int = 4,
    val opacity: Int = 100,
    val dim: Int = 60,
    val place: LetterPlace = LetterPlace.LETTER
) {
    fun encode(): String = listOf(side.ordinal, columns, opacity, dim, place.ordinal).joinToString(",")

    companion object {
        val COLUMNS = 2..4
        val OPACITY = 40..100
        val DIM = 0..90
        private const val DIM_AT = 3
        private const val PLACE_AT = 4

        // Anything missing or unreadable is the default.
        fun decode(saved: String): LetterOptions {
            val numbers = saved.split(",").map { it.toIntOrNull() }
            val none = LetterOptions()
            fun at(index: Int, otherwise: Int, range: IntRange) =
                numbers.getOrNull(index)?.coerceIn(range) ?: otherwise
            return LetterOptions(
                LettersSide.entries.getOrElse(numbers.firstOrNull() ?: 0) { none.side },
                at(1, none.columns, COLUMNS),
                at(2, none.opacity, OPACITY),
                at(DIM_AT, none.dim, DIM),
                LetterPlace.entries.getOrElse(numbers.getOrNull(PLACE_AT) ?: 0) { none.place }
            )
        }

        fun of(prefs: LauncherPrefs): LetterOptions = decode(prefs.drawerLetterOptions)
    }
}
