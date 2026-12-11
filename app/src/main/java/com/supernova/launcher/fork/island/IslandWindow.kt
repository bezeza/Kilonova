package com.supernova.launcher.fork.island

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.ContextThemeWrapper
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import com.supernova.launcher.runLogged

// The island's window, over every app: the kind an accessibility service may
// put up with no other permission.
@Suppress("TooManyFunctions") // what the view asks of it, and what places it
class IslandWindow(
    private val service: AccessibilityService,
    private val onDismiss: (IslandItem) -> Unit,
    private val onHeld: (String?) -> Unit
) : IslandView.Host {

    private val context: Context = ContextThemeWrapper(service, androidx.appcompat.R.style.Theme_AppCompat)
    private val manager = service.getSystemService(WindowManager::class.java)
    private val view = IslandView(context, this)
    private val params = layoutParams()

    private var added = false
    private var fullscreen = false
    private var allowed = true
    private var below = false
    private var showing = false
    private val watch = Runnable { watchFullscreen() }

    fun show(items: List<IslandItem>) {
        showing = items.isNotEmpty()
        if (showing) {
            add()
            watchFullscreen()
        }
        view.show(items)
    }

    // Locked or screen off: not shown.
    fun allow(on: Boolean) {
        allowed = on
        refresh()
        if (added) watchFullscreen()
    }

    fun setBelow(on: Boolean) {
        below = on
        place()
        apply()
    }

    fun onRotated() {
        place()
        refresh()
    }

    fun remove() {
        if (!added) return
        added = false
        view.removeCallbacks(watch)
        runLogged("remove island") { manager.removeViewImmediate(view) }
    }

    private fun add() {
        if (added) return
        place()
        runLogged("add island") {
            manager.addView(view, params)
            added = true
        }
        refresh()
    }

    private fun refresh() {
        val shown = allowed && !fullscreen && !landscape()
        if (!shown) view.collapse()
        view.alpha = if (shown) 1f else 0f
        flag(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, !shown)
    }

    private fun landscape(): Boolean =
        service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    override fun resize(width: Int, height: Int) {
        val wide = width.coerceAtLeast(1)
        val tall = height.coerceAtLeast(1)
        if (params.width == wide && params.height == tall) return
        params.width = wide
        params.height = tall
        apply()
    }

    override fun dismiss(item: IslandItem) = onDismiss(item)

    override fun held(key: String?) = onHeld(key)

    override fun typing(on: Boolean) {
        flag(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, !on)
        if (!on) return
        val field = view.typingView ?: return
        field.post { showKeyboard(field) }
    }

    private fun showKeyboard(field: View) {
        field.requestFocus()
        // The window has to own the keyboard first, a moment after it may have focus.
        field.postDelayed({
            service.getSystemService(InputMethodManager::class.java)?.showSoftInput(field, 0)
        }, KEYBOARD_DELAY_MS)
    }

    // A window above the status bar is never told that the bar is gone, so
    // while there is something to show it is looked up now and then.
    private fun watchFullscreen() {
        view.removeCallbacks(watch)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val hidden = !manager.currentWindowMetrics.windowInsets.isVisible(WindowInsets.Type.statusBars())
        if (hidden != fullscreen) {
            fullscreen = hidden
            refresh()
        }
        if (showing && allowed) view.postDelayed(watch, WATCH_MS)
    }

    private fun flag(flag: Int, on: Boolean) {
        val flags = if (on) params.flags or flag else params.flags and flag.inv()
        if (flags == params.flags) return
        params.flags = flags
        apply()
    }

    private fun apply() {
        if (added) runLogged("update island") { manager.updateViewLayout(view, params) }
    }

    // Around the camera, or under the status bar.
    private fun place() {
        val camera = camera()
        val gap = IslandViews.dp(context, GAP_DP)
        val capsule = IslandViews.dp(context, IslandMotion.CAPSULE_HEIGHT_DP)
        val bar = statusBar()
        view.setHole(if (below || camera == null) gap * 2 else camera.width() + gap)
        params.y = when {
            below -> bar + gap
            camera != null -> camera.centerY() - capsule / 2
            else -> (bar - capsule) / 2
        }.coerceAtLeast(0)
    }

    // The camera's hole, when it is one in the middle of the top edge.
    private fun camera(): Rect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val middle = service.resources.displayMetrics.widthPixels / 2
        return service.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
            ?.cutout?.boundingRectTop?.takeIf { !it.isEmpty && middle in it.left..it.right }
    }

    private fun statusBar(): Int {
        val usual = IslandViews.dp(context, STATUS_BAR_DP)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return usual
        return manager.maximumWindowMetrics.windowInsets
            .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top.takeIf { it > 0 } ?: usual
    }

    private fun layoutParams() = WindowManager.LayoutParams(
        1, 1,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        title = "KilonovaIsland"
        layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            fitInsetsTypes = 0
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private companion object {
        const val GAP_DP = 8
        const val STATUS_BAR_DP = 24
        const val KEYBOARD_DELAY_MS = 100L
        const val WATCH_MS = 700L
    }
}
