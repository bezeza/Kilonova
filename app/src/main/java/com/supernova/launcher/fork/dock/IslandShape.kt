package com.supernova.launcher.fork.dock

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF

// What an island is cut to. The plate is drawn whole and everything outside the outline is cleared, so colours,
// patterns and pictures need nothing of their own.
internal enum class IslandShape {
    PLAIN, ARCH, SHELF;

    fun draw(canvas: Canvas, area: RectF, density: Float, plate: () -> Unit) {
        if (this == PLAIN) return plate()
        val layer = canvas.saveLayer(area, null)
        plate()
        val outline = if (this == ARCH) arch(area) else shelf(area)
        outline.fillType = Path.FillType.INVERSE_WINDING
        canvas.drawPath(outline, clear)
        // The shelf's front edge.
        if (this == SHELF) canvas.drawRect(area.left, area.bottom - LIP_DP * density, area.right, area.bottom, lip)
        canvas.restoreToCount(layer)
    }

    // Round shoulders over a flat foot; the foot keeps whatever corners the plate has.
    private fun arch(area: RectF): Path {
        val round = minOf(area.width() / 2, area.height() * ARCH_ROUND)
        val corners = floatArrayOf(round, round, round, round, 0f, 0f, 0f, 0f)
        return Path().apply { addRoundRect(area, corners, Path.Direction.CW) }
    }

    // A ledge seen from a little above, under the lower part of the icons.
    private fun shelf(area: RectF): Path {
        val top = area.top + area.height() * SHELF_TOP
        val inset = minOf((area.bottom - top) * SHELF_SLANT, area.width() / 2)
        return Path().apply {
            moveTo(area.left + inset, top)
            lineTo(area.right - inset, top)
            lineTo(area.right, area.bottom)
            lineTo(area.left, area.bottom)
            close()
        }
    }

    private companion object {
        const val ARCH_ROUND = 0.65f
        const val SHELF_TOP = 0.6f
        const val SHELF_SLANT = 0.55f
        const val LIP_DP = 3
        val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
        val lip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFFFFF }
    }
}
