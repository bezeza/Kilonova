package com.supernova.launcher.fork.folders

import android.os.SystemClock
import android.view.View
import android.widget.PopupWindow
import androidx.core.view.doOnPreDraw
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.fork.categories.isCategoryTile
import com.supernova.launcher.ui.DragPayload
import com.supernova.launcher.ui.FolderMemberAdapter
import com.supernova.launcher.ui.FolderReorderDrag
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.LiveDragController
import com.supernova.launcher.ui.WorkspaceDrops
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

// An icon from the home screen held for a moment on another icon's middle, as Nova Launcher does it: the drop a
// lift there would make happens at once (a new folder, or the folder it lands on takes it), that folder opens, and
// the icon goes on under the still-held finger inside it, to be put in its place there or taken back out past the
// card's edge. WorkspaceDrops starts it, LiveDragController.dropIntoFolderNow and continueInFolder hand the finger
// over, LauncherActivity.showFolderPopup reports the card (shown). Each step is a marked Fork call.
object DropFolderOpen {

    // How long the icon rests on the other's middle. Longer than the reorder preview's pause, so a drag that only
    // passes over an icon doesn't open folders along the way.
    const val REST_MS = 650L

    // The drop is written, the home screen rebinds and the card opens within this, or the finger is left alone.
    private const val WAIT_MS = 1500L

    private class Waiting(val itemId: String, val until: Long)
    private var waiting: Waiting? = null

    // The drag rested on an icon's middle: drop it there and open the folder it is in once that is written. open:
    // LauncherActivity's own folder card, at the folder's icon (or the pages, while that icon isn't bound yet).
    fun rest(
        owner: LifecycleOwner,
        drag: LiveDragController,
        viewModel: LauncherViewModel,
        open: (anchor: View?, folder: LauncherItem) -> Unit
    ) {
        drag.dropIntoFolderNow { itemId, _ ->
            val ticket = Waiting(itemId, SystemClock.uptimeMillis() + WAIT_MS)
            waiting = ticket
            owner.lifecycleScope.launch {
                val folder = withTimeoutOrNull(WAIT_MS) {
                    viewModel.state.map { state ->
                        val items = state.model.items
                        items.firstOrNull { it.id == itemId }?.folderId?.let { id -> items.firstOrNull { it.id == id } }
                    }.filterNotNull().first()
                }
                if (waiting !== ticket) return@launch
                // A category's tile opens its own screen, with no card to go on in.
                if (folder == null || folder.isCategoryTile) {
                    waiting = null
                    return@launch
                }
                var anchor: View? = null
                drag.forEachWorkspaceIcon { _, view -> if (view.getTag(R.id.tag_item_id) == folder.id) anchor = view }
                open(anchor, folder)
            }
        }
    }

    // A folder's card is up. When it was opened for such a drop, the finger goes on in it with that icon.
    fun shown(drag: LiveDragController, popup: PopupWindow?, reorder: FolderReorderDrag?) {
        val ticket = waiting ?: return
        waiting = null
        if (popup != null && reorder != null && SystemClock.uptimeMillis() <= ticket.until) {
            goOn(drag, popup, reorder, ticket.itemId)
        }
    }

    private fun goOn(drag: LiveDragController, popup: PopupWindow, reorder: FolderReorderDrag, itemId: String) {
        val grid = popup.contentView?.findViewById<RecyclerView>(R.id.folderGrid)
        val index = (grid?.adapter as? FolderMemberAdapter)?.members?.indexOfFirst { it.id == itemId } ?: -1
        if (grid == null || index < 0) return
        fun take(): Boolean = grid.findViewHolderForAdapterPosition(index)?.itemView?.let { tile ->
            reorder.heldOver = true
            drag.continueInFolder(reorder, tile, DragPayload.ExistingItem(itemId), popup)
            reorder.heldOver = false
            true
        } ?: false
        grid.doOnPreDraw {
            if (!take()) {
                // Past the card's first rows: brought into view, then taken.
                grid.scrollToPosition(index)
                grid.post { take() }
            }
        }
    }

    // Wires the rest to WorkspaceDrops: open is LauncherActivity's own folder card, at the folder's icon, or at the
    // pages while that icon isn't bound yet.
    @Suppress("LongParameterList") // What it needs of LauncherActivity, each part used once.
    fun attach(
        owner: LifecycleOwner,
        drops: WorkspaceDrops,
        drag: LiveDragController,
        viewModel: LauncherViewModel,
        pages: View,
        open: (anchor: View, folder: LauncherItem) -> Unit
    ) {
        drops.onFolderRest = { rest(owner, drag, viewModel) { anchor, folder -> open(anchor ?: pages, folder) } }
    }
}
