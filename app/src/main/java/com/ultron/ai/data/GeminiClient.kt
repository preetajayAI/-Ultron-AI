package com.ultron.ai.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class GeminiException(message: String) : Exception(message)

/** Direct mode sends the API key to Google. Backend mode sends only your proxy token. */
data class GeminiEndpoint(val apiKey: String, val backendUrl: String, val backendToken: String) {
    val configured: Boolean get() = if (backendUrl.isNotBlank()) backendToken.isNotBlank() else apiKey.isNotBlank()
}

class GeminiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    private fun builder(endpoint: GeminiEndpoint, path: String, query: Map<String, String> = emptyMap()): Request.Builder {
        if (!endpoint.configured) throw GeminiException("Gemini is not set up. Open Settings and add your key.")
        val base = endpoint.backendUrl.ifBlank { "https://generativelanguage.googleapis.com" }.trim().trimEnd('/')
        val url = "$base/v1beta/$path".toHttpUrlOrNull()?.newBuilder()
            ?: throw GeminiException("The backend URL is not valid.")
        query.forEach { (k, v) -> url.addQueryParameter(k, v) }
        // Validate here: OkHttp's own error message would repeat the secret.
        val secret = if (endpoint.backendUrl.isBlank()) endpoint.apiKey else endpoint.backendToken
        if (secret.any { it !in '!'..'~' }) throw GeminiException("The key or token has invalid characters. Enter it again.")
        val request = Request.Builder().url(url.build())
        return if (endpoint.backendUrl.isBlank()) request.header("x-goog-api-key", endpoint.apiKey)
        else request.header("X-Ultron-Token", endpoint.backendToken)
    }

    private fun execute(request: Request): JSONObject {
        try {
            return http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = runCatching { JSONObject(body).getJSONObject("error").getString("message") }
                        .getOrDefault("Request failed")
                    val hint = when (response.code) {
                        400, 401, 403 -> "Check your API key (create an auth key in Google AI Studio)."
                        404 -> "Model not found. Run Test Connection and pick another model."
                        429 -> "Quota or rate limit reached. Wait, then try again."
                        in 500..599 -> "Gemini is having trouble. Try again."
                        else -> ""
                    }
                    throw GeminiException("Error ${response.code}: $detail $hint".trim())
                }
                JSONObject(body)
            }
        } catch (e: IOException) {
            throw GeminiException("No connection: ${e.message ?: "check your internet"}")
        } catch (e: org.json.JSONException) {
            throw GeminiException("The server sent an unreadable response.")
        }
    }

    /** Models that this key can use with generateContent. */
    suspend fun listModels(endpoint: GeminiEndpoint): List<String> = withContext(Dispatchers.IO) {
        val result = mutableListOf<String>()
        var page = ""
        do {
            val query = mutableMapOf("pageSize" to "200")
            if (page.isNotBlank()) query["pageToken"] = page
            val json = execute(builder(endpoint, "models", query).get().build())
            val models = json.optJSONArray("models") ?: JSONArray()
            for (i in 0 until models.length()) {
                val model = models.getJSONObject(i)
                val methods = model.optJSONArray("supportedGenerationMethods")?.toString().orEmpty()
                val name = model.optString("name").removePrefix("models/")
                val textModel = listOf("tts", "image", "live", "embedding", "transcribe", "audio").none { it in name }
                if ("generateContent" in methods && name.startsWith("gemini") && textModel) result += name
            }
            page = json.optString("nextPageToken")
        } while (page.isNotBlank())
        result.sorted()
    }

    suspend fun generate(
        endpoint: GeminiEndpoint,
        model: String,
        systemPrompt: String,
        history: List<Message>,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        // Roles must start with "user" and alternate.
        val turns = mutableListOf<Pair<String, String>>()
        (history.map { (if (it.fromUser) "user" else "model") to it.text } + ("user" to prompt)).forEach { (role, text) ->
            if (turns.isEmpty() && role == "model") return@forEach
            if (turns.isNotEmpty() && turns.last().first == role) {
                turns[turns.lastIndex] = role to (turns.last().second + "\n" + text)
            } else turns += role to text
        }

        fun parts(text: String) = JSONArray().put(JSONObject().put("text", text))
        val contents = JSONArray()
        turns.forEach { (role, text) -> contents.put(JSONObject().put("role", role).put("parts", parts(text))) }
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", parts(systemPrompt)))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json"))

        val request = builder(endpoint, "models/$model:generateContent")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        val json = execute(request)
        val candidate = json.optJSONArray("candidates")?.optJSONObject(0)
            ?: throw GeminiException("Gemini returned no answer. The request may have been blocked.")
        if (candidate.optString("finishReason") == "MAX_TOKENS") {
            throw GeminiException("The answer was too long and got cut off. Ask for it in smaller parts.")
        }
        val answer = StringBuilder()
        val answerParts = candidate.optJSONObject("content")?.optJSONArray("parts") ?: JSONArray()
        for (i in 0 until answerParts.length()) {
            val part = answerParts.getJSONObject(i)
            if (!part.optBoolean("thought")) answer.append(part.optString("text"))
        }
        if (answer.isBlank()) throw GeminiException("Gemini returned an empty answer.")
        answer.toString()
    }
}
