package com.supernova.launcher.fork.categories

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import com.supernova.launcher.R

// The top of a category's screen: a back arrow, the category's name large in the middle (with its icon when that is
// switched on), as the phone's own folders have it, then "+" and the menu's "⋮". While choosing large icons, the two
// buttons are away and a bar under the header says what to do ([PickBar]).
internal class CategoryHeader(context: Context) : LinearLayout(context) {

    var onBack: () -> Unit = {}
    var onMore: (View) -> Unit = {}
    var onAdd: () -> Unit = {}

    private val density = context.resources.displayMetrics.density
    private var name = ""
    private var textColor = 0
    private var showIcon = false

    private val backButton = button(R.drawable.ic_back, context.getString(R.string.back)) { onBack() }
    // Its click is set below: the menu wants the button itself.
    private val moreButton = button(R.drawable.ic_more_vert, context.getString(R.string.fork_category_menu)) {}

    private val addButton = button(R.drawable.ic_fork_add, context.getString(R.string.fork_add_apps)) { onAdd() }

    private val title = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, TITLE_SP)
        setTypeface(typeface, Typeface.BOLD)
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
        gravity = Gravity.CENTER
    }

    // Room on each side as wide as the buttons the other side has more, so the name stands in the middle.
    private val balance = View(context)
    private val tail = View(context)

    // False for a category whose "⋮" would have nothing to offer.
    var hasMenu = true

    init {
        moreButton.setOnClickListener { onMore(it) }
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val side = dp(SIDE_DP)
        setPadding(side, dp(TOP_DP), side, dp(BOTTOM_DP))
        val size = dp(BUTTON_DP)
        addView(backButton, LayoutParams(size, size))
        addView(balance, LayoutParams(size, size))
        addView(title, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(TITLE_GAP_DP)
            marginEnd = dp(TITLE_GAP_DP)
        })
        addView(addButton, LayoutParams(size, size))
        addView(moreButton, LayoutParams(size, size))
        addView(tail, LayoutParams(size, size))
    }

    fun show(name: String) {
        this.name = name
        addButton.visibility = if (virtual) GONE else VISIBLE
        moreButton.visibility = if (hasMenu) VISIBLE else GONE
        // The back arrow stands alone on the left; the right has "+" and "⋮", either or neither.
        val right = (if (virtual) 0 else 1) + (if (hasMenu) 1 else 0)
        balance.visibility = if (right == 2) INVISIBLE else GONE
        tail.visibility = if (right == 0) INVISIBLE else GONE
        render()
    }

    // A category that is no folder (the Frequent one): no "+", and a menu with the columns only.
    var virtual = false

    // While choosing the name stays and the two buttons are away: what to do is said by the bar under the header.
    fun setPicking(picking: Boolean) {
        moreButton.visibility = if (picking) INVISIBLE else if (hasMenu) VISIBLE else GONE
        addButton.visibility = if (picking) INVISIBLE else if (virtual) GONE else VISIBLE
    }

    fun setLook(color: Int, showIcon: Boolean) {
        if (color == textColor && showIcon == this.showIcon) return
        textColor = color
        this.showIcon = showIcon
        title.setTextColor(color)
        title.setShadowLayer(SHADOW_RADIUS * density, 0f, SHADOW_DY * density, CategoryTint.shadowColor(color))
        listOf(backButton, moreButton, addButton).forEach {
            it.imageTintList = ColorStateList.valueOf(color)
            it.background = disc(color)
        }
        render()
    }

    private fun render() {
        title.text = name
        val glyph = if (showIcon) CategoryGlyphs.forName(context, name) else null
        if (glyph == null) {
            title.setCompoundDrawablesRelative(null, null, null, null)
            return
        }
        val size = dp(GLYPH_DP)
        glyph.setTint(textColor)
        glyph.setBounds(0, 0, size, size)
        title.setCompoundDrawablesRelative(glyph, null, null, null)
        title.compoundDrawablePadding = dp(GLYPH_GAP_DP)
    }

    private fun button(icon: Int, description: String, onClick: () -> Unit) = ImageButton(context).apply {
        setImageResource(icon)
        background = ripple()
        contentDescription = description
        setOnClickListener { onClick() }
    }

    // A soft disc of the shadow's colour under each button, so a white arrow or "⋮" shows on a light wallpaper; the
    // ripple stays on top of it.
    private fun disc(color: Int): android.graphics.drawable.Drawable {
        val shade = (CategoryTint.shadowColor(color) and RGB_MASK) or (DISC_ALPHA shl ALPHA_SHIFT)
        val oval = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(shade)
        }
        val inset = dp(DISC_INSET_DP)
        val under = android.graphics.drawable.InsetDrawable(oval, inset)
        return android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(RIPPLE), under, null)
    }

    private fun ripple() = TypedValue().let { value ->
        context.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, value, true)
        AppCompatResources.getDrawable(context, value.resourceId)
    }

    private fun dp(value: Float): Int = (value * density).toInt()

    private companion object {
        const val TITLE_SP = 26f
        const val SIDE_DP = 8f
        const val TOP_DP = 16f
        const val BOTTOM_DP = 12f
        const val SHADOW_RADIUS = 5f
        const val SHADOW_DY = 1f
        const val DISC_INSET_DP = 6f
        const val DISC_ALPHA = 0x40
        const val RGB_MASK = 0xFFFFFF
        const val ALPHA_SHIFT = 24
        const val RIPPLE = 0x33808080
        const val BUTTON_DP = 48f
        const val TITLE_GAP_DP = 4f
        const val GLYPH_DP = 22f
        const val GLYPH_GAP_DP = 8f
    }
}
