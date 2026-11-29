package com.supernova.launcher.fork.categories

import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// An app's menu puts it into folders and takes it out by ticks.
class CategoryMembershipTest {

    private fun folder(id: String, vararg members: String, smart: Boolean = false) =
        DrawerGroup(id, members.toSet(), type = DrawerGroupType.FOLDER, smart = smart, id = id)

    private fun tab(id: String, vararg members: String) =
        DrawerGroup(id, members.toSet(), type = DrawerGroupType.TAB, id = id)

    @Test
    fun aTickPutsTheAppIn() {
        val out = CategoryMembership.apply(listOf(folder("a"), folder("b")), "app", setOf("a"))
        assertTrue("app" in out[0].members)
        assertFalse("app" in out[1].members)
    }

    @Test
    fun anUntickTakesTheAppOut() {
        val out = CategoryMembership.apply(listOf(folder("a", "app")), "app", emptySet())
        assertTrue(out[0].members.isEmpty())
    }

    @Test
    fun aMoveIsAnUntickOnTheOldFolder() {
        val out = CategoryMembership.apply(listOf(folder("a", "app"), folder("b")), "app", setOf("b"))
        assertFalse("app" in out[0].members)
        assertTrue("app" in out[1].members)
    }

    @Test
    fun theAppCanSitInSeveralFolders() {
        val out = CategoryMembership.apply(listOf(folder("a"), folder("b")), "app", setOf("a", "b"))
        assertTrue(out.all { "app" in it.members })
    }

    @Test
    fun aSmartFolderThatChangesIsTheUsersNow() {
        val out = CategoryMembership.apply(listOf(folder("a", smart = true)), "app", setOf("a"))
        assertFalse(out[0].smart)
    }

    @Test
    fun aSmartFolderThatStaysKeepsItsFlag() {
        val out = CategoryMembership.apply(listOf(folder("a", "app", smart = true)), "app", setOf("a"))
        assertTrue(out[0].smart)
    }

    @Test
    fun tabsAreLeftAlone() {
        val out = CategoryMembership.apply(listOf(tab("t", "app")), "app", emptySet())
        assertTrue("app" in out[0].members)
    }

    @Test
    fun otherAppsStayWhereTheyAre() {
        val out = CategoryMembership.apply(listOf(folder("a", "other")), "app", setOf("a"))
        assertEquals(setOf("other", "app"), out[0].members)
    }

    @Test
    fun theCurrentFoldersAreTheOnesTheAppSitsIn() {
        val groups = listOf(folder("a", "app"), folder("b"), tab("t", "app"))
        assertEquals(setOf("a"), CategoryMembership.current(groups, "app"))
    }
}
