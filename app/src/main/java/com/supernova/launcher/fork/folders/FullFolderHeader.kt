package com.supernova.launcher.fork.folders

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import com.supernova.launcher.R
import com.supernova.launcher.databinding.PopupFolderBinding
import com.supernova.launcher.fork.categories.CategoryTint

// The top of a category opened full from its home tile, as the Categories page has it ([CategoryHeader]): a back
// arrow, the name large and bold in the middle, then "+" and "⋮", each on a soft disc so it shows on any wallpaper.
// The folder card's own title row takes the two extra buttons; [detach] takes them away for the next folder.
internal object FullFolderHeader {

    private const val BUTTON_DP = 48f
    private const val DISC_INSET_DP = 6f
    private const val DISC_ALPHA = 0x40
    private const val RGB_MASK = 0xFFFFFF
    private const val ALPHA_SHIFT = 24
    private const val RIPPLE = 0x33808080
    private const val SHADOW_RADIUS = 5f
    private const val SHADOW_DY = 1f
    private val ADDED = R.id.fork_full_folder_header
    private val EDIT_KEPT = R.id.fork_full_folder_edit_kept

    // [onAdd] null: no "+" (a category of nothing to add to).
    fun attach(binding: PopupFolderBinding, onAdd: (() -> Unit)?) {
        detach(binding)
        val row = binding.folderTitle.parent as LinearLayout
        val context = row.context
        val density = context.resources.displayMetrics.density
        val size = (BUTTON_DP * density).toInt()
        val back = button(row, R.drawable.ic_back, context.getString(R.string.back)) {
            binding.folderScrim.performClick()
        }
        row.addView(back, 0, LinearLayout.LayoutParams(size, size))
        val right = if (onAdd != null) 2 else 1
        // Room on the left as wide as the right's extra button, so the name stands in the middle.
        if (right == 2) row.addView(spacer(row), 1, LinearLayout.LayoutParams(size, size))
        if (onAdd != null) {
            val add = button(row, R.drawable.ic_fork_add, context.getString(R.string.fork_add_apps)) {
                binding.folderScrim.performClick()
                onAdd()
            }
            row.addView(add, row.indexOfChild(binding.folderEditButton), LinearLayout.LayoutParams(size, size))
        }
        val edit = binding.folderEditButton
        // The menu button's own look, as the layout made it, for [detach]: a one-item box, as its background may
        // be null.
        edit.setTag(EDIT_KEPT, arrayOf(edit.background, edit.layoutParams, edit.scaleType))
        binding.folderEditButton.layoutParams = LinearLayout.LayoutParams(size, size)
        binding.folderEditButton.scaleType = android.widget.ImageView.ScaleType.CENTER
        binding.folderEditButton.background = disc(row, FullFolder.tone.text)
        binding.folderTitle.apply {
            setTypeface(Typeface.create(typeface, Typeface.BOLD))
            setShadowLayer(
                SHADOW_RADIUS * density, 0f, SHADOW_DY * density, CategoryTint.shadowColor(FullFolder.tone.text)
            )
        }
    }

    // What [attach] added goes; the menu button and the title are put back as the layout has them.
    fun detach(binding: PopupFolderBinding) {
        val row = binding.folderTitle.parent as LinearLayout
        val added = (0 until row.childCount).map(row::getChildAt).filter { it.getTag(ADDED) == true }
        if (added.isEmpty()) return
        added.forEach(row::removeView)
        val edit = binding.folderEditButton
        (edit.getTag(EDIT_KEPT) as? Array<*>)?.let { kept ->
            edit.background = kept[0] as? Drawable
            (kept[1] as? android.view.ViewGroup.LayoutParams)?.let { edit.layoutParams = it }
            (kept[2] as? android.widget.ImageView.ScaleType)?.let { edit.scaleType = it }
        }
        edit.setTag(EDIT_KEPT, null)
        binding.folderTitle.setTypeface(Typeface.DEFAULT)
    }

    private fun button(row: View, icon: Int, description: String, onClick: () -> Unit) =
        ImageButton(row.context).apply {
            setTag(ADDED, true)
            setImageResource(icon)
            imageTintList = ColorStateList.valueOf(FullFolder.tone.text)
            background = disc(row, FullFolder.tone.text)
            contentDescription = description
            setOnClickListener { onClick() }
        }

    private fun spacer(row: View) = View(row.context).apply {
        setTag(ADDED, true)
        visibility = View.INVISIBLE
    }

    private fun disc(row: View, color: Int): Drawable {
        val shade = (CategoryTint.shadowColor(color) and RGB_MASK) or (DISC_ALPHA shl ALPHA_SHIFT)
        val oval = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(shade)
        }
        val inset = (DISC_INSET_DP * row.resources.displayMetrics.density).toInt()
        return RippleDrawable(ColorStateList.valueOf(RIPPLE), InsetDrawable(oval, inset), null)
    }
}
