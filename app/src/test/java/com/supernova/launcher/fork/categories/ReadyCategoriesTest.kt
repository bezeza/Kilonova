package com.supernova.launcher.fork.categories

import com.supernova.launcher.data.SmartCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadyCategoriesTest {

    // An app is its key; the letter before the dash says its category.
    private fun categoryOf(app: String): SmartCategory? = when (app.substringBefore('-')) {
        "g" -> SmartCategory.GAMES
        "s" -> SmartCategory.SOCIAL
        else -> null
    }

    private fun offers(claimed: Set<String> = emptySet(), taken: Set<String> = emptySet()) = ReadyCategories.offers(
        listOf("s-chat", "g-one", "x-other", "g-two"), claimed, taken,
        CategorySorting(::categoryOf, { it }, { it.name })
    )

    @Test
    fun theCategoriesWithAppsInTheListsOrder() {
        val offers = offers()
        assertEquals(listOf(SmartCategory.GAMES, SmartCategory.SOCIAL), offers.map { it.category })
        assertEquals(setOf("g-one", "g-two"), offers.first().members)
    }

    @Test
    fun anAppOfTheUsersOwnFolderStaysThere() {
        assertEquals(listOf(SmartCategory.GAMES), offers(claimed = setOf("s-chat")).map { it.category })
    }

    @Test
    fun aNameAlreadyThereIsNotOfferedAgain() {
        assertEquals(listOf(SmartCategory.SOCIAL), offers(taken = setOf("games")).map { it.category })
        assertTrue(offers(taken = setOf("Games", "Social")).isEmpty())
    }
}
