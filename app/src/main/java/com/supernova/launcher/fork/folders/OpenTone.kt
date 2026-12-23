package com.supernova.launcher.fork.folders

import android.graphics.Color

// An open category's backdrop and what is written on it: dark with white, or, by the owner's setting, light with
// dark. [plain] where the wallpaper shows sharp, [blurred] where the phone blurs it.
internal enum class OpenTone(val plain: Int, val blurred: Int, val text: Int) {
    DARK(FullFolder.SCRIM_PLAIN, FullFolder.SCRIM_BLURRED, Color.WHITE),
    LIGHT(0xE6F1F2F6.toInt(), 0xB3F1F2F6.toInt(), 0xFF1C1E24.toInt());

    companion object {
        fun of(light: Boolean): OpenTone = if (light) LIGHT else DARK
    }
}
