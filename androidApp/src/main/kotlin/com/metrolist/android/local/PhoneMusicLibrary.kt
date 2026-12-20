/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0
 *
 * The phone's own audio files, read from MediaStore so they sit in the same library as the online
 * tracks and the ones downloaded inside the app. The player already treats a song whose id starts
 * with "local_" as a local file, so these ids are written to fit that path.
 */
package com.metrolist.android.local

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.AlbumEntity
import com.metrolist.shared.db.entities.ArtistEntity
import com.metrolist.shared.db.entities.SongAlbumMap
import com.metrolist.shared.db.entities.SongArtistMap
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.youtube.playback.PlaybackResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import timber.log.Timber
import kotlin.time.Clock

object PhoneMusicLibrary {
    /** Every id this object writes starts here, so the rest of the app can tell a phone file. */
    const val ID_PREFIX = "local_ms:"

    const val UNKNOWN_ARTIST = "فنان غير معروف"
    const val UNKNOWN_ALBUM = "على الجهاز"

    /** The one album that holds every phone song, so the library can point at its source. */
    const val PHONE_ALBUM_ID = "local_album:phone"

    private const val TAG = "PhoneMusic"

    fun isPhoneSong(id: String): Boolean = id.startsWith(ID_PREFIX)

    fun requiredPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, requiredPermission()) == PackageManager.PERMISSION_GRANTED

    /**
     * Reads the phone's music and keeps the library table in step with it. Returns how many phone
     * songs the library now holds.
     */
    suspend fun scan(
        context: Context,
        database: MusicDatabase,
    ): Int =
        withContext(Dispatchers.IO) {
            if (!hasPermission(context)) return@withContext 0
            val dao = database.dao()
            val addedAt = Clock.System.now().toLocalDateTime(TimeZone.UTC)
            val projection =
                arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.DURATION,
                )
            val found = mutableListOf<Triple<String, String, Int>>()
            runCatching {
                context.contentResolver
                    .query(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        projection,
                        "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                        null,
                        "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
                    )?.use { cursor ->
                        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                        val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                        val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                        val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                        while (cursor.moveToNext()) {
                            val mediaId = cursor.getLong(idColumn)
                            val title = cursor.getString(titleColumn)?.trim().orEmpty()
                            if (title.isEmpty()) continue
                            val artist =
                                cursor
                                    .getString(artistColumn)
                                    ?.trim()
                                    ?.takeIf { it.isNotEmpty() && it != "<unknown>" }
                                    ?: UNKNOWN_ARTIST
                            val durationSeconds = (cursor.getLong(durationColumn) / 1000L).toInt()
                            val songId = "$ID_PREFIX$mediaId"
                            val artistId = "local_artist:${artist.lowercase().hashCode()}"
                            dao.upsert(
                                SongEntity(
                                    id = songId,
                                    title = title,
                                    duration = durationSeconds,
                                    albumId = PHONE_ALBUM_ID,
                                    albumName = UNKNOWN_ALBUM,
                                    isLocal = true,
                                    inLibrary = addedAt,
                                    dateModified = addedAt,
                                ),
                            )
                            dao.upsert(ArtistEntity(id = artistId, name = artist, isLocal = true))
                            dao.upsert(SongArtistMap(songId = songId, artistId = artistId, position = 0))
                            dao.upsert(SongAlbumMap(songId = songId, albumId = PHONE_ALBUM_ID, index = found.size))
                            found += Triple(songId, title, durationSeconds)
                        }
                    }
            }.onFailure { Timber.tag(TAG).w(it, "Reading the phone's music failed") }

            // One album that holds the phone's songs, so the library says where they came from and
            // has a place that lists only them.
            if (found.isNotEmpty()) {
                runCatching {
                    dao.upsert(
                        AlbumEntity(
                            id = PHONE_ALBUM_ID,
                            title = UNKNOWN_ALBUM,
                            songCount = found.size,
                            duration = found.sumOf { it.third },
                            isLocal = true,
                            inLibrary = addedAt,
                            // Bookmarked as well as in the library: a signed-in account lists only
                            // bookmarked albums, and his phone songs must show either way.
                            bookmarkedAt = addedAt,
                        ),
                    )
                }.onFailure { Timber.tag(TAG).w(it, "Writing the phone album failed") }
            }
            Timber.tag(TAG).d("phone music scanned songs=%d", found.size)
            found.size
        }

    /** The playback resource for a phone file, or null when the id is not one of ours. */
    fun playbackResource(songId: String): PlaybackResource? {
        if (!isPhoneSong(songId)) return null
        val mediaId = songId.removePrefix(ID_PREFIX).toLongOrNull() ?: return null
        val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId)
        return PlaybackResource(
            videoId = songId,
            url = uri.toString(),
            headers = emptyMap(),
            loudnessDb = null,
            expiresAt = null,
            clientName = "local",
            profileId = "local",
        )
    }
}
