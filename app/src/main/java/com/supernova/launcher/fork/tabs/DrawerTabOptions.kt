package com.supernova.launcher.fork.tabs

import com.supernova.launcher.fork.categories.TileTint
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// The fork's own settings of the drawer's tabs, in one preference: the All tab's
// name ("" = the translated one), the tab labels' size in sp (0 = as before) and
// the bubble's colour of each tab that has its own: TileTint's key by group id, "" for All.
@Serializable
data class DrawerTabOptions(
    val allName: String = "",
    val textSize: Int = 0,
    val colours: Map<String, String> = emptyMap()
) {

    fun coloured(tab: String, key: String): DrawerTabOptions =
        copy(colours = if (key == TileTint.NONE) colours - tab else colours + (tab to key))

    companion object {
        const val NAME_MAX = 24
        val SIZE_CHOICES = listOf(0, 12, 14, 16, 18, 20)

        private val json = Json { ignoreUnknownKeys = true }

        // A value that cannot be read is no options.
        fun decode(raw: String): DrawerTabOptions {
            val stored = runCatching { json.decodeFromString<DrawerTabOptions>(raw) }.getOrNull()
                ?: return DrawerTabOptions()
            return DrawerTabOptions(
                cleanName(stored.allName),
                stored.textSize.takeIf { it in SIZE_CHOICES } ?: 0,
                stored.colours.filterValues { TileTint.of(it) != null }
            )
        }

        fun encode(options: DrawerTabOptions): String =
            if (options == DrawerTabOptions()) "" else json.encodeToString(serializer(), options)

        // Cut to length without leaving half of an emoji at the end.
        fun cleanName(name: String): String {
            val cut = name.replace('\n', ' ').trim().take(NAME_MAX)
            return (if (cut.lastOrNull()?.isHighSurrogate() == true) cut.dropLast(1) else cut).trim()
        }
    }
}
