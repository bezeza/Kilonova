package com.supernova.launcher

import android.content.Context
import kotlinx.coroutines.runBlocking

// A freshly installed app (a CI emulator) opens its first-run wizard instead
// of the home screen, and the tests that look at the home screen would wait
// in vain. Finish the wizard first. On a phone in use it is long done, so
// nothing is written there.
internal fun finishFirstRun(context: Context) = runBlocking {
    val preferences = context.appGraph.preferences
    if (!preferences.onboardingDone()) preferences.markOnboardingComplete()
}
