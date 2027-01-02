package com.homegoods.tracker.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Saves automatic backup JSON snapshots after each cash close and keeps the newest 14 files.
 */
@Singleton
class AutoBackupStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val backupDir: File
        get() = File(context.filesDir, "auto_backups").apply { mkdirs() }

    private val stampFmt = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

    fun saveAndPrune(json: String, maxKeep: Int = 14): File {
        val file = File(backupDir, "backup_${LocalDateTime.now().format(stampFmt)}.json")
        file.writeText(json)
        val sorted = backupDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        sorted.drop(maxKeep).forEach { runCatching { it.delete() } }
        return file
    }

    fun listBackups(): List<File> =
        backupDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
}
