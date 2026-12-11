package com.supernova.launcher.fork.island

// Which notifications become part of the island, from the few facts about
// each that decide it.
object IslandSorting {

    @Suppress("LongParameterList") // named at every call
    class Facts(
        val ongoing: Boolean = false,
        val groupSummary: Boolean = false,
        val media: Boolean = false,
        val call: Boolean = false,
        val message: Boolean = false,
        val ownMessage: Boolean = false,
        val progress: Boolean = false,
        val clock: Boolean = false,
        // Would it make a sound or light up now: silent channels and Do Not Disturb say no.
        val alerts: Boolean = true
    )

    fun kindOf(facts: Facts): IslandKind? = when {
        // Music comes from the media session, with its buttons.
        facts.groupSummary || facts.media -> null
        facts.call -> IslandKind.CALL.takeIf { facts.ongoing }
        facts.message -> IslandKind.MESSAGE.takeIf { facts.alerts && !facts.ownMessage && !facts.ongoing }
        facts.ongoing && (facts.progress || facts.clock) -> IslandKind.PROGRESS
        else -> null
    }

    // Percent done, or null when the notification doesn't say how far it is.
    fun percent(value: Int, max: Int): Int? =
        if (max <= 0) null else (value.coerceIn(0, max) * PERCENT.toLong() / max).toInt()

    private const val PERCENT = 100
}
