package com.supernova.launcher.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import com.supernova.launcher.fork.ForkExtras
import com.supernova.launcher.fork.tabs.RuleStrip
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.settings.EnumLabels
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// The drawer sort picker lives in a fixed toolbar below the tabs. The
// divider remains with the scrolling app header, independently of the picker.
class DrawerSortBars(
    private val context: Context,
    private val divider: View,
    private val viewModel: LauncherViewModel
) {
    private val listButton = button()

    // Fixed control row directly below the tabs; it never overlays app cells.
    val toolbar: FrameLayout = FrameLayout(context).apply {
        minimumHeight = context.dp(TOOLBAR_HEIGHT_DP)
        addView(listButton, buttonParams())
        visibility = View.GONE
    }

    // Fork: width of the button's column when it rides at the end of the tab bar.
    val tabBarButtonWidth: Int get() = context.dp(BUTTON_DP + BUTTON_MARGIN_END_DP)

    // Fork: with the tab bar above the list the button rides at the bar's end instead of in a row of its own: as wide
    // as the button, pulled up over the bar, so it adds no height. barHeight 0: the row of its own, as it was.
    // The tab-to-grid spacer stays in the list's header, as a bare list keeps it, so it slides with the tab: a
    // spacer outside the list stood still while a swipe drew the neighbour, and the icons jumped when it landed.
    var inTabBar = false
    private var lastShow: (() -> Unit)? = null

    fun placeInTabBar(barHeight: Int) {
        val lp = toolbar.layoutParams as? LinearLayout.LayoutParams ?: return
        val inBar = barHeight > 0
        if (inBar != inTabBar) {
            inTabBar = inBar
            lastShow?.invoke()
        }
        val width = if (inBar) tabBarButtonWidth else LinearLayout.LayoutParams.MATCH_PARENT
        val height = if (inBar) barHeight else LinearLayout.LayoutParams.WRAP_CONTENT
        val top = if (inBar) -barHeight else 0
        val gravity = if (inBar) Gravity.END else Gravity.NO_GRAVITY
        val sameBox = lp.width == width && lp.height == height && lp.gravity == gravity
        if (sameBox && lp.topMargin == top && lp.bottomMargin == 0) return
        lp.bottomMargin = 0
        lp.width = width
        lp.height = height
        lp.topMargin = top
        lp.gravity = gravity
        toolbar.layoutParams = lp
    }

    // The hairline stays attached to the app-list header and scrolls with it.
    internal val listBar: RuleStrip = RuleStrip(context).apply { // Fork
        (divider.parent as? android.view.ViewGroup)?.removeView(divider)
        val rule = FrameLayout.LayoutParams(context.dp(DIVIDER_WIDTH_DP), context.dp(DIVIDER_HEIGHT_DP), Gravity.CENTER)
        rule.topMargin = context.dp(DIVIDER_MARGIN_DP)
        rule.bottomMargin = context.dp(DIVIDER_MARGIN_DP)
        addView(divider, rule)
        visibility = View.GONE
    }

    init {
        listButton.setOnClickListener { view -> pickListOrder(view) }
    }

    // topRow: the top row is showing; list: the list's button may show
    // (no query is filtering it).
    // gapPx: the bare strip's height when neither shows (Fork: TabHeader.align), 0 for none.
    fun show(prefs: LauncherPrefs, topRow: Boolean, list: Boolean, gapPx: Int = 0) {
        val buttons = prefs.drawerSortButtons
        listButton.contentDescription = context.getString(
            R.string.drawer_sort_apps_desc, context.getString(EnumLabels.of(prefs.drawerSort))
        )
        divider.visibility = if (topRow) View.VISIBLE else View.GONE
        spaceRule(ForkExtras.of(prefs).compactRecents) // Fork
        listButton.visibility = if (list && buttons) View.VISIBLE else View.GONE
        toolbar.visibility = if (list && buttons) View.VISIBLE else View.GONE
        lastShow = { show(prefs, topRow, list, gapPx) }
        // Preserve the tab-to-grid alignment spacer when no top row or sort
        // control occupies that space. The sort control itself is now fixed
        // above the list, never in the first app row; in the tab bar it takes no row.
        val bare = gapPx > 0 && !(topRow || (buttons && !inTabBar))
        val gap = bare && list
        listBar.minimumHeight = if (gap) gapPx else 0
        listBar.visibility = if (gap || topRow) View.VISIBLE else View.GONE
    }

    // Fork: a compact top row keeps its rule close.
    private fun spaceRule(compact: Boolean) {
        val around = context.dp(if (compact) COMPACT_MARGIN_DP else DIVIDER_MARGIN_DP)
        (divider.layoutParams as? ViewGroup.MarginLayoutParams)?.let {
            it.topMargin = around
            it.bottomMargin = around
            divider.layoutParams = it
        }
    }

    // The drawer's text colour, a step down as the unselected tabs are.
    fun applyColors(text: Int) {
        val color = androidx.core.graphics.ColorUtils.setAlphaComponent(text, ICON_ALPHA)
        listButton.imageTintList = ColorStateList.valueOf(color)
        listButton.background = RippleDrawable(
            ColorStateList.valueOf(androidx.core.graphics.ColorUtils.setAlphaComponent(text, RIPPLE_ALPHA)),
            null,
            null
        ).apply { radius = context.dp(RIPPLE_RADIUS_DP) }
    }

    private fun pickListOrder(anchor: View) {
        val prefs = viewModel.state.value.prefs
        val orders = DrawerSort.entries
        ChoiceMenu.show(
            anchor, 0f, popupSurface(prefs), orders.map { context.getString(EnumLabels.of(it)) },
            selected = orders.indexOf(prefs.drawerSort), speed = Animations.factor(prefs), alignToAnchorEnd = true
        ) { index -> viewModel.set(Pref.drawerSort, orders[index]) }
    }

    private fun popupSurface(prefs: LauncherPrefs) = Styles.resolve(context, prefs).of(SurfaceId.POPUP)

    // An icon-only button with a full touch target.
    private fun button(): ImageView = ImageView(context).apply {
        setImageDrawable(ContextCompat.getDrawable(context, R.drawable.glyph_sort))
        scaleType = ImageView.ScaleType.CENTER
        isClickable = true
        isFocusable = true
    }

    private fun buttonParams() = FrameLayout.LayoutParams(
        context.dp(BUTTON_DP),
        context.dp(BUTTON_DP),
        Gravity.END or Gravity.CENTER_VERTICAL
    ).apply { marginEnd = context.dp(BUTTON_MARGIN_END_DP) }

    private companion object {
        const val ICON_ALPHA = 0xB3
        const val RIPPLE_ALPHA = 0x33
        const val BUTTON_DP = 48
        const val TOOLBAR_HEIGHT_DP = 48
        const val RIPPLE_RADIUS_DP = 20
        // The glyph's bars end 3dp inside its 24dp box, so with the 12dp
        // padding they end 16dp from the edge, in line with the search bar.
        const val BUTTON_MARGIN_END_DP = 1
        // drawerFrequentDivider's size and margins in activity_launcher.
        const val DIVIDER_WIDTH_DP = 72
        const val DIVIDER_HEIGHT_DP = 2
        const val DIVIDER_MARGIN_DP = 10
        const val COMPACT_MARGIN_DP = 2 // Fork
    }
}
