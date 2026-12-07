package com.supernova.launcher

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.data.imports.BackupFiles
import com.supernova.launcher.data.imports.UnreadableBackupException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// Fork: a small archive that unpacks to far more than a backup holds is refused part way.
@RunWith(AndroidJUnit4::class)
class ImportBudgetTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val archive = File(context.cacheDir, "import-budget-test.zip")

    @After
    fun clear() {
        archive.delete()
    }

    private fun refusal(entries: List<String>, chunk: ByteArray, chunks: Int): Int {
        ZipOutputStream(archive.outputStream()).use { zip ->
            entries.forEach { name ->
                zip.putNextEntry(ZipEntry(name))
                repeat(chunks) { zip.write(chunk) }
                zip.closeEntry()
            }
        }
        return assertThrows(UnreadableBackupException::class.java) {
            BackupFiles.read(context, Uri.fromFile(archive))
        }.reason
    }

    private fun leftovers() = context.cacheDir.list().orEmpty().filter { it.startsWith("backup-import-") }

    @Test
    fun anEntryThatIsPassedOverCounts() {
        assertEquals(R.string.import_too_big, refusal(listOf("wallpaper.png"), ByteArray(MIB), 513))
        assertEquals(emptyList<String>(), leftovers())
    }

    @Test
    fun preferenceFilesCountTogether() {
        val names = List(5) { "prefs$it.xml" }
        assertEquals(R.string.import_too_big, refusal(names, ByteArray(MIB) { ' '.code.toByte() }, 7))
        assertEquals(emptyList<String>(), leftovers())
    }

    private companion object {
        const val MIB = 1024 * 1024
    }
}
