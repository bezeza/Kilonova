package com.supernova.launcher.fork.memory

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import com.supernova.launcher.data.AppCatalog

/**
 * Gives the icon cache back when the system is short of memory.
 *
 * The cache holds up to an eighth of the heap, and nothing released it: a launcher
 * that stays alive behind other apps kept all of it. Registered once on the
 * application, not per activity, so it works while no screen is open.
 */
object MemoryTrim {
    @Volatile
    private var installed = false

    fun install(application: Application, catalog: AppCatalog) {
        if (installed) return
        installed = true
        application.registerComponentCallbacks(object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) {
                val keep = TrimPolicy.keepFraction(level)
                if (keep < 1f) catalog.trimIconCache(keep)
            }

            override fun onConfigurationChanged(newConfig: Configuration) = Unit

            override fun onLowMemory() = catalog.trimIconCache(0f)
        })
    }
}
