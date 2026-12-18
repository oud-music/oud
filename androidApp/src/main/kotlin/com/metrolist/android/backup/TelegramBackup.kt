package com.metrolist.android.backup

import android.content.Context
import com.metrolist.android.BuildConfig
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Sends the backup archive to a Telegram chat through a bot.
 *
 * The bot token and chat id are never in the source: they come from local.properties or from
 * TELEGRAM_BOT_TOKEN / TELEGRAM_CHAT_ID, which CI fills from repository secrets. With either
 * value missing every call is a no-op, so the local archive in Documents/Oud stays the first
 * line of defence.
 */
internal object TelegramBackup {
    /** Settings win over the build, so the app works even when CI had no token. */
    private val token: String
        get() = Settings.shared.telegramBotToken.ifBlank { BuildConfig.TELEGRAM_BOT_TOKEN }

    private val chatId: String
        get() = Settings.shared.telegramChatId.ifBlank { BuildConfig.TELEGRAM_CHAT_ID }

    private const val API = "https://api.telegram.org/bot"
    private const val FILE_API = "https://api.telegram.org/file/bot"

    /** Small pointer file next to the archives so a fresh install can find the last upload. */
    const val POINTER_NAME = "telegram-backup.json"

    fun isConfigured(): Boolean = token.isNotBlank() && chatId.isNotBlank()

    /**
     * Finds the chat id from the first message the bot received. The user starts the bot once
     * in Telegram, the app reads getUpdates and remembers the chat, so nothing is typed by hand.
     */
    suspend fun discoverChatId(): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (token.isBlank()) error("No bot token yet")
                val body = getJson("${API}$token/getUpdates?limit=1")
                val result = JSONObject(body).optJSONArray("result") ?: error("Bot has no messages yet")
                if (result.length() == 0) error("Start the bot in Telegram first")
                val update = result.getJSONObject(0)
                val chat =
                    update.optJSONObject("message")?.optJSONObject("chat")
                        ?: update.optJSONObject("channel_post")?.optJSONObject("chat")
                        ?: error("No chat in the last update")
                val id = chat.optLong("id").toString()
                Settings.shared.telegramChatId = id
                runCatching { Settings.shared.flush() }
                id
            }
        }

    /** Uploads the archive and remembers its file id in [POINTER_NAME]. */
    suspend fun upload(
        context: Context,
        name: String,
        openStream: () -> InputStream?,
    ): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!isConfigured()) return@runCatching "not-configured"
                val boundary = UUID.randomUUID().toString()
                val connection =
                    (URL("${API}$token/sendDocument").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                    }
                try {
                    connection.outputStream.buffered().use { out ->
                        out.write(
                            "--$boundary\r\nContent-Disposition: form-data; name=\"chat_id\"\r\n\r\n$chatId\r\n"
                                .toByteArray(),
                        )
                        out.write(
                            (
                                "--$boundary\r\nContent-Disposition: form-data; name=\"document\"; " +
                                    "filename=\"$name\"\r\nContent-Type: application/zip\r\n\r\n"
                            ).toByteArray(),
                        )
                        val input = openStream() ?: error("Could not read the backup archive")
                        input.use { it.copyTo(out) }
                        out.write("\r\n--$boundary--\r\n".toByteArray())
                    }
                    val code = connection.responseCode
                    val body =
                        (if (code in 200..299) connection.inputStream else connection.errorStream)
                            ?.bufferedReader()
                            ?.use { it.readText() }
                            .orEmpty()
                    if (code !in 200..299) error("Telegram upload failed: HTTP $code")
                    val fileId =
                        JSONObject(body)
                            .optJSONObject("result")
                            ?.optJSONObject("document")
                            ?.optString("file_id")
                            .orEmpty()
                    Settings.shared.telegramBackupLastSuccessEpochMillis = System.currentTimeMillis()
                    Settings.shared.telegramBackupLastError = ""
                    runCatching { Settings.shared.flush() }
                    writePointer(context, fileId, name)
                    fileId
                } finally {
                    connection.disconnect()
                }
            }.onFailure { error ->
                Settings.shared.telegramBackupLastError = error.message.orEmpty().take(300)
                runCatching { Settings.shared.flush() }
            }
        }

    /** Downloads the archive the pointer names, for a restore after a reinstall. */
    suspend fun downloadLatest(
        context: Context,
        destination: File,
    ): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!isConfigured()) error("Telegram backup is not configured")
                val pointer = readPointer(context) ?: error("No backup pointer on this device")
                val fileId = pointer.optString("file_id").ifBlank { error("Pointer has no file id") }
                val info = getJson("${API}$token/getFile?file_id=$fileId")
                val path =
                    JSONObject(info).optJSONObject("result")?.optString("file_path").orEmpty()
                        .ifBlank { error("Telegram did not return a file path") }
                destination.parentFile?.mkdirs()
                val connection = (URL("${FILE_API}$token/$path").openConnection() as HttpURLConnection)
                try {
                    if (connection.responseCode !in 200..299) error("Download failed: HTTP ${connection.responseCode}")
                    connection.inputStream.use { input ->
                        destination.outputStream().use { input.copyTo(it) }
                    }
                } finally {
                    connection.disconnect()
                }
                destination
            }
        }

    private fun getJson(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply { requestMethod = "GET" }
        try {
            val code = connection.responseCode
            val body =
                (if (code in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
            if (code !in 200..299) error("Telegram request failed: HTTP $code")
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun writePointer(
        context: Context,
        fileId: String,
        name: String,
    ) {
        val json =
            JSONObject()
                .put("file_id", fileId)
                .put("name", name)
                .put("uploaded_at", System.currentTimeMillis())
                .toString()
        AutoBackupDestination.writeText(context, POINTER_NAME, json)
    }

    private fun readPointer(context: Context): JSONObject? =
        AutoBackupDestination.readText(context, POINTER_NAME)?.let { runCatching { JSONObject(it) }.getOrNull() }
}
