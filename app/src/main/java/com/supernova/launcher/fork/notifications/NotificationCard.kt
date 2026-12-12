package com.supernova.launcher.fork.notifications

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.notification.NotificationPreview
import com.supernova.launcher.ui.SwipeAwayTouch
import com.supernova.launcher.ui.dp

// An app's notifications in its menu as one card, as Nova Launcher shows
// them (asked for on 4PDA): "Notifications" and how many, the newest under
// it. A sideways swipe takes it away (NotificationQueue) and the next comes
// up, so all of them can be gone through, not two; a tap opens it.
@SuppressLint("ViewConstructor")
internal class NotificationCard(
    context: Context,
    previews: List<NotificationPreview>,
    icon: Drawable?,
    textColor: Int,
    private val onOpen: (NotificationPreview) -> Unit,
    private val onClear: (NotificationPreview) -> Unit
) : LinearLayout(context) {

    // Runs when the last one is swiped away, for the menu to drop the card.
    var onEmpty: () -> Unit = {}

    private val queue = NotificationQueue(previews) { it.clearKey != null }
    private val count = TextView(context)
    private val title = TextView(context)
    private val text = TextView(context)
    private val body = LinearLayout(context)

    init {
        orientation = VERTICAL
        setPaddingRelative(context.dp(PAD_DP), context.dp(PAD_DP), context.dp(PAD_DP), context.dp(PAD_DP))
        addView(header(textColor), LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(body(icon, textColor), LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        bind()
    }

    private fun header(textColor: Int): View = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(
            TextView(context).apply {
                setText(R.string.fork_popup_notifications_header)
                setTextColor(textColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, HEADER_SP)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            },
            LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        )
        count.apply {
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, COUNT_SP)
            gravity = Gravity.CENTER
            minWidth = context.dp(COUNT_DP)
            setPadding(context.dp(COUNT_PAD_DP), 0, context.dp(COUNT_PAD_DP), 0)
            background = GradientDrawable().apply {
                cornerRadius = context.dp(COUNT_DP).toFloat()
                setColor((CHIP_ALPHA shl ALPHA_SHIFT) or (textColor and RGB))
            }
        }
        addView(count, LayoutParams(LayoutParams.WRAP_CONTENT, context.dp(COUNT_DP)))
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun body(icon: Drawable?, textColor: Int): View = body.apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPaddingRelative(0, context.dp(GAP_DP), 0, 0)
        addView(
            ImageView(context).apply { setImageDrawable(icon) },
            LayoutParams(context.dp(ICON_DP), context.dp(ICON_DP))
        )
        val lines = LinearLayout(context).apply {
            orientation = VERTICAL
            title.line(textColor, TITLE_SP, bold = true)
            text.line((SUB_ALPHA shl ALPHA_SHIFT) or (textColor and RGB), TEXT_SP, bold = false)
            addView(title)
            addView(text)
        }
        addView(
            lines,
            LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = context.dp(GAP_DP + GAP_DP) }
        )
        isClickable = true
        isFocusable = true
        setOnClickListener { queue.current?.let(onOpen) }
    }

    private fun TextView.line(color: Int, sp: Float, bold: Boolean) {
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private fun swiped() {
        queue.swipe()?.takeIf { it.clearKey != null }?.let(onClear)
        if (queue.current == null) {
            onEmpty()
            return
        }
        bind()
        body.translationX = 0f
        body.alpha = 0f
        body.animate().alpha(1f).setDuration(FADE_MS)
    }

    // SwipeAwayTouch hands a tap on to the row's own onTouchEvent, so it still clicks.
    @SuppressLint("ClickableViewAccessibility")
    private fun bind() {
        val preview = queue.current ?: return
        title.text = preview.title.ifBlank { preview.text }
        text.text = if (preview.title.isBlank()) "" else preview.text
        text.visibility = if (text.text.isNullOrBlank()) GONE else VISIBLE
        count.text = context.getString(R.string.fork_popup_notifications_count, queue.size)
        count.visibility = if (queue.size > 1) VISIBLE else GONE
        // A lone one the app keeps in the shade springs back only to come again.
        body.setOnTouchListener(if (queue.swipeable) SwipeAwayTouch(::swiped) else null)
        body.contentDescription = listOf(preview.title, preview.text).filter { it.isNotBlank() }.joinToString(". ")
    }

    private companion object {
        const val PAD_DP = 16
        const val GAP_DP = 6
        const val ICON_DP = 32
        const val COUNT_DP = 22
        const val COUNT_PAD_DP = 7
        const val HEADER_SP = 14f
        const val COUNT_SP = 12f
        const val TITLE_SP = 15f
        const val TEXT_SP = 14f
        const val FADE_MS = 150L
        const val CHIP_ALPHA = 0x26
        const val SUB_ALPHA = 0xB3
        const val ALPHA_SHIFT = 24
        const val RGB = 0xFFFFFF
    }
}
