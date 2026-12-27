package com.supernova.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.ForkExtras
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DockPictureBackupTest {
    @Test
    fun theDocksOwnPictureTravelsInABackup() = runBlocking<Unit> {
        assumeTrue(InstrumentationRegistry.getArguments().getString("supernovaDisposable") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val graph = context.appGraph
        val before = graph.preferences.snapshot().forkExtras
        val file = File(context.filesDir, "dock_picture.png")
        val picture = byteArrayOf(1, 2, 3, 4, 5)
        try {
            file.writeBytes(picture)
            graph.preferences.set(Pref.forkExtras, ForkExtras.decode(before).copy(dockPicture = "u1").encode())
            val backup = graph.repository.exportBackup()
            file.delete()
            graph.repository.importBackup(backup, { _, _ -> true }, { _, _ -> true })
            assertArrayEquals(picture, file.readBytes())
        } finally {
            file.delete()
            graph.preferences.set(Pref.forkExtras, before)
        }
    }
}
