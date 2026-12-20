/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0
 *
 * A cover he picked himself, for one artist, applied to every track of that artist.
 *
 * The picture is copied into the app's own storage and written onto the artist row and onto every
 * song row of that artist, so it beats the artwork inside a file and the one fetched from the web.
 * A later scan carries those urls forward instead of clearing them, so the choice survives a rescan
 * and a restart.
 */
package com.metrolist.android.local

import android.content.Context
import android.net.Uri
import com.metrolist.shared.db.MusicDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.security.MessageDigest

object PhoneArtistCover {
    private const val TAG = "PhoneArtistCover"

    /** Stores the picked picture for this artist. Returns how many tracks were given it. */
    suspend fun apply(
        context: Context,
        database: MusicDatabase,
        artistName: String,
        picked: Uri,
    ): Int =
        withContext(Dispatchers.IO) {
            val name = artistName.trim()
            if (name.isEmpty()) return@withContext 0
            val dir = File(context.filesDir, "artist-covers").apply { mkdirs() }
            val file = File(dir, coverName(name))
            val copied =
                runCatching {
                    context.contentResolver.openInputStream(picked)?.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    } != null
                }.getOrDefault(false)
            if (!copied) {
                Timber.tag(TAG).w("Could not read the picked picture for %s", name)
                return@withContext 0
            }
            val url = Uri.fromFile(file).toString()
            val dao = database.dao()
            var changed = 0
            runCatching {
                val rows = dao.songsByCreateDateAsc().first()
                for (row in rows) {
                    val matches = row.artists.filter { it.name.equals(name, ignoreCase = true) }
                    if (matches.isEmpty()) continue
                    for (artist in matches) {
                        dao.upsert(artist.copy(thumbnailUrl = url))
                    }
                    dao.upsert(row.song.copy(thumbnailUrl = url))
                    changed++
                }
            }.onFailure { Timber.tag(TAG).w(it, "Applying the artist cover failed") }
            Timber.tag(TAG).d("artist cover set name=%s tracks=%d", name, changed)
            changed
        }

    private fun coverName(artistName: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(artistName.lowercase().trim().toByteArray())
        return digest.joinToString("") { "%02x".format(it) } + ".img"
    }
}
