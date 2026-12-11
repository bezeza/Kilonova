package com.supernova.launcher.fork.island

import android.content.BroadcastReceiver
import android.content.Context
import androidx.appcompat.content.res.AppCompatResources
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.supernova.launcher.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// Short news about the phone itself: charging, headphones, sound mode.
class IslandStatus(private val context: Context) {

    private val state = MutableStateFlow<IslandItem?>(null)
    val item: StateFlow<IslandItem?> = state

    private val audio = context.getSystemService(AudioManager::class.java)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // The sound mode as it already was, handed over on registering.
            if (isInitialStickyBroadcast) return
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> showCharging()
                AudioManager.RINGER_MODE_CHANGED_ACTION -> showSoundMode()
            }
        }
    }

    private val devices = object : AudioDeviceCallback() {
        // The first call lists what was already there.
        private var known = false

        override fun onAudioDevicesAdded(added: Array<AudioDeviceInfo>) {
            val news = added.firstOrNull { it.isSink && it.type in HEADPHONES }
            if (known && news != null) showHeadphones(news)
            known = true
        }
    }

    fun start() {
        val filter = IntentFilter(Intent.ACTION_POWER_CONNECTED).apply {
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        audio?.registerAudioDeviceCallback(devices, null)
    }

    fun stop() {
        context.unregisterReceiver(receiver)
        audio?.unregisterAudioDeviceCallback(devices)
        state.value = null
    }

    private fun showCharging() {
        val level = context.getSystemService(BatteryManager::class.java)
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: return
        show(
            R.drawable.fork_ic_island_charging, context.getString(R.string.fork_island_percent, level),
            context.getString(R.string.fork_island_charging)
        )
    }

    private fun showHeadphones(device: AudioDeviceInfo) {
        val title = context.getString(R.string.fork_island_headphones)
        // A wired pair reports the phone's own model as its name.
        val wired = device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        val name = device.productName?.toString().orEmpty().takeUnless { wired || it.isBlank() } ?: title
        show(R.drawable.fork_ic_island_headphones, name, title)
    }

    private fun showSoundMode() {
        when (audio?.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> showSound(R.drawable.fork_ic_island_silent, R.string.fork_island_silent)
            AudioManager.RINGER_MODE_VIBRATE ->
                showSound(R.drawable.fork_ic_island_silent, R.string.fork_island_vibrate)
            AudioManager.RINGER_MODE_NORMAL -> showSound(R.drawable.fork_ic_island_sound, R.string.fork_island_sound)
        }
    }

    private fun showSound(icon: Int, label: Int) =
        show(icon, context.getString(label), context.getString(R.string.fork_island_sound_mode))

    private fun show(icon: Int, short: String, title: String) {
        val now = SystemClock.elapsedRealtime()
        state.value = IslandItem(
            key = "status",
            kind = IslandKind.STATUS,
            since = now,
            until = now + IslandMotion.STATUS_SHOWN_MS,
            face = IslandFace(
                icon = AppCompatResources.getDrawable(context, icon), short = short, title = title, text = short
            )
        )
    }

    private companion object {
        val HEADPHONES = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_USB_HEADSET,
            TYPE_BLE_HEADSET
        )

        // AudioDeviceInfo.TYPE_BLE_HEADSET, from Android 12.
        const val TYPE_BLE_HEADSET = 26
    }
}
