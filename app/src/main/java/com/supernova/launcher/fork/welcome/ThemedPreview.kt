package com.supernova.launcher.fork.welcome

import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.ThemedGlyph
import com.supernova.launcher.data.ThemedIconPainter
import com.supernova.launcher.ui.theme.PaletteFactory
import com.supernova.launcher.ui.theme.ThemeEngine
import com.supernova.launcher.ui.theme.ThemedColors

// Themed icons in the first run's preview, tinted as the launcher tints them (AppCatalog.themedIcon), so a tinted
// look shows at once and not when every app's icon has been redrawn.
internal object ThemedPreview {

    // The themed plate and glyph for these settings; null with Themed icons off or below Android 13.
    fun colors(context: Context, prefs: LauncherPrefs): Pair<Int, Int>? {
        if (!prefs.themedIcons || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val night = ThemeEngine.isNight(context, prefs)
        val palette = PaletteFactory.resolve(
            ThemedColors.inMode(context, night),
            prefs.paletteSource,
            prefs.paletteSeed,
            fallbackSeed = ThemeEngine.accentColor(context, prefs.accentColor)
        )
        return ThemedColors.plate(night).of(palette) to ThemedColors.glyph(night).of(palette)
    }

    // `icon` in those colours, or itself when the launcher would leave it as it is.
    fun apply(context: Context, icon: Drawable, colors: Pair<Int, Int>?, autogen: Boolean): Drawable {
        var shown = icon
        if (colors != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (autogen || (icon as? AdaptiveIconDrawable)?.monochrome != null) {
                val painter = ThemedIconPainter(context.resources, colors.first, colors.second)
                shown = painter.themedLayer(icon, ThemedGlyph::forApp) ?: painter.tintedCopy(icon)
            }
        }
        return shown
    }
}
