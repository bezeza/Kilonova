package com.supernova.launcher.fork.folders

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
import kotlinx.coroutines.delay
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

    // The drop is written and the home screen shows the folder's icon within this, or the finger is left alone.
    // The hand-off itself waits only for the finger: while it is down, a slow phone still gets there.
    private const val WAIT_MS = 4000L

    // How often the home screen is looked at for the folder's icon after the drop is written.
    private const val LOOK_MS = 16L

    private class Waiting(val itemId: String)
    private var waiting: Waiting? = null

    // The card being opened is for such a drop: it appears at the folder at once, with no reveal out of the icon,
    // so nothing flies under the finger. LauncherActivity.showFolderPopup reads it.
    var opening = false
        private set

    // The drag rested on an icon's middle: drop it there and open the folder it is in once the home screen shows
    // it. open: LauncherActivity's own folder card, at the folder's icon.
    fun rest(
        owner: LifecycleOwner,
        drag: LiveDragController,
        viewModel: LauncherViewModel,
        open: (anchor: View, folder: LauncherItem) -> Unit
    ) {
        drag.dropIntoFolderNow { itemId, _ ->
            val ticket = Waiting(itemId)
            waiting = ticket
            owner.lifecycleScope.launch {
                val found = withTimeoutOrNull(WAIT_MS) {
                    val folder = folderOf(viewModel, itemId)
                    // A category's tile opens its own screen, with no card to go on in.
                    if (folder.isCategoryTile) null else iconOf(drag, folder.id)?.let { it to folder }
                }
                // Gone with the finger, or no icon in time: the finger is left alone.
                val goes = found?.takeIf { waiting === ticket && drag.holdingForFolder }
                if (goes == null) {
                    if (waiting === ticket) waiting = null
                } else {
                    opening = true
                    try {
                        open(goes.first, goes.second)
                    } finally {
                        opening = false
                    }
                }
            }
        }
    }

    // The folder the dropped item is in, once the model says so.
    private suspend fun folderOf(viewModel: LauncherViewModel, itemId: String): LauncherItem =
        viewModel.state.map { state ->
            val items = state.model.items
            items.firstOrNull { it.id == itemId }?.folderId?.let { id -> items.firstOrNull { it.id == id } }
        }.filterNotNull().first()

    // The folder's icon as the home screen shows it, laid out: the card comes out of it, and the model is written a
    // beat before the rebind. Null once the finger has gone.
    private suspend fun iconOf(drag: LiveDragController, folderId: String): View? {
        var icon: View? = null
        while (icon == null && drag.holdingForFolder) {
            drag.forEachWorkspaceIcon { _, view ->
                if (view.getTag(R.id.tag_item_id) == folderId && view.isLaidOut) icon = view
            }
            if (icon == null) delay(LOOK_MS)
        }
        return icon
    }

    // A folder's card is up. When it was opened for such a drop, the finger goes on in it with that icon.
    fun shown(drag: LiveDragController, popup: PopupWindow?, reorder: FolderReorderDrag?) {
        val ticket = waiting ?: return
        waiting = null
        if (popup != null && reorder != null && drag.holdingForFolder) {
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

    // Wires the rest to WorkspaceDrops: open is LauncherActivity's own folder card, at the folder's icon.
    fun attach(
        owner: LifecycleOwner,
        drops: WorkspaceDrops,
        drag: LiveDragController,
        viewModel: LauncherViewModel,
        open: (anchor: View, folder: LauncherItem) -> Unit
    ) {
        drops.onFolderRest = { rest(owner, drag, viewModel, open) }
    }
}
