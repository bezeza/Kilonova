package com.supernova.launcher.fork.dialogs

import android.app.Activity
import android.app.Dialog
import android.content.Context
import androidx.annotation.StringRes
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * A yes/no dialog that can't take the launcher down.
 *
 * MaterialAlertDialogBuilder throws unless the context's theme carries AppCompat's colours. The
 * pre-release «Баголов» check caught that on Android 9 (release build, "don't keep activities"): a
 * home swipe bound to Recents asked for accessibility and the launcher closed. Where the Material
 * builder refuses the context, the platform's own dialog says the same; an activity on its way out
 * gets no dialog.
 */
object SafeAlert {

    fun canUseMaterial(context: Context): Boolean = runCatching { MaterialAlertDialogBuilder(context) }.isSuccess

    @Suppress("LongParameterList")
    fun create(
        context: Context,
        @StringRes title: Int,
        @StringRes message: Int,
        @StringRes yes: Int,
        @StringRes no: Int,
        onYes: () -> Unit,
    ): Dialog? {
        if (context is Activity && (context.isFinishing || context.isDestroyed)) return null
        val material = runCatching { MaterialAlertDialogBuilder(context) }.getOrNull()
        return material?.setTitle(title)
            ?.setMessage(message)
            ?.setPositiveButton(yes) { _, _ -> onYes() }
            ?.setNegativeButton(no, null)
            ?.create()
            ?: platform(context, title, message, yes, no, onYes)
    }

    // The one platform builder in the app, allowed in SourceRulesTest: it needs no theme of ours.
    @Suppress("LongParameterList")
    private fun platform(
        context: Context,
        @StringRes title: Int,
        @StringRes message: Int,
        @StringRes yes: Int,
        @StringRes no: Int,
        onYes: () -> Unit,
    ): Dialog = android.app.AlertDialog.Builder(context)
        .setTitle(title)
        .setMessage(message)
        .setPositiveButton(yes) { _, _ -> onYes() }
        .setNegativeButton(no, null)
        .create()
}
