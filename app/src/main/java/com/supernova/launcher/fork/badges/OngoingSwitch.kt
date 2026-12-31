package com.supernova.launcher.fork.badges

import android.content.Context
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.supernovaStore
import com.supernova.launcher.fork.ForkExtras
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// The "ongoing notifications badge too" switch, as the notification listener reads it: it follows the stored
// setting while the listener is connected and asks for a fresh read when the switch flips.
class OngoingSwitch(private val context: Context, private val changed: () -> Unit) {

    @Volatile
    var on = false
        private set

    private var watch: Job? = null

    fun start() {
        stop()
        watch = CoroutineScope(Dispatchers.Default).launch {
            context.supernovaStore.data
                .map { ForkExtras.decode(it[Pref.forkExtras.key].orEmpty()).ongoingBadges }
                .distinctUntilChanged()
                .collect {
                    on = it
                    changed()
                }
        }
    }

    fun stop() {
        watch?.cancel()
        watch = null
    }
}
