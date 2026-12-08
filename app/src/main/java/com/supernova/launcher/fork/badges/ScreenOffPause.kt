package com.supernova.launcher.fork.badges

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat

// Holds badge reading back while the screen is off. Reading every active
// notification again on each update cost CPU all night for badges nobody saw;
// one read when the screen turns on shows the same badges.
class ScreenOffPause(private val context: Context, private val onScreenOn: () -> Unit) {

    private var receiver: BroadcastReceiver? = null

    fun isOff(): Boolean = context.getSystemService(PowerManager::class.java)?.isInteractive == false

    fun start() {
        if (receiver != null) return
        val created = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = onScreenOn()
        }
        ContextCompat.registerReceiver(
            context, created, IntentFilter(Intent.ACTION_SCREEN_ON), ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiver = created
    }

    fun stop() {
        receiver?.let(context::unregisterReceiver)
        receiver = null
    }
}
