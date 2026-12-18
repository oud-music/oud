package com.metrolist.android.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.metrolist.android.backup.AutomaticBackupWorker
import com.metrolist.android.backup.TelegramBackup
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * Oud: the Telegram backup settings. The token is typed here once per device and stays in the
 * app's private settings, so the same APK can be handed to family and everyone keeps their own
 * library. Nothing here assumes a shared bot or a known account.
 */
@Composable
internal fun TelegramBackupSettings() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = Settings.shared
    var showTokenDialog by remember { mutableStateOf(false) }
    var tokenDraft by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var lastSuccess by remember { mutableStateOf(settings.telegramBackupLastSuccessEpochMillis) }
    var lastError by remember { mutableStateOf(settings.telegramBackupLastError) }

    val hasToken = settings.telegramBotToken.isNotBlank()
    val configured = TelegramBackup.isConfigured()

    SettingsSubScreenGroup(
        title = "النسخ الاحتياطي على تيليجرام",
        description = "اعمل بوت من BotFather وحط التوكن هنا، وكل جهاز يحفظ قوايمه لوحده",
        items =
            listOf(
                SettingsSubScreenItem(
                    title = "توكن البوت",
                    description = if (hasToken) "مضبوط على هذا الجهاز" else "غير مضبوط",
                    onClick = {
                        tokenDraft = ""
                        showTokenDialog = true
                    },
                ),
                SettingsSubScreenItem(
                    title = "افتح BotFather",
                    description = "من هنا تعمل بوت جديد وتاخد التوكن",
                    onClick = { openTelegram(context, "https://t.me/BotFather") },
                ),
                SettingsSubScreenItem(
                    title = "اكتشف الشات",
                    description = "افتح البوت في تيليجرام واضغط Start، وبعدها ارجع واضغط هنا",
                    enabled = hasToken,
                    onClick = {
                        scope.launch {
                            status = "بيدوّر على الشات…"
                            status =
                                TelegramBackup.discoverChatId().fold(
                                    onSuccess = { "تم، الشات اتسجل" },
                                    onFailure = { "فشل: ${it.message.orEmpty()}" },
                                )
                        }
                    },
                ),
                SettingsSubScreenItem(
                    title = "ارفع دلوقتي",
                    description = "بيبعت أحدث نسخة احتياطية للبوت",
                    enabled = configured,
                    onClick = {
                        AutomaticBackupWorker.runNow(context)
                        status = "اتطلب رفع، شوف النتيجة تحت بعد شوية"
                    },
                ),
                SettingsSubScreenItem(
                    title = "آخر رفع",
                    description =
                        if (lastSuccess > 0) {
                            DateFormat.getDateTimeInstance().format(Date(lastSuccess))
                        } else {
                            "لسه محصلش"
                        },
                ),
                SettingsSubScreenItem(
                    title = "آخر خطأ",
                    description = lastError.ifBlank { "مفيش" },
                ),
            ),
    )
    status?.let {
        SettingsSubScreenGroup(title = it, items = emptyList())
    }

    if (showTokenDialog) {
        AlertDialog(
            onDismissRequest = { showTokenDialog = false },
            title = { Text("توكن البوت") },
            text = {
                OutlinedTextField(
                    value = tokenDraft,
                    onValueChange = { tokenDraft = it.trim() },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("123456:ABC…") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    settings.telegramBotToken = tokenDraft
                    settings.telegramChatId = ""
                    runCatching { settings.flush() }
                    lastSuccess = settings.telegramBackupLastSuccessEpochMillis
                    lastError = settings.telegramBackupLastError
                    showTokenDialog = false
                    status = "التوكن اتسجل على الجهاز"
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showTokenDialog = false }) { Text("إلغاء") }
            },
        )
    }
}

private fun openTelegram(
    context: Context,
    url: String,
) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/**
 * Whether the phone's own backup is on. Android only restores app data when the device
 * setting is enabled, so the screen says so plainly and offers a way to turn it on.
 */
@Composable
internal fun AndroidBackupStatus() {
    val context = LocalContext.current
    val enabled =
        remember {
            runCatching {
                // BACKUP_ENABLED is not part of the public SDK, so the setting key is used directly.
                android.provider.Settings.Secure.getInt(context.contentResolver, "backup_enabled")
            }.getOrNull()
        }
    SettingsSubScreenGroup(
        title = "النسخ التلقائي",
        items =
            listOfNotNull(
                SettingsSubScreenItem(
                    title =
                        when (enabled) {
                            1 -> "شغال ✓"
                            0 -> "النسخ مقفول على الموبايل"
                            else -> "مش معروف"
                        },
                    description =
                        when (enabled) {
                            1 -> "المكتبة والقوايم بترجع لوحدها بعد إعادة التسطيب"
                            0 -> "شغّله من إعدادات الموبايل، وإلا المكتبة مش هترجع"
                            else -> "التطبيق مش قادر يقرا حالة النسخ"
                        },
                ),
                if (enabled == 0) {
                    SettingsSubScreenItem(
                        title = "افتح إعدادات النسخ",
                        onClick = { openBackupSettings(context) },
                    )
                } else {
                    null
                },
            ),
    )
}

private fun openBackupSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(android.provider.Settings.ACTION_PRIVACY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.recoverCatching {
        context.startActivity(
            Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
