package com.supernova.launcher.fork.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The card goes through every notification, not two: a swipe clears the
// one on top and the next comes up; one the app keeps goes to the back.
class NotificationQueueTest {

    @Test
    fun aSwipeBringsTheNextUntilNoneIsLeft() {
        val queue = NotificationQueue(listOf("a", "b", "c")) { true }
        assertEquals("a", queue.current)
        assertEquals("a", queue.swipe())
        assertEquals("b", queue.current)
        assertEquals(2, queue.size)
        queue.swipe()
        queue.swipe()
        assertNull(queue.current)
        assertNull(queue.swipe())
    }

    @Test
    fun oneTheAppKeepsGoesToTheBack() {
        val queue = NotificationQueue(listOf("kept", "b")) { it != "kept" }
        assertEquals("kept", queue.swipe())
        assertEquals("b", queue.current)
        assertEquals(2, queue.size)
        queue.swipe()
        assertEquals("kept", queue.current)
        assertEquals(1, queue.size)
    }

    @Test
    fun aLoneOneTheAppKeepsCannotBeSwiped() {
        assertFalse(NotificationQueue(listOf("kept")) { false }.swipeable)
        assertTrue(NotificationQueue(listOf("a")) { true }.swipeable)
        assertTrue(NotificationQueue(listOf("kept", "kept2")) { false }.swipeable)
        assertFalse(NotificationQueue(emptyList<String>()) { true }.swipeable)
    }

    @Test
    fun clearAllTakesEverythingTheAppDoesNotKeep() {
        val queue = NotificationQueue(listOf("a", "kept", "b")) { it != "kept" }
        assertEquals(listOf("a", "b"), queue.clearAll())
        assertEquals(listOf("kept"), queue.all)
        assertEquals(emptyList<String>(), queue.clearAll())
    }

    @Test
    fun aRowOfTheOpenedListGoesOnItsOwn() {
        val queue = NotificationQueue(listOf("a", "kept", "b")) { it != "kept" }
        assertTrue(queue.remove("b"))
        assertFalse(queue.remove("kept"))
        assertFalse(queue.remove("zzz"))
        assertEquals(listOf("a", "kept"), queue.all)
    }
}
