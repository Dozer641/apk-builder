package ru.lesh.maxnotify.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class MaxApiClient {
    private val client = OkHttpClient()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchChats(token: String): Result<List<MaxChat>> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("https://platform-api.max.ru/chats")
                .addHeader("Authorization", token)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("MAX /chats failed: ${response.code} ${response.body.string()}")
                }
                val body = response.body.string()
                val root = JSONObject(body)
                val chatsArray = root.optJSONArray("chats") ?: JSONArray()
                buildList {
                    for (i in 0 until chatsArray.length()) {
                        val item = chatsArray.getJSONObject(i)
                        add(
                            MaxChat(
                                chatId = item.optLong("chat_id"),
                                title = item.optString("title", "Чат ${item.optLong("chat_id")}"),
                                status = item.optString("status", "active"),
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun sendMessage(
        token: String,
        chatId: Long,
        text: String,
        notify: Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("text", text)
                .put("notify", notify)
                .put("format", "markdown")
            val request = Request.Builder()
                .url("https://platform-api.max.ru/messages?chat_id=$chatId")
                .addHeader("Authorization", token)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("MAX /messages failed: ${response.code} ${response.body.string()}")
                }
            }
        }
    }
}
