package com.supernova.launcher.fork.tabs

import android.content.Context
import android.text.InputFilter
import android.text.InputType
import android.widget.EditText
import android.widget.FrameLayout
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SupernovaPopupMenu
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsSection

// The App drawer page's two fork rows about tabs. Shown while there are tabs and
// the bar is on, as the rows around them.
object DrawerTabRows {

    private const val PADDING_DP = 24

    private fun options(prefs: LauncherPrefs) = DrawerTabOptions.decode(prefs.drawerTabOptions)

    private fun save(viewModel: LauncherViewModel, change: (DrawerTabOptions) -> DrawerTabOptions) {
        val next = change(options(viewModel.state.value.prefs))
        viewModel.set(Pref.drawerTabOptions, DrawerTabOptions.encode(next))
    }

    private fun shown(viewModel: LauncherViewModel, prefs: LauncherPrefs) = prefs.drawerTabBar != DrawerTabBar.NONE &&
        (viewModel.drawerTabGroups().isNotEmpty() || viewModel.hasWorkApps())

    // Puts the rows after the Tab alignment row; other pages come back as they were.
    fun addTo(section: SettingsSection, context: Context, viewModel: LauncherViewModel): SettingsSection {
        val at = section.items.indexOfFirst { it is SettingItem.Row && it.title == R.string.drawer_tab_align }
        if (at < 0) return section
        val items = section.items.map { item ->
            val isDefaultTab = item is SettingItem.Row && item.title == R.string.drawer_default_tab
            if (isDefaultTab) defaultTab(context, viewModel) else item
        }.toMutableList()
        items.addAll(at + 1, listOf(allName(context, viewModel), textSize(context, viewModel)))
        val colours = listOf(TabColourRow.bubble(context, viewModel), TabColourRow.background(context, viewModel))
        items.addAll(at + 1 + 2, colours)
        return SettingsSection(section.title, items)
    }

    // The page's own Default tab row, naming the All tab as the drawer does.
    private fun defaultTab(context: Context, viewModel: LauncherViewModel): SettingItem {
        fun nameOf(id: String, prefs: LauncherPrefs): String =
            viewModel.drawerTabGroups().firstOrNull { it.id == id }?.name ?: DrawerTabLabels.all(context, prefs)
        return SettingItem.Row(
            R.string.drawer_default_tab,
            subtitle = { nameOf(it.drawerDefaultTab, it) },
            onClick = {
                val prefs = viewModel.state.value.prefs
                val ids = listOf("") + viewModel.drawerTabGroups().map { it.id }
                MaterialAlertDialogBuilder(context)
                    .setTitle(R.string.drawer_default_tab)
                    .setSingleChoiceItems(
                        ids.map { nameOf(it, prefs) }.toTypedArray(),
                        ids.indexOf(prefs.drawerDefaultTab).coerceAtLeast(0)
                    ) { dialog, which ->
                        dialog.dismiss()
                        viewModel.set(Pref.drawerDefaultTab, ids[which])
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            },
            visibleIf = { viewModel.drawerTabGroups().isNotEmpty() }
        )
    }

    // "Rename" in the menu a held All tab opens: where one looks for it.
    fun addRename(menu: SupernovaPopupMenu, context: Context, viewModel: LauncherViewModel) {
        menu.addRow(context.getString(R.string.fork_rename_tab), R.drawable.ic_menu_edit) {
            rename(context, viewModel)
        }
    }

    fun rename(context: Context, viewModel: LauncherViewModel) {
        askName(context, options(viewModel.state.value.prefs).allName) { name ->
            save(viewModel) { it.copy(allName = DrawerTabOptions.cleanName(name)) }
        }
    }

    private fun allName(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Row(
        R.string.fork_all_tab_name,
        subtitle = { DrawerTabLabels.all(context, it) },
        onClick = {
            askName(context, options(viewModel.state.value.prefs).allName) { name ->
                save(viewModel) { it.copy(allName = DrawerTabOptions.cleanName(name)) }
            }
        },
        visibleIf = { shown(viewModel, it) && !it.drawerHideAllTab }
    )

    private fun textSize(context: Context, viewModel: LauncherViewModel): SettingItem {
        fun sizeName(size: Int): String =
            if (size == 0) context.getString(R.string.option_default) else size.toString()
        return SettingItem.Row(
            R.string.fork_tab_text_size,
            subtitle = { sizeName(options(it).textSize) },
            onClick = {
                val sizes = DrawerTabOptions.SIZE_CHOICES
                MaterialAlertDialogBuilder(context)
                    .setTitle(R.string.fork_tab_text_size)
                    .setSingleChoiceItems(
                        sizes.map { sizeName(it) }.toTypedArray(),
                        sizes.indexOf(options(viewModel.state.value.prefs).textSize)
                    ) { dialog, which ->
                        dialog.dismiss()
                        save(viewModel) { it.copy(textSize = sizes[which]) }
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            },
            visibleIf = { shown(viewModel, it) }
        )
    }

    // An empty name brings back the translated "All".
    private fun askName(context: Context, current: String, onName: (String) -> Unit) {
        val input = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            filters = arrayOf(InputFilter.LengthFilter(DrawerTabOptions.NAME_MAX))
            hint = context.getString(R.string.drawer_all)
            setText(current)
            setSelection(text.length)
        }
        val padding = (PADDING_DP * context.resources.displayMetrics.density).toInt()
        val frame = FrameLayout(context).apply {
            setPadding(padding, 0, padding, 0)
            addView(input)
        }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.fork_all_tab_name)
            .setView(frame)
            .setPositiveButton(R.string.save) { _, _ -> onName(input.text.toString()) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
