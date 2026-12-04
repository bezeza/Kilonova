package com.supernova.launcher.ui

import android.content.Context
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.fork.welcome.SafeLocales

/**
 * The interface language, chosen inside the launcher. It is a per-app locale
 * (AppCompatDelegate), so it survives restarts and shows up in Android 13+
 * "App languages" too. Language names are written in their own language.
 */
object AppLanguage {
    // BCP-47 tag to the name shown in the list; an empty tag follows the system.
    internal val choices = listOf(
        "en" to "English",
        "uk" to "Українська",
        "ru" to "Русский"
    )

    // The Odesa variant of Russian is gone. Whoever had it picked gets Ukrainian
    // instead of the system's guess: null for every other tag.
    internal fun replacementFor(tag: String): String? =
        if (tag.contains("odesa", ignoreCase = true)) "uk" else null

    // Once at start: a removed language that is still the app's locale is swapped.
    fun migrateRemoved() {
        val replacement = replacementFor(currentTag()) ?: return
        SafeLocales.apply(replacement) // Fork: a refusal must not crash the start
    }

    private fun currentTag(): String =
        AppCompatDelegate.getApplicationLocales().toLanguageTags()

    fun currentLabel(context: Context): String {
        val tag = currentTag()
        return choices.firstOrNull { it.first.equals(tag, ignoreCase = true) }?.second
            ?: context.getString(R.string.language_system)
    }

    fun showPicker(activity: AppCompatActivity) {
        val labels = (listOf(activity.getString(R.string.language_system)) + choices.map { it.second })
            .toTypedArray()
        val tag = currentTag()
        val checked = choices.indexOfFirst { it.first.equals(tag, ignoreCase = true) } + 1
        MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.language)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                dialog.dismiss()
                val picked = if (which == 0) "" else choices[which - 1].first
                if (!SafeLocales.apply(picked)) { // Fork
                    Toast.makeText(activity, R.string.fork_language_refused, Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
