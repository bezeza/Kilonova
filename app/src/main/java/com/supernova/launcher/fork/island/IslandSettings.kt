package com.supernova.launcher.fork.island

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.notification.SupernovaNotificationListener
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsCatalogue

// The island's rows in the settings. Off until the user turns it on.
object IslandSettings {

    fun rows(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions): List<SettingItem> =
        listOf(
            SettingItem.Header(R.string.fork_island),
            SettingItem.Toggle(
                R.string.fork_island,
                get = { it.island },
                set = { viewModel.set(Pref.island, it) },
                subtitle = R.string.fork_island_summary
            ),
            warning(context, R.string.gestures_need_accessibility, R.string.fork_island_needs_accessibility, {
                !SupernovaAccessibilityService.isEnabled(context)
            }, actions.explainAccessibility),
            warning(context, R.string.feed_media_needs_access, R.string.fork_island_needs_notifications, {
                !SupernovaNotificationListener.isEnabled(context)
            }, actions.openNotificationAccess)
        ) + CONTENT.map { (kind, title) -> content(viewModel, kind, title) } +
            SettingItem.Toggle(
                R.string.fork_island_below,
                get = { it.islandBelow },
                set = { viewModel.set(Pref.islandBelow, it) },
                subtitle = R.string.fork_island_below_summary
            ).waitsOn(R.string.fork_island) { !it.island }.nested()

    private val CONTENT = listOf(
        IslandKind.CALL to R.string.fork_island_calls,
        IslandKind.MEDIA to R.string.fork_island_media,
        IslandKind.MESSAGE to R.string.fork_island_messages,
        IslandKind.PROGRESS to R.string.fork_island_progress,
        IslandKind.STATUS to R.string.fork_island_status
    )

    private fun content(viewModel: LauncherViewModel, kind: IslandKind, title: Int): SettingItem = SettingItem.Toggle(
        title,
        get = { kind.name !in it.islandOff },
        set = { on ->
            val off = viewModel.state.value.prefs.islandOff
            viewModel.set(Pref.islandOff, if (on) off - kind.name else off + kind.name)
        }
    ).waitsOn(R.string.fork_island) { !it.island }.nested()

    private fun warning(
        context: Context,
        title: Int,
        summary: Int,
        missing: () -> Boolean,
        onClick: () -> Unit
    ): SettingItem = SettingItem.Row(
        title,
        subtitle = { context.getString(summary) },
        onClick = onClick,
        visibleIf = { prefs: LauncherPrefs -> prefs.island && missing() },
        look = SettingItem.RowLook(icon = R.drawable.ic_settings_warn, warn = true)
    )
}
