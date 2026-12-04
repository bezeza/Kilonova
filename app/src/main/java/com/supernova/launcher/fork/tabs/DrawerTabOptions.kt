package com.supernova.launcher.fork.tabs

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// The fork's own settings of the drawer's tabs, in one preference: the All tab's
// name ("" = the translated one) and the tab labels' size in sp (0 = as before).
@Serializable
data class DrawerTabOptions(val allName: String = "", val textSize: Int = 0) {

    companion object {
        const val NAME_MAX = 24
        val SIZE_CHOICES = listOf(0, 12, 14, 16, 18, 20)

        private val json = Json { ignoreUnknownKeys = true }

        // A value that cannot be read is no options.
        fun decode(raw: String): DrawerTabOptions {
            val stored = runCatching { json.decodeFromString<DrawerTabOptions>(raw) }.getOrNull()
                ?: return DrawerTabOptions()
            return DrawerTabOptions(cleanName(stored.allName), stored.textSize.takeIf { it in SIZE_CHOICES } ?: 0)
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
