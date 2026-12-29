package com.supernova.launcher.fork.finish

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.TextView
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.ForkExtras
import com.supernova.launcher.fork.menus.DialogRow
import com.supernova.launcher.fork.menus.setRows
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.SearchBarPrefs
import com.supernova.launcher.ui.settings.SettingItem

private const val CORNER_DP = 8
private const val NOTE_SIDE_DP = 24
private const val NOTE_TOP_DP = 8

// The Style tab's row over the surfaces: what every one of them looks to be made of.
internal object FinishRow {
    fun of(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Row(
        R.string.fork_finish,
        subtitle = { context.getString(Finish.of(it).label) },
        onClick = {
            val now = Finish.of(viewModel.state.value.prefs)
            pick(context, R.string.fork_finish, Finish.entries.map {
                val sample = sample(context, it, Shine.of(viewModel.state.value.prefs))
                DialogRow(context.getString(it.label), picked = it == now, sample = sample)
            }, glassNote(context, viewModel.state.value.prefs)) { which -> save(viewModel) { it.copy(finish = which) } }
        },
        look = SettingItem.RowLook(R.drawable.ic_fork_finish)
    )

    // Under it: how bright the finishes are, the surfaces' and those picked for a tile or a tab alike.
    fun shine(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Row(
        R.string.fork_shine,
        subtitle = { context.getString(Shine.of(it).label) },
        onClick = {
            val prefs = viewModel.state.value.prefs
            pick(context, R.string.fork_shine, Shine.entries.map {
                val sample = sample(context, Finish.of(prefs), it)
                DialogRow(context.getString(it.label), picked = it == Shine.of(prefs), sample = sample)
            }) { which -> save(viewModel) { it.copy(shine = which) } }
        },
        look = SettingItem.RowLook(R.drawable.ic_fork_finish)
    )

    private fun pick(context: Context, title: Int, rows: List<DialogRow>, note: View? = null, onPick: (Int) -> Unit) {
        MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setRows(rows, onPick)
            .setView(note)
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // Glass takes the surface's colour, and its finish with it: say so while any is on.
    private fun glassNote(context: Context, prefs: LauncherPrefs): View? {
        val glass = listOf(
            GlassPrefs.folder(prefs), SearchBarPrefs.desktopBar(prefs).pane, SearchBarPrefs.drawerBar(prefs).pane
        ).any { it != null }
        if (!glass) return null
        return TextView(context).apply {
            setText(R.string.fork_finish_glass)
            setPadding(context.dp(NOTE_SIDE_DP), context.dp(NOTE_TOP_DP), context.dp(NOTE_SIDE_DP), 0)
        }
    }

    private fun save(viewModel: LauncherViewModel, change: (ForkExtras) -> ForkExtras) {
        viewModel.set(Pref.forkExtras, change(ForkExtras.of(viewModel.state.value.prefs)).encode())
    }

    // A swatch of the finish on the accent colour.
    private fun sample(context: Context, finish: Finish, shine: Shine) = FinishShape().apply {
        cornerRadius = context.dp(CORNER_DP).toFloat()
        setColor(MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimary, Color.GRAY))
        own = finish
        ownShine = shine
    }
}
