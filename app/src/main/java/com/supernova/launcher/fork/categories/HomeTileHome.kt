package com.supernova.launcher.fork.categories

import com.supernova.launcher.fork.menus.setRows
import com.supernova.launcher.fork.menus.DialogRow
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.fork.tabs.ColourKind
import com.supernova.launcher.fork.tabs.ColourPicker
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.fork.frequent.FrequentTile
import com.supernova.launcher.ui.DesktopLock
import com.supernova.launcher.ui.GroupChecklist
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SupernovaPopupMenu
import com.supernova.launcher.ui.settings.groups.NewGroupSheet
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemeEngine

// What the home screen itself offers for category tiles: the size in a tile's menu, and adding one while the home
// screen is edited (a long press on an empty place).
internal object HomeTileHome {

    private const val CHIP_DP = 150
    private const val SIDE_DP = 16
    private const val GAP_DP = 8
    private const val ICON_DP = 40
    private const val SHADOW_RADIUS = 6f
    private const val SHADOW_COLOR = 0x80000000.toInt()
    private const val CHIPS = 3
    private const val SPARE = 0.97f // room left for rounding of the scaled text

    // The sizes and layouts at the top of a tile's menu, as the drawer's tile menu has them.
    fun addSizes(menu: SupernovaPopupMenu, tile: View, viewModel: LauncherViewModel, item: LauncherItem) {
        val context = tile.context
        HomeTileCorner.offer(menu, tile, viewModel, item)
        val prefs = viewModel.state.value.prefs
        val popup = Styles.resolve(context, prefs).of(SurfaceId.POPUP)
        val look = TileLook(
            textColor = popup.text,
            menuSurface = popup.surface,
            menuText = popup.text,
            accent = ThemeEngine.accentColor(context, prefs.accentColor)
        )
        val room = HomeTiles.sizesOn(prefs.gridCols, prefs.gridRows)
        val options = HomeTiles.optionsOf(item)
        val preset = HomeTiles.presetOf(item)
        fun resize(span: Pair<Int, Int>) {
            if (!viewModel.setCategoryTileSize(item.id, span)) {
                Toast.makeText(context, R.string.no_room_on_page, Toast.LENGTH_SHORT).show()
            }
        }
        val panel = TileMenu(context, look).choices(
            current = preset,
            sizes = TileChoices.sizes(context).filter { it.size in room },
            layouts = TileChoices.layouts(context, options) { viewModel.setCategoryTileLarge(item.id, it) },
            onSize = { size -> CellFlow.footprint(size).let { resize(it.w to it.h) } },
            onPicked = menu::dismiss,
            own = "${item.spanX}×${item.spanY}".takeIf { preset == null }
        )
        menu.addPanel(panel)
        val whole = prefs.gridCols to prefs.gridRows
        if (item.spanX to item.spanY != whole) {
            menu.addRow(context.getString(R.string.fork_tile_fill), R.drawable.ic_fork_size_large) { resize(whole) }
        }
    }

    // Under the sizes, the same things to do with the category as its tile's menu in Categories has: its name and
    // apps, its settings, or for Frequent the apps taken off it back. "Add to home screen" and "Arrange tiles" are
    // about the Categories page, so they stay there; "Remove" follows (LauncherActivity). "Name and apps" opens the
    // category's page in Settings (GroupPage).
    fun addActions(
        menu: SupernovaPopupMenu,
        tile: View,
        viewModel: LauncherViewModel,
        item: LauncherItem
    ) {
        val context = tile.context
        if (FrequentTile.isFrequent(item.categoryId)) {
            menu.addRow(context.getString(R.string.fork_frequent_reset), R.drawable.ic_menu_show) {
                MaterialAlertDialogBuilder(context)
                    .setTitle(R.string.fork_frequent_reset)
                    .setMessage(R.string.fork_frequent_reset_message)
                    .setPositiveButton(R.string.fork_frequent_reset_ok) { _, _ ->
                        DrawerCategoryEdits(context, viewModel).resetFrequentExcluded()
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
            return
        }
        val group = viewModel.drawerGroups().firstOrNull { it.id == item.categoryId } ?: return
        menu.addRow(context.getString(R.string.fork_folder_menu), R.drawable.ic_menu_move_to_folder) {
            GroupPage.open(context, group.id)
        }
        menu.addRow(context.getString(R.string.fork_tile_colour), R.drawable.ic_style_theme) {
            pickColour(context, viewModel, group)
        }
        menu.addRow(context.getString(R.string.fork_menu_options), R.drawable.ic_menu_edit) {
            options(tile, viewModel, group)
        }
    }

    private fun pickColour(context: Context, viewModel: LauncherViewModel, group: DrawerGroup) {
        val stored = CategoryOptionsStore.decode(viewModel.state.value.prefs.categoriesOptions)[group.id]
        val now = TileTint.code(stored?.tint ?: TileTint.NONE)
        val title = context.getString(R.string.fork_tile_tint, group.name)
        ColourPicker.show(context, title, now, ColourKind.TILE) { tint ->
            DrawerCategoryEdits(context, viewModel).changeCategoryOptions(group.id) { it.copy(tint = tint) }
        }
    }

    // The category's own settings, as Categories shows them.
    private fun options(
        tile: View,
        viewModel: LauncherViewModel,
        group: DrawerGroup
    ) {
        val edits = DrawerCategoryEdits(tile.context, viewModel)
        fun change(edit: (CategoryOptions) -> CategoryOptions) = edits.changeCategoryOptions(group.id, edit)
        val handlers = OptionsHandlers(
            onSort = { sort -> change { it.copy(sort = sort) } },
            onSize = { size -> change { it.copy(size = size) } },
            onLarge = { count -> change { it.copy(large = count) } },
            onHide = { change { it.copy(hidden = true) } },
            onFolderMenu = { GroupPage.open(tile.context, group.id) },
            onTint = { tint -> change { it.copy(tint = tint) } }
        )
        val stored = CategoryOptionsStore.decode(viewModel.state.value.prefs.categoriesOptions)
        CategoryOptionsDialog.show(tile.context, group.name, stored[group.id] ?: CategoryOptions(), handlers)
    }

    // A "Category" button beside Wallpapers and Settings. [leave] ends the editing before the choice is shown.
    fun addEditChip(context: Context, chips: ViewGroup, viewModel: LauncherViewModel, leave: () -> Unit) {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val chip = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(GAP_DP), dp(GAP_DP), dp(GAP_DP), dp(GAP_DP))
        }
        chip.addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_fork_add)
            imageTintList = ColorStateList.valueOf(Color.WHITE)
        }, LinearLayout.LayoutParams(dp(ICON_DP), dp(ICON_DP)))
        chip.addView(TextView(context).apply {
            setText(R.string.fork_edit_chip_category)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, context.resources.getDimension(R.dimen.text_body))
            setShadowLayer(SHADOW_RADIUS, 0f, 0f, SHADOW_COLOR)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.resources.getDimensionPixelSize(R.dimen.space_sm) })
        chip.setOnClickListener {
            if (!DesktopLock.refused(context, viewModel)) {
                leave()
                pick(context, viewModel)
            }
        }
        chips.addView(chip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT))
        shareWidth(context, chips, dp(CHIP_DP), dp(SIDE_DP), dp(GAP_DP))
    }

    // Three buttons where two stood: each as wide as the screen allows.
    private fun shareWidth(context: Context, chips: ViewGroup, most: Int, side: Int, gap: Int) {
        val room = context.resources.displayMetrics.widthPixels - 2 * side - (CHIPS - 1) * gap
        val width = minOf(most, room / CHIPS)
        for (index in 0 until chips.childCount) {
            val child: View = chips.getChildAt(index)
            val params = child.layoutParams as LinearLayout.LayoutParams
            params.width = width
            params.marginStart = if (index == 0) 0 else gap
            child.layoutParams = params
        }
        // One smaller size for all three when the longest word would break in two.
        val buttons = (0 until chips.childCount).mapNotNull { chips.getChildAt(it) as? ViewGroup }
        val labels = buttons.mapNotNull { it.getChildAt(1) as? TextView }
        val widest = labels.maxOfOrNull { it.paint.measureText(it.text.toString()) } ?: return
        val inside = width - buttons.maxOf { it.paddingLeft + it.paddingRight }
        if (widest > inside) {
            labels.forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_PX, it.textSize * inside * SPARE / widest) }
        }
    }

    private fun pick(context: Context, viewModel: LauncherViewModel) {
        // Frequent first, while it is on: it is no folder, so it is made up here as the drawer does.
        val frequent = DrawerGroup(context.getString(R.string.fork_frequent_name), emptySet(), id = FrequentTile.ID)
            .takeIf { viewModel.state.value.prefs.frequentEnabled }
        val groups = listOfNotNull(frequent) + viewModel.drawerFolderGroups()
        val rows = listOf(DialogRow(context.getString(R.string.fork_new_category_button), R.drawable.ic_menu_add)) +
            groups.map { DialogRow(it.name, R.drawable.ic_folder) }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.fork_pick_category)
            .setRows(rows) { which ->
                if (which == 0) newCategory(context, viewModel) else place(context, viewModel, groups[which - 1])
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun place(context: Context, viewModel: LauncherViewModel, group: DrawerGroup) {
        if (!viewModel.addCategoryTile(group)) {
            Toast.makeText(context, R.string.no_room_on_page, Toast.LENGTH_SHORT).show()
        }
    }

    // As "New category" in the drawer does: a standard one, filled at once, or one of the user's own; then its tile.
    private fun newCategory(context: Context, viewModel: LauncherViewModel) {
        viewModel.readyCategories { offers ->
            if (offers.isEmpty()) {
                ownCategory(context, viewModel)
            } else {
                ReadyCategories.choose(context, offers, { ownCategory(context, viewModel) }) { offer ->
                    viewModel.createReadyCategory(offer) { id ->
                        place(context, viewModel, DrawerGroup(offer.name, offer.members, id = id))
                    }
                }
            }
        }
    }

    // The name, then the apps; nothing ticked, nothing made.
    private fun ownCategory(context: Context, viewModel: LauncherViewModel) {
        NewGroupSheet.show(context, viewModel, DrawerGroupType.FOLDER) { created ->
            GroupChecklist(context, viewModel, ItemIcons(context, viewModel))
                .show(created, viewModel.visibleApps()) { saved ->
                    if (saved) {
                        val stored = viewModel.drawerGroups().firstOrNull { it.id == created.id }
                        place(context, viewModel, stored ?: created)
                    } else {
                        viewModel.removeGroup(created)
                    }
                }
        }
    }
}
