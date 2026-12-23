package com.supernova.launcher.fork.drawer

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

// Which letter an app stands under. Latin and Cyrillic are kept apart: the strip shows one of them at a time.
object Letters {

    const val OTHER = '#'

    enum class Script { LATIN, CYRILLIC }

    // The first letter in capitals, an accent dropped from a Latin one and Ё counted as Е; # for anything else.
    fun of(name: String): Char {
        val first = name.trimStart().firstOrNull()?.uppercaseChar() ?: return OTHER
        return when {
            !first.isLetter() -> OTHER
            first == 'Ё' -> 'Е'
            isCyrillic(first) -> first
            else -> Normalizer.normalize(first.toString(), Normalizer.Form.NFD).first()
        }
    }

    // The letters of [script] among [names], in alphabet order, and # last if any name has no letter. A letter of
    // neither alphabet goes with the Latin ones.
    fun present(names: List<String>, script: Script): List<Char> {
        val all = names.map(::of).distinct()
        val order = Collator.getInstance(Locale.forLanguageTag(if (script == Script.CYRILLIC) "uk" else "en"))
        val own = all.filter { it != OTHER && isCyrillic(it) == (script == Script.CYRILLIC) }
            .sortedWith { a, b -> order.compare(a.toString(), b.toString()) }
        return if (OTHER in all) own + OTHER else own
    }

    // The alphabets there is something to show in.
    fun scripts(names: List<String>): List<Script> {
        val letters = names.map(::of).filter { it != OTHER }
        return Script.entries.filter { script -> letters.any { isCyrillic(it) == (script == Script.CYRILLIC) } }
    }

    private fun isCyrillic(letter: Char) = Character.UnicodeBlock.of(letter) == Character.UnicodeBlock.CYRILLIC
}
