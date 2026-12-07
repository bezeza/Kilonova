package com.supernova.launcher.fork

import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.test.mock.MockContentProvider
import android.test.mock.MockContentResolver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.fork.backup.BackupFolder
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

// The weekly copy written into a picked folder, against a folder that fails in one way or another.
@RunWith(AndroidJUnit4::class)
class BackupFolderTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val written = File(context.cacheDir, "backup-folder-test.bin")
    private val tree = DocumentsContract.buildTreeDocumentUri(AUTHORITY, "root")

    // The folder's files, id to name.
    private val files = LinkedHashMap<String, String>()
    private var removalsAsked = 0
    private var writeFails = false
    private var removalFails = false
    private var listFails = false

    @After
    fun clear() {
        written.delete()
    }

    private val provider = object : MockContentProvider(context) {
        override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
            @Suppress("DEPRECATION")
            val uri = checkNotNull(extras?.getParcelable<Uri>("uri"))
            if (method == "android:createDocument") {
                files["new"] = NEW
                return Bundle().apply {
                    putParcelable("uri", DocumentsContract.buildDocumentUriUsingTree(tree, "new"))
                }
            }
            check(method == "android:deleteDocument") { method }
            removalsAsked++
            check(!removalFails) { "will not go" }
            files.remove(DocumentsContract.getDocumentId(uri))
            return Bundle()
        }

        override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor {
            written.createNewFile()
            // A file opened only for reading refuses the write, as a full or lost folder would.
            val access = if (writeFails) ParcelFileDescriptor.MODE_READ_ONLY else ParcelFileDescriptor.MODE_READ_WRITE
            val file = ParcelFileDescriptor.open(written, access)
            return AssetFileDescriptor(file, 0, AssetFileDescriptor.UNKNOWN_LENGTH)
        }

        override fun query(
            uri: Uri,
            projection: Array<String>?,
            selection: String?,
            selectionArgs: Array<String>?,
            sortOrder: String?
        ): Cursor {
            check(!listFails) { "cannot list" }
            return MatrixCursor(arrayOf("document_id", "_display_name")).apply {
                files.forEach { (id, name) -> addRow(arrayOf(id, name)) }
            }
        }
    }

    private fun add(): Result<Unit> {
        val resolver = MockContentResolver(context).apply { addProvider(AUTHORITY, provider) }
        return runCatching { BackupFolder(resolver, tree).add(NEW, "{}") }
    }

    private fun oldCopies() = repeat(5) { files["old$it"] = "supernova-weekly-2026-01-0${it + 1}-000000.json" }

    @Test
    fun oldCopiesGoAfterAGoodWrite() {
        oldCopies()
        assertTrue(add().isSuccess)
        assertEquals(listOf("old2", "old3", "old4", "new"), files.keys.toList())
        assertEquals("{}", written.readText())
    }

    @Test
    fun aFolderThatWillNotListStillHasItsNewCopy() {
        listFails = true
        assertTrue(add().isSuccess)
        assertEquals(listOf("new"), files.keys.toList())
    }

    @Test
    fun anOldCopyThatWillNotGoDoesNotFailTheNewOne() {
        oldCopies()
        removalFails = true
        assertTrue(add().isSuccess)
        assertEquals(2, removalsAsked)
        assertEquals(6, files.size)
    }

    @Test
    fun aFailedWriteStillFailsAndLeavesNoFile() {
        writeFails = true
        assertTrue(add().isFailure)
        assertEquals(emptyList<String>(), files.keys.toList())
    }

    private companion object {
        const val AUTHORITY = "backup.folder.test"
        const val NEW = "supernova-weekly-2026-12-07-000000.json"
    }
}
