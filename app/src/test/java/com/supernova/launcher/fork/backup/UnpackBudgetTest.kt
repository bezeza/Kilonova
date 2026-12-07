package com.supernova.launcher.fork.backup

import com.supernova.launcher.data.imports.UnreadableBackupException
import java.io.InputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class UnpackBudgetTest {

    private fun entry(size: Int): InputStream = ByteArray(size).inputStream()

    @Test
    fun entriesUpToTheBudgetPass() {
        val budget = UnpackBudget(total = 10, xmlTotal = 10)
        assertEquals(4, budget.counted(entry(4)).readBytes().size)
        budget.drain(entry(6))
    }

    @Test
    fun oneByteOverAllEntriesTogetherIsRefused() {
        val budget = UnpackBudget(total = 10, xmlTotal = 10)
        budget.counted(entry(4)).readBytes()
        assertThrows(UnreadableBackupException::class.java) { budget.drain(entry(7)) }
    }

    @Test
    fun singleBytesCountToo() {
        val budget = UnpackBudget(total = 1, xmlTotal = 1)
        val stream = budget.counted(entry(2))
        stream.read()
        assertThrows(UnreadableBackupException::class.java) { stream.read() }
    }

    @Test
    fun preferenceFilesHaveASmallerBudgetTogether() {
        val budget = UnpackBudget(total = 100, xmlTotal = 10)
        budget.xml(ByteArray(4))
        budget.xml(ByteArray(6))
        assertThrows(UnreadableBackupException::class.java) { budget.xml(ByteArray(1)) }
    }
}
