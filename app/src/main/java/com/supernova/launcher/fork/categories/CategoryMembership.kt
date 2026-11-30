package com.supernova.launcher.fork.categories

import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType

// Which folders (categories) an app sits in, as its menu sets it: a tick puts it in, an untick takes it out, so a
// move is an untick on the old one. Plain data, so it is testable without a view.
internal object CategoryMembership {

    // The groups with app [key] in exactly the folders of [wanted] (their ids). Tabs are left alone. A folder that
    // changes is the user's now (not smart), or the next regeneration of the smart ones would undo it; one that
    // stays as it is keeps its flag.
    fun apply(groups: List<DrawerGroup>, key: String, wanted: Set<String>): List<DrawerGroup> =
        groups.map { group ->
            val has = key in group.members
            val wants = group.id in wanted
            when {
                group.type != DrawerGroupType.FOLDER -> group
                wants && !has -> group.copy(members = group.members + key, smart = false)
                !wants && has -> group.copy(members = group.members - key, smart = false)
                else -> group
            }
        }

    // [key] put into the group [id] that was just made for it, whether a folder or (the sheet allows it) a tab.
    fun joined(groups: List<DrawerGroup>, id: String, key: String): List<DrawerGroup> =
        groups.map { if (it.id == id) it.copy(members = it.members + key) else it }

    // The ids of the folders [key] sits in now: what the picker starts ticked on.
    fun current(groups: List<DrawerGroup>, key: String): Set<String> =
        groups.filter { it.type == DrawerGroupType.FOLDER && key in it.members }.mapTo(mutableSetOf()) { it.id }
}
