package com.supernova.launcher.fork.categories

import android.app.Application
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.LauncherViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// What the Categories feature does to the stored data, moved out of LauncherViewModel (the original author's file)
// so his releases merge into it without conflicts. The view model keeps one-line entry points that call these.
@Suppress("TooManyFunctions")
internal class CategoryActions(private val vm: LauncherViewModel) {
    // Fork: a category's tile given another size; false when its page has no room for that.
    fun setTileSize(itemId: String, span: Pair<Int, Int>): Boolean {
        val prefs = vm.state.value.prefs
        fun resized(model: com.supernova.launcher.data.LauncherModel) = com.supernova.launcher.fork.categories
            .HomeTiles.resizedTo(model, itemId, span, prefs.gridCols, prefs.gridRows)
        val shown = com.supernova.launcher.data.WorkspaceGeometry
            .fitted(vm.state.value.model, prefs.gridCols, prefs.gridRows)
        if (resized(shown) == null) return false
        vm.persist { vm.repository.forkEdit(prefs.gridCols, prefs.gridRows) { resized(it) ?: it } }
        return true
    }

    // Fork: how many large icons a category's tile has.
    fun setTileLarge(itemId: String, large: Int) {
        val prefs = vm.state.value.prefs
        vm.persist {
            vm.repository.forkEdit(prefs.gridCols, prefs.gridRows) { model ->
                model.copy(items = model.items.map { if (it.id == itemId) it.copy(tileLarge = large) else it })
            }
        }
    }

    // Fork: a drawer category's tile put on the home screen (fork/categories/HomeTiles); false when there is no room.
    fun addTile(group: DrawerGroup): Boolean {
        val prefs = vm.state.value.prefs
        val page = vm.state.value.currentPage
        val tiles = com.supernova.launcher.fork.categories.HomeTiles
        val id = java.util.UUID.randomUUID().toString()
        val tile = tiles.tile(id, group.id, group.name, prefs.categoriesOptions)
        fun added(model: com.supernova.launcher.data.LauncherModel) =
            tiles.added(model, tile, prefs.gridCols, prefs.gridRows, page)
        val shown = com.supernova.launcher.data.WorkspaceGeometry
            .fitted(vm.state.value.model, prefs.gridCols, prefs.gridRows)
        if (added(shown) == null) return false
        vm.persist { vm.repository.forkEdit(prefs.gridCols, prefs.gridRows) { added(it) ?: it } }
        return true
    }

    // Fork: an app's menu set the folders it sits in (fork/categories/CategoryMembership): ticked ones take it, the
    // others lose it, in one write.
    fun setAppFolders(app: LaunchableApp, folderIds: Set<String>) {
        val key = vm.hiddenKey(app)
        vm.viewModelScope.launch {
            vm.preferences.updateDrawerGroups { groups ->
                com.supernova.launcher.fork.categories.CategoryMembership.apply(groups, key, folderIds)
            }
        }
    }

    // Fork: the standard categories that could be made now (fork/categories/ReadyCategories).
    fun readyCategories(onReady: (List<com.supernova.launcher.fork.categories.ReadyCategory>) -> Unit) {
        vm.viewModelScope.launch {
            val offers = withContext(Dispatchers.Default) {
                val groups = vm.drawerGroups()
                val apps = vm.visibleApps()
                    .filterNot { it.privateSpace || vm.state.value.prefs.drawerWorkTab && it.work }
                val sorting = com.supernova.launcher.fork.categories.CategorySorting<LaunchableApp>(
                    categoryOf = {
                        com.supernova.launcher.data.AppCategories
                            .categoryOf(it.packageName, vm.catalog.appCategory(it.packageName))
                    },
                    keyOf = vm::hiddenKey,
                    nameOf = {
                        vm.getApplication<Application>()
                            .getString(com.supernova.launcher.ui.settings.EnumLabels.of(it))
                    }
                )
                com.supernova.launcher.fork.categories.ReadyCategories.offers(
                    apps = apps,
                    claimed = groups.filter { it.type == DrawerGroupType.FOLDER && !it.smart }
                        .flatMapTo(HashSet()) { it.members },
                    taken = groups.mapTo(HashSet()) { it.name },
                    sorting = sorting
                )
            }
            onReady(offers)
        }
    }

    // Fork: one of them made, with its apps; [onSaved] once it is stored, with its id.
    fun createReadyCategory(
        offer: com.supernova.launcher.fork.categories.ReadyCategory,
        onSaved: (String) -> Unit
    ) {
        val group = DrawerGroup(
            offer.name, offer.members, type = DrawerGroupType.FOLDER, keepInMain = false, id = DrawerGroup.newId()
        )
        vm.viewModelScope.launch {
            vm.preferences.saveDrawerGroup(group)
            onSaved(group.id)
        }
    }

    // Fork: the app into a group made for it from "Add to category…".
    fun joinNewGroup(app: LaunchableApp, groupId: String) {
        val key = vm.hiddenKey(app)
        vm.viewModelScope.launch {
            vm.preferences.updateDrawerGroups { groups ->
                com.supernova.launcher.fork.categories.CategoryMembership.joined(groups, groupId, key)
            }
        }
    }
}
