package ru.lesh.maxnotify.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.lesh.maxnotify.data.AppSettings
import ru.lesh.maxnotify.data.AppStorage
import ru.lesh.maxnotify.data.KeywordRule
import ru.lesh.maxnotify.data.MaxApiClient
import ru.lesh.maxnotify.data.MaxChat

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = AppStorage(application)
    private val apiClient = MaxApiClient()

    val settings: StateFlow<AppSettings> = storage.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings(),
    )

    val logs = storage.logsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    fun saveToken(token: String) {
        viewModelScope.launch {
            storage.saveSettings(settings.value.copy(botToken = token.trim()))
        }
    }

    fun toggleSilentMode(enabled: Boolean) {
        viewModelScope.launch {
            storage.saveSettings(settings.value.copy(notifySilently = enabled))
        }
    }

    fun addKeyword(keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            val current = settings.value
            val updated = current.keywords + KeywordRule(
                id = System.currentTimeMillis(),
                value = trimmed,
                enabled = true,
            )
            storage.saveSettings(current.copy(keywords = updated.distinctBy { it.value.lowercase() }))
        }
    }

    fun toggleKeyword(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            val current = settings.value
            storage.saveSettings(
                current.copy(
                    keywords = current.keywords.map {
                        if (it.id == id) it.copy(enabled = enabled) else it
                    }
                )
            )
        }
    }

    fun removeKeyword(id: Long) {
        viewModelScope.launch {
            val current = settings.value
            storage.saveSettings(current.copy(keywords = current.keywords.filterNot { it.id == id }))
        }
    }

    fun toggleChat(chatId: Long, selected: Boolean) {
        viewModelScope.launch {
            val current = settings.value
            storage.saveSettings(
                current.copy(
                    chats = current.chats.map {
                        if (it.chatId == chatId) it.copy(selected = selected) else it
                    }
                )
            )
        }
    }

    fun refreshChats(onError: (String) -> Unit = {}) {
        val token = settings.value.botToken
        if (token.isBlank()) {
            onError("Сначала укажи токен бота MAX")
            return
        }
        viewModelScope.launch {
            val current = settings.value
            val selectedMap = current.chats.associateBy({ it.chatId }, { it.selected })
            val result = apiClient.fetchChats(token)
            result.onSuccess { chats ->
                val merged = chats.map { chat ->
                    chat.copy(selected = selectedMap[chat.chatId] ?: false)
                }
                storage.saveSettings(current.copy(chats = merged))
            }.onFailure { error ->
                onError(error.message ?: "Не удалось загрузить чаты")
            }
        }
    }
}
