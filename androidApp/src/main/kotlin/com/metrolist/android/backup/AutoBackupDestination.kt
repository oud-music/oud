package com.metrolist.android.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * Where automatic backups go.
 *
 * They have to survive uninstalling the app, so on Android 10 and newer the archive is
 * written to the public Documents/Oud folder through MediaStore instead of the app's
 * private files directory. Older releases keep using the private directory: writing to
 * Documents there needs the WRITE_EXTERNAL_STORAGE runtime permission.
 */
internal object AutoBackupDestination {
    private const val FOLDER = "Oud"
    private const val KEEP_ARCHIVES = 5

    /** Returns a MediaStore uri for a new archive, or null when the caller must use a file. */
    fun createArchive(
        context: Context,
        name: String,
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val values =
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/$FOLDER")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        return runCatching {
            context.contentResolver.insert(collection(), values)
        }.getOrNull()
    }

    /** Publishes a finished archive and drops the oldest ones. */
    fun finishArchive(
        context: Context,
        uri: Uri,
        prefix: String,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val values = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        runCatching { context.contentResolver.update(uri, values, null, null) }
        prune(context, prefix)
    }

    /** The folder shown to the user, for the settings screen. */
    fun publicFolderLabel(): String = "Documents/$FOLDER"

    private fun collection(): Uri = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    private fun prune(
        context: Context,
        prefix: String,
    ) {
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_MODIFIED)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("${Environment.DIRECTORY_DOCUMENTS}/$FOLDER%")
        val found = mutableListOf<Pair<Long, Long>>()
        runCatching {
            context.contentResolver.query(collection(), projection, selection, args, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    found.add(cursor.getLong(0) to cursor.getLong(1))
                }
            }
        }
        found
            .sortedByDescending { it.second }
            .drop(KEEP_ARCHIVES)
            .forEach { (id, _) ->
                runCatching {
                    context.contentResolver.delete(collection(), "${MediaStore.MediaColumns._ID} = ?", arrayOf(id.toString()))
                }
            }
    }

    /** Private fallback used below Android 10. */
    fun privateDirectory(context: Context): File = File(context.filesDir, "automatic-backups")

    /** Writes a small text file next to the archives, through MediaStore when possible. */
    fun writeText(
        context: Context,
        name: String,
        text: String,
    ) {
        val uri = createArchive(context, name)
        if (uri == null) {
            val file = File(privateDirectory(context), name)
            runCatching {
                file.parentFile?.mkdirs()
                file.writeText(text)
            }
            return
        }
        runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) }
            val values = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            context.contentResolver.update(uri, values, null, null)
        }
    }

    /** Reads one of those small files back, wherever it ended up. */
    fun readText(
        context: Context,
        name: String,
    ): String? {
        val fromPrivate =
            File(privateDirectory(context), name).takeIf { it.isFile }?.let { runCatching { it.readText() }.getOrNull() }
        if (fromPrivate != null) return fromPrivate
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
        val args = arrayOf("${Environment.DIRECTORY_DOCUMENTS}/$FOLDER%", name)
        return runCatching {
            context.contentResolver.query(collection(), arrayOf(MediaStore.MediaColumns._ID), selection, args, null)
                ?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use null
                    val id = cursor.getLong(0)
                    val uri = android.content.ContentUris.withAppendedId(collection(), id)
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
        }.getOrNull()
    }
}
