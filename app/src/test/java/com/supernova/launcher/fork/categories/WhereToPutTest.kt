package com.supernova.launcher.fork.categories

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Which new apps are nowhere yet, and so get the "+".
class WhereToPutTest {

    private val icon = LauncherItem(id = "1", itemType = ItemType.APP, packageName = "pkg", userSerial = 0L)

    private fun folder(member: String) =
        DrawerGroup("Work", setOf(member), id = "w", type = DrawerGroupType.FOLDER)

    private fun nowhere(folders: List<DrawerGroup> = emptyList(), items: List<LauncherItem> = emptyList()) =
        WhereToPut.isNowhere(WhereToPut.App("key", "pkg", "Main", 0L), folders, items)

    @Test
    fun anAppInNothingIsNowhere() {
        assertTrue(nowhere())
        assertTrue(nowhere(folders = listOf(folder("other"))))
    }

    @Test
    fun anAppOfACategoryIsPlaced() {
        assertFalse(nowhere(folders = listOf(folder("key"))))
    }

    @Test
    fun aTabIsNoPlace() {
        val tab = DrawerGroup("Tab", setOf("key"), id = "t", type = DrawerGroupType.TAB)
        assertTrue(nowhere(folders = listOf(tab)))
    }

    @Test
    fun anIconOnTheHomeScreenOrInTheDockIsAPlace() {
        assertFalse(nowhere(items = listOf(icon)))
        assertFalse(nowhere(items = listOf(icon.copy(container = ContainerType.DOCK))))
    }

    @Test
    fun anotherAppOfTheSamePackageIsNotThisApp() {
        assertTrue(nowhere(items = listOf(icon.copy(className = "Settings"))))
        assertFalse(nowhere(items = listOf(icon.copy(className = "Main"))))
    }

    @Test
    fun anIconOfAnotherProfileIsNotThisApp() {
        assertTrue(nowhere(items = listOf(icon.copy(userSerial = 10L))))
    }
}
