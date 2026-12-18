package com.metrolist.android.backup

import android.content.Context
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Restores the last Telegram backup after a reinstall.
 *
 * This only ever runs on a device with nothing in it: a single playlist or a single song
 * means the library is real, and the restore is skipped so nothing can be overwritten.
 */
internal object TelegramRestore {
    suspend fun restoreIfEmpty(
        context: Context,
        database: MusicDatabase,
    ): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (Settings.shared.telegramRestoreAttempted) return@runCatching false
                if (!TelegramBackup.isConfigured()) return@runCatching false
                if (!libraryIsEmpty(database)) {
                    Settings.shared.telegramRestoreAttempted = true
                    runCatching { Settings.shared.flush() }
                    return@runCatching false
                }
                val archive = File(context.cacheDir, "telegram-restore.zip")
                TelegramBackup.downloadLatest(context, archive).getOrThrow()
                BackupRestoreManager(context, database).restore(archive).getOrThrow()
                archive.delete()
                Settings.shared.telegramRestoreAttempted = true
                runCatching { Settings.shared.flush() }
                true
            }.onFailure { error ->
                Settings.shared.telegramBackupLastError = "restore: " + error.message.orEmpty().take(280)
                runCatching { Settings.shared.flush() }
            }
        }

    /** True only when there is no playlist and no song at all. */
    private suspend fun libraryIsEmpty(database: MusicDatabase): Boolean =
        runCatching {
            database.dao().playlistsByCreateDateAsc().first().isEmpty() &&
                database.dao().songsByCreateDateAsc().first().isEmpty()
        }.getOrDefault(false)
}
