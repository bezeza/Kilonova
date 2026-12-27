package com.supernova.launcher.fork.dock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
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

// What lies on the dock's background instead of the plain colour: a repeating pattern (DockPattern), or a picture
// of the person's own, copied into the app's files.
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
        val name = DockPattern.entries.firstOrNull { it.key == token }?.label ?: own ?: R.string.fork_dock_picture_none
        return context.getString(name)
    }

    // The chosen pattern or picture cut to the dock's corners, or null for the plain colour. [radii]: top-left,
    // top-right, bottom-right, bottom-left; null for [radius] all round. [color] is the background's own: a
    // pattern is drawn in it, and either takes its opacity.
    fun plate(context: Context, prefs: LauncherPrefs, radii: FloatArray?, radius: Float, color: Int): Drawable? {
        val token = ForkExtras.of(prefs).dockPicture
        val corners = FloatArray(CORNERS * 2) { radii?.get(it / 2) ?: radius }
        val alpha = Color.alpha(color)
        val pattern = DockPattern.entries.firstOrNull { it.key == token }
        return when {
            pattern != null -> Fill(pattern.tile(context, color), corners, alpha, repeats = true)
            token.startsWith(OWN) -> own(context, token)?.let { Fill(it, corners, alpha, repeats = false) }
            else -> null
        }
    }

    private fun own(context: Context, token: String): Bitmap? =
        cached?.takeIf { it.first == token }?.second ?: load(context)?.also { cached = token to it }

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

    // Either needs a background to be on. A picture of one's own is picked to be seen: it comes in solid.
    fun set(viewModel: LauncherViewModel, token: String) {
        val extras = ForkExtras.of(viewModel.state.value.prefs).copy(dockPicture = token)
        val writes = mutableListOf<PrefWrite<*>>(PrefWrite(Pref.forkExtras, extras.encode()))
        if (token.isNotEmpty() && viewModel.state.value.prefs.dockBgStyle == DockBgStyle.NONE) {
            writes += PrefWrite(Pref.dockBgStyle, DockBgStyle.ROUNDED)
        }
        viewModel.setAll(writes)
        if (token.startsWith(OWN)) SurfaceOpacity.set(viewModel, SurfaceId.DOCK, FULL)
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

    private fun load(context: Context): Bitmap? = runLogged("read dock picture") {
        BitmapFactory.decodeFile(File(context.filesDir, FILE).path)
    }.getOrNull()

    // A pattern repeats from the top-left corner; a picture fills the bounds with its middle, keeping its shape.
    internal class Fill(
        private val bitmap: Bitmap,
        private val corners: FloatArray,
        alpha: Int,
        private val repeats: Boolean
    ) : Drawable() {
        private val mode = if (repeats) Shader.TileMode.REPEAT else Shader.TileMode.CLAMP
        private val shader = BitmapShader(bitmap, mode, mode)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).also {
            it.shader = shader
            it.alpha = alpha
        }
        private val path = Path()

        override fun onBoundsChange(bounds: Rect) {
            val cover = max(bounds.width() / bitmap.width.toFloat(), bounds.height() / bitmap.height.toFloat())
            val scale = if (repeats) 1f else cover
            val spare = if (repeats) 0f else HALF
            shader.setLocalMatrix(Matrix().apply {
                setScale(scale, scale)
                postTranslate(
                    bounds.left + (bounds.width() - bitmap.width * scale) * spare,
                    bounds.top + (bounds.height() - bitmap.height * scale) * spare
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
    private const val HALF = 0.5f
}
