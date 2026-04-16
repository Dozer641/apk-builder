package ru.lesh.maxnotify.data

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.flow.first

class NotificationForwarder(
    private val context: Context,
    private val storage: AppStorage,
    private val apiClient: MaxApiClient,
) {
    suspend fun forwardIfMatched(
        packageName: String,
        title: String,
        text: String,
    ) {
        val settings = storage.settingsFlow.first()
        if (settings.botToken.isBlank()) return

        val normalizedTitle = title.trim()
        val normalizedText = text.trim()
        val haystack = (normalizedTitle + "\n" + normalizedText).lowercase()
        val enabledKeywords = settings.keywords.filter { it.enabled && it.value.isNotBlank() }
        val match = enabledKeywords.firstOrNull { keyword ->
            haystack.contains(keyword.value.trim().lowercase())
        } ?: return

        val selectedChats = settings.chats.filter { it.selected && it.status == "active" }
        if (selectedChats.isEmpty()) return

        val appName = resolveAppName(packageName)
        val message = buildMessage(appName, packageName, normalizedTitle, normalizedText, match.value)
        var hasError: String? = null
        selectedChats.forEach { chat ->
            val result = apiClient.sendMessage(
                token = settings.botToken,
                chatId = chat.chatId,
                text = message,
                notify = !settings.notifySilently,
            )
            if (result.isFailure && hasError == null) {
                hasError = result.exceptionOrNull()?.message
            }
        }

        storage.appendLog(
            ForwardLog(
                id = System.currentTimeMillis(),
                timestamp = System.currentTimeMillis(),
                packageName = packageName,
                appName = appName,
                title = normalizedTitle,
                text = normalizedText,
                matchedKeyword = match.value,
                targetChats = selectedChats.map { it.chatId },
                success = hasError == null,
                error = hasError,
            )
        )
    }

    fun extractTitle(extras: android.os.Bundle?): String {
        return extras?.getCharSequence(NotificationCompat.EXTRA_TITLE)?.toString().orEmpty()
    }

    fun extractText(extras: android.os.Bundle?): String {
        val text = extras?.getCharSequence(NotificationCompat.EXTRA_TEXT)?.toString().orEmpty()
        if (text.isNotBlank()) return text
        return extras?.getCharSequence(NotificationCompat.EXTRA_BIG_TEXT)?.toString().orEmpty()
    }

    private fun resolveAppName(packageName: String): String {
        return try {
            val pm = context.packageManager
            val applicationInfo = pm.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
            pm.getApplicationLabel(applicationInfo).toString()
        } catch (_: Exception) {
            packageName
        }
    }

    private fun buildMessage(
        appName: String,
        packageName: String,
        title: String,
        text: String,
        keyword: String,
    ): String {
        return buildString {
            append("**Поймано уведомление**\n\n")
            append("**Приложение:** ").append(appName).append("\n")
            append("**Пакет:** ").append(packageName).append("\n")
            append("**Ключевое слово:** ").append(keyword).append("\n")
            if (title.isNotBlank()) append("**Заголовок:** ").append(title).append("\n")
            if (text.isNotBlank()) append("**Текст:** ").append(text).append("\n")
            append("**Время:** ").append(java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date()))
        }
    }
}
