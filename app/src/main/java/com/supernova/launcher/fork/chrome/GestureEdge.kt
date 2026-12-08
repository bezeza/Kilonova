package com.supernova.launcher.fork.chrome

import android.content.Context
import android.widget.EdgeEffect
import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureDefaults
import com.supernova.launcher.ui.LauncherViewModel

// The home pager's right edge. A swipe left there runs its gesture when one is
// set, so the page must not stretch as well; with none set the stretch stays and
// says there is no next page. Asked on every pull: the pager keeps its edge
// effect while the setting can change.
class GestureEdge(context: Context, private val viewModel: LauncherViewModel) : EdgeEffect(context) {

    private fun taken(): Boolean {
        val bindings = GestureDefaults.decode(viewModel.state.value.prefs.gestureBindings)
        return (bindings[Gesture.SWIPE_LEFT]?.action ?: GestureAction.NONE) != GestureAction.NONE
    }

    override fun onPull(deltaDistance: Float) {
        if (!taken()) super.onPull(deltaDistance)
    }

    override fun onPull(deltaDistance: Float, displacement: Float) {
        if (!taken()) super.onPull(deltaDistance, displacement)
    }

    override fun onAbsorb(velocity: Int) {
        if (!taken()) super.onAbsorb(velocity)
    }
}
