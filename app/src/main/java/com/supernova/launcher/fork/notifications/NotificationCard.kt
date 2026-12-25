package com.supernova.launcher.fork.notifications

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.notification.NotificationPreview
import com.supernova.launcher.ui.SwipeAwayTouch
import com.supernova.launcher.ui.dp

// An app's notifications in its menu as one stack, as Nova Launcher shows them (asked for on 4PDA): "Notifications"
// and how many, the newest on top with the edges of the next two under it. A sideways swipe takes the top one away
// (NotificationQueue) and the next comes up, so all of them can be gone through; a tap on it opens it. A tap on the
// edges or on the count opens the stack into a list of all of them (scrolling), each row swiped away on its own. The
// "Clear" in the header asks to "Clear all": a second tap does it, and the button goes back to "Clear" after a moment.
@SuppressLint("ViewConstructor")
@Suppress("TooManyFunctions") // Small views of one card.
internal class NotificationCard(
    context: Context,
    previews: List<NotificationPreview>,
    private val icon: Drawable?,
    private val look: CardLook,
    private val onOpen: (NotificationPreview) -> Unit,
    private val onClear: (NotificationPreview) -> Unit
) : LinearLayout(context) {

    // Runs when the last one is gone, for the menu to drop the card.
    var onEmpty: () -> Unit = {}

    // Runs when the card changed its height, for the menu to fit it.
    var onResized: () -> Unit = {}

    private val textColor = look.textColor
    private val hidden = look.textLines == NotificationTextLines.HIDDEN
    private val queue = NotificationQueue(previews) { it.clearKey != null }
    private val count = TextView(context)
    private val clearButton = TextView(context)
    private val holder = FrameLayout(context)
    private var expanded = false
    private var armed = false
    private val disarm = Runnable { setArmed(false) }

    init {
        orientation = VERTICAL
        setPaddingRelative(context.dp(PAD_DP), context.dp(PAD_DP), context.dp(PAD_DP), context.dp(PAD_DP))
        addView(header(), LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(holder, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        render()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(disarm)
        super.onDetachedFromWindow()
    }

    private fun header(): View = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(
            TextView(context).apply {
                setText(R.string.fork_popup_notifications_header)
                setTextColor(textColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, HEADER_SP)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                // The word is a target as well as the small count: a tap on either opens or closes the list.
                minHeight = context.dp(TARGET_DP)
                gravity = Gravity.CENTER_VERTICAL
                setOnClickListener { setExpanded(!expanded) }
            },
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        )
        chip(count)
        count.contentDescription = context.getString(R.string.fork_popup_notifications_show_all)
        count.setOnClickListener { setExpanded(!expanded) }
        addView(
            count,
            LayoutParams(LayoutParams.WRAP_CONTENT, context.dp(CHIP_DP)).apply { marginStart = context.dp(GAP_DP * 2) }
        )
        addView(View(context), LayoutParams(0, 0, 1f))
        // "Clear" stays apart at the far edge as plain text, so it is not taken for part of the count.
        clearButton.apply {
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, HEADER_SP)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            minHeight = context.dp(TARGET_DP)
            setPadding(context.dp(GAP_DP * 2), 0, 0, 0)
            contentDescription = context.getString(R.string.fork_popup_notifications_clear_cd)
            setOnClickListener { clearTapped() }
        }
        addView(clearButton, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    private fun chip(view: TextView) = view.apply {
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, COUNT_SP)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        gravity = Gravity.CENTER
        minWidth = context.dp(CHIP_DP)
        setPadding(context.dp(COUNT_PAD_DP), 0, context.dp(COUNT_PAD_DP), 0)
        background = GradientDrawable().apply {
            cornerRadius = context.dp(CHIP_DP).toFloat()
            setColor((COUNT_ALPHA shl ALPHA_SHIFT) or (textColor and RGB))
        }
    }

    private fun clearTapped() {
        if (!armed) {
            setArmed(true)
            postDelayed(disarm, ARMED_MS)
            return
        }
        removeCallbacks(disarm)
        queue.clearAll().forEach(onClear)
        afterRemoval()
    }

    private fun setArmed(on: Boolean) {
        armed = on
        clearButton.setText(
            if (on) R.string.fork_popup_notifications_clear_all else R.string.fork_popup_notifications_clear
        )
    }

    private fun setExpanded(on: Boolean) {
        if (queue.size < 2 && on) return
        expanded = on
        render()
        // A menu already as tall as the screen scrolls, and the list would open below what is shown. Posted twice:
        // the menu resizes its window after the first.
        if (on) post { post { requestRectangleOnScreen(Rect(0, 0, width, height)) } }
    }

    private fun afterRemoval() {
        if (queue.size == 0) {
            onEmpty()
            return
        }
        if (queue.size < 2) expanded = false
        render()
    }

    private fun render() {
        holder.removeAllViews()
        count.text = context.getString(R.string.fork_popup_notifications_count, queue.size)
        count.visibility = if (queue.size > 1) VISIBLE else GONE
        clearButton.visibility = if (queue.all.any { it.clearKey != null }) VISIBLE else GONE
        if (!armed) clearButton.setText(R.string.fork_popup_notifications_clear)
        val content = if (expanded) list() else stack()
        holder.addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        post { onResized() }
    }

    // The newest, and the edges of the next two under it.
    private fun stack(): View = LinearLayout(context).apply {
        orientation = VERTICAL
        val top = queue.current ?: return@apply
        addView(row(top, swipeable = queue.swipeable) { swipedTop() })
        for (i in 1..minOf(queue.size - 1, EDGES)) addView(edge(i))
    }

    private fun edge(depth: Int): View = View(context).apply {
        background = GradientDrawable().apply {
            cornerRadius = context.dp(EDGE_DP).toFloat()
            setColor(((CHIP_ALPHA - (depth - 1) * EDGE_FADE) shl ALPHA_SHIFT) or (textColor and RGB))
        }
        isClickable = true
        contentDescription = context.getString(R.string.fork_popup_notifications_show_all)
        setOnClickListener { setExpanded(true) }
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, context.dp(EDGE_DP + 1)).apply {
            topMargin = context.dp(EDGE_GAP_DP)
            marginStart = context.dp(EDGE_INSET_DP * depth)
            marginEnd = context.dp(EDGE_INSET_DP * depth)
        }
    }

    // All of them, scrolling past a height; a row the app keeps does not swipe.
    private fun list(): View = Capped(context, context.dp(LIST_MAX_DP)).apply {
        isVerticalScrollBarEnabled = false
        addView(
            LinearLayout(context).apply {
                orientation = VERTICAL
                queue.all.forEach { preview ->
                    addView(row(preview, swipeable = preview.clearKey != null) { swipedRow(preview) })
                }
            }
        )
    }

    private fun swipedTop() {
        queue.swipe()?.takeIf { it.clearKey != null }?.let(onClear)
        if (queue.current == null) {
            onEmpty()
            return
        }
        render()
        holder.alpha = 0f
        holder.animate().alpha(1f).setDuration(FADE_MS)
    }

    private fun swipedRow(preview: NotificationPreview) {
        if (queue.remove(preview)) onClear(preview)
        afterRemoval()
    }

    // SwipeAwayTouch hands a tap on to the row's own onTouchEvent, so it still clicks.
    @SuppressLint("ClickableViewAccessibility")
    private fun row(preview: NotificationPreview, swipeable: Boolean, onSwiped: () -> Unit): View =
        LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingRelative(0, context.dp(GAP_DP), 0, 0)
            addView(
                ImageView(context).apply { setImageDrawable(icon) },
                LayoutParams(context.dp(ICON_DP), context.dp(ICON_DP))
            )
            addView(
                lines(preview),
                LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = context.dp(GAP_DP + GAP_DP) }
            )
            isClickable = true
            isFocusable = true
            setOnClickListener { onOpen(preview) }
            setOnTouchListener(if (swipeable) SwipeAwayTouch(onSwiped) else null)
            contentDescription = listOf(preview.title, preview.text.takeUnless { hidden }.orEmpty())
                .filter { it.isNotBlank() }.joinToString(". ")
        }

    private fun lines(preview: NotificationPreview): View = LinearLayout(context).apply {
        orientation = VERTICAL
        val title = TextView(context).apply {
            line(textColor, TITLE_SP, bold = true)
            text = preview.title.ifBlank {
                if (hidden) context.getString(R.string.fork_popup_notification_hidden) else preview.text
            }
        }
        val body = TextView(context).apply {
            line((SUB_ALPHA shl ALPHA_SHIFT) or (textColor and RGB), TEXT_SP, bold = false)
            text = if (hidden || preview.title.isBlank()) "" else preview.text
            maxLines = look.textLines.max.coerceAtLeast(1)
            visibility = if (text.isNullOrBlank()) GONE else VISIBLE
        }
        addView(title)
        addView(body)
    }

    private fun TextView.line(color: Int, sp: Float, bold: Boolean) {
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // A scroll view that grows to its content, up to [maxPx].
    private class Capped(context: Context, private val maxPx: Int) : ScrollView(context) {
        // Inside a menu that scrolls too, a drag on the list is the list's while it has somewhere to go.
        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            if (ev.actionMasked == MotionEvent.ACTION_DOWN && (canScrollVertically(1) || canScrollVertically(-1))) {
                parent.requestDisallowInterceptTouchEvent(true)
            }
            return super.onInterceptTouchEvent(ev)
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(maxPx, MeasureSpec.AT_MOST))
        }
    }

    private companion object {
        const val PAD_DP = 16
        const val GAP_DP = 6
        const val ICON_DP = 32
        const val CHIP_DP = 34
        const val TARGET_DP = 44
        const val COUNT_PAD_DP = 10
        const val HEADER_SP = 14f
        const val COUNT_SP = 15f
        const val TITLE_SP = 15f
        const val TEXT_SP = 14f
        const val FADE_MS = 150L
        const val ARMED_MS = 3000L
        const val EDGES = 2
        const val EDGE_DP = 5
        const val EDGE_GAP_DP = 3
        const val EDGE_INSET_DP = 10
        const val EDGE_FADE = 0x0A
        const val LIST_MAX_DP = 260
        const val CHIP_ALPHA = 0x26
        const val COUNT_ALPHA = 0x4D
        const val SUB_ALPHA = 0xB3
        const val ALPHA_SHIFT = 24
        const val RGB = 0xFFFFFF
    }
}
