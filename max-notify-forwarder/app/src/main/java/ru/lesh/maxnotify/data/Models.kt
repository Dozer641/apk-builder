package ru.lesh.maxnotify.data

import kotlinx.serialization.Serializable

@Serializable
data class KeywordRule(
    val id: Long,
    val value: String,
    val enabled: Boolean = true,
)

@Serializable
data class MaxChat(
    val chatId: Long,
    val title: String,
    val status: String = "active",
    val selected: Boolean = false,
)

@Serializable
data class ForwardLog(
    val id: Long,
    val timestamp: Long,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val matchedKeyword: String?,
    val targetChats: List<Long>,
    val success: Boolean,
    val error: String? = null,
)

@Serializable
data class AppSettings(
    val botToken: String = "",
    val keywords: List<KeywordRule> = emptyList(),
    val chats: List<MaxChat> = emptyList(),
    val notifySilently: Boolean = false,
)
