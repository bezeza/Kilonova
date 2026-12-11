package com.supernova.launcher.fork.categories

import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType

// The apps Smart Folders leave alone because the user has already put them somewhere: in a folder of their own, or in
// a tab of their own that takes them off the main list. A tab that keeps its apps on the main list is a second place
// for them, so those may still be sorted into a folder. Plain, so it is testable without a device.
internal object SmartClaims {

    fun claimed(groups: List<DrawerGroup>, leavesMainList: (DrawerGroup) -> Boolean): Set<String> =
        groups.filter { !it.smart && (it.type == DrawerGroupType.FOLDER || leavesMainList(it)) }
            .flatMapTo(HashSet()) { it.members }
}
