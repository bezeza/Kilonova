package com.supernova.launcher.fork.dock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.SettingsActivity
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.fork.ForkExtras
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SurfaceOpacity
import com.supernova.launcher.ui.theme.SurfaceId
import kotlin.math.max
import java.io.File

// The app's own pictures. [key] is what ForkExtras.dockPicture holds for one.
internal enum class Carried(val key: String, @StringRes val label: Int, @DrawableRes val picture: Int) {
    METAL("metal", R.string.fork_dock_picture_metal, R.drawable.fork_dock_metal),
    GOLD("gold", R.string.fork_dock_picture_gold, R.drawable.fork_dock_gold),
    ROSE_GOLD("rose_gold", R.string.fork_dock_picture_rose_gold, R.drawable.fork_dock_rose_gold),
    COPPER("copper", R.string.fork_dock_picture_copper, R.drawable.fork_dock_copper),
    BRONZE("bronze", R.string.fork_dock_picture_bronze, R.drawable.fork_dock_bronze),
    BLACK_STEEL("black_steel", R.string.fork_dock_picture_black_steel, R.drawable.fork_dock_black_steel),
    PLATE("plate", R.string.fork_dock_picture_plate, R.drawable.fork_dock_plate),
    RUST("rust", R.string.fork_dock_picture_rust, R.drawable.fork_dock_rust),
    CARBON("carbon", R.string.fork_dock_picture_carbon, R.drawable.fork_dock_carbon),
    WOOD_DARK("wood_dark", R.string.fork_dock_picture_wood_dark, R.drawable.fork_dock_wood_dark),
    WOOD_LIGHT("wood_light", R.string.fork_dock_picture_wood_light, R.drawable.fork_dock_wood_light),
    PINE("pine", R.string.fork_dock_picture_pine, R.drawable.fork_dock_pine),
    LINDEN("linden", R.string.fork_dock_picture_linden, R.drawable.fork_dock_linden),
    PEAR("pear", R.string.fork_dock_picture_pear, R.drawable.fork_dock_pear),
    MERCURY("mercury", R.string.fork_dock_picture_mercury, R.drawable.fork_dock_mercury),
    ICE("ice", R.string.fork_dock_picture_ice, R.drawable.fork_dock_ice),
    CHEESE("cheese", R.string.fork_dock_picture_cheese, R.drawable.fork_dock_cheese),
    SILAGE("silage", R.string.fork_dock_picture_silage, R.drawable.fork_dock_silage)
}

// A picture as the dock's background: one the app carries, or the person's own, copied into the app's files.
// The copy stays on the phone and is no part of a backup.
object DockPicture {

    // The person's own: OWN and the time it was picked (a new one is a change of the setting, and so redraws).
    private const val OWN = "u"
    private const val FILE = "dock_picture.png"
    private const val MAX_WIDTH = 1440
    private const val FULL = 100

    private var cached: Pair<String, Bitmap>? = null

    // The picture's name under its settings row.
    fun label(context: Context, prefs: LauncherPrefs): String {
        val token = ForkExtras.of(prefs).dockPicture
        val own = R.string.fork_dock_picture_own.takeIf { token.startsWith(OWN) }
        val name = Carried.entries.firstOrNull { it.key == token }?.label ?: own ?: R.string.fork_dock_picture_none
        return context.getString(name)
    }

    // The chosen picture cut to the dock's corners, or null for the plain colour. [radii]: top-left, top-right,
    // bottom-right, bottom-left; null for [radius] all round.
    fun plate(context: Context, prefs: LauncherPrefs, radii: FloatArray?, radius: Float, alpha: Int): Drawable? {
        val token = ForkExtras.of(prefs).dockPicture
        val bitmap = token.takeIf { it.isNotEmpty() }?.let { picture(context, it) } ?: return null
        return Cover(bitmap, FloatArray(CORNERS * 2) { radii?.get(it / 2) ?: radius }, alpha)
    }

    private fun picture(context: Context, token: String): Bitmap? =
        cached?.takeIf { it.first == token }?.second ?: load(context, token)?.also { cached = token to it }

    fun pick(context: Context, viewModel: LauncherViewModel) {
        (context as? SettingsActivity)?.pickPhoto(fromFiles = false) { uri ->
            if (uri == null) return@pickPhoto
            if (copy(context, uri)) {
                set(viewModel, OWN + System.currentTimeMillis())
            } else {
                Toast.makeText(context, R.string.fork_dock_picture_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // A picture needs a background to be on, and is picked to be seen: the background comes on, solid.
    fun set(viewModel: LauncherViewModel, token: String) {
        val extras = ForkExtras.of(viewModel.state.value.prefs).copy(dockPicture = token)
        val writes = mutableListOf<PrefWrite<*>>(PrefWrite(Pref.forkExtras, extras.encode()))
        if (token.isNotEmpty() && viewModel.state.value.prefs.dockBgStyle == DockBgStyle.NONE) {
            writes += PrefWrite(Pref.dockBgStyle, DockBgStyle.ROUNDED)
        }
        viewModel.setAll(writes)
        if (token.isNotEmpty()) SurfaceOpacity.set(viewModel, SurfaceId.DOCK, FULL)
    }

    private fun copy(context: Context, uri: Uri): Boolean = runLogged("copy dock picture") {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            var sample = 1
            while (info.size.width / (sample * 2) >= MAX_WIDTH) sample *= 2
            decoder.setTargetSampleSize(sample)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        File(context.filesDir, FILE).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, FULL, it) }
    }.getOrDefault(false)

    private fun load(context: Context, token: String): Bitmap? = runLogged("read dock picture") {
        val carried = Carried.entries.firstOrNull { it.key == token }
        when {
            carried != null -> BitmapFactory.decodeResource(
                context.resources, carried.picture, BitmapFactory.Options().apply { inScaled = false }
            )
            token.startsWith(OWN) -> BitmapFactory.decodeFile(File(context.filesDir, FILE).path)
            else -> null
        }
    }.getOrNull()

    // Fills the bounds with the middle of the picture, keeping its shape.
    internal class Cover(private val bitmap: Bitmap, private val corners: FloatArray, alpha: Int) : Drawable() {
        private val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).also {
            it.shader = shader
            it.alpha = alpha
        }
        private val path = Path()

        override fun onBoundsChange(bounds: Rect) {
            val scale = max(bounds.width() / bitmap.width.toFloat(), bounds.height() / bitmap.height.toFloat())
            shader.setLocalMatrix(Matrix().apply {
                setScale(scale, scale)
                postTranslate(
                    bounds.left + (bounds.width() - bitmap.width * scale) / 2,
                    bounds.top + (bounds.height() - bitmap.height * scale) / 2
                )
            })
            path.reset()
            path.addRoundRect(RectF(bounds), corners, Path.Direction.CW)
        }

        override fun draw(canvas: Canvas) = canvas.drawPath(path, paint)
        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private const val CORNERS = 4
}
