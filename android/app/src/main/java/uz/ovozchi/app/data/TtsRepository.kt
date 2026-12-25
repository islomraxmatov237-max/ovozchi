package uz.ovozchi.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class TtsRepository(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun checkHealth(serverUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${serverUrl.trim().trimEnd('/')}/health"
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Server javobi: ${response.code}")
                }
                "Serverga ulanish muvaffaqiyatli!"
            }
        }
    }

    suspend fun synthesize(
        serverUrl: String,
        text: String,
        voiceId: String,
        rate: Float,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = serverUrl.trim().trimEnd('/')
            val bodyJson = JSONObject().apply {
                put("text", text)
                put("voice", voiceId)
                put("rate", rate.toDouble())
                put("pitch", 0)
            }.toString()

            val request = Request.Builder()
                .url("$cleanBase/tts")
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string().orEmpty()
                    val detail = runCatching {
                        JSONObject(errorBody).optString("detail")
                    }.getOrNull().orEmpty()
                    val message = detail.ifBlank {
                        "Server xatosi (${response.code}). Sozlamalardan server manzilini tekshiring."
                    }
                    throw IllegalStateException(message)
                }

                val bytes = response.body?.bytes()
                    ?: throw IllegalStateException("Server bo'sh audio qaytardi.")
                if (bytes.isEmpty()) {
                    throw IllegalStateException("Server bo'sh audio qaytardi.")
                }

                val cacheDir = File(context.cacheDir, "tts").apply { mkdirs() }
                val outFile = File(cacheDir, "ovozchi_${System.currentTimeMillis()}.mp3")
                outFile.writeBytes(bytes)
                outFile
            }
        }
    }
}
