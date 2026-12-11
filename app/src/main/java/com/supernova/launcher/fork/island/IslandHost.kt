package com.supernova.launcher.fork.island

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.LauncherPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// The island for as long as the accessibility service runs: follows its
// settings, and is nothing at all while it is switched off.
class IslandHost(private val service: AccessibilityService) {

    private data class Options(val on: Boolean, val off: Set<String>, val below: Boolean)

    private val scope = MainScope()
    private var session: IslandSession? = null

    fun start() {
        scope.launch {
            service.appGraph.preferences.flow.map(::optionsOf).distinctUntilChanged().collect(::apply)
        }
    }

    fun stop() {
        scope.cancel()
        session?.stop()
        session = null
    }

    fun onRotated() {
        session?.onRotated()
    }

    private fun optionsOf(prefs: LauncherPrefs) = Options(prefs.island, prefs.islandOff, prefs.islandBelow)

    private fun apply(options: Options) {
        if (!options.on) {
            session?.stop()
            session = null
            return
        }
        val running = session ?: IslandSession(service).also {
            session = it
            it.start(scope)
        }
        running.set(options.off, options.below)
    }
}

// One stretch of the island being on.
private class IslandSession(private val service: AccessibilityService) {

    private val window = IslandWindow(service, ::dismiss) { key ->
        held = key
        if (key == null) handler.post(::update)
    }
    private val media = IslandMedia(service)
    private val status = IslandStatus(service)
    private val handler = Handler(Looper.getMainLooper())
    private val tick = Runnable { update() }
    private var jobs = emptyList<Job>()

    private var entries: List<IslandItem> = emptyList()
    private var dismissed = emptySet<String>()
    private var held: String? = null
    private var off = emptySet<String>()

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = checkScreen()
    }

    fun start(scope: CoroutineScope) {
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(service, screen, filter, ContextCompat.RECEIVER_EXPORTED)
        checkScreen()
        status.start()
        IslandNotices.want(true)
        jobs = listOf(
            // The media sessions open to us only with notification access.
            scope.launch {
                IslandNotices.connected.collect {
                    media.stop()
                    media.start()
                }
            },
            scope.launch {
                combine(IslandNotices.items, media.item, status.item) { notices, playing, news ->
                    notices + listOfNotNull(playing, news)
                }.collect {
                    entries = it
                    update()
                }
            }
        )
    }

    fun stop() {
        jobs.forEach { it.cancel() }
        handler.removeCallbacksAndMessages(null)
        service.unregisterReceiver(screen)
        IslandNotices.want(false)
        media.stop()
        status.stop()
        window.remove()
    }

    fun set(off: Set<String>, below: Boolean) {
        this.off = off
        window.setBelow(below)
        update()
    }

    fun onRotated() = window.onRotated()

    private fun dismiss(item: IslandItem) {
        dismissed = dismissed + IslandQueue.dismissId(item)
        update()
    }

    private fun update() {
        val now = SystemClock.elapsedRealtime()
        dismissed = dismissed intersect entries.mapTo(HashSet()) { IslandQueue.dismissId(it) }
        window.show(IslandQueue.order(entries, off, dismissed, held, now))
        handler.removeCallbacks(tick)
        IslandQueue.nextEnd(entries, now)?.let { handler.postDelayed(tick, it - now) }
    }

    private fun checkScreen() {
        val lit = service.getSystemService(PowerManager::class.java)?.isInteractive != false
        val locked = service.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        window.allow(lit && !locked)
    }
}
