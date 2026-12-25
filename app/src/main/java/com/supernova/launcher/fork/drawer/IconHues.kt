package com.supernova.launcher.fork.drawer

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import com.supernova.launcher.data.IconRenderer
import com.supernova.launcher.data.LaunchableApp

// The colours of the apps' icons, read as the icons come. [icon] hands an app's icon over, at once or later;
// [onRead] follows those that came.
internal class IconHues(
    private val icon: (LaunchableApp, (Drawable) -> Unit) -> Unit,
    private val onRead: () -> Unit
) {
    private val read = HashMap<LaunchableApp, Hue>()
    private val asked = HashSet<LaunchableApp>()

    operator fun get(app: LaunchableApp): Hue? = read[app]

    fun ask(apps: List<LaunchableApp>) {
        apps.filter(asked::add).forEach { app ->
            icon(app) {
                read[app] = Hue.read(pixels(it))
                onRead()
            }
        }
    }

    // The icons may have changed since.
    fun clear() {
        read.clear()
        asked.clear()
    }

    // A small copy: the drawable itself is on screen, its bounds not to be touched.
    private fun pixels(icon: Drawable): IntArray {
        val own = IconRenderer.bitmapOf(icon)?.takeIf { it.config != Bitmap.Config.HARDWARE }
        val small = own?.scale(SIZE, SIZE)
            ?: icon.constantState?.newDrawable()?.mutate()?.toBitmap(SIZE, SIZE)
            ?: createBitmap(SIZE, SIZE)
        return IntArray(SIZE * SIZE).also { small.getPixels(it, 0, SIZE, 0, 0, SIZE, SIZE) }
    }

    private companion object {
        const val SIZE = 24
    }
}
