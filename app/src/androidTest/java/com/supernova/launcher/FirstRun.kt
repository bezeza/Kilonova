package com.supernova.launcher

import android.content.Context
import com.supernova.launcher.fork.welcome.WelcomeFlags
import kotlinx.coroutines.runBlocking

// A freshly installed app (a CI emulator) opens its first-run wizard instead
// of the home screen, and then puts the fork's "what's new" card over it, so
// UiAutomator sees that card's window and not the home screen. Finish the
// first run and mark the card seen. On a phone in use the first run is long
// done, so nothing is written there.
internal fun finishFirstRun(context: Context) = runBlocking {
    val preferences = context.appGraph.preferences
    if (!preferences.onboardingDone()) {
        preferences.markOnboardingComplete()
        WelcomeFlags(context).newsSeen = Int.MAX_VALUE
    }
}
