package com.supernova.launcher.fork.notifications

// How many lines of a notification's text the card in an app's menu shows. One is what it always was; a long message
// from a messenger is cut at the end of its last line. The title stays on one line. HIDDEN shows no text at all,
// only the title (the sender or the app), for a phone that lies where others look. FULL is capped, or one long message
// would stretch the menu over the whole screen.
@kotlinx.serialization.Serializable(with = NotificationTextLines.Names::class)
enum class NotificationTextLines(val max: Int) {
    HIDDEN(0),
    ONE(1),
    TWO(2),
    THREE(THREE_MAX),
    FULL(FULL_MAX);

    // Its name in the store and in a backup, read back leniently.
    object Names : com.supernova.launcher.data.SettingEnumSerializer<NotificationTextLines>(
        "NotificationTextLines", entries, ONE
    )
}

private const val THREE_MAX = 3
private const val FULL_MAX = 12

@androidx.annotation.StringRes
fun notificationTextLinesLabel(lines: NotificationTextLines): Int = when (lines) {
    NotificationTextLines.HIDDEN -> com.supernova.launcher.R.string.fork_popup_notification_lines_hidden
    NotificationTextLines.ONE -> com.supernova.launcher.R.string.fork_popup_notification_lines_one
    NotificationTextLines.TWO -> com.supernova.launcher.R.string.fork_popup_notification_lines_two
    NotificationTextLines.THREE -> com.supernova.launcher.R.string.fork_popup_notification_lines_three
    NotificationTextLines.FULL -> com.supernova.launcher.R.string.fork_popup_notification_lines_full
}
