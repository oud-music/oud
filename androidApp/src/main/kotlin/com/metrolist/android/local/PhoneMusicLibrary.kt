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
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.youtube.playback.PlaybackResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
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

    /** Shorter than this is a clip, a voice note or an alert, not a song. */
    internal const val MIN_DURATION_MS = 30_000L

    private val JUNK_FOLDERS =
        listOf("/ringtones/", "/notifications/", "/alarms/", "/ui/", "/system_alerts/")

    fun isPhoneSong(id: String): Boolean = id.startsWith(ID_PREFIX)

    /**
     * The primary volume keeps the short id so the rows written by the first scan keep working.
     * Files on any other volume (an SD card) carry the volume in the id, or the player would read
     * the wrong file.
     */
    private fun songIdFor(
        volume: String,
        mediaId: Long,
    ): String = if (volume == MediaStore.VOLUME_EXTERNAL_PRIMARY) "$ID_PREFIX$mediaId" else "$ID_PREFIX$volume:$mediaId"

    private fun splitId(songId: String): Pair<String, Long>? {
        val rest = songId.removePrefix(ID_PREFIX)
        val cut = rest.lastIndexOf(':')
        if (cut < 0) {
            val id = rest.toLongOrNull() ?: return null
            return MediaStore.VOLUME_EXTERNAL_PRIMARY to id
        }
        val id = rest.substring(cut + 1).toLongOrNull() ?: return null
        return rest.substring(0, cut) to id
    }

    /** Every volume that can hold audio, so a song on an SD card is not invisible. */
    private fun audioVolumes(context: Context): List<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore
                .getExternalVolumeNames(context)
                .toList()
                .ifEmpty { listOf(MediaStore.VOLUME_EXTERNAL_PRIMARY) }
                .sorted()
        } else {
            listOf("external")
        }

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
    ): ScanResult =
        withContext(Dispatchers.IO) {
            if (!hasPermission(context)) return@withContext ScanResult(permission = false)
            val dao = database.dao()
            val addedAt = Clock.System.now().toLocalDateTime(TimeZone.UTC)
            val columns =
                buildList {
                    add(MediaStore.Audio.Media._ID)
                    add(MediaStore.Audio.Media.TITLE)
                    add(MediaStore.Audio.Media.ARTIST)
                    add(MediaStore.Audio.Media.DURATION)
                    add(MediaStore.Audio.Media.MIME_TYPE)
                    add(MediaStore.Audio.Media.IS_MUSIC)
                    add(MediaStore.Audio.Media.SIZE)
                    add(MediaStore.Audio.Media.DATA)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(MediaStore.Audio.Media.RELATIVE_PATH)
                }.toTypedArray()
            val found = mutableListOf<Triple<String, String, Int>>()
            var scanned = 0
            var flaggedMusic = 0
            var audioMime = 0
            var longEnough = 0
            var kept = 0
            var filesAudio = 0
            var filesNote = ""
            val volumes = audioVolumes(context)

            // How many phone rows were in the library before this scan: if it stays at one while the
            // scan keeps finding more, the rows are being written and something else is hiding them.
            val storedBefore =
                runCatching {
                    database.dao().songsByCreateDateAsc().first().count { it.song.id.startsWith(ID_PREFIX) }
                }.getOrDefault(-1)

            // Covers already on a row survive the scan: a picture he picked himself, or one already
            // fetched, must not be wiped by the next launch.
            val previous =
                runCatching { database.dao().songsByCreateDateAsc().first() }.getOrDefault(emptyList())
            val previousSongCovers = previous.associate { it.song.id to it.song.thumbnailUrl }
            val previousArtistCovers =
                previous.flatMap { it.artists }.associate { it.name to it.thumbnailUrl }

            for (volume in volumes) {
                runCatching {
                    val uri = MediaStore.Audio.Media.getContentUri(volume)
                    context.contentResolver
                        .query(
                            uri,
                            columns,
                            // Oud lab: no IS_MUSIC filter here. Downloaded MP3s and forwarded audio
                            // are routinely stored with the flag at 0, and that flag alone hid his
                            // library.
                            null,
                            null as Array<String>?,
                            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
                        )?.use { cursor ->
                            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                            val mimeColumn = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                            val musicColumn = cursor.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC)
                            val sizeColumn = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                            val dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                            val relativeColumn =
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                                } else {
                                    -1
                                }
                            while (cursor.moveToNext()) {
                                scanned++
                                val mime = if (mimeColumn >= 0) cursor.getString(mimeColumn)?.lowercase().orEmpty() else ""
                                val isMusic = musicColumn >= 0 && cursor.getInt(musicColumn) != 0
                                val durationMs = if (durationColumn >= 0) cursor.getLong(durationColumn) else 0L
                                val size = if (sizeColumn >= 0) cursor.getLong(sizeColumn) else 0L
                                val path =
                                    (
                                        (if (relativeColumn >= 0) cursor.getString(relativeColumn) else null)
                                            ?: (if (dataColumn >= 0) cursor.getString(dataColumn) else null)
                                    )?.lowercase().orEmpty()
                                if (isMusic) flaggedMusic++
                                if (mime.startsWith("audio/")) audioMime++
                                // Keep it if either the scanner calls it music or it is plainly audio.
                                if (!isMusic && !mime.startsWith("audio/")) continue
                                // Junk by behaviour, not by the scanner's flag: short clips, empty
                                // rows and the folders that only ever hold alerts.
                                if (durationMs < MIN_DURATION_MS) continue
                                longEnough++
                                if (size <= 0L) continue
                                if (path.isNotEmpty() && JUNK_FOLDERS.any { path.contains(it) }) continue
                                val title = cursor.getString(titleColumn)?.trim().orEmpty()
                                if (title.isEmpty()) continue
                                kept++
                                val songId = songIdFor(volume, cursor.getLong(idColumn))
                                val artist =
                                    cursor
                                        .getString(artistColumn)
                                        ?.trim()
                                        ?.takeIf { it.isNotEmpty() && it != "<unknown>" }
                                        ?: UNKNOWN_ARTIST
                                val durationSeconds = (durationMs / 1000L).toInt()
                                val artistId = "local_artist:${artist.lowercase().hashCode()}"
                                dao.upsert(
                                    SongEntity(
                                        id = songId,
                                        title = title,
                                        duration = durationSeconds,
                                        thumbnailUrl = previousSongCovers[songId],
                                        albumId = PHONE_ALBUM_ID,
                                        albumName = UNKNOWN_ALBUM,
                                        isLocal = true,
                                        inLibrary = addedAt,
                                        dateModified = addedAt,
                                    ),
                                )
                                dao.upsert(
                                    ArtistEntity(
                                        id = artistId,
                                        name = artist,
                                        isLocal = true,
                                        thumbnailUrl = previousArtistCovers[artist],
                                    ),
                                )
                                dao.upsert(SongArtistMap(songId = songId, artistId = artistId, position = 0))
                                dao.upsert(SongAlbumMap(songId = songId, albumId = PHONE_ALBUM_ID, index = found.size))
                                found += Triple(songId, title, durationSeconds)
                            }
                        }
                    // Every file the storage calls audio, whether or not MediaStore listed it in the
                    // audio table. If this is far above the audio rows, the files exist and are only
                    // missing from the table the scan reads.
                    runCatching {
                        val filesUri = MediaStore.Files.getContentUri(volume)
                        val filesSelection =
                            "(media_type = ${MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO} OR " +
                                "lower(mime_type) LIKE 'audio/%')"
                        context.contentResolver
                            .query(filesUri, arrayOf(MediaStore.Files.FileColumns._ID), filesSelection, null, null)
                            ?.use { cursor -> filesAudio += cursor.count }
                    }.onFailure {
                        // The platform can refuse the Files table to an app that only holds the audio
                        // permission, and then this count is meaningless rather than zero.
                        filesNote = it.javaClass.simpleName + ": " + (it.message ?: "")
                        Timber.tag(TAG).w(it, "Files table probe refused on %s", volume)
                    }
                }.onFailure { Timber.tag(TAG).w(it, "Reading volume %s failed", volume) }
            }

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
            val result =
                ScanResult(
                    kept = kept,
                    scanned = scanned,
                    flaggedMusic = flaggedMusic,
                    audioMime = audioMime,
                    longEnough = longEnough,
                    filesAudio = filesAudio,
                    volumes = volumes.joinToString(","),
                    storedBefore = storedBefore,
                    filesNote = filesNote,
                )
            Timber.tag(TAG).d(
                "phone music volumes=%s rows=%d flaggedMusic=%d audioMime=%d longEnough=%d kept=%d " +
                    "filesAudio=%d storedBefore=%d",
                result.volumes,
                result.scanned,
                result.flaggedMusic,
                result.audioMime,
                result.longEnough,
                result.kept,
                result.filesAudio,
                result.storedBefore,
            )
            // Kept where the screens can read it: a toast disappears before it can be read.
            runCatching {
                Settings.shared.phoneScanKept = result.kept
                Settings.shared.phoneScanRows = result.scanned
                Settings.shared.phoneScanFiles = result.filesAudio
                Settings.shared.phoneScanStored = result.storedBefore
                Settings.shared.phoneScanVolumes = result.volumes
                Settings.shared.phoneScanFilesNote = result.filesNote
                Settings.shared.phoneScanGeneration = Settings.shared.phoneScanGeneration + 1
            }
            lastResult = result
            result
        }

    /** The last scan of this run, for anything that wants the numbers directly. */
    @Volatile
    var lastResult: ScanResult? = null

    /** What one scan saw, so the app can say which filter was doing the excluding. */
    data class ScanResult(
        val kept: Int = 0,
        val scanned: Int = 0,
        val flaggedMusic: Int = 0,
        val audioMime: Int = 0,
        val longEnough: Int = 0,
        val filesAudio: Int = 0,
        val volumes: String = "",
        val storedBefore: Int = -1,
        val filesNote: String = "",
        val permission: Boolean = true,
    )

    /**
     * Rewrites the one phone album from whatever rows exist now, so it counts the songs from both
     * the MediaStore scan and a picked folder.
     */
    suspend fun refreshAlbum(database: MusicDatabase) {
        runCatching {
            val rows = database.dao().songsByCreateDateAsc().first().filter { it.song.id.startsWith(ID_PREFIX) }
            if (rows.isEmpty()) return@runCatching
            val addedAt = Clock.System.now().toLocalDateTime(TimeZone.UTC)
            database.dao().upsert(
                AlbumEntity(
                    id = PHONE_ALBUM_ID,
                    title = UNKNOWN_ALBUM,
                    songCount = rows.size,
                    duration = rows.sumOf { it.song.duration },
                    isLocal = true,
                    inLibrary = addedAt,
                    bookmarkedAt = addedAt,
                ),
            )
        }.onFailure { Timber.tag(TAG).w(it, "Refreshing the phone album failed") }
    }

    /** The playback resource for a phone file, or null when the id is not one of ours. */
    /** A song read from a folder he picked keeps the whole document uri after "doc/". */
    const val FOLDER_MARK = "doc/"

    fun playbackResource(songId: String): PlaybackResource? {
        if (!isPhoneSong(songId)) return null
        val rest = songId.removePrefix(ID_PREFIX)
        val url =
            if (rest.startsWith(FOLDER_MARK)) {
                rest.removePrefix(FOLDER_MARK)
            } else {
                val (volume, mediaId) = splitId(songId) ?: return null
                val collection =
                    if (volume == MediaStore.VOLUME_EXTERNAL_PRIMARY) {
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    } else {
                        MediaStore.Audio.Media.getContentUri(volume)
                    }
                ContentUris.withAppendedId(collection, mediaId).toString()
            }
        return PlaybackResource(
            videoId = songId,
            url = url,
            headers = emptyMap(),
            loudnessDb = null,
            expiresAt = null,
            clientName = "local",
            profileId = "local",
        )
    }
}
