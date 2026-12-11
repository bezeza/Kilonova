package com.supernova.launcher.fork.island

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible

// The small island: a picture left of the camera, a word or a clock right of
// it, and the camera's hole kept clear between them.
class IslandCapsule(context: Context) : FrameLayout(context) {

    private val picture = IslandViews.picture(context)
    private val word = IslandViews.line(context)
    private val clock = IslandViews.clock(context)
    private val edge = IslandViews.dp(context, EDGE_DP)
    private val pictureSize = IslandViews.dp(context, PICTURE_DP)

    // Width of the gap in the middle.
    var hole = IslandViews.dp(context, EDGE_DP)

    init {
        val side = LayoutParams(pictureSize, pictureSize, Gravity.CENTER_VERTICAL or Gravity.START)
        addView(picture, side.apply { marginStart = edge })
        listOf(word, clock).forEach {
            addView(it, LayoutParams(WRAP, WRAP, Gravity.CENTER_VERTICAL or Gravity.END).apply { marginEnd = edge })
        }
    }

    fun bind(item: IslandItem) {
        IslandViews.show(picture, item.face)
        IslandViews.run(clock, item.face.clock)
        word.text = item.face.short
        word.visibility = if (item.face.clock == null) VISIBLE else GONE
        contentDescription = listOf(item.face.title, item.face.text, item.face.short)
            .filter { it.isNotBlank() }.distinct().joinToString()
    }

    // How wide the capsule wants to be; the word is cut to what is left.
    fun wantedWidth(): Int {
        val max = IslandViews.dp(context, IslandMotion.CAPSULE_MAX_DP)
        val room = (max - hole) / 2 - 2 * edge
        val shown = if (word.isVisible) word else clock
        word.maxWidth = room
        val any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        shown.measure(any, any)
        val side = maxOf(shown.measuredWidth.coerceAtMost(room), pictureSize) + 2 * edge
        return (2 * side + hole).coerceIn(IslandViews.dp(context, IslandMotion.CAPSULE_MIN_DP), max)
    }

    private companion object {
        const val EDGE_DP = 6
        const val PICTURE_DP = 20
        const val WRAP = LayoutParams.WRAP_CONTENT
    }
}

// The pieces the capsule and the card are made of.
object IslandViews {

    fun dp(context: Context, value: Int): Int = (value * context.resources.displayMetrics.density).toInt()

    fun picture(context: Context): ImageView = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) = outline.setOval(0, 0, view.width, view.height)
        }
    }

    fun line(context: Context, bold: Boolean = false): TextView = TextView(context).apply { dress(this, bold) }

    fun clock(context: Context): Chronometer = Chronometer(context).apply { dress(this, false) }

    private fun dress(view: TextView, bold: Boolean) = with(view) {
        setTextColor(IslandMotion.TEXT_COLOR)
        textSize = IslandMotion.TEXT_SP
        includeFontPadding = false
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    // Its picture, or its icon in white.
    fun show(view: ImageView, face: IslandFace) {
        val shown: Drawable? = face.picture ?: face.icon
        view.imageTintList = if (face.picture == null) ColorStateList.valueOf(Color.WHITE) else null
        view.setImageDrawable(shown)
        view.clipToOutline = face.picture != null
    }

    fun run(view: Chronometer, clock: IslandClock?) {
        view.visibility = if (clock == null) View.GONE else View.VISIBLE
        view.stop()
        if (clock == null) return
        view.isCountDown = clock.down
        view.base = clock.base.coerceAtMost(if (clock.down) Long.MAX_VALUE else SystemClock.elapsedRealtime())
        view.start()
    }
}
