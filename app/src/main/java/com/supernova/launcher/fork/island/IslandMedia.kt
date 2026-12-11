package com.supernova.launcher.fork.island

import android.content.Context
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toDrawable
import android.os.SystemClock
import com.supernova.launcher.R
import com.supernova.launcher.feed.MediaCardSource
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.PendingStarts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// What is playing, from the same source as the feed's media card.
class IslandMedia(private val context: Context) {

    private val source = MediaCardSource(context)

    val item: Flow<IslandItem?> = source.state.map { it?.let(::itemOf) }

    fun start() = source.onShown()

    fun stop() = source.onHidden()

    private fun itemOf(media: MediaCardSource.MediaState): IslandItem {
        val player = media.controller
        val toggle = if (media.isPlaying) {
            IslandAction(context.getString(R.string.fork_island_pause), R.drawable.ic_media_pause) {
                player.transportControls.pause()
            }
        } else {
            IslandAction(context.getString(R.string.fork_island_play), R.drawable.ic_media_play) {
                player.transportControls.play()
            }
        }
        return IslandItem(
            key = "media:${player.packageName}",
            kind = IslandKind.MEDIA,
            since = 0L,
            // Paused music leaves after a while instead of sitting there all day.
            until = if (media.isPlaying) null else SystemClock.elapsedRealtime() + IslandMotion.PAUSED_MEDIA_MS,
            face = IslandFace(
                icon = AppCompatResources.getDrawable(context, R.drawable.ic_media_play),
                picture = media.artwork?.let { it.toDrawable(context.resources) },
                short = media.title.ifBlank { media.artist },
                title = media.title,
                text = media.artist
            ),
            actions = listOf(
                IslandAction(context.getString(R.string.fork_island_previous), R.drawable.ic_media_prev) {
                    player.transportControls.skipToPrevious()
                },
                toggle,
                IslandAction(context.getString(R.string.fork_island_next), R.drawable.ic_media_next) {
                    player.transportControls.skipToNext()
                }
            ),
            open = player.sessionActivity?.let { intent ->
                { runLogged("island player") { PendingStarts.send(intent) } }
            }
        )
    }
}
