package uz.ovozchi.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class PreferencesManager(context: Context) {
    private val prefs = context.getSharedPreferences("ovozchi_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_HISTORY = "tts_history"
        private const val MAX_HISTORY = 30
        const val DEFAULT_SERVER_URL = "https://ovozchi-tts-api.onrender.com"
    }

    fun getServerUrl(): String {
        return prefs.getString(KEY_SERVER_URL, DEFAULT_SERVER_URL)
            ?.trim()
            ?.trimEnd('/')
            ?.ifEmpty { DEFAULT_SERVER_URL }
            ?: DEFAULT_SERVER_URL
    }

    fun setServerUrl(url: String) {
        val cleaned = url.trim().trimEnd('/').ifEmpty { DEFAULT_SERVER_URL }
        prefs.edit().putString(KEY_SERVER_URL, cleaned).apply()
    }

    fun getHistory(): List<HistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        HistoryItem(
                            id = obj.getString("id"),
                            text = obj.getString("text"),
                            voiceId = obj.getString("voiceId"),
                            voiceName = obj.getString("voiceName"),
                            rate = obj.optDouble("rate", 1.0).toFloat(),
                            timestamp = obj.getLong("timestamp"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(items: List<HistoryItem>) {
        val array = JSONArray()
        items.take(MAX_HISTORY).forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("voiceId", item.voiceId)
                    put("voiceName", item.voiceName)
                    put("rate", item.rate.toDouble())
                    put("timestamp", item.timestamp)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }
}
