package com.supernova.launcher.fork.glass

import android.graphics.Color
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Region
import android.graphics.RegionIterator
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.core.graphics.drawable.toDrawable

// AdaptiveIconDrawable's mask is drawn in a 100 x 100 box.
private const val BOX = 100
private const val MOST_APART = 200

// Whether the phone's own icon shape is a circle to the eye: a picker then shows the same swatch twice.
internal fun systemShapeIsRound(): Boolean {
    val clip = Region(0, 0, BOX, BOX)
    val mask = Region().apply { setPath(AdaptiveIconDrawable(Color.BLACK.toDrawable(), null).iconMask, clip) }
    val half = BOX / 2f
    val round = Region().apply { setPath(Path().apply { addCircle(half, half, half, Path.Direction.CW) }, clip) }
    mask.op(round, Region.Op.XOR)
    val parts = RegionIterator(mask)
    val part = Rect()
    var apart = 0
    while (parts.next(part)) apart += part.width() * part.height()
    return apart < MOST_APART
}
