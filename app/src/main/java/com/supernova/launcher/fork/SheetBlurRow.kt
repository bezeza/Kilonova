package com.supernova.launcher.fork

import android.content.Context
import android.widget.SeekBar
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.Steppers
import com.supernova.launcher.ui.WindowBlur
import com.supernova.launcher.ui.settings.StylePickerSheet
import com.supernova.launcher.ui.theme.SurfaceId

// The App drawer's Background blur under the opacity in its colour sheet (asked on 4PDA): the same setting as
// on the drawer's page. Only where the phone blurs behind a window; greyed at full opacity, which hides it.
class SheetBlurRow(
    private val context: Context,
    private val binding: SheetStylePickerBinding,
    private val viewModel: LauncherViewModel,
    surfaceId: SurfaceId
) {
    private val offered = surfaceId == SurfaceId.DRAWER && WindowBlur.canConfigure(context)

    init {
        if (offered) {
            binding.blurSeek.max = Pref.BG_BLUR_MAX
            binding.blurSeek.progress = viewModel.state.value.prefs.drawerBgBlur
            label(binding.blurSeek.progress)
            binding.blurSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) = label(progress)
                override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar) = save()
            })
            StylePickerSheet.nameSteppers(context, binding.blurDown, binding.blurUp, R.string.drawer_bg_blur)
            Steppers.bar(binding.blurDown, binding.blurSeek, -1, ::save) {}
            Steppers.bar(binding.blurUp, binding.blurSeek, 1, ::save) {}
        }
    }

    fun show(surfaceSlot: Boolean) {
        binding.blurRow.isVisible = offered && surfaceSlot
    }

    fun opacity(percent: Int) {
        val enabled = percent < FULL
        listOf(binding.blurSeek, binding.blurDown, binding.blurUp).forEach { it.isEnabled = enabled }
        binding.blurRow.alpha = if (enabled) 1f else DIMMED
    }

    private fun label(percent: Int) {
        binding.blurValue.text = if (percent == 0) {
            context.getString(R.string.mode_off)
        } else {
            context.getString(R.string.opacity_percent, percent)
        }
    }

    private fun save() = viewModel.set(Pref.drawerBgBlur, binding.blurSeek.progress)

    private companion object {
        const val FULL = 100
        const val DIMMED = 0.4f
    }
}
