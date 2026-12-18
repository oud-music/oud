package com.metrolist.android.backup

import android.content.Context
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Oud: an automatic backup should follow the library, not only the calendar. Whenever the
 * playlist tables or the song table change, a backup is queued; the worker is enqueued with
 * REPLACE and a delay, so a burst of changes collapses into one backup.
 */
internal fun observeLibraryChanges(
    database: MusicDatabase,
    scope: CoroutineScope,
    context: Context,
) {
    scope.launch {
        runCatching {
            database.invalidationTracker
                .createFlow("playlist", "playlist_song_map", "song")
                .collect {
                    if (Settings.shared.autoBackupEnabled) {
                        AutomaticBackupWorker.enqueueAfterChange(context)
                    }
                }
        }
    }
}
