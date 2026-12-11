package com.supernova.launcher.fork.island

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.supernova.launcher.R

// The open island: who or what, the whole text, the buttons, and a field to
// answer a message in.
@SuppressLint("ViewConstructor") // made in code only
@Suppress("TooManyFunctions") // mostly one per piece it is built from
class IslandCard(context: Context, private val onTyping: (Boolean) -> Unit, private val onDone: () -> Unit) :
    LinearLayout(context) {

    private val picture = IslandViews.picture(context)
    private val title = IslandViews.line(context, bold = true).apply { textSize = TITLE_SP }
    private val text = IslandViews.line(context).apply {
        textSize = BODY_SP
        maxLines = TEXT_LINES
    }
    private val clock = IslandViews.clock(context).apply { textSize = TITLE_SP }
    private val bar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
        progressTintList = ColorStateList.valueOf(Color.WHITE)
        progressBackgroundTintList = ColorStateList.valueOf(Color.WHITE)
        indeterminateTintList = ColorStateList.valueOf(Color.WHITE)
    }
    private val buttons = LinearLayout(context).apply { gravity = Gravity.CENTER }
    private val input = replyField()

    private var item: IslandItem? = null
    private var answering: ((String) -> Unit)? = null
    private var laidOut: List<String> = emptyList()

    init {
        orientation = VERTICAL
        val pad = dp(PAD_DP)
        setPadding(pad, pad, pad, pad)
        addView(header(), LayoutParams(MATCH, WRAP))
        listOf(bar, buttons, input).forEach { view ->
            addView(view, LayoutParams(MATCH, WRAP).apply { topMargin = dp(GAP_DP) })
        }
        input.visibility = GONE
    }

    private fun header(): View {
        val words = LinearLayout(context).apply {
            orientation = VERTICAL
            addView(title)
            addView(text, LayoutParams(WRAP, WRAP).apply { topMargin = dp(LINE_GAP_DP) })
        }
        return LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(picture, LayoutParams(dp(PICTURE_DP), dp(PICTURE_DP)))
            addView(words, LayoutParams(0, WRAP, 1f).apply { marginStart = dp(GAP_DP) })
            addView(clock, LayoutParams(WRAP, WRAP).apply { marginStart = dp(GAP_DP) })
        }
    }

    fun bind(next: IslandItem) {
        val same = item?.key == next.key
        item = next
        if (!same) stopTyping()
        val face = next.face
        IslandViews.show(picture, face)
        IslandViews.run(clock, face.clock)
        title.text = face.title.ifBlank { face.short }
        text.text = face.text
        text.visibility = if (face.text.isBlank()) GONE else VISIBLE
        bar.visibility = if (face.percent == null) GONE else VISIBLE
        bar.progress = face.percent ?: 0
        // Kept while they stay the same: a button rebuilt under a finger loses its tap.
        val labels = next.actions.map { "${it.label}/${it.icon}" }
        if (!same || labels != laidOut) layOutButtons(next.actions)
        laidOut = labels
        buttons.visibility = if (labels.isEmpty() || answering != null) GONE else VISIBLE
    }

    private fun layOutButtons(actions: List<IslandAction>) {
        buttons.removeAllViews()
        actions.forEachIndexed { index, action ->
            val view = if (action.icon != 0) iconButton(action) else textButton(action)
            view.setOnClickListener { press(index) }
            val params = LayoutParams(0, dp(BUTTON_DP), 1f)
            if (index > 0) params.marginStart = dp(LINE_GAP_DP)
            buttons.addView(view, params)
        }
    }

    private fun press(index: Int) {
        // The button's place now: the list may have been read again since it was drawn.
        val action = item?.actions?.getOrNull(index) ?: return
        if (action.reply != null) {
            startTyping(action.reply)
        } else {
            action.run()
        }
    }

    private fun iconButton(action: IslandAction): View = ImageView(context).apply {
        setImageResource(action.icon)
        imageTintList = ColorStateList.valueOf(Color.WHITE)
        scaleType = ImageView.ScaleType.CENTER
        contentDescription = action.label
    }

    private fun textButton(action: IslandAction): View = TextView(context).apply {
        text = action.label
        setTextColor(Color.WHITE)
        textSize = BODY_SP
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
        background = pill()
    }

    private fun replyField(): EditText = EditText(context).apply {
        setTextColor(Color.WHITE)
        setHintTextColor(IslandMotion.STROKE_COLOR or OPAQUE)
        textSize = BODY_SP
        setHint(R.string.fork_island_reply)
        background = pill()
        setPadding(dp(PAD_DP), 0, dp(PAD_DP), 0)
        minHeight = dp(BUTTON_DP)
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        imeOptions = EditorInfo.IME_ACTION_SEND
        setOnEditorActionListener { _, _, _ ->
            send()
            true
        }
    }

    private fun pill() = GradientDrawable().apply {
        setColor(PILL_COLOR)
        cornerRadius = dp(BUTTON_DP) / 2f
    }

    private fun startTyping(reply: (String) -> Unit) {
        answering = reply
        buttons.visibility = GONE
        input.visibility = VISIBLE
        onTyping(true)
        input.requestFocus()
    }

    private fun send() {
        val typed = input.text.toString().trim()
        if (typed.isEmpty()) return
        answering?.invoke(typed)
        stopTyping()
        onDone()
    }

    fun stopTyping() {
        if (answering == null) return
        answering = null
        input.text.clear()
        input.visibility = GONE
        buttons.visibility = VISIBLE
        onTyping(false)
    }

    val typingView: View? get() = input.takeIf { answering != null }

    fun wantedHeight(width: Int): Int {
        measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        )
        return measuredHeight
    }

    private fun dp(value: Int) = IslandViews.dp(context, value)

    private companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        const val PAD_DP = 16
        const val GAP_DP = 12
        const val LINE_GAP_DP = 6
        const val PICTURE_DP = 44
        const val BUTTON_DP = 40
        const val TITLE_SP = 15f
        const val BODY_SP = 14f
        const val TEXT_LINES = 4
        const val PILL_COLOR = 0x33FFFFFF
        const val OPAQUE = 0xFF000000.toInt()
    }
}
