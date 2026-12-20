package com.supernova.launcher.fork.categories

import android.content.Context
import android.content.Intent
import com.supernova.launcher.SettingsActivity

// "Name and apps" of a category: straight to its own page in Settings > Drawer groups (name, icon, apps), as the
// drawer folder menu's "Edit" opens it. That menu itself is not shown: its "Add to home screen" put a copy of the
// folder on the home screen, where the user wanted the tile.
internal object GroupPage {
    fun open(context: Context, groupId: String) {
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_DRAWER_GROUP, groupId)
        )
    }
}
