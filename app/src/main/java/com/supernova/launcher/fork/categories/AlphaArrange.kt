package com.supernova.launcher.fork.categories

import com.supernova.launcher.fork.frequent.FrequentTile
import java.text.Collator

// "Arrange by name": the tiles stood anew in the order of their names, once. Each keeps its size, and can be
// moved by hand afterwards. The Frequent tile leads and "Other apps" closes, whatever they are called.
internal object AlphaArrange {

    class Named(val id: String, val name: String, val size: CategorySize)

    fun cells(tiles: List<Named>, columns: Int, collator: Collator = Collator.getInstance()): List<Placed> {
        val ordered = tiles.sortedWith(
            compareBy<Named> { rank(it.id) }.thenComparator { a, b -> collator.compare(a.name, b.name) }
        )
        return CellFlow.legacy(ordered.map { Entry(it.id, it.size) }, columns)
    }

    private fun rank(id: String): Int = when {
        FrequentTile.isFrequent(id) -> 0
        id == OTHER_APPS_ID -> 2
        else -> 1
    }
}
