package com.supernova.launcher

import android.content.Context
import android.content.Intent
import android.os.Build
import java.io.ByteArrayOutputStream
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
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

// The home screen up, true once its pager is on screen. A cold start on a slow CI
// emulator (software rendering) sometimes outlasts one wait, and about one run in
// three lost the first test to it; the app can't be force-stopped from here (the
// tests run in its own process), so the launch is sent once more and waited on again.
internal fun launchHome(context: Context, device: UiDevice, waitMs: Long): Boolean {
    val appId = context.packageName
    hideErrorDialogs(device)
    repeat(LAUNCH_TRIES) {
        // By class: this build needn't be the default home app.
        context.startActivity(
            Intent(context, LauncherActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        if (device.wait(Until.hasObject(By.res(appId, "workspacePager")), waitMs)) return true
        dismissNotResponding(device)
    }
    return false
}

// On the CI emulator the stock Pixel Launcher now and then stops responding, and
// Android's "isn't responding" dialog covers every window, ours too: the tests
// then see only "android" and "systemui" and wait for a pager that is drawn
// behind it (the CI report of a failed run showed exactly that). On an emulator
// only, error dialogs are switched off; on a phone in use nothing is written.
internal fun hideErrorDialogs(device: UiDevice) {
    if (!isEmulator()) return
    device.executeShellCommand("settings put global hide_error_dialogs 1")
}

// If the dialog is up anyway, "Wait" dismisses it.
internal fun dismissNotResponding(device: UiDevice) {
    if (device.hasObject(By.text(Pattern.compile(".*isn't responding.*")))) {
        device.findObject(By.text("Wait"))?.click()
    }
}

private fun isEmulator() = Build.HARDWARE == "ranchu" || Build.HARDWARE == "goldfish" || Build.PRODUCT.contains("sdk")

private const val LAUNCH_TRIES = 2

// What the screen shows, for a failure message: the foreground package and the
// packages and texts in the window tree. A launch that "never draws" is then
// readable from the CI report alone (a system dialog, the keyguard, another home).
internal fun describeScreen(device: UiDevice): String {
    val tree = ByteArrayOutputStream().also { device.dumpWindowHierarchy(it) }.toString(Charsets.UTF_8.name())
    val packages = Regex("package=\"([^\"]*)\"").findAll(tree).map { it.groupValues[1] }.toSet()
    val texts = Regex("text=\"([^\"]+)\"").findAll(tree).map { it.groupValues[1] }.distinct().take(DESCRIBED_TEXTS)
    return "foreground=${device.currentPackageName}, packages=$packages, texts=${texts.toList()}"
}

private const val DESCRIBED_TEXTS = 15

