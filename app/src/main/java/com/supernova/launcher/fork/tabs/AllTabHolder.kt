package com.supernova.launcher.fork.tabs

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R

// The All tab's row on the Drawer groups page.
internal class AllTabHolder(private val label: TextView, private val onRename: () -> Unit) :
    RecyclerView.ViewHolder(label) {

    fun bind(name: String) {
        label.text = name
        label.contentDescription = "$name, ${label.context.getString(R.string.fork_rename_tab)}"
        label.setOnClickListener { onRename() }
    }

    companion object {
        fun create(parent: ViewGroup, onRename: () -> Unit): AllTabHolder = AllTabHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_group_all_tab, parent, false) as TextView,
            onRename
        )
    }
}
