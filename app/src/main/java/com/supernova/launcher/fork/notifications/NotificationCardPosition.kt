package com.supernova.launcher.fork.notifications

// Where the notification card stands in an app's menu: on top, as the
// notification lines did, or at the bottom, within a thumb's reach when the
// menu opens above an icon in the dock (asked for on 4PDA).
@kotlinx.serialization.Serializable(with = NotificationCardPosition.Names::class)
enum class NotificationCardPosition {
    TOP,
    BOTTOM;

    // Its name in the store and in a backup, read back leniently.
    object Names : com.supernova.launcher.data.SettingEnumSerializer<NotificationCardPosition>(
        "NotificationCardPosition", entries, BOTTOM
    )
}

// What a card is drawn in, where it stands and how much of a text it shows.
class CardLook(val textColor: Int, val position: NotificationCardPosition, val textLines: NotificationTextLines)

@androidx.annotation.StringRes
fun notificationCardPositionLabel(position: NotificationCardPosition): Int = when (position) {
    NotificationCardPosition.TOP -> com.supernova.launcher.R.string.fork_popup_notification_card_top
    NotificationCardPosition.BOTTOM -> com.supernova.launcher.R.string.fork_popup_notification_card_bottom
}
