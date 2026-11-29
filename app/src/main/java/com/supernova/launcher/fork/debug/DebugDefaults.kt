package com.supernova.launcher.fork.debug

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.core.content.edit
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.LauncherViewModel

// The debug build, on its first run, has the fork's new features switched on, so they are in front of the tester
// instead of behind the settings: the Categories style, the categories page of the home screen, and the Frequent
// tile. Once, per [VERSION]: what the tester sets afterwards stays. Never in a release build.
internal object DebugDefaults {

    // Raise it when the list below grows: the debug build then switches the new ones on once more.
    private const val VERSION = 1
    private const val FILE = "fork_debug_defaults"
    private const val KEY = "applied"

    fun seed(context: Context, viewModel: LauncherViewModel) {
        val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (!debuggable) return
        val file = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (file.getInt(KEY, 0) >= VERSION) return
        file.edit { putInt(KEY, VERSION) }
        viewModel.set(Pref.drawerStyle, DrawerStyle.CATEGORIES)
        viewModel.set(Pref.categoriesHomePage, true)
        viewModel.setFrequentEnabled(true)
    }
}
