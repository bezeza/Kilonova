package com.supernova.launcher.fork.backup

import com.supernova.launcher.R
import com.supernova.launcher.data.imports.UnreadableBackupException
import java.io.FilterInputStream
import java.io.InputStream

// How much another launcher's backup may unpack to, all its entries together. Each kept file has a limit of its
// own, but a small archive can hold thousands of them, or one entry that is passed over and still unpacked to get
// past it. What is read is counted, not what the archive says about itself.
internal class UnpackBudget(private val total: Long = TOTAL, private val xmlTotal: Long = XML_TOTAL) {

    private var unpacked = 0L
    private var xmlKept = 0L
    private val buffer = ByteArray(BUFFER)

    // One entry of the archive: every byte read through it counts.
    fun counted(entry: InputStream): InputStream = object : FilterInputStream(entry) {
        override fun read(): Int = super.read().also { if (it >= 0) take(1) }

        override fun read(into: ByteArray, offset: Int, length: Int): Int =
            super.read(into, offset, length).also { if (it > 0) take(it) }
    }

    // Reads what is left of an entry here, where it is counted, and not on the way to the next one.
    fun drain(entry: InputStream) {
        val rest = counted(entry)
        while (rest.read(buffer) >= 0) Unit
    }

    // The preference files stay in memory together, so they have a smaller limit of their own.
    fun xml(file: ByteArray): ByteArray {
        xmlKept += file.size
        if (xmlKept > xmlTotal) tooBig()
        return file
    }

    private fun take(count: Int) {
        unpacked += count
        if (unpacked > total) tooBig()
    }

    private fun tooBig(): Nothing = throw UnreadableBackupException(R.string.import_too_big)

    private companion object {
        const val TOTAL = 512L * 1024 * 1024
        const val XML_TOTAL = 32L * 1024 * 1024
        const val BUFFER = 64 * 1024
    }
}
