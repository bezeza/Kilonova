package com.supernova.launcher.fork.welcome

import android.content.Context
import androidx.core.content.edit

// The first run's page, kept past the activity: once this is the home app, a press on Home clears the wizard away,
// and it opened again on the welcome page.
internal object WizardPlace {

    private const val KEY = "wizard_step"

    fun save(context: Context, step: Int) = store(context).edit { putInt(KEY, step) }

    fun read(context: Context, fallback: Int): Int = store(context).getInt(KEY, fallback)

    fun clear(context: Context) = store(context).edit { remove(KEY) }

    private fun store(context: Context) = context.getSharedPreferences("fork_welcome", Context.MODE_PRIVATE)
}
