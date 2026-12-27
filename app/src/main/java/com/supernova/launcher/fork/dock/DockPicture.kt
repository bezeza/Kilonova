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
import android.util.Base64
import android.widget.Toast
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// What lies on the dock's background instead of the plain colour: a repeating pattern (DockPattern), or a picture
// of the person's own, copied into the app's files.
// A backup carries the copy along.
object DockPicture {

    // The person's own: OWN and the time it was picked (a new one is a change of the setting, and so redraws).
    private const val OWN = "u"
    private const val FILE = "dock_picture.png" // WebP inside: far smaller in a backup
    private const val QUALITY = 90
    private const val MAX_SIDE = 1440
    private const val FULL = 100
    // A pattern at the dock's usual 30% can hardly be seen.
    private const val PATTERN_MIN = 70

    private var cached: Pair<String, Bitmap>? = null

    // The picture's name under its settings row.
    fun label(context: Context, prefs: LauncherPrefs): String {
        val token = ForkExtras.of(prefs).dockPicture
        val kept = token.startsWith(OWN) && File(context.filesDir, FILE).exists()
        val own = R.string.fork_dock_picture_own.takeIf { kept }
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
            val app = context.applicationContext
            viewModel.viewModelScope.launch {
                if (withContext(Dispatchers.IO) { copy(app, uri) }) {
                    set(viewModel, OWN + System.currentTimeMillis())
                } else {
                    Toast.makeText(app, R.string.fork_dock_picture_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Either needs a background to be on.
    fun set(viewModel: LauncherViewModel, token: String) {
        val extras = ForkExtras.of(viewModel.state.value.prefs).copy(dockPicture = token)
        val writes = mutableListOf<PrefWrite<*>>(PrefWrite(Pref.forkExtras, extras.encode()))
        if (token.isNotEmpty() && viewModel.state.value.prefs.dockBgStyle == DockBgStyle.NONE) {
            writes += PrefWrite(Pref.dockBgStyle, DockBgStyle.ROUNDED)
        }
        viewModel.setAll(writes)
        // A picture of one's own is picked to be seen: it comes in solid. A pattern comes in clear enough to see.
        val now = SurfaceOpacity.effective(viewModel.state.value.prefs, SurfaceId.DOCK)
        when {
            token.startsWith(OWN) -> SurfaceOpacity.set(viewModel, SurfaceId.DOCK, FULL)
            token.isNotEmpty() && now < PATTERN_MIN -> SurfaceOpacity.set(viewModel, SurfaceId.DOCK, PATTERN_MIN)
        }
    }

    private fun copy(context: Context, uri: Uri): Boolean = runLogged("copy dock picture") {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val side = max(info.size.width, info.size.height)
            if (side > MAX_SIDE) {
                val scale = MAX_SIDE / side.toFloat()
                decoder.setTargetSize(
                    max(1, (info.size.width * scale).toInt()), max(1, (info.size.height * scale).toInt())
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        // Written beside and moved in, so a failure leaves the old picture whole.
        val next = File(context.filesDir, "$FILE.new")
        @Suppress("DEPRECATION") // WEBP_LOSSY is Android 11's; this is the same before it
        next.outputStream().use { bitmap.compress(Bitmap.CompressFormat.WEBP, QUALITY, it) } &&
            next.renameTo(File(context.filesDir, FILE))
    }.getOrDefault(false)

    // The picture as a backup holds it, or null when none of one's own is chosen.
    fun forBackup(context: Context, prefs: LauncherPrefs): String? {
        if (!ForkExtras.of(prefs).dockPicture.startsWith(OWN)) return null
        return runLogged("back up dock picture") {
            Base64.encodeToString(File(context.filesDir, FILE).readBytes(), Base64.NO_WRAP)
        }.getOrNull()
    }

    fun restore(context: Context, data: String?) {
        if (data == null) return
        runLogged("restore dock picture") {
            File(context.filesDir, FILE).writeBytes(Base64.decode(data, Base64.NO_WRAP))
            cached = null
        }
    }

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

        // What the picture is placed by, where the bounds are only a piece of it (DockIslands).
        var frame: Rect? = null

        override fun onBoundsChange(bounds: Rect) {
            val area = frame ?: bounds
            val cover = max(area.width() / bitmap.width.toFloat(), area.height() / bitmap.height.toFloat())
            val scale = if (repeats) 1f else cover
            val spare = if (repeats) 0f else HALF
            shader.setLocalMatrix(Matrix().apply {
                setScale(scale, scale)
                postTranslate(
                    area.left + (area.width() - bitmap.width * scale) * spare,
                    area.top + (area.height() - bitmap.height * scale) * spare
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
