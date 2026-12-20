/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0
 *
 * The folder he picks himself. MediaStore only shows what the media scanner indexed; a folder read
 * through the document tree shows the files that are there, whether or not anything indexed them.
 * The picked tree uri is kept with a persistable permission, so the choice survives a reboot.
 */
package com.metrolist.android.local

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.SongAlbumMap
import com.metrolist.shared.db.entities.SongArtistMap
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import timber.log.Timber
import kotlin.time.Clock

object PhoneFolderLibrary {
    private const val TAG = "PhoneFolder"

    /** How deep to look and how many files to consider, so a whole-storage pick cannot hang the app. */
    private const val MAX_DEPTH = 12
    private const val MAX_FILES = 5000

    private val AUDIO_EXTENSIONS =
        setOf("mp3", "m4a", "m4b", "aac", "opus", "ogg", "oga", "wav", "flac", "amr", "mka", "weba", "3gp", "mp4a")

    /** Remembers the picked tree for good, or clears it when the uri is null. */
    fun remember(
        context: Context,
        uri: Uri?,
    ) {
        if (uri == null) {
            Settings.shared.phoneFolderUri = ""
            Settings.shared.phoneFolderCount = 0
            return
        }
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }.onFailure { Timber.tag(TAG).w(it, "Could not keep the folder permission") }
        Settings.shared.phoneFolderUri = uri.toString()
    }

    fun isPicked(): Boolean = Settings.shared.phoneFolderUri.isNotEmpty()

    /**
     * Oud lab: a file another app asked us to open. It becomes a normal phone song, so it plays
     * through the same path as everything else on the phone.
     */
    suspend fun importFile(
        context: Context,
        database: MusicDatabase,
        uri: Uri,
    ): String? =
        withContext(Dispatchers.IO) {
            val dao = database.dao()
            val retriever = MediaMetadataRetriever()
            val addedAt = Clock.System.now().toLocalDateTime(TimeZone.UTC)
            try {
                val durationMs =
                    runCatching {
                        retriever.setDataSource(context, uri)
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    }.getOrDefault(0L)
                val name =
                    runCatching { uri.lastPathSegment }.getOrNull().orEmpty().substringAfterLast('/')
                val artist =
                    runCatching { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) }
                        .getOrNull()
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: PhoneMusicLibrary.UNKNOWN_ARTIST
                val title = name.substringBeforeLast('.').trim().ifEmpty { name.ifEmpty { "ملف صوتي" } }
                val songId = "${PhoneMusicLibrary.ID_PREFIX}${PhoneMusicLibrary.FOLDER_MARK}$uri"
                val artistId = "local_artist:${artist.lowercase().hashCode()}"
                // A cover he picked for this artist must not be wiped by opening one of her files.
                val knownArtistCover: String? =
                    runCatching {
                        val rows = dao.songsByCreateDateAsc().first()
                        var cover: String? = null
                        for (row in rows) {
                            val match = row.artists.firstOrNull { it.name.equals(artist, ignoreCase = true) }
                            if (match != null) {
                                cover = match.thumbnailUrl
                                break
                            }
                        }
                        cover
                    }.getOrNull()
                dao.upsert(
                    SongEntity(
                        id = songId,
                        title = title,
                        duration = (durationMs / 1000L).toInt(),
                        thumbnailUrl = knownArtistCover,
                        albumId = PhoneMusicLibrary.PHONE_ALBUM_ID,
                        albumName = PhoneMusicLibrary.UNKNOWN_ALBUM,
                        isLocal = true,
                        inLibrary = addedAt,
                        dateModified = addedAt,
                    ),
                )
                dao.upsert(
                    com.metrolist.shared.db.entities.ArtistEntity(
                        id = artistId,
                        name = artist,
                        isLocal = true,
                        thumbnailUrl = knownArtistCover,
                    ),
                )
                dao.upsert(SongArtistMap(songId = songId, artistId = artistId, position = 0))
                dao.upsert(SongAlbumMap(songId = songId, albumId = PhoneMusicLibrary.PHONE_ALBUM_ID, index = 0))
                songId
            } catch (e: Exception) {
                Timber.tag(TAG).w(e, "Opening the shared file failed")
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

    suspend fun scan(
        context: Context,
        database: MusicDatabase,
    ): Int =
        withContext(Dispatchers.IO) {
            val stored = Settings.shared.phoneFolderUri
            if (stored.isEmpty()) {
                Settings.shared.phoneFolderCount = 0
                return@withContext 0
            }
            val root =
                runCatching { DocumentFile.fromTreeUri(context, Uri.parse(stored)) }
                    .getOrNull()
                    ?: run {
                        Timber.tag(TAG).w("The picked folder is not readable any more")
                        Settings.shared.phoneFolderCount = 0
                        return@withContext 0
                    }
            val dao = database.dao()
            val addedAt = Clock.System.now().toLocalDateTime(TimeZone.UTC)
            // Covers already on a row survive the scan, including one he picked himself.
            val previous =
                runCatching { dao.songsByCreateDateAsc().first() }.getOrDefault(emptyList())
            val previousSongCovers = previous.associate { it.song.id to it.song.thumbnailUrl }
            val previousArtistCovers = previous.flatMap { it.artists }.associate { it.name to it.thumbnailUrl }
            val retriever = MediaMetadataRetriever()
            var seen = 0
            var kept = 0

            suspend fun readOne(file: DocumentFile) {
                val uri = file.uri
                val name = file.name.orEmpty()
                if (name.isEmpty()) return
                val durationMs =
                    runCatching {
                        retriever.setDataSource(context, uri)
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    }.getOrDefault(0L)
                // Same rule as the MediaStore scan: an alert or a voice note is not a song.
                if (durationMs < PhoneMusicLibrary.MIN_DURATION_MS) return
                val artist =
                    runCatching { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) }
                        .getOrNull()
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: PhoneMusicLibrary.UNKNOWN_ARTIST
                val title = name.substringBeforeLast('.').trim().ifEmpty { name }
                val songId = "${PhoneMusicLibrary.ID_PREFIX}${PhoneMusicLibrary.FOLDER_MARK}$uri"
                val artistId = "local_artist:${artist.lowercase().hashCode()}"
                dao.upsert(
                    SongEntity(
                        id = songId,
                        title = title,
                        duration = (durationMs / 1000L).toInt(),
                        thumbnailUrl = previousSongCovers[songId],
                        albumId = PhoneMusicLibrary.PHONE_ALBUM_ID,
                        albumName = PhoneMusicLibrary.UNKNOWN_ALBUM,
                        isLocal = true,
                        inLibrary = addedAt,
                        dateModified = addedAt,
                    ),
                )
                dao.upsert(
                    com.metrolist.shared.db.entities.ArtistEntity(
                        id = artistId,
                        name = artist,
                        isLocal = true,
                        thumbnailUrl = previousArtistCovers[artist],
                    ),
                )
                dao.upsert(SongArtistMap(songId = songId, artistId = artistId, position = 0))
                dao.upsert(
                    SongAlbumMap(songId = songId, albumId = PhoneMusicLibrary.PHONE_ALBUM_ID, index = kept),
                )
                kept++
            }

            suspend fun walk(dir: DocumentFile, depth: Int) {
                if (depth > MAX_DEPTH) return
                val children =
                    runCatching { dir.listFiles() }.getOrElse {
                        Timber.tag(TAG).w(it, "Listing a folder failed")
                        return
                    }
                for (child in children) {
                    if (seen >= MAX_FILES) return
                    if (child.isDirectory) {
                        walk(child, depth + 1)
                        continue
                    }
                    seen++
                    val name = child.name.orEmpty()
                    val extension = name.substringAfterLast('.', "").lowercase()
                    val mime = child.type.orEmpty()
                    if (!mime.startsWith("audio/") && extension !in AUDIO_EXTENSIONS) continue
                    runCatching { readOne(child) }
                        .onFailure { Timber.tag(TAG).w(it, "Reading %s failed", name) }
                }
            }

            walk(root, 0)
            retriever.release()
            Settings.shared.phoneFolderCount = kept
            Timber.tag(TAG).d("phone folder seen=%d kept=%d", seen, kept)
            kept
        }
}
