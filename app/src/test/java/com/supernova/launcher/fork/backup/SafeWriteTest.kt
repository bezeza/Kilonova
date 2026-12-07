package com.supernova.launcher.fork.backup

import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SafeWriteTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun writesAndReplacesWithoutLeftovers() {
        val target = File(folder.root, "layout-1.json")
        SafeWrite.text(target, "first")
        SafeWrite.text(target, "друга копія")
        assertEquals("друга копія", target.readText())
        assertEquals(listOf("layout-1.json"), folder.root.list()?.toList())
    }

    @Test
    fun leftoverPartsAreSwept() {
        File(folder.root, "layout-1.json").writeText("a")
        File(folder.root, "layout-2.json.part").writeText("half")
        SafeWrite.sweep(folder.root)
        assertEquals(listOf("layout-1.json"), folder.root.list()?.toList())
    }

    @Test
    fun aCopyThatFailedHalfWayIsRemoved() {
        val file = File(folder.root, "copy.json")
        val result = runCatching {
            SafeWrite.orRemove(remove = { file.delete() }) {
                file.writeText("ha")
                throw IOException("full")
            }
        }
        assertEquals("full", result.exceptionOrNull()?.message)
        assertTrue(!file.exists())
    }

    @Test
    fun aCopyThatWasWrittenStays() {
        val file = File(folder.root, "copy.json")
        SafeWrite.orRemove(remove = { file.delete() }) { file.writeText("whole") }
        assertEquals("whole", file.readText())
    }

    @Test
    fun aRemovalThatFailsKeepsTheReasonOfTheWrite() {
        val result = runCatching {
            SafeWrite.orRemove(remove = { throw IOException("will not go") }) { throw IOException("full") }
        }
        assertEquals("full", result.exceptionOrNull()?.message)
    }

    @Test
    fun aFailedWriteLeavesNothingUnderTheName() {
        val target = File(File(folder.root, "missing"), "layout-2.json")
        assertTrue(runCatching { SafeWrite.text(target, "x") }.isFailure)
        assertTrue(!target.exists())
    }
}
