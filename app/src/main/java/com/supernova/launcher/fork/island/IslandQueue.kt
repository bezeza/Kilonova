package com.supernova.launcher.fork.island

// What the island can show, most pressing first.
enum class IslandKind { CALL, MESSAGE, STATUS, PROGRESS, MEDIA }

// One thing the island may show. `since` is when it appeared, `until` when it
// leaves by itself (null: it stays while its source does).
interface IslandEntry {
    val key: String
    val kind: IslandKind
    val since: Long
    val until: Long?
}

// Which entries the island shows, and in what order.
object IslandQueue {

    const val MAX = 4

    // What a swipe away hides: a message only itself, so the next one in the
    // same chat shows; anything else until its source ends.
    fun dismissId(entry: IslandEntry): String =
        if (entry.kind == IslandKind.MESSAGE) "${entry.key}@${entry.since}" else entry.key

    // `held` is the entry whose card is open: its time doesn't run out.
    fun <T : IslandEntry> order(
        entries: List<T>,
        off: Set<String>,
        dismissed: Set<String>,
        held: String?,
        now: Long
    ): List<T> = entries
        .filter { it.kind.name !in off && dismissId(it) !in dismissed }
        .filter { it.key == held || alive(it, now) }
        .sortedWith(compareBy<T> { it.kind }.thenByDescending { it.since })
        .take(MAX)

    // When the next entry runs out, or null if none will.
    fun nextEnd(entries: List<IslandEntry>, now: Long): Long? =
        entries.mapNotNull { it.until }.filter { it > now }.minOrNull()

    private fun alive(entry: IslandEntry, now: Long): Boolean = entry.until.let { it == null || it > now }
}
