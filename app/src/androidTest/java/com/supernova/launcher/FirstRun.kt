package com.supernova.launcher

import android.content.Context
import com.supernova.launcher.fork.welcome.WelcomeFlags
import com.supernova.launcher.onboarding.DefaultLayoutBuilder
import kotlinx.coroutines.runBlocking

// A freshly installed app (a CI emulator) opens its first-run wizard instead
// of the home screen, then puts the fork's "what's new" card over it, so
// UiAutomator sees that card's window and not the home screen; and the wizard
// is what lays out the first icons, so without it the home is empty and the
// tests that need an icon have nothing to work on. Finish the first run the
// way it does: its default layout, the card marked seen. On a phone in use the
// first run is long done, so nothing is written there.
internal fun finishFirstRun(context: Context) = runBlocking {
    val graph = context.appGraph
    val preferences = graph.preferences
    if (preferences.onboardingDone()) return@runBlocking
    val prefs = preferences.snapshot()
    if (preferences.claimDefaultLayoutSeed()) {
        graph.repository.seedDefaultLayout(
            DefaultLayoutBuilder.buildItems(context, graph.catalog, prefs.gridCols, prefs.gridRows, prefs.dockCount)
        )
    }
    preferences.markOnboardingComplete()
    WelcomeFlags(context).newsSeen = Int.MAX_VALUE
}
