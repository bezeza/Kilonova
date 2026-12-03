package com.supernova.launcher.fork.tabs

import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.util.TypedValue
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs

// What the drawer's tabs read, for the drawer, its preview and the places naming the All tab.
object DrawerTabLabels {

    fun all(context: Context, prefs: LauncherPrefs): String =
        DrawerTabOptions.decode(prefs.drawerTabOptions).allName.ifEmpty { context.getString(R.string.drawer_all) }

    // The label at the chosen size. A span travels with the text, so the tab keeps
    // it however often TabLayout restyles its view.
    fun sized(context: Context, prefs: LauncherPrefs, label: String): CharSequence {
        val size = DrawerTabOptions.decode(prefs.drawerTabOptions).textSize
        if (size == 0) return label
        val px = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, size.toFloat(), context.resources.displayMetrics
        ).toInt()
        return SpannableString(label).apply {
            setSpan(AbsoluteSizeSpan(px), 0, length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        }
    }
}
