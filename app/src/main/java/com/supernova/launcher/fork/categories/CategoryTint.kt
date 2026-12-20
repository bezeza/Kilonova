package com.supernova.launcher.fork.categories

// How strong a tile's fill is, agreed with the drawer's own background. The
// fill is the text colour at a low alpha, so it reads on any backdrop. Over a
// solid drawer it is the light tint the tiles had; the clearer the drawer is,
// the more of the wallpaper shows through, and the more body the tile needs to
// still stand out from it, up to GLASS at a fully clear drawer.
internal object CategoryTint {
    const val SOLID = 0x26
    const val GLASS = 0x40

    // [backdrop]: the drawer background's opacity, 0 (clear) to 1 (solid).
    fun cardAlpha(backdrop: Float): Int {
        val solid = backdrop.coerceIn(0f, 1f)
        return Math.round(GLASS + (SOLID - GLASS) * solid)
    }

    fun cardColor(textColor: Int, backdrop: Float): Int =
        (textColor and RGB_MASK) or (cardAlpha(backdrop) shl ALPHA_SHIFT)

    // The shadow under text that lies on the wallpaper: dark under light text, light under dark text, nearly solid,
    // so a white name still reads over a white wallpaper (and a dark one over a dark wallpaper).
    fun shadowColor(textColor: Int): Int {
        val r = textColor shr RED_SHIFT and BYTE
        val g = textColor shr GREEN_SHIFT and BYTE
        val b = textColor and BYTE
        val light = RED_WEIGHT * r + GREEN_WEIGHT * g + BLUE_WEIGHT * b > LIGHT_TEXT * BYTE
        return (if (light) 0 else RGB_MASK) or (SHADOW_ALPHA shl ALPHA_SHIFT)
    }

    private const val LIGHT_TEXT = 0.5f
    private const val RED_WEIGHT = 0.299f
    private const val GREEN_WEIGHT = 0.587f
    private const val BLUE_WEIGHT = 0.114f
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val BYTE = 0xFF
    private const val SHADOW_ALPHA = 0xE6
    private const val RGB_MASK = 0xFFFFFF
    private const val ALPHA_SHIFT = 24
}
