package com.supernova.launcher.fork.categories

// What the drawer lends for ordering: by name, by launches, and the key that
// ties an app to the folder's members.
internal class Orderings<T>(
    val alphabetical: (List<T>) -> List<T>,
    val byUse: (List<T>) -> List<T>,
    val keyOf: (T) -> String
)

// A category's apps in the order its option asks for. Plain, so it can be
// tested with strings for apps.
internal object CategoryOrder {

    fun <T> apply(
        apps: List<T>,
        sort: CategorySort,
        members: List<String>,
        orderings: Orderings<T>,
        big: List<String> = emptyList()
    ): List<T> {
        val sorted = when (sort) {
            CategorySort.DRAWER -> apps
            CategorySort.MANUAL -> manual(apps, members, orderings.keyOf)
            CategorySort.ALPHA -> orderings.alphabetical(apps)
            CategorySort.FREQUENCY -> orderings.byUse(apps)
        }
        return bigFirst(sorted, big, orderings.keyOf)
    }

    // The apps chosen as large icons first, in the order chosen, then the rest as the sort left them.
    fun <T> bigFirst(apps: List<T>, big: List<String>, keyOf: (T) -> String): List<T> {
        if (big.isEmpty()) return apps
        val rank = big.withIndex().associate { it.value to it.index }
        val (first, rest) = apps.partition { keyOf(it) in rank }
        return first.sortedBy { rank.getValue(keyOf(it)) } + rest
    }

    // The folder's members as stored; an app it does not list goes last, in the order it came.
    fun <T> manual(apps: List<T>, members: List<String>, keyOf: (T) -> String): List<T> {
        val rank = members.withIndex().associate { it.value to it.index }
        return apps.sortedBy { rank[keyOf(it)] ?: Int.MAX_VALUE }
    }
}
