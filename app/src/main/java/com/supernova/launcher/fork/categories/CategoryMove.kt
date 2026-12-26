package com.supernova.launcher.fork.categories

// Moving one app within what a category's screen shows. The large icons lead the category whatever its sort, so
// they are a band of their own (their order is the options' big list); the small ones follow in the category's
// order. An app moves within its own band. Plain, so it can be tested with strings for apps.
internal object CategoryMove {

    enum class Step { START, UP, DOWN, END }

    // The keys of the screen in order, split in the large band and the small one.
    class Bands(val big: List<String>, val small: List<String>) {
        fun of(key: String): List<String>? = when (key) {
            in big -> big
            in small -> small
            else -> null
        }
    }

    fun bands(shown: List<String>, big: List<String>): Bands {
        val (large, small) = shown.partition { it in big }
        return Bands(large, small)
    }

    // The band after the move; null when the app is not in it.
    fun moved(band: List<String>, key: String, step: Step): List<String>? {
        val at = band.indexOf(key)
        if (at < 0) return null
        val to = when (step) {
            Step.START -> 0
            Step.UP -> maxOf(at - 1, 0)
            Step.DOWN -> minOf(at + 1, band.lastIndex)
            Step.END -> band.lastIndex
        }
        return band.toMutableList().also { it.add(to, it.removeAt(at)) }
    }

    fun canGoUp(band: List<String>, key: String): Boolean = band.indexOf(key) > 0

    fun canGoDown(band: List<String>, key: String): Boolean = band.indexOf(key).let { it >= 0 && it < band.lastIndex }

    // The large keys as the options store them: the moved ones as shown, then any the screen does not show
    // (an app no longer in the category) in the place they had.
    fun storedBig(stored: List<String>, movedBand: List<String>): List<String> =
        movedBand + stored.filter { it !in movedBand }
}
