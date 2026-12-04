package com.supernova.launcher.fork.welcome

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.supernova.launcher.runLogged

// Setting the app's language can be refused by the system itself: on a OnePlus
// with Android 16, LocaleManager threw "Can't change activity type once set ...
// activityType=home" and took the launcher down. A refused language is reported,
// not fatal.
internal object SafeLocales {

    // Whether the system took it.
    fun apply(
        tags: String,
        set: (String) -> Unit = { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(it)) }
    ): Boolean = runLogged("set the app language") { set(tags) }.isSuccess
}
