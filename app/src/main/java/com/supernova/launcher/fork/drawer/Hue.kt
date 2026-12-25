package com.supernova.launcher.fork.drawer

import com.supernova.launcher.R

// The colour an app's icon reads as, for the search by colour. [dot] is the colour its cell is painted.
enum class Hue(val dot: Int, val label: Int) {
    RED(0xFFE53935.toInt(), R.string.fork_hue_red),
    ORANGE(0xFFFB8C00.toInt(), R.string.fork_hue_orange),
    YELLOW(0xFFFDD835.toInt(), R.string.fork_hue_yellow),
    GREEN(0xFF43A047.toInt(), R.string.fork_hue_green),
    CYAN(0xFF00BFC4.toInt(), R.string.fork_hue_cyan),
    BLUE(0xFF1E88E5.toInt(), R.string.fork_hue_blue),
    PURPLE(0xFF8E24AA.toInt(), R.string.fork_hue_purple),
    PINK(0xFFEC407A.toInt(), R.string.fork_hue_pink),
    WHITE(0xFFF5F5F5.toInt(), R.string.fork_hue_white),
    BLACK(0xFF303030.toInt(), R.string.fork_hue_black);

    // The character its cell goes under, among the letters: one no app's name starts with.
    val key: Char get() = FIRST + ordinal

    companion object {
        private const val FIRST = '\uE000'

        fun of(key: Char): Hue? = entries.getOrNull(key - FIRST)

        // By the icon's pixels: the colour most of its coloured part has, or white or black for one with little colour.
        fun read(pixels: IntArray): Hue {
            val found = FloatArray(entries.size)
            var seen = 0
            var colour = 0f
            var light = 0
            for (pixel in pixels) {
                if (pixel ushr ALPHA < HALF) continue
                seen++
                val red = pixel shr RED_AT and BYTE
                val green = pixel shr GREEN_AT and BYTE
                val blue = pixel and BYTE
                val top = maxOf(red, green, blue)
                val spread = top - minOf(red, green, blue)
                if (top >= BRIGHT && spread >= top * VIVID) {
                    val degrees = SIXTH * when (top) {
                        red -> (green - blue).toFloat() / spread
                        green -> (blue - red).toFloat() / spread + GREEN_TURN
                        else -> (red - green).toFloat() / spread + BLUE_TURN
                    }
                    // Squared: a small bright mark names an icon, not the wide dull plate under it.
                    val strength = spread.toFloat() / BYTE
                    found[band((degrees + CIRCLE) % CIRCLE).ordinal] += strength * strength
                    colour += strength
                } else if (top >= HALF) {
                    light++
                }
            }
            val best = found.indices.maxBy { found[it] }
            return when {
                colour >= seen * COLOURED && found[best] > 0 -> entries[best]
                light * 2 >= seen -> WHITE
                else -> BLACK
            }
        }

        private fun band(degrees: Float): Hue = BANDS.firstOrNull { degrees < it.first }?.second ?: RED

        // Where each colour ends on the wheel, in degrees; past the last it is red again.
        private val BANDS = listOf(
            15 to RED, 42 to ORANGE, 68 to YELLOW, 160 to GREEN, 192 to CYAN, 240 to BLUE, 295 to PURPLE,
            345 to PINK
        )

        private const val ALPHA = 24
        private const val RED_AT = 16
        private const val GREEN_AT = 8
        private const val BYTE = 255
        private const val HALF = 128
        private const val BRIGHT = 96
        private const val VIVID = 0.3f
        private const val CIRCLE = 360f
        private const val SIXTH = 60f
        private const val GREEN_TURN = 2
        private const val BLUE_TURN = 4

        // The share of the icon that has to be coloured for the colour to name it.
        private const val COLOURED = 0.08f
    }
}
