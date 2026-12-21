package com.chucky795.archangelmichael

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

enum class Provider(val id: String, val label: String) {
    OPENROUTER("openrouter", "OpenRouter"),
    GEMINI("gemini", "Gemini");
    companion object { fun from(id: String?) = entries.firstOrNull { it.id == id } ?: OPENROUTER }
}

data class ChatMsg(val role: String, val text: String) // role: "user" | "assistant"

/** Builds and parses OpenRouter / Gemini chat requests. JSON helpers are pure and unit-tested. */
object AiClient {
    const val DEFAULT_OPENROUTER_MODEL = "google/gemini-2.5-flash"
    const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
    const val OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions"
    const val GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta/models/"

    fun cleanModel(model: String?, fallback: String): String =
        (model ?: "").trim().removePrefix("models/").ifBlank { fallback }

    fun buildOpenRouterRequest(system: String, history: List<ChatMsg>): String {
        val msgs = JSONArray()
        msgs.put(JSONObject().put("role", "system").put("content", system))
        history.forEach { m ->
            msgs.put(JSONObject().put("role", if (m.role == "assistant") "assistant" else "user").put("content", m.text))
        }
        return JSONObject().put("messages", msgs).put("temperature", 0.8).toString()
    }

    fun buildGeminiRequest(system: String, history: List<ChatMsg>): String {
        val contents = JSONArray()
        history.forEach { m ->
            contents.put(
                JSONObject()
                    .put("role", if (m.role == "assistant") "model" else "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", m.text)))
            )
        }
        return JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.8))
            .toString()
    }

    class AiException(message: String) : Exception(message)

    private fun errorFrom(root: JSONObject): String? {
        val e = root.opt("error") ?: return null
        return when (e) {
            is JSONObject -> e.optString("message").ifBlank { e.toString() }
            else -> e.toString()
        }
    }

    fun parseOpenRouterResponse(body: String): String {
        val root = try { JSONObject(body) } catch (e: Exception) { throw AiException("Unexpected response from OpenRouter.") }
        errorFrom(root)?.let { throw AiException(it) }
        val choices = root.optJSONArray("choices") ?: throw AiException("OpenRouter returned no reply.")
        val msg = choices.optJSONObject(0)?.optJSONObject("message") ?: throw AiException("OpenRouter returned no reply.")
        val content = msg.opt("content")
        val text = when (content) {
            is String -> content
            is JSONArray -> (0 until content.length()).joinToString("") { i ->
                val p = content.opt(i); if (p is JSONObject) p.optString("text") else p?.toString() ?: ""
            }
            else -> ""
        }.trim()
        if (text.isEmpty()) throw AiException("OpenRouter returned an empty reply.")
        return text
    }

    fun parseGeminiResponse(body: String): String {
        val root = try { JSONObject(body) } catch (e: Exception) { throw AiException("Unexpected response from Gemini.") }
        errorFrom(root)?.let { throw AiException(it) }
        val cand = root.optJSONArray("candidates")?.optJSONObject(0)
            ?: throw AiException(
                root.optJSONObject("promptFeedback")?.optString("blockReason")?.takeIf { it.isNotBlank() }
                    ?.let { "Gemini blocked the request ($it)." } ?: "Gemini returned no reply."
            )
        val parts = cand.optJSONObject("content")?.optJSONArray("parts")
        val text = if (parts == null) "" else (0 until parts.length()).joinToString("") { parts.optJSONObject(it)?.optString("text") ?: "" }
        if (text.isBlank()) throw AiException("Gemini returned an empty reply" + (cand.optString("finishReason").takeIf { it.isNotBlank() }?.let { " ($it)" } ?: "") + ".")
        return text.trim()
    }

    /** Blocking network call; run off the main thread. Returns reply text or throws AiException with a readable message. */
    data class ModelPreset(val label: String, val model: String)

    fun presets(provider: Provider): List<ModelPreset> = if (provider == Provider.OPENROUTER) listOf(
        ModelPreset("Fastest", "google/gemini-2.5-flash-lite"),
        ModelPreset("Balanced", "google/gemini-2.5-flash"),
        ModelPreset("Smartest", "google/gemini-2.5-pro"),
    ) else listOf(
        ModelPreset("Fastest", "gemini-2.5-flash-lite"),
        ModelPreset("Balanced", "gemini-2.5-flash"),
        ModelPreset("Smartest", "gemini-2.5-pro"),
    )

    fun defaultModel(provider: Provider) = if (provider == Provider.OPENROUTER) DEFAULT_OPENROUTER_MODEL else DEFAULT_GEMINI_MODEL

    fun chat(provider: Provider, apiKey: String, model: String, system: String, history: List<ChatMsg>, geminiGrounding: Boolean = false): String {
        if (apiKey.isBlank()) throw AiException("No ${provider.label} API key saved. Add one in Settings.")
        val url: String
        val body: String
        if (provider == Provider.OPENROUTER) {
            url = OPENROUTER_URL
            body = JSONObject(buildOpenRouterRequest(system, history)).put("model", cleanModel(model, DEFAULT_OPENROUTER_MODEL)).toString()
        } else {
            url = GEMINI_BASE + cleanModel(model, DEFAULT_GEMINI_MODEL) + ":generateContent"
            body = JSONObject(buildGeminiRequest(system, history)).also { if (geminiGrounding) it.put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject()))) }.toString()
        }
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (provider == Provider.OPENROUTER) {
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("X-Title", "Archangel Michael")
            } else {
                setRequestProperty("x-goog-api-key", apiKey)
            }
        }
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use(BufferedReader::readText) ?: ""
            if (code !in 200..299) {
                val msg = runCatching { errorFrom(JSONObject(text)) }.getOrNull()
                throw AiException("${provider.label} error $code" + (msg?.let { ": $it" } ?: "") + when (code) {
                    401, 403 -> " (check your API key)"
                    402 -> " (out of credits)"
                    404 -> " (model not found, check the model name)"
                    429 -> " (rate limit reached, try again shortly)"
                    else -> ""
                })
            }
            return if (provider == Provider.OPENROUTER) parseOpenRouterResponse(text) else parseGeminiResponse(text)
        } catch (e: AiException) {
            throw e
        } catch (e: Exception) {
            throw AiException("Network error: ${e.message ?: e.javaClass.simpleName}")
        } finally {
            conn.disconnect()
        }
    }
}

/** Persistent chat history as JSON. */
object ChatHistory {
    const val MAX_MESSAGES = 200

    fun encode(list: List<ChatMsg>): String {
        val arr = JSONArray()
        list.takeLast(MAX_MESSAGES).forEach { arr.put(JSONObject().put("role", it.role).put("text", it.text)) }
        return arr.toString()
    }

    fun decode(json: String?): List<ChatMsg> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ChatMsg(if (o.optString("role") == "assistant") "assistant" else "user", o.optString("text"))
            }
        }.getOrDefault(emptyList())
    }
}
