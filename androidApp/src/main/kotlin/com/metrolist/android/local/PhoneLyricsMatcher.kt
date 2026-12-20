/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0
 *
 * Lyrics for the phone's songs, matched the way a person would look them up: try the name as it is,
 * then without the Arabic marks, then in Latin letters, then the title alone. A provider answer is
 * only accepted when its length agrees with the file, so the lyrics of a different song with the
 * same name are never attached. Which attempt matched is written to the log, so a run of misses
 * says whether Arabic names are the whole problem.
 */
package com.metrolist.android.local

import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.LyricsEntity
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.model.LyricsProviderResult
import com.metrolist.shared.repository.LyricsRepository
import kotlinx.coroutines.flow.firstOrNull
import timber.log.Timber
import kotlin.math.abs

object PhoneLyricsMatcher {
    private const val TAG = "PhoneLyrics"

    /** How far the provider's length may sit from the file's before it is a different recording. */
    private const val DURATION_TOLERANCE_MS = 6_000L

    private data class Attempt(
        val name: String,
        val title: String,
        val artist: String,
    )

    /**
     * Tries the attempts in order and saves the first answer that passes, under the song's own id so
     * the player's lyrics screen finds it without going out again. Returns the attempt that matched.
     */
    suspend fun match(
        database: MusicDatabase,
        repository: LyricsRepository,
        song: SongEntity,
        artistName: String?,
    ): String? {
        val durationMs = song.duration.takeIf { it > 0 }?.toLong()?.times(1000L)
        for (attempt in attempts(song.title, artistName)) {
            val result =
                runCatching {
                    repository
                        .getProviderResultsFlow(
                            videoId = null,
                            title = attempt.title,
                            artist = attempt.artist,
                            duration = durationMs,
                        ).firstOrNull { accepts(it, durationMs, attempt.title) }
                }.getOrNull()
            if (result == null) {
                Timber.tag(TAG).d("no answer attempt=%s song=%s", attempt.name, song.id)
                continue
            }
            runCatching {
                database.dao().saveLyrics(
                    LyricsEntity(
                        id = song.id,
                        lyrics = result.lyrics,
                        provider = result.providerName,
                    ),
                )
            }.onFailure { Timber.tag(TAG).w(it, "Saving the matched lyrics failed") }
            Timber.tag(TAG).d(
                "matched attempt=%s provider=%s song=%s title=%s artist=%s",
                attempt.name,
                result.providerName,
                song.id,
                attempt.title,
                attempt.artist,
            )
            return attempt.name
        }
        Timber.tag(TAG).d(
            "no lyrics for song=%s title=%s artist=%s duration=%s",
            song.id,
            song.title,
            artistName.orEmpty(),
            durationMs,
        )
        return null
    }

    private fun attempts(
        title: String,
        artistName: String?,
    ): List<Attempt> {
        val artist =
            artistName
                ?.takeUnless { it.isBlank() || it == PhoneMusicLibrary.UNKNOWN_ARTIST }
                .orEmpty()
        val out = mutableListOf(Attempt("as-is", title, artist))
        val plainTitle = stripArabicMarks(title)
        val plainArtist = stripArabicMarks(artist)
        if (plainTitle != title || plainArtist != artist) {
            out += Attempt("stripped", plainTitle, plainArtist)
        }
        val latinTitle = romanise(plainTitle)
        val latinArtist = romanise(plainArtist)
        if (latinTitle.isNotBlank() && (latinTitle != plainTitle || latinArtist != plainArtist)) {
            out += Attempt("romanised", latinTitle, latinArtist)
        }
        if (artist.isNotEmpty()) out += Attempt("title-only", title, "")
        return out.distinctBy { it.name }
    }

    /** A provider answer is only used when its length agrees with the file, or its name does. */
    private fun accepts(
        result: LyricsProviderResult,
        durationMs: Long?,
        title: String,
    ): Boolean {
        val providerDuration = result.song.durationMs
        if (durationMs != null && providerDuration != null && providerDuration > 0) {
            return abs(providerDuration - durationMs) <= DURATION_TOLERANCE_MS
        }
        // No length from the provider: fall back to the name, never to "close enough".
        val providerTitle = result.song.title?.takeIf { it.isNotBlank() } ?: return false
        val a = normalise(providerTitle)
        val b = normalise(title)
        return a.isNotEmpty() && b.isNotEmpty() && (a == b || a.contains(b) || b.contains(a))
    }

    private fun normalise(value: String): String =
        stripArabicMarks(value)
            .lowercase()
            .filter { it.isLetterOrDigit() || it == ' ' }
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun stripArabicMarks(value: String): String {
        val out = StringBuilder(value.length)
        for (ch in value) {
            when (ch) {
                // Harakat, tanween, shadda, sukun, superscript alef and the tatweel.
                in '\u064B'..'\u065F', '\u0670', '\u0640' -> Unit
                'أ', 'إ', 'آ', 'ٱ' -> out.append('ا')
                'ى' -> out.append('ي')
                'ؤ' -> out.append('و')
                'ئ' -> out.append('ي')
                else -> out.append(ch)
            }
        }
        return out.toString()
    }

    private fun romanise(value: String): String {
        val out = StringBuilder(value.length)
        for (ch in value) {
            out.append(
                when (ch) {
                    'ا' -> "a"
                    'ب' -> "b"
                    'ت' -> "t"
                    'ث' -> "th"
                    'ج' -> "j"
                    'ح' -> "h"
                    'خ' -> "kh"
                    'د' -> "d"
                    'ذ' -> "dh"
                    'ر' -> "r"
                    'ز' -> "z"
                    'س' -> "s"
                    'ش' -> "sh"
                    'ص' -> "s"
                    'ض' -> "d"
                    'ط' -> "t"
                    'ظ' -> "z"
                    'ع' -> "a"
                    'غ' -> "gh"
                    'ف' -> "f"
                    'ق' -> "q"
                    'ك' -> "k"
                    'ل' -> "l"
                    'م' -> "m"
                    'ن' -> "n"
                    'ه' -> "h"
                    'ة' -> "a"
                    'و' -> "w"
                    'ي' -> "y"
                    'ء', 'ٔ' -> ""
                    else -> ch.toString()
                },
            )
        }
        return out.toString()
    }
}
