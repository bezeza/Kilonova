package com.supernova.launcher.fork.categories

import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import org.junit.Assert.assertEquals
import org.junit.Test

class SmartClaimsTest {

    private fun group(type: DrawerGroupType, vararg members: String, smart: Boolean = false, keep: Boolean? = null) =
        DrawerGroup(name = "g", members = members.toSet(), type = type, smart = smart, keepInMain = keep)

    private fun claimed(vararg groups: DrawerGroup) =
        SmartClaims.claimed(groups.toList()) { it.keepInMain != true }

    @Test
    fun anAppInTheUsersTabIsNotSortedAgain() {
        assertEquals(setOf("game"), claimed(group(DrawerGroupType.TAB, "game", keep = false)))
    }

    @Test
    fun aTabThatKeepsItsAppsOnTheMainListDoesNotClaimThem() {
        assertEquals(emptySet<String>(), claimed(group(DrawerGroupType.TAB, "game", keep = true)))
    }

    @Test
    fun theUsersFolderClaimsItsAppsEitherWay() {
        assertEquals(setOf("game"), claimed(group(DrawerGroupType.FOLDER, "game", keep = true)))
    }

    @Test
    fun aSmartFolderClaimsNothing() {
        assertEquals(emptySet<String>(), claimed(group(DrawerGroupType.FOLDER, "game", smart = true)))
    }
}
