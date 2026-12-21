package com.chucky795.archangelmichael

import java.util.TimeZone

/** One conversation turn shared by Voice and Chat: fresh clock, optional live web context, AI call. */
object MichaelBrain {
    data class TurnResult(val reply: String, val usedWeb: Boolean)

    /** Blocking; call from a background thread. Throws AiClient.AiException with a readable message. */
    fun respond(settings: Settings, history: List<ChatMsg>, userText: String, spoken: Boolean, forceWeb: Boolean): TurnResult {
        val provider = settings.provider
        val (web, searched) = runCatching { WebLookup.gatherContext(userText, settings.webAccess, forceWeb) }.getOrDefault("" to false)
        val system = MichaelPersona.buildSystemPrompt(
            personality = settings.personality(),
            memories = settings.memories(),
            spoken = spoken,
            webContext = web,
            nowMillis = System.currentTimeMillis(),
            timeZone = TimeZone.getDefault(),
        )
        val msgs = (history + ChatMsg("user", userText)).takeLast(24)
        val key = settings.apiKey(provider)
        val model = settings.model(provider)
        val reply = try {
            AiClient.chat(provider, key, model, system, msgs, geminiGrounding = provider == Provider.GEMINI && searched)
        } catch (e: AiClient.AiException) {
            // If Google Search grounding isn't available for this key/model, retry without it (DuckDuckGo context is still included).
            if (provider == Provider.GEMINI && searched) AiClient.chat(provider, key, model, system, msgs, geminiGrounding = false) else throw e
        }
        return TurnResult(reply, web.isNotBlank())
    }
}
