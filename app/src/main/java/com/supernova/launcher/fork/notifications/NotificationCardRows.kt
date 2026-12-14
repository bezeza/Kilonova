package com.supernova.launcher.fork.notifications

import android.content.Context
import android.graphics.drawable.Drawable
import android.os.UserHandle
import com.supernova.launcher.Diagnostics
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.notification.NotificationPreview
import com.supernova.launcher.notification.SupernovaNotificationListener
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.PendingStarts
import com.supernova.launcher.ui.SupernovaPopupMenu
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsSection

// The notification card in an app's menu, and its switch on the Popup page,
// after "Notifications in popup". Off, the menu shows the lines it did.
object NotificationCardRows {

    fun add(
        context: Context,
        menu: SupernovaPopupMenu,
        packageName: String,
        user: UserHandle,
        look: CardLook
    ) {
        val previews = SupernovaNotificationListener.allPreviewsFor(packageName, user.hashCode())
        if (previews.isEmpty()) return
        val packages = context.packageManager
        val icon = runCatching { packages.getUserBadgedIcon(packages.getApplicationIcon(packageName), user) }
            .getOrNull()
        val card = NotificationCard(
            context, previews, icon, look.textColor, look.textLines,
            onOpen = { preview ->
                // The app's own tap intent; a stale one just no-ops.
                runCatching { preview.contentIntent?.let(PendingStarts::send) }
                    .onFailure { Diagnostics.caught("open notification", it) }
                menu.dismiss()
            },
            onClear = { preview -> preview.clearKey?.let(SupernovaNotificationListener::clear) }
        )
        val atBottom = look.position == NotificationCardPosition.BOTTOM
        val remove = menu.addNotificationPanel(card, atBottom)
        card.onEmpty = remove
        card.onResized = menu::refitToContent
    }

    // The settings preview's card: a made-up notification, shown as one of
    // two, inert.
    fun preview(
        context: Context,
        menu: SupernovaPopupMenu,
        made: NotificationPreview,
        icon: Drawable?,
        look: CardLook
    ) {
        val card = NotificationCard(
            context, listOf(made, made), icon, look.textColor, look.textLines, onOpen = {}, onClear = {}
        )
        menu.addNotificationPanel(card, look.position == NotificationCardPosition.BOTTOM)
    }

    // `position` is the choice row under the switch, built where the choice rows are.
    fun addTo(
        section: SettingsSection,
        viewModel: LauncherViewModel,
        position: SettingItem,
        textLines: SettingItem
    ): SettingsSection {
        val at = section.items.indexOfFirst { it is SettingItem.Toggle && it.title == R.string.popup_notifications }
        if (at < 0) return section
        val items = section.items.toMutableList()
        items.add(
            at + 1,
            SettingItem.Toggle(
                R.string.fork_popup_notification_card,
                get = { it.popupNotificationCard },
                set = { viewModel.set(Pref.popupNotificationCard, it) },
                subtitle = R.string.fork_popup_notification_card_summary,
                visibleIf = { it.popupNotifications }
            )
        )
        items.add(at + 2, position)
        items.add(at + 3, textLines)
        return SettingsSection(section.title, items)
    }
}
