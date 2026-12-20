/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0
 *
 * Covers and lyrics for the phone's own songs, in the background so the library stays fast.
 *
 * A cover comes from the file itself first, because a downloaded MP3 usually carries its artwork.
 * Only when the file carries none does it look the song up the same way an online track is drawn,
 * and the picture is saved to the app's own storage so it is instant next time and still there
 * offline. Lyrics go through the same provider path the online tracks use, and the provider's
 * answer is cached by the app, so the second open needs no network.
 */
package com.metrolist.android.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.repository.LyricsRepository
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.youtube.playback.PlaybackNetworkStateStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.net.URL
import java.security.MessageDigest

object PhoneArtworkEnricher {
    private const val TAG = "PhoneArtwork"

    /** How much of the work one run takes, so a launch never turns into a long download. */
    private const val COVERS_PER_RUN = 40
    private const val LYRICS_PER_RUN = 60

    suspend fun enrich(
        context: Context,
        database: MusicDatabase,
        lyricsRepository: LyricsRepository?,
    ) = withContext(Dispatchers.IO) {
        val dao = database.dao()
        val rows =
            runCatching {
                dao.songsByCreateDateAsc().first().filter { it.song.id.startsWith(PhoneMusicLibrary.ID_PREFIX) }
            }.getOrDefault(emptyList())
        if (rows.isEmpty()) return@withContext
        val coverDir = File(context.filesDir, "phone-covers").apply { mkdirs() }

        var covers = 0
        var looked = 0
        for (row in rows) {
            val song = row.song
            // A cover he picked himself belongs to the artist, and it beats everything else.
            val artistCover = row.artists.firstNotNullOfOrNull { it.thumbnailUrl?.takeIf(String::isNotBlank) }
            if (artistCover != null) {
                if (song.thumbnailUrl != artistCover) {
                    dao.upsert(song.copy(thumbnailUrl = artistCover))
                    covers++
                }
                continue
            }
            if (!song.thumbnailUrl.isNullOrBlank()) continue
            val file = embeddedArtwork(context, song.id, coverDir)
            if (file != null) {
                dao.upsert(song.copy(thumbnailUrl = Uri.fromFile(file).toString()))
                covers++
                continue
            }
            if (looked >= COVERS_PER_RUN) continue
            looked++
            val fromWeb = runCatching { webArtwork(song, coverDir) }.getOrNull()
            if (fromWeb != null) {
                dao.upsert(song.copy(thumbnailUrl = Uri.fromFile(fromWeb).toString()))
                covers++
            }
        }

        var lyrics = 0
        if (lyricsRepository != null) {
            for (row in rows) {
                if (lyrics >= LYRICS_PER_RUN) break
                val cached = runCatching { dao.cachedLyrics(row.song.id) }.getOrNull()
                if (cached != null) continue
                runCatching {
                    PhoneLyricsMatcher.match(
                        database = database,
                        repository = lyricsRepository,
                        song = row.song,
                        artistName = row.artists.firstOrNull()?.name,
                    )
                }
                lyrics++
            }
        }
        Timber.tag(TAG).d("phone enrichment covers=%d webLookups=%d lyrics=%d", covers, looked, lyrics)
    }

    /** The artwork inside the file, written out so the image loader can show it. */
    private fun embeddedArtwork(
        context: Context,
        songId: String,
        dir: File,
    ): File? {
        val url = PhoneMusicLibrary.playbackResource(songId)?.url ?: return null
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, Uri.parse(url))
            val bytes = retriever.embeddedPicture ?: return null
            val file = File(dir, coverName(songId))
            file.writeBytes(bytes)
            file
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "No embedded artwork for %s", songId)
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    /** No artwork in the file: the same thumbnail an online track would show, saved locally. */
    private suspend fun webArtwork(
        song: SongEntity,
        dir: File,
    ): File? {
        if (!PlaybackNetworkStateStore.current.connected) return null
        val query = listOf(song.title, song.albumName?.takeIf { it.isNotBlank() }).filterNotNull().joinToString(" ")
        if (query.isBlank()) return null
        val items = runCatching { GlobalYouTubeRepository.instance.search(query) }.getOrNull().orEmpty()
        val thumbnail =
            items
                .filterIsInstance<SongItem>()
                .mapNotNull { it.thumbnail?.takeIf(String::isNotBlank) }
                .firstOrNull()
                ?: return null
        val bytes = download(thumbnail) ?: return null
        val file = File(dir, coverName(song.id))
        file.writeBytes(bytes)
        return file
    }

    private fun download(url: String): ByteArray? =
        runCatching {
            val connection = URL(url).openConnection()
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.getInputStream().use { it.readBytes() }
        }.getOrNull()

    private fun coverName(songId: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(songId.toByteArray())
        return digest.joinToString("") { "%02x".format(it) } + ".img"
    }
}
