package com.supernova.launcher.fork.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

// The unblurred copy of a blurred wallpaper, framed as it was set, so the blur
// can be taken off without picking the image again. A file is named by the
// screens it went to and the id the system gave that wallpaper: a screen whose
// wallpaper has changed since is left alone.
object WallpaperUnblurred {

    private const val DIR = "unblurred_wallpaper"
    private const val QUALITY = 100

    private class Saved(val file: File, val flags: Int, val id: Int)

    private fun dir(context: Context) = File(context.noBackupFilesDir, DIR)

    private fun saved(context: Context): List<Saved> = dir(context).listFiles().orEmpty().mapNotNull { file ->
        val parts = file.nameWithoutExtension.split('-').mapNotNull { it.toIntOrNull() }
        if (parts.size == 2) Saved(file, parts[0], parts[1]) else null
    }

    // The copies a new wallpaper on these screens replaces altogether.
    fun forget(context: Context, which: Int) {
        saved(context).filter { it.flags and which.inv() == 0 }.forEach { it.file.delete() }
    }

    fun keep(context: Context, image: Bitmap, flags: Int, id: Int) {
        dir(context).mkdirs()
        File(dir(context), "$flags-$id.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, QUALITY, it)
        }
    }

    // The screens of a copy that still show its blurred wallpaper. A lock
    // screen with none of its own (-1) follows the home screen.
    private fun showing(manager: WallpaperManager, saved: Saved): Int {
        var flags = 0
        for (screen in listOf(WallpaperManager.FLAG_SYSTEM, WallpaperManager.FLAG_LOCK)) {
            if (saved.flags and screen == 0) continue
            val now = manager.getWallpaperId(screen)
            val followsHome = screen == WallpaperManager.FLAG_LOCK &&
                saved.flags and WallpaperManager.FLAG_SYSTEM != 0 && now < 0
            if (now == saved.id || followsHome) flags = flags or screen
        }
        return flags
    }

    fun available(context: Context): Boolean {
        val manager = WallpaperManager.getInstance(context)
        return saved(context).any { showing(manager, it) != 0 }
    }

    // Sets the copies on the screens still showing them blurred, then drops
    // them. Reads and writes files: not for the main thread.
    fun restore(context: Context) {
        val manager = WallpaperManager.getInstance(context)
        // All asked before any is set: setting one gives it a new id.
        val restores = saved(context).map { it to showing(manager, it) }
        for ((saved, flags) in restores) {
            if (flags == 0) continue
            val image = checkNotNull(BitmapFactory.decodeFile(saved.file.path))
            manager.setBitmap(image, null, true, flags)
            image.recycle()
        }
        dir(context).deleteRecursively()
    }
}
