package ru.lesh.maxnotify

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.lesh.maxnotify.ui.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                AppScreen(viewModel)
            }
        }
    }
}

@Composable
private fun AppScreen(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tokenInput by remember(settings.botToken) { mutableStateOf(settings.botToken) }
    var keywordInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("MAX Notify Forwarder", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Версия 1: ключевые слова + выбор групп MAX + журнал отправок")
            }
            item {
                PermissionCard(context)
            }
            item {
                Card {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("1. Токен бота MAX", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = { tokenInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Authorization token") },
                            singleLine = true,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.saveToken(tokenInput) }) {
                                Text("Сохранить")
                            }
                            Button(onClick = { viewModel.refreshChats { errorText = it } }) {
                                Text("Загрузить группы")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Отправлять тихо")
                            Switch(
                                checked = settings.notifySilently,
                                onCheckedChange = viewModel::toggleSilentMode,
                            )
                        }
                        if (errorText != null) {
                            Text(errorText!!, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            item {
                Card {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("2. Ключевые слова", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = keywordInput,
                                onValueChange = { keywordInput = it },
                                modifier = Modifier.weight(1f),
                                label = { Text("Например: перевод, оплата, заказ") },
                                singleLine = true,
                            )
                            Button(onClick = {
                                viewModel.addKeyword(keywordInput)
                                keywordInput = ""
                            }) {
                                Text("Добавить")
                            }
                        }
                        if (settings.keywords.isEmpty()) {
                            Text("Ключевые слова пока не добавлены")
                        } else {
                            settings.keywords.forEach { keyword ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = keyword.enabled,
                                            onCheckedChange = { viewModel.toggleKeyword(keyword.id, it) },
                                        )
                                        Text(keyword.value)
                                    }
                                    TextButton(onClick = { viewModel.removeKeyword(keyword.id) }) {
                                        Text("Удалить")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Card {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("3. Группы MAX", fontWeight = FontWeight.Bold)
                        if (settings.chats.isEmpty()) {
                            Text("Список пуст. Сохрани токен и нажми «Загрузить группы».")
                        } else {
                            settings.chats.forEach { chat ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(chat.title.ifBlank { "Чат ${chat.chatId}" }, fontWeight = FontWeight.Medium)
                                        Text("ID: ${chat.chatId} • статус: ${chat.status}")
                                    }
                                    Checkbox(
                                        checked = chat.selected,
                                        onCheckedChange = { viewModel.toggleChat(chat.chatId, it) },
                                    )
                                }
                                Divider()
                            }
                        }
                    }
                }
            }
            item {
                Card {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("4. Журнал", fontWeight = FontWeight.Bold)
                        if (logs.isEmpty()) {
                            Text("Журнал пока пуст")
                        } else {
                            logs.take(20).forEach { log ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${formatTime(log.timestamp)} • ${if (log.success) "OK" else "Ошибка"}",
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text("${log.appName}: ${log.title}")
                                    if (log.text.isNotBlank()) Text(log.text)
                                    Text("Ключевое слово: ${log.matchedKeyword ?: "—"}")
                                    if (log.error != null) {
                                        Text(log.error, color = MaterialTheme.colorScheme.error)
                                    }
                                    Divider()
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun PermissionCard(context: Context) {
    val enabled = isNotificationListenerEnabled(context)
    Card {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Доступ к уведомлениям", fontWeight = FontWeight.Bold)
            Text(if (enabled) "Доступ уже выдан" else "Нужно выдать доступ к уведомлениям")
            Button(onClick = {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }) {
                Text("Открыть настройки")
            }
        }
    }
}

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
    val expected = ComponentName(context, ru.lesh.maxnotify.service.PushNotificationListenerService::class.java).flattenToString()
    return flat.contains(expected)
}

private fun formatTime(timestamp: Long): String =
    SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
