package com.supernova.launcher.fork.about

import android.content.Context
import java.util.Locale

// The release notes the app carries, newest first, in the phone's language where the notes have it. The English ones
// sit at the root of the assets (<versionCode>.txt, where the original's "What's new" reads them); the Ukrainian and
// Russian ones are copied by Gradle into uk/ and ru/ (see app/build.gradle.kts). A longer text for a version, written
// for the app alone (the store keeps 500 characters), sits in release-notes/<en|uk|ru>/<versionCode>.txt and is read
// first from full/<language>/.
object ReleaseHistory {

    private val NOTE = Regex("""(\d+)\.txt""")
    private val SUPPORTED = setOf("uk", "ru")

    // Every version's notes, newest first, a blank line between; null when the app carries none.
    fun all(context: Context): String? = text(context, codes(context))

    // Only the newest version's notes.
    fun latest(context: Context): String? = text(context, codes(context).take(1))

    private fun codes(context: Context): List<Long> =
        runCatching { context.assets.list("") }.getOrNull().orEmpty()
            .mapNotNull { NOTE.matchEntire(it)?.groupValues?.get(1)?.toLongOrNull() }
            .sortedDescending()

    private fun text(context: Context, codes: List<Long>): String? {
        val language = Locale.getDefault().language.takeIf { it in SUPPORTED }
        val notes = codes.mapNotNull { read(context, language, it) }
        return notes.takeIf { it.isNotEmpty() }?.joinToString("\n\n")
    }

    // The longer note in the phone's language, else the store's note in it, else the English ones.
    private fun read(context: Context, language: String?, code: Long): String? {
        val names = listOfNotNull(
            "full/${language ?: "en"}/$code.txt",
            language?.let { "$it/$code.txt" },
            "full/en/$code.txt",
            "$code.txt"
        )
        return names.firstNotNullOfOrNull { name ->
            runCatching { context.assets.open(name).bufferedReader().use { it.readText().trim() } }.getOrNull()
        }
    }
}
