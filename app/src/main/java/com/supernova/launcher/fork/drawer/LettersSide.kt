package com.supernova.launcher.fork.drawer

// Where the letters stand: one strip down a side with a switch between the alphabets, or a strip down each side.
// Saved by position (LetterOptions).
enum class LettersSide {
    RIGHT, LEFT, CYRILLIC_LEFT, CYRILLIC_RIGHT;

    val split: Boolean get() = this == CYRILLIC_LEFT || this == CYRILLIC_RIGHT

    // Whether the strip of [script] stands on the left.
    fun left(script: Letters.Script): Boolean = when (this) {
        RIGHT -> false
        LEFT -> true
        CYRILLIC_LEFT -> script == Letters.Script.CYRILLIC
        CYRILLIC_RIGHT -> script == Letters.Script.LATIN
    }
}
