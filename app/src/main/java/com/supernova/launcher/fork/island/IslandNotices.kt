package com.supernova.launcher.fork.island

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.os.Bundle
import android.os.SystemClock
import android.service.notification.NotificationListenerService.Ranking
import android.service.notification.NotificationListenerService.RankingMap
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.supernova.launcher.R
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.PendingStarts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// The notifications the island shows, read by the listener the badges already
// have. While the island is off nothing here runs.
object IslandNotices {

    private val state = MutableStateFlow<List<IslandItem>>(emptyList())
    val items: StateFlow<List<IslandItem>> = state

    @Volatile
    private var wanted = false

    // Asks the connected listener for a fresh read.
    @Volatile
    private var rescan: (() -> Unit)? = null

    // Whether a listener is connected, for what else waits on its access.
    val connected = MutableStateFlow(false)

    private val lock = Any()

    // When each was first seen: a message shows for a while from then.
    private val seen = HashMap<String, Long>()
    private var first = true

    fun want(on: Boolean) {
        synchronized(lock) {
            wanted = on
            seen.clear()
            first = true
            state.value = emptyList()
        }
        if (on) rescan?.invoke()
    }

    fun onConnected(rescan: () -> Unit) {
        this.rescan = rescan
        connected.value = true
    }

    fun onDisconnected() {
        rescan = null
        connected.value = false
        synchronized(lock) { state.value = emptyList() }
    }

    fun read(context: Context, active: Array<StatusBarNotification>, ranking: RankingMap?) {
        if (!wanted) return
        synchronized(lock) {
            if (!wanted) return
            val scratch = Ranking()
            val now = SystemClock.elapsedRealtime()
            val shown = active.mapNotNull { sbn ->
                val kind = IslandSorting.kindOf(factsOf(sbn.notification, alerts(sbn, ranking, scratch)))
                kind?.let { sbn to it }
            }
            seen.keys.retainAll(shown.mapTo(HashSet()) { (sbn, kind) -> seenId(sbn, kind) })
            state.value = shown.map { (sbn, kind) ->
                // Messages already there when the island comes on are old news.
                val at = seen.getOrPut(seenId(sbn, kind)) { if (first) 0L else now }
                IslandNoticeReader(context, sbn).item(kind, at)
            }
            first = false
        }
    }

    private fun seenId(sbn: StatusBarNotification, kind: IslandKind): String =
        if (kind == IslandKind.MESSAGE) "${sbn.key}@${sbn.postTime}" else sbn.key

    private fun alerts(sbn: StatusBarNotification, ranking: RankingMap?, scratch: Ranking): Boolean =
        ranking == null || !ranking.getRanking(sbn.key, scratch) ||
            scratch.importance >= NotificationManager.IMPORTANCE_DEFAULT && scratch.matchesInterruptionFilter()

    private fun factsOf(notification: Notification, alerts: Boolean): IslandSorting.Facts {
        val extras = notification.extras
        val messages = runCatching {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        }.getOrNull()
        return IslandSorting.Facts(
            ongoing = notification.flags and
                (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE) != 0,
            groupSummary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            media = extras.containsKey(Notification.EXTRA_MEDIA_SESSION),
            call = notification.category == Notification.CATEGORY_CALL,
            message = messages != null || notification.category == Notification.CATEGORY_MESSAGE,
            // The app re-posts the chat after a reply; the newest line is then the user's own.
            ownMessage = messages?.messages?.lastOrNull()?.let { it.person == null } ?: false,
            progress = extras.getInt(Notification.EXTRA_PROGRESS_MAX) > 0 ||
                extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE),
            clock = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER),
            alerts = alerts
        )
    }
}

// One notification as an island item.
@Suppress("TooManyFunctions") // one small reader per part of a notification
private class IslandNoticeReader(private val context: Context, private val sbn: StatusBarNotification) {

    private val notification = sbn.notification
    private val extras: Bundle = notification.extras

    fun item(kind: IslandKind, at: Long): IslandItem = IslandItem(
        key = sbn.key,
        kind = kind,
        since = at,
        until = if (kind == IslandKind.MESSAGE) at + IslandMotion.MESSAGE_SHOWN_MS else null,
        face = face(kind),
        actions = callActions().ifEmpty { postedActions() },
        open = notification.contentIntent?.let { intent -> { send { PendingStarts.send(intent) } } }
    )

    private fun face(kind: IslandKind): IslandFace {
        val title = text(Notification.EXTRA_TITLE)
        val percent = IslandSorting.percent(
            extras.getInt(Notification.EXTRA_PROGRESS), extras.getInt(Notification.EXTRA_PROGRESS_MAX)
        )
        return IslandFace(
            icon = load(notification.smallIcon),
            picture = load(picture()),
            short = if (kind == IslandKind.PROGRESS && percent != null) {
                context.getString(R.string.fork_island_percent, percent)
            } else {
                title
            },
            title = title,
            text = text(Notification.EXTRA_TEXT),
            clock = clock(),
            percent = percent
        )
    }

    private fun picture(): Icon? = runCatching {
        NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
            ?.messages?.lastOrNull()?.person?.icon?.toIcon(context)
    }.getOrNull() ?: notification.getLargeIcon()

    private fun load(icon: Icon?): Drawable? = runCatching { icon?.loadDrawable(context) }.getOrNull()

    private fun text(key: String): String = extras.getCharSequence(key)?.toString().orEmpty()

    private fun clock(): IslandClock? {
        if (!extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)) return null
        val base = notification.`when` - System.currentTimeMillis() + SystemClock.elapsedRealtime()
        return IslandClock(base, extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
    }

    // A call's own buttons, which Android 12 and later keep apart from the rest.
    @Suppress("DEPRECATION")
    private fun callActions(): List<IslandAction> = listOf(
        CALL_DECLINE to R.string.fork_island_decline,
        CALL_HANG_UP to R.string.fork_island_hang_up,
        CALL_ANSWER to R.string.fork_island_answer
    ).mapNotNull { (key, label) ->
        extras.getParcelable<PendingIntent>(key)?.let { intent ->
            IslandAction(context.getString(label)) { send { PendingStarts.send(intent) } }
        }
    }

    private fun postedActions(): List<IslandAction> =
        notification.actions.orEmpty().mapNotNull(::postedAction).take(MAX_ACTIONS)

    private fun postedAction(action: Notification.Action): IslandAction? {
        val label = action.title?.toString().orEmpty()
        val intent = action.actionIntent
        if (label.isBlank() || intent == null) return null
        val typed = action.remoteInputs.orEmpty().firstOrNull { it.allowFreeFormInput }
        return if (typed == null) {
            IslandAction(label) { send { PendingStarts.send(intent) } }
        } else {
            IslandAction(label, reply = { answer -> send { reply(intent, action.remoteInputs, typed, answer) } })
        }
    }

    private fun reply(intent: PendingIntent, inputs: Array<RemoteInput>, typed: RemoteInput, answer: String) {
        val fill = Intent()
        RemoteInput.addResultsToIntent(inputs, fill, Bundle().apply { putCharSequence(typed.resultKey, answer) })
        intent.send(context, 0, fill)
    }

    private fun send(block: () -> Unit) {
        runLogged("island action") { block() }
    }

    private companion object {
        const val MAX_ACTIONS = 3

        // Notification.EXTRA_*_INTENT, named only in Android 12's SDK.
        const val CALL_ANSWER = "android.answerIntent"
        const val CALL_DECLINE = "android.declineIntent"
        const val CALL_HANG_UP = "android.hangUpIntent"
    }
}
