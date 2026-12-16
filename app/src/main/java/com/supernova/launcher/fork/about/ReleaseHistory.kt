package com.supernova.launcher.fork.about

import android.content.Context
import java.util.Locale

// The release notes the app carries, newest first, in the phone's language where the notes have it. The English ones
// sit at the root of the assets (<versionCode>.txt, where the original's "What's new" reads them); the Ukrainian and
// Russian ones are copied by Gradle into uk/ and ru/ (see app/build.gradle.kts).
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

    // The note in the phone's language, else the English one.
    private fun read(context: Context, language: String?, code: Long): String? {
        val names = listOfNotNull(language?.let { "$it/$code.txt" }, "$code.txt")
        return names.firstNotNullOfOrNull { name ->
            runCatching { context.assets.open(name).bufferedReader().use { it.readText().trim() } }.getOrNull()
        }
    }
}
