package com.supernova.launcher.fork.categories

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.supernova.launcher.LauncherActivity
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.ui.LauncherViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Which categories went and which came back between two lists of them. A category that is deleted takes its tiles
// off the home screen; they are kept, and an Undo of the delete puts them back. On the first list, as the launcher
// starts, the orphans go too: tiles naming a category that is not there. Plain, for tests.
internal class DeletedCategories<T> {

    private var known: Set<String>? = null
    private val kept = HashMap<String, List<T>>()

    // The ids gone since the last call. On the first one: those [referenced] by a tile that are not in [now].
    fun gone(now: Set<String>, referenced: Set<String>): Set<String> = (known ?: referenced) - now

    fun keep(id: String, tiles: List<T>) {
        if (tiles.isNotEmpty()) kept[id] = tiles
    }

    // The tiles of the categories that are back, once. Also records [now] for the next call.
    fun returned(now: Set<String>): List<T> {
        known = now
        return kept.keys.filter { it in now }.flatMap { kept.remove(it).orEmpty() }
    }
}

// Watches the categories for the life of one launcher screen, also while a settings screen is in front of it.
internal object HomeTileKeeper {

    fun watch(activity: LauncherActivity) {
        val viewModel = ViewModelProvider(activity)[LauncherViewModel::class.java]
        val categories = DeletedCategories<LauncherItem>()
        activity.lifecycleScope.launch {
            viewModel.state
                .filter { it.loaded }
                .map { state ->
                    val folders = state.prefs.drawerGroups.mapNotNull { DrawerGroup.decode(it)?.id }.toSet()
                    HomeTiles.live(folders, state.prefs.frequentEnabled)
                }
                .distinctUntilChanged()
                .collect { now ->
                    val items = viewModel.state.value.model.items
                    val gone = categories.gone(now, HomeTiles.categoriesOf(items))
                    gone.forEach { id -> categories.keep(id, HomeTiles.of(items, setOf(id))) }
                    HomeTiles.of(items, gone).forEach { viewModel.removeItem(it.id) }
                    val back = categories.returned(now)
                    if (back.isNotEmpty()) viewModel.restoreItems(back)
                }
        }
    }
}
