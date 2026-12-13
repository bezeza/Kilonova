package com.supernova.launcher.fork.notifications

// The order the notification card goes through an app's notifications,
// newest first. A swipe takes the one on top away: cleared, as the shade
// would, or, for one the app keeps in the shade, moved to the back.
internal class NotificationQueue<T>(items: List<T>, private val clearable: (T) -> Boolean) {

    private val items = ArrayDeque(items)

    val current: T? get() = items.firstOrNull()

    val size: Int get() = items.size

    // A lone one the shade keeps has nowhere to go.
    val swipeable: Boolean get() = items.size > 1 || current?.let(clearable) == true

    // All of them in order, for the opened list.
    val all: List<T> get() = items.toList()

    // One taken out of the list by its own swipe; false when it is not there or the app keeps it.
    fun remove(item: T): Boolean = clearable(item) && items.remove(item)

    // Everything that can be cleared, gone; the ones the app keeps stay. Returns what went.
    fun clearAll(): List<T> {
        val gone = items.filter(clearable)
        items.removeAll(gone.toSet())
        return gone
    }

    // The one swiped away, to clear when clearable; null with none left.
    fun swipe(): T? {
        val top = items.removeFirstOrNull() ?: return null
        if (!clearable(top)) items.addLast(top)
        return top
    }
}
