package com.supernova.launcher.fork.chrome

// The status bar's icon tint while the app drawer is open. The home screen picks it from the wallpaper (or the theme),
// but an open drawer is a sheet of its own colour under the bar: a light one under white icons hid the clock and the
// battery, a dark one under dark icons did the same. True means the light-bar appearance, i.e. dark icons.
internal object DrawerBars {

    // A sheet this see-through still shows the wallpaper, so the home screen's choice stays.
    private const val OPAQUE_ENOUGH = 160
    private const val ALPHA_SHIFT = 24
    private const val HALF = 0.5
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val CHANNEL = 0xFF
    private const val CHANNEL_MAX = 255.0
    private const val LUMA_R = 0.2126
    private const val LUMA_G = 0.7152
    private const val LUMA_B = 0.0722
    private const val LINEAR_CUT = 0.03928
    private const val LINEAR_DIV = 12.92
    private const val GAMMA_OFFSET = 0.055
    private const val GAMMA_DIV = 1.055
    private const val GAMMA = 2.4

    fun lightIcons(drawerSurface: Int, homeChoice: Boolean): Boolean {
        if (drawerSurface ushr ALPHA_SHIFT < OPAQUE_ENOUGH) return homeChoice
        return luminance(drawerSurface) > HALF
    }

    // Relative luminance as WCAG gives it, from the sRGB channels; no Android classes, so a unit test can run it.
    private fun luminance(color: Int): Double =
        LUMA_R * linear(color shr RED_SHIFT and CHANNEL) +
            LUMA_G * linear(color shr GREEN_SHIFT and CHANNEL) +
            LUMA_B * linear(color and CHANNEL)

    private fun linear(channel: Int): Double {
        val c = channel / CHANNEL_MAX
        return if (c <= LINEAR_CUT) c / LINEAR_DIV else Math.pow((c + GAMMA_OFFSET) / GAMMA_DIV, GAMMA)
    }
}
