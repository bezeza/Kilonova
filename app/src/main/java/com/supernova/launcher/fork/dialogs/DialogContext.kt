package com.supernova.launcher.fork.dialogs

import android.app.Activity
import android.content.Context
import android.view.ContextThemeWrapper
import com.supernova.launcher.R

/**
 * The context to build a MaterialAlertDialogBuilder on.
 *
 * Material's builder throws unless the theme carries AppCompat's colorPrimary. The pre-release
 * «Баголов» check caught that once on Android 9 (release build, "don't keep activities"): a home
 * swipe bound to Recents asked for accessibility and the launcher closed. Where the theme lacks
 * it, the dialog gets the app's own theme on top; an activity on its way out gets no dialog.
 */
object DialogContext {

    fun of(context: Context): Context? {
        if (context is Activity && (context.isFinishing || context.isDestroyed)) return null
        return if (hasAppCompatTheme(context)) context else ContextThemeWrapper(context, R.style.Theme_Supernova)
    }

    fun hasAppCompatTheme(context: Context): Boolean {
        val a = context.obtainStyledAttributes(intArrayOf(androidx.appcompat.R.attr.colorPrimary))
        return try {
            a.hasValue(0)
        } finally {
            a.recycle()
        }
    }
}
