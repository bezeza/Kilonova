package com.supernova.launcher.fork.island

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IslandQueueTest {

    private data class Entry(
        override val key: String,
        override val kind: IslandKind,
        override val since: Long = 0,
        override val until: Long? = null
    ) : IslandEntry

    private fun keys(
        vararg entries: Entry,
        off: Set<String> = emptySet(),
        dismissed: Set<String> = emptySet(),
        held: String? = null,
        now: Long = 100
    ) = IslandQueue.order(entries.toList(), off, dismissed, held, now).map { it.key }

    @Test
    fun aCallComesFirstAndMusicLast() {
        assertEquals(
            listOf("call", "chat", "file", "song"),
            keys(
                Entry("song", IslandKind.MEDIA), Entry("file", IslandKind.PROGRESS),
                Entry("chat", IslandKind.MESSAGE), Entry("call", IslandKind.CALL)
            )
        )
    }

    @Test
    fun theNewestOfAKindComesFirst() {
        assertEquals(
            listOf("new", "old"),
            keys(Entry("old", IslandKind.PROGRESS, 1), Entry("new", IslandKind.PROGRESS, 2))
        )
    }

    @Test
    fun noMoreThanFour() {
        assertEquals(4, keys(*Array(6) { Entry("$it", IslandKind.PROGRESS) }).size)
    }

    @Test
    fun anEntryLeavesWhenItsTimeIsUpUnlessItsCardIsOpen() {
        val chat = Entry("chat", IslandKind.MESSAGE, until = 100)
        assertEquals(emptyList<String>(), keys(chat))
        assertEquals(listOf("chat"), keys(chat, held = "chat"))
        assertEquals(listOf("chat"), keys(chat, now = 99))
    }

    @Test
    fun aKindTurnedOffIsLeftOut() {
        assertEquals(emptyList<String>(), keys(Entry("song", IslandKind.MEDIA), off = setOf("MEDIA")))
    }

    @Test
    fun aMessageSwipedAwayDoesNotHideTheNextOne() {
        val first = Entry("chat", IslandKind.MESSAGE, since = 1)
        val gone = setOf(IslandQueue.dismissId(first))
        assertEquals(emptyList<String>(), keys(first, dismissed = gone))
        assertEquals(listOf("chat"), keys(first.copy(since = 2), dismissed = gone))
    }

    @Test
    fun theNextEndIsTheSoonestStillAhead() {
        val entries = listOf(
            Entry("a", IslandKind.MESSAGE, until = 90), Entry("b", IslandKind.MESSAGE, until = 300),
            Entry("c", IslandKind.STATUS, until = 200), Entry("d", IslandKind.MEDIA)
        )
        assertEquals(200L, IslandQueue.nextEnd(entries, 100))
        assertNull(IslandQueue.nextEnd(entries, 300))
    }
}
