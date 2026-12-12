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

    // The one swiped away, to clear when clearable; null with none left.
    fun swipe(): T? {
        val top = items.removeFirstOrNull() ?: return null
        if (!clearable(top)) items.addLast(top)
        return top
    }
}
