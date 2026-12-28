package com.supernova.launcher.fork.folders

import com.supernova.launcher.fork.categories.TileTint
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.doOnLayout
import com.supernova.launcher.databinding.PopupFolderBinding

// A category opened from its tile on the home screen, as the system launcher opens a folder: the tile grows into the
// whole screen over a blurred wallpaper, the name large and centred on top, the apps under it three or four to a row,
// as far down as the screen goes, scrolling past it. The home screen itself (the tile, its icons, the dock) fades
// out while it is open, so that only the wallpaper is behind: a phone that doesn't blur showed it all through the
// scrim, the tile's own icons under the opened ones.
// FolderPopup draws it; this holds what is different from its own Full screen mode. Its cards are reused, so what
// [apply] changes [restore] puts back for the next folder.
internal object FullFolder {

    // The most apps that stand three to a row; more stand four.
    private const val THREE_MAX = 9
    private const val THREE = 3
    private const val FOUR = 4
    private const val TITLE_SP = 26f
    private const val TITLE_LEAST_SP = 18f
    private const val TOP_DP = 72f
    private const val SIDE_DP = 16f
    private const val TITLE_BOTTOM_DP = 24f
    private const val BLUR_PERCENT = 60
    private const val MAX_SCALE = 1.8f
    private const val SIDES_DP = 48
    private val KEPT = com.supernova.launcher.R.id.fork_full_folder_kept

    private const val FADE_MS = 150L

    // Black over the wallpaper: 40 % where the phone blurs it, 70 % where it shows sharp.
    const val SCRIM_BLURRED = 0x66000000
    const val SCRIM_PLAIN = -0x4D000000

    fun columns(apps: Int): Int = if (apps <= THREE_MAX) THREE else FOUR

    // Set by the tile that opens it, from the settings: whether what is behind is blurred (where the phone blurs),
    // and what its "+" does (null: no "+").
    var blur = true
    var tone = OpenTone.DARK
    var tint = TileTint.NONE // The category's colour behind its apps
    var onAdd: (() -> Unit)? = null

    fun blurPercent(): Int = if (blur) BLUR_PERCENT else 0

    // The icons' scale that makes [columns] cells of [cellPx] each (at scale 1) fill the screen's width, less the
    // room FolderPopup keeps at the sides; never smaller than the folder's own, nor so big that one icon takes a row.
    fun iconScale(context: android.content.Context, current: Float, columns: Int, cellPx: Int): Float {
        if (columns <= 0 || cellPx <= 0) return current
        val metrics = context.resources.displayMetrics
        val room = metrics.widthPixels - SIDES_DP * metrics.density
        return maxOf(current, minOf(MAX_SCALE, room / (columns * cellPx)))
    }

    // The card fills the window with nothing of its own behind the apps: the scrim and the blur are the backdrop.
    fun layoutParams(): FrameLayout.LayoutParams = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
        Gravity.CENTER
    )

    fun apply(binding: PopupFolderBinding, anchor: View) {
        hideBehind(anchor, binding.root)
        // The grid takes what the card leaves it, down to the screen's foot, and scrolls there.
        binding.folderGrid.maxHeight = com.supernova.launcher.ui.BoundedRecyclerView.NO_CAP
        val card = binding.folderCard
        val density = card.resources.displayMetrics.density
        if (card.getTag(KEPT) == null) {
            card.setTag(KEPT, Kept(card.background, card.elevation, card.paddingLeft, card.paddingTop))
        }
        card.background = null
        card.elevation = 0f
        card.gravity = Gravity.CENTER_HORIZONTAL
        val side = (SIDE_DP * density).toInt()
        card.setPadding(side, (TOP_DP * density).toInt(), side, side)
        val row = titleRow(binding)
        if (card.indexOfChild(row) != 0) {
            card.removeView(row)
            card.addView(row, 0)
        }
        (row.layoutParams as? LinearLayout.LayoutParams)?.bottomMargin = (TITLE_BOTTOM_DP * density).toInt()
        binding.folderTitle.apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, TITLE_SP)
            setTextColor(tone.text)
        }
        binding.folderEditButton.imageTintList = android.content.res.ColorStateList.valueOf(tone.text)
        FullFolderHeader.attach(binding, onAdd)
        onAdd = null
        binding.folderTitle.doOnLayout { FolderTitleRoom.shrink(binding.folderTitle, TITLE_LEAST_SP) }
    }

    // A folder opened the usual way after a full one: its card as the layout has it.
    fun restore(binding: PopupFolderBinding) {
        val card = binding.folderCard
        FullFolderHeader.detach(binding)
        val kept = card.getTag(KEPT) as? Kept ?: return
        card.setTag(KEPT, null)
        card.background = kept.background
        card.elevation = kept.elevation
        card.setPadding(kept.side, kept.top, kept.side, kept.top)
        card.setOnClickListener(null)
        binding.folderScrim.background = null
        card.gravity = Gravity.NO_GRAVITY
        val row = titleRow(binding)
        if (card.indexOfChild(row) != card.childCount - 1) {
            card.removeView(row)
            card.addView(row)
        }
        (row.layoutParams as? LinearLayout.LayoutParams)?.bottomMargin = 0
        binding.folderTitle.apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(com.supernova.launcher.R.dimen.text_body))
            setShadowLayer(0f, 0f, 0f, 0)
        }
    }

    // The screen the tile is on fades out once the card shows, and back when the card's window goes, however it goes.
    private fun hideBehind(anchor: View, cardRoot: View) {
        val behind = anchor.rootView.findViewById<View>(android.R.id.content) ?: return
        cardRoot.addOnAttachStateChangeListener(
            object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(view: View) {
                    behind.animate().alpha(0f).setDuration(FADE_MS).start()
                }

                override fun onViewDetachedFromWindow(view: View) {
                    view.removeOnAttachStateChangeListener(this)
                    behind.animate().alpha(1f).setDuration(FADE_MS).start()
                }
            }
        )
    }

    private fun titleRow(binding: PopupFolderBinding): View = binding.folderTitle.parent as View

    private class Kept(
        val background: android.graphics.drawable.Drawable?,
        val elevation: Float,
        val side: Int,
        val top: Int
    )
}
