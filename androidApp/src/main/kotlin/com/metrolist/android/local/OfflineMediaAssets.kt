/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0
 *
 * What an offline song needs to stay whole without a network: its cover and its lyrics, kept on the
 * phone. The cover is saved next to the app and becomes the song's own thumbnail, so the notification
 * shade and every list show it with no connection. Lyrics go through the same providers the online
 * tracks use and are cached by the app, so opening them offline is instant and fetches nothing.
 */
package com.metrolist.android.local

import android.content.Context
import android.net.Uri
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.KIND_DOWNLOAD
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.repository.LyricsRepository
import com.metrolist.shared.youtube.playback.PlaybackNetworkStateStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.net.URL
import java.security.MessageDigest

object OfflineMediaAssets {
    private const val TAG = "OfflineAssets"

    /** How many songs one background pass may work on, so a launch never waits on the network. */
    private const val PER_RUN = 40

    private fun artworkDir(context: Context): File = File(context.filesDir, "offline-art").apply { mkdirs() }

    private fun coverDir(context: Context): File = File(context.filesDir, "song-covers").apply { mkdirs() }

    private fun fileName(value: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) } + ".img"
    }

    fun isLocalArtwork(url: String?): Boolean =
        url != null && (url.startsWith("file:") || url.startsWith("/"))

    /**
     * Saves the cover next to the app and points the song at it, so the shade and the lists show it
     * with no connection. Does nothing when the song already carries a local picture.
     */
    suspend fun saveArtwork(
        context: Context,
        database: MusicDatabase,
        song: SongEntity,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val url = song.thumbnailUrl
            if (isLocalArtwork(url)) return@withContext true
            if (url.isNullOrBlank() || !PlaybackNetworkStateStore.current.connected) return@withContext false
            val bytes = download(url) ?: return@withContext false
            val file = File(artworkDir(context), fileName(url))
            runCatching { file.writeBytes(bytes) }.getOrNull() ?: return@withContext false
            runCatching {
                database.dao().upsert(song.copy(thumbnailUrl = Uri.fromFile(file).toString()))
            }.getOrElse {
                Timber.tag(TAG).w(it, "Saving the offline cover failed")
                return@withContext false
            }
            true
        }

    /** A cover he picked for this one song, kept on the phone and used everywhere the song shows. */
    suspend fun savePickedCover(
        context: Context,
        database: MusicDatabase,
        songId: String,
        picked: Uri,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val file = File(coverDir(context), fileName(songId))
            val copied =
                runCatching {
                    context.contentResolver.openInputStream(picked)?.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    } != null
                }.getOrDefault(false)
            if (!copied) return@withContext false
            val row = runCatching { database.dao().getSongsByIds(listOf(songId)).firstOrNull() }.getOrNull()
                ?: return@withContext false
            runCatching {
                database.dao().upsert(row.song.copy(thumbnailUrl = Uri.fromFile(file).toString()))
            }.isSuccess
        }

    /**
     * Works through the songs on the phone: a cover saved locally, and lyrics kept in the app's own
     * cache. A slice per run, so it never turns a launch into a download session.
     */
    suspend fun enrichDownloaded(
        context: Context,
        database: MusicDatabase,
        lyricsRepository: LyricsRepository?,
    ) = withContext(Dispatchers.IO) {
        val dao = database.dao()
        val downloaded =
            runCatching {
                dao.cachedAudioByKind(KIND_DOWNLOAD).first().map { it.songId }
            }.getOrDefault(emptyList())
        if (downloaded.isEmpty()) return@withContext
        val rows = runCatching { dao.getSongsByIds(downloaded) }.getOrDefault(emptyList())
        var covers = 0
        var lyrics = 0
        for (row in rows) {
            if (covers < PER_RUN && !isLocalArtwork(row.song.thumbnailUrl)) {
                if (saveArtwork(context, database, row.song)) covers++
            }
            if (lyrics >= PER_RUN) continue
            if (lyricsRepository == null) continue
            val cached = runCatching { dao.cachedLyrics(row.song.id) }.getOrNull()
            if (cached != null) continue
            val artist = row.artists.firstOrNull()?.name.orEmpty()
            runCatching {
                lyricsRepository.getLyrics(
                    videoId = row.song.id,
                    title = row.song.title,
                    artist = artist,
                    duration = row.song.duration.takeIf { it > 0 }?.toLong()?.times(1000L),
                    album = row.song.albumName,
                )
            }
            lyrics++
        }
        Timber.tag(TAG).d("offline enrichment covers=%d lyrics=%d songs=%d", covers, lyrics, rows.size)
    }

    private fun download(url: String): ByteArray? =
        runCatching {
            val connection = URL(url).openConnection()
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.getInputStream().use { it.readBytes() }
        }.getOrNull()
}
