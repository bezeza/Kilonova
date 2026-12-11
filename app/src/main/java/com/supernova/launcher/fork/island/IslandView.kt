package com.supernova.launcher.fork.island

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.GestureDetector
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import kotlin.math.abs

// The island on the screen: the capsule, the card it opens into, and the
// circle of the next item beside it. Holds no data of its own beyond the list
// it was last given.
@SuppressLint("ViewConstructor") // made in code only
@Suppress("TooManyFunctions") // each move of the island is one
class IslandView(context: Context, private val host: Host) : FrameLayout(context) {

    interface Host {
        // The window has to be at least this big.
        fun resize(width: Int, height: Int)
        fun dismiss(item: IslandItem)
        // The card of this item is open; null once it is closed.
        fun held(key: String?)
        fun typing(on: Boolean)
    }

    private val body = IslandBody(context)
    private val capsule = IslandCapsule(context)
    private val card = IslandCard(context, ::onTyping, ::collapse)
    private val second = IslandViews.picture(context)

    private val capsuleHeight = dp(IslandMotion.CAPSULE_HEIGHT_DP)
    private val secondRoom = capsuleHeight + dp(IslandMotion.SECOND_GAP_DP)

    private var items: List<IslandItem> = emptyList()
    private var chosen: String? = null
    private var opened = false

    private val front: IslandItem? get() = items.firstOrNull { it.key == chosen } ?: items.firstOrNull()

    private val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true

        override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean =
            fling(velocityX, velocityY)
    })

    init {
        second.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.BLACK)
        }
        val inset = dp(SECOND_INSET_DP)
        second.setPadding(inset, inset, inset, inset)
        second.visibility = GONE
        second.setOnClickListener { turn() }
        addView(second, LayoutParams(capsuleHeight, capsuleHeight, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        body.addView(capsule, LayoutParams(0, capsuleHeight, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        val cardParams = LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        body.addView(card, cardParams)
        card.visibility = INVISIBLE
        card.alpha = 0f
        addView(body, LayoutParams(0, 0, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        body.setOnClickListener { tap() }
    }

    fun setHole(width: Int) {
        capsule.hole = width
    }

    fun show(next: List<IslandItem>) {
        val appearing = items.isEmpty() && next.isNotEmpty()
        val news = next.firstOrNull()?.key != items.firstOrNull()?.key
        items = next
        // Something more pressing arrived: it comes to the front, unless a card is open.
        if (next.none { it.key == chosen } || news && !opened) chosen = null
        val item = front
        when {
            item == null -> vanish()
            opened && item.key == heldKey -> layOut(item)
            opened -> collapse()
            appearing -> appear(item)
            else -> layOut(item)
        }
    }

    private var heldKey: String? = null

    private fun appear(item: IslandItem) {
        capsule.bind(item)
        val width = sizeCapsule()
        fit(width + dp(IslandMotion.OVERSHOOT_DP), capsuleHeight)
        body.run(
            listOf(
                IslandBody.Step(capsuleHeight, capsuleHeight, IslandMotion.DOT_MS, IslandMotion.GROW),
                IslandBody.Step(
                    width + dp(IslandMotion.OVERSHOOT_DP), capsuleHeight, IslandMotion.GROW_MS, IslandMotion.GROW
                ),
                IslandBody.Step(width, capsuleHeight, IslandMotion.SETTLE_MS, IslandMotion.SETTLE)
            ),
            ::settle
        )
    }

    private fun vanish() {
        if (opened) close()
        second.visibility = GONE
        if (body.targetWidth == 0) return
        body.run(
            listOf(
                IslandBody.Step(capsuleHeight, capsuleHeight, IslandMotion.COLLAPSE_MS, IslandMotion.GROW),
                IslandBody.Step(0, 0, IslandMotion.DOT_MS, IslandMotion.SETTLE)
            ),
            ::settle
        )
    }

    // The shape for what is shown now, and its content.
    private fun layOut(item: IslandItem) {
        capsule.bind(item)
        if (opened) {
            card.bind(item)
            val width = cardWidth()
            size(card, width, ViewGroup.LayoutParams.WRAP_CONTENT)
            move(width, card.wantedHeight(width), IslandMotion.EXPAND_MS)
        } else {
            move(sizeCapsule(), capsuleHeight, IslandMotion.RESIZE_MS)
        }
    }

    private fun move(width: Int, height: Int, ms: Long) {
        if (body.targetWidth == width && body.targetHeight == height) {
            placeSecond()
            return
        }
        fit(width, height)
        placeSecond()
        body.run(listOf(IslandBody.Step(width, height, ms, IslandMotion.GROW)), ::settle)
    }

    // Room for both the size now and the one being moved to.
    private fun fit(width: Int, height: Int) = sizeBody(
        maxOf(width, body.shapeWidth.toInt(), body.targetWidth),
        maxOf(height, body.shapeHeight.toInt(), body.targetHeight)
    )

    private fun settle() {
        sizeBody(body.targetWidth, body.targetHeight)
        placeSecond()
    }

    private fun sizeBody(width: Int, height: Int) {
        size(body, width, height)
        val beside = if (nextItem() != null && !opened) 2 * secondRoom else 0
        host.resize(width + beside, height)
    }

    private fun sizeCapsule(): Int = capsule.wantedWidth().also { size(capsule, it, capsuleHeight) }

    private fun size(view: android.view.View, width: Int, height: Int) {
        val params = view.layoutParams
        if (params.width == width && params.height == height) return
        params.width = width
        params.height = height
        view.layoutParams = params
    }

    private fun nextItem(): IslandItem? = front?.let { now -> items.firstOrNull { it.key != now.key } }

    private fun placeSecond() {
        val next = nextItem().takeUnless { opened }
        second.visibility = if (next == null) GONE else VISIBLE
        if (next == null) return
        IslandViews.show(second, next.face)
        second.clipToOutline = true
        second.contentDescription = next.face.title.ifBlank { next.face.short }
        second.translationX = (body.targetWidth + capsuleHeight) / 2f + dp(IslandMotion.SECOND_GAP_DP)
    }

    private fun tap() {
        val item = front ?: return
        if (opened) {
            item.open?.invoke()
            collapse()
        } else {
            open(item)
        }
    }

    private fun open(item: IslandItem) {
        opened = true
        chosen = item.key
        heldKey = item.key
        host.held(item.key)
        fade(capsule, out = card)
        layOut(item)
    }

    fun collapse() {
        if (!opened) return
        close()
        front?.let(::layOut) ?: vanish()
    }

    private fun close() {
        opened = false
        heldKey = null
        card.stopTyping()
        fade(card, out = capsule)
        host.held(null)
    }

    // `out` comes out while the other goes.
    private fun fade(gone: android.view.View, out: android.view.View) {
        gone.animate().alpha(0f).setDuration(IslandMotion.COLLAPSE_MS / 2).withEndAction { gone.visibility = INVISIBLE }
        out.visibility = VISIBLE
        out.animate().alpha(1f).setDuration(IslandMotion.COLLAPSE_MS).withEndAction(null)
    }

    private fun turn() {
        val now = items.indexOfFirst { it.key == front?.key }
        if (items.size < 2) return
        chosen = items[(now + 1) % items.size].key
        front?.let(::layOut)
    }

    private fun fling(velocityX: Float, velocityY: Float): Boolean {
        val item = front ?: return false
        val sideways = abs(velocityX) > abs(velocityY)
        val up = !sideways && velocityY < 0
        val taken = !opened || up
        when {
            opened -> if (up) collapse()
            sideways -> turn()
            up -> host.dismiss(item)
            else -> open(item)
        }
        return taken
    }

    private fun onTyping(on: Boolean) {
        host.typing(on)
        front?.takeIf { opened }?.let(::layOut)
    }

    val typingView: android.view.View? get() = card.typingView

    private fun cardWidth(): Int = minOf(
        resources.displayMetrics.widthPixels - 2 * dp(IslandMotion.CARD_MARGIN_DP),
        dp(IslandMotion.CARD_MAX_WIDTH_DP)
    )

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            collapse()
            return true
        }
        if (gestures.onTouchEvent(event) && event.actionMasked == MotionEvent.ACTION_UP) {
            // The finger flung: whatever it was over must not take it as a tap.
            event.action = MotionEvent.ACTION_CANCEL
        }
        return super.dispatchTouchEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_UP) collapse()
        return true
    }

    private fun dp(value: Int) = IslandViews.dp(context, value)

    private companion object {
        const val SECOND_INSET_DP = 5
    }
}
