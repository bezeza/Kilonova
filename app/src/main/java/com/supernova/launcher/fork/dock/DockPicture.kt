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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.SettingsActivity
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.runLogged
import com.supernova.launcher.fork.ForkExtras
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SurfaceOpacity
import com.supernova.launcher.ui.theme.SurfaceId
import java.io.File
import kotlin.math.max

// A picture as the dock's background: the one the app carries, or the person's own, copied into the app's files.
// The copy stays on the phone and is no part of a backup.
object DockPicture {

    // What ForkExtras.dockPicture holds: nothing, BUILT_IN, or OWN and the time it was picked (a new one is a
    // change of the setting, and so redraws).
    private const val BUILT_IN = "b"
    private const val OWN = "u"
    private const val FILE = "dock_picture.png"
    private const val MAX_WIDTH = 1440
    private const val FULL = 100

    private var cached: Pair<String, Bitmap>? = null

    // The picture's name under its settings row.
    fun label(context: Context, prefs: LauncherPrefs): String {
        val token = ForkExtras.of(prefs).dockPicture
        val name = when {
            token == BUILT_IN -> R.string.fork_dock_picture_ours
            token.startsWith(OWN) -> R.string.fork_dock_picture_own
            else -> R.string.fork_dock_picture_none
        }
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

    fun choose(context: Context, viewModel: LauncherViewModel) {
        val names = listOf(
            R.string.fork_dock_picture_ours, R.string.fork_dock_picture_pick, R.string.fork_dock_picture_none
        ).map(context::getString).toTypedArray()
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.fork_dock_picture)
            .setItems(names) { _, which ->
                when (which) {
                    0 -> set(viewModel, BUILT_IN)
                    1 -> pick(context, viewModel)
                    else -> set(viewModel, "")
                }
            }
            .show()
    }

    private fun pick(context: Context, viewModel: LauncherViewModel) {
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
    private fun set(viewModel: LauncherViewModel, token: String) {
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
        if (token == BUILT_IN) {
            val options = BitmapFactory.Options().apply { inScaled = false }
            BitmapFactory.decodeResource(context.resources, R.drawable.fork_dock_aurora, options)
        } else {
            BitmapFactory.decodeFile(File(context.filesDir, FILE).path)
        }
    }.getOrNull()

    // Fills the bounds with the middle of the picture, keeping its shape.
    private class Cover(private val bitmap: Bitmap, private val corners: FloatArray, alpha: Int) : Drawable() {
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
