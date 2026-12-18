package com.metrolist.android.backup

import android.accounts.AccountManager
import android.content.Context
import com.google.android.gms.auth.GoogleAuthUtil
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Uploads the backup archive to Google Drive.
 *
 * Everything here is a no-op until [CLIENT_ID] is filled in with the Android OAuth client
 * created for package com.oud.music and the signing key's SHA-1, so the build works and the
 * local archive in Documents/Oud stays the first line of defence either way.
 */
internal object DriveBackupUploader {
    /** Android OAuth client id from the Google Cloud console. Blank disables the upload. */
    const val CLIENT_ID = ""

    private const val SCOPE = "oauth2:https://www.googleapis.com/auth/drive.file"
    private const val FOLDER_NAME = "Oud"
    private const val API = "https://www.googleapis.com/drive/v3"
    private const val UPLOAD_API = "https://www.googleapis.com/upload/drive/v3"

    fun isConfigured(): Boolean = CLIENT_ID.isNotBlank()

    /** Uploads [file] into the Oud folder, replacing the previous archive of the same name. */
    suspend fun upload(
        context: Context,
        name: String,
        length: Long,
        openStream: () -> InputStream?,
    ): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!isConfigured()) return@runCatching "not-configured"
                val token = token(context)
                val folderId = folderId(token)
                val existing = findFile(token, folderId, name)
                if (existing != null) {
                    deleteFile(token, existing)
                }
                val id = createFile(token, folderId, name)
                uploadBytes(token, id, length, openStream)
                Settings.shared.driveBackupLastSuccessEpochMillis = System.currentTimeMillis()
                Settings.shared.driveBackupLastError = ""
                runCatching { Settings.shared.flush() }
                id
            }.onFailure { error ->
                Settings.shared.driveBackupLastError = error.message.orEmpty().take(300)
                runCatching { Settings.shared.flush() }
            }
        }

    private fun token(context: Context): String {
        val account =
            AccountManager
                .get(context)
                .getAccountsByType("com.google")
                .firstOrNull()
                ?.name
                ?: error("No Google account on this device")
        return GoogleAuthUtil.getToken(context, account, SCOPE)
    }

    private fun folderId(token: String): String {
        val query = "name = '${FOLDER_NAME}' and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
        val body = get(token, "$API/files?spaces=drive&fields=files(id)&q=${encode(query)}")
        JSONObject(body).optJSONArray("files")?.let { files ->
            if (files.length() > 0) return files.getJSONObject(0).getString("id")
        }
        val metadata = JSONObject().put("name", FOLDER_NAME).put("mimeType", "application/vnd.google-apps.folder")
        val created = postJson(token, "$API/files?fields=id", metadata.toString())
        return JSONObject(created).getString("id")
    }

    private fun findFile(
        token: String,
        folderId: String,
        name: String,
    ): String? {
        val query = "name = '${escape(name)}' and '${folderId}' in parents and trashed = false"
        val body = get(token, "$API/files?spaces=drive&fields=files(id)&q=${encode(query)}")
        val files = JSONObject(body).optJSONArray("files") ?: return null
        return if (files.length() > 0) files.getJSONObject(0).getString("id") else null
    }

    private fun createFile(
        token: String,
        folderId: String,
        name: String,
    ): String {
        val metadata =
            JSONObject()
                .put("name", name)
                .put("parents", org.json.JSONArray().put(folderId))
        val created = postJson(token, "$API/files?fields=id", metadata.toString())
        return JSONObject(created).getString("id")
    }

    private fun uploadBytes(
        token: String,
        id: String,
        length: Long,
        openStream: () -> InputStream?,
    ) {
        val connection =
            (URL("$UPLOAD_API/files/$id?uploadType=media").openConnection() as HttpURLConnection).apply {
                requestMethod = "PATCH"
                doOutput = true
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "application/zip")
                if (length > 0) setFixedLengthStreamingMode(length) else setChunkedStreamingMode(0)
            }
        try {
            val input = openStream() ?: error("Could not read the backup archive")
            input.use { stream -> connection.outputStream.use { stream.copyTo(it) } }
            if (connection.responseCode !in 200..299) {
                error("Upload failed: HTTP ${connection.responseCode}")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun deleteFile(
        token: String,
        id: String,
    ) {
        val connection =
            (URL("$API/files/$id").openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"
                setRequestProperty("Authorization", "Bearer $token")
            }
        runCatching { connection.responseCode }
        connection.disconnect()
    }

    private fun get(
        token: String,
        url: String,
    ): String {
        val connection =
            (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $token")
            }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("Drive request failed: HTTP $code")
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun postJson(
        token: String,
        url: String,
        json: String,
    ): String {
        val connection =
            (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        try {
            connection.outputStream.use { it.write(json.toByteArray()) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("Drive request failed: HTTP $code")
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun escape(value: String): String = value.replace("'", "\\'")

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
