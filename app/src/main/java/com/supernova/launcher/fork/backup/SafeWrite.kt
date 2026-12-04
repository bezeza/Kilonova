package com.supernova.launcher.fork.backup

import java.io.File
import java.io.FileOutputStream

// Whole or not at all: written aside, flushed to storage, then renamed into place,
// so a process killed mid-write leaves no half of a backup under its name.
internal object SafeWrite {

    // A process killed mid-write leaves its ".part" behind; left in the folder it
    // would be counted as one of the copies kept.
    fun sweep(folder: File) {
        folder.listFiles()?.filter { it.name.endsWith(".part") }?.forEach { it.delete() }
    }

    fun text(target: File, contents: String) {
        val part = File(target.parentFile, "${target.name}.part")
        try {
            FileOutputStream(part).use { output ->
                output.write(contents.toByteArray(Charsets.UTF_8))
                output.fd.sync()
            }
            check(part.renameTo(target)) { "the copy did not move into place" }
        } finally {
            part.delete()
        }
    }
}
