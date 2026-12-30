package com.supernova.launcher.fork.frequent

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.ForkExtras
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem

// The most used apps shown in the dock's empty places. Nothing of the dock is stored or moved: an app is only drawn
// there until the user pins it. Who is shown changes on coming home, never under the finger.
internal class DockFrequent(private val context: Context, private val viewModel: LauncherViewModel) {

    private var keys: List<String> = emptyList()
    var computed = false
        private set

    // The apps to draw now, in order, without one that has since gone into the dock, hidden or been taken off.
    // Only the main dock page takes them: repeated on every page they read as a mistake.
    fun apps(page: Int): List<LaunchableApp> {
        val prefs = viewModel.state.value.prefs
        val places = places(prefs)
        if (places == 0 || page != 0) return emptyList()
        val byKey = eligible()
        return keys.filter { it !in prefs.frequentExcluded }.mapNotNull(byKey::get).take(places)
    }

    // Works the list out again. True when it changed, so the dock has to be drawn anew.
    suspend fun refresh(): Boolean {
        val prefs = viewModel.state.value.prefs
        val places = places(prefs)
        if (places == 0 || viewModel.state.value.apps.isEmpty()) return false
        val input = FrequentSelection.Input(
            FrequentStore.read(context).stats, FrequentClock.now(context), eligible().keys, prefs.frequentExcluded
        )
        val next = FrequentSelection.recalc(keys, places, input)
        computed = true
        lastShown = next
        return (next != keys).also { keys = next }
    }

    // What the settings preview draws in the dock's empty places, by rank: the home screen's last pick, or any apps
    // while it has not picked yet.
    fun preview(taken: Set<Int>): Map<Int, LaunchableApp> {
        val prefs = viewModel.state.value.prefs
        val places = places(prefs)
        if (places == 0) return emptyMap()
        val byKey = eligible()
        val picked = lastShown.mapNotNull(byKey::get).ifEmpty { byKey.values.toList() }
            .filter { viewModel.hiddenKey(it) !in prefs.frequentExcluded }
        val empty = (0 until prefs.dockCount).filter { it !in taken }.take(places)
        return empty.zip(picked).toMap()
    }

    // Every app that can be shown and is not in the dock already.
    private fun eligible(): Map<String, LaunchableApp> {
        val docked = viewModel.state.value.model.items
            .filter { it.container == ContainerType.DOCK }
            .mapNotNullTo(HashSet()) { item -> item.packageName?.let { "${item.userSerial}/$it" } }
        return viewModel.visibleApps()
            .filter { "${it.userSerial}/${it.packageName}" !in docked }
            .associateBy(viewModel::hiddenKey)
    }

    // The dot under a suggested icon, which tells it from the user's own.
    class Dot(private val radius: Float, color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = RING_COLOR }

        override fun draw(canvas: Canvas) {
            // A dark ring keeps it seen on a white icon.
            val y = bounds.bottom - radius * RING
            canvas.drawCircle(bounds.exactCenterX(), y, radius * RING, ring)
            canvas.drawCircle(bounds.exactCenterX(), y, radius, paint)
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(filter: ColorFilter?) {
            paint.colorFilter = filter
        }

        @Deprecated("Deprecated in Drawable")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    companion object {
        // Kept for the settings preview, which is another screen.
        @Volatile private var lastShown: List<String> = emptyList()

        private const val MOST = 3
        private const val RING = 1.6f
        private const val RING_COLOR = 0xB3000000.toInt()

        fun places(prefs: LauncherPrefs): Int = ForkExtras.of(prefs).dockFrequent.coerceIn(0, MOST)

        fun row(context: Context, viewModel: LauncherViewModel): SettingItem {
            fun label(places: Int) =
                if (places == 0) context.getString(R.string.fork_dock_frequent_off) else places.toString()
            return SettingItem.Row(
                R.string.fork_dock_frequent,
                subtitle = {
                    context.getString(R.string.fork_dock_frequent_summary, label(places(it)))
                },
                onClick = {
                    val prefs = viewModel.state.value.prefs
                    val dialog = MaterialAlertDialogBuilder(context)
                        .setTitle(R.string.fork_dock_frequent)
                        .setSingleChoiceItems(
                            Array(MOST + 1) { label(it) }, places(prefs)
                        ) { dialog, which ->
                            val extras = ForkExtras.of(viewModel.state.value.prefs)
                            viewModel.set(Pref.forkExtras, extras.copy(dockFrequent = which).encode())
                            dialog.dismiss()
                        }
                    if (prefs.frequentExcluded.isNotEmpty()) {
                        dialog.setNeutralButton(R.string.fork_dock_frequent_reset) { _, _ ->
                            viewModel.set(Pref.frequentExcluded, emptySet())
                        }
                    }
                    dialog.show()
                }
            ).waitsOn(R.string.dock_enabled) { !it.dockEnabled }
        }
    }
}
