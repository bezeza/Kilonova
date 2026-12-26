package com.supernova.launcher.fork.feed

import android.content.Context
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.ui.LauncherViewModel

// Google stopped showing Discover inside other launchers, so one tap sets up
// the way that still works: a swipe right opens the Google app.
object DiscoverSwipe {

    private const val GOOGLE_APP = "com.google.android.googlequicksearchbox"

    fun ask(context: Context, viewModel: LauncherViewModel) {
        val google = viewModel.state.value.apps.firstOrNull { it.packageName == GOOGLE_APP && !it.privateSpace }
        if (google == null) {
            Toast.makeText(context, R.string.fork_discover_swipe_missing, Toast.LENGTH_LONG).show()
            return
        }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.fork_discover_swipe)
            .setMessage(R.string.fork_discover_swipe_explain)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                // Our feed takes the same swipe, and so does endless paging.
                viewModel.set(Pref.feedEnabled, false)
                viewModel.set(Pref.feedEdgeSwipe, false)
                viewModel.set(Pref.infiniteScroll, false)
                viewModel.setGestureBinding(
                    Gesture.SWIPE_RIGHT,
                    GestureBinding(
                        GestureAction.LAUNCH_APP,
                        payload = "${google.packageName}/${google.className}@${google.userSerial}",
                        label = google.label
                    )
                )
                Toast.makeText(context, R.string.fork_discover_swipe_done, Toast.LENGTH_SHORT).show()
            }
            .show()
    }
}
