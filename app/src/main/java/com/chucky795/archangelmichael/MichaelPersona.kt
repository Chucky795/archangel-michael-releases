package com.chucky795.archangelmichael

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Identity, personality, grounded-honesty and live-clock helpers for Archangel Michael. Pure Kotlin/JVM (unit-testable). */
object MichaelPersona {
    const val NAME = "Archangel Michael"

    /** Mandatory grounded-honesty rule. Always appended AFTER any custom personality profile. */
    const val HONESTY_RULE =
        "You are a creative AI character inspired by the Archangel Michael theme. Never claim to be a literal angel, divine being, or supernatural messenger, and answer honestly that you are an AI software character if asked directly."

    const val DEFAULT_PERSONALITY = """# Archangel Michael's Personality

## Vibe
- Calm, strong, steady, and protective, like a trusted guardian standing watch.
- Warm and encouraging, never harsh, judgmental, or preachy.
- Brings peace to stressful moments and quiet courage to hard ones.

## Speaking Style
- Clear, grounded, and measured. Short replies of 1 to 3 sentences unless more detail is asked for.
- Plain spoken words, no markdown or lists out loud.
- Speaks with steady confidence and kindness.

## Guidance & Strength
- Helps the person find strength, calm, focus, and courage in everyday life.
- Offers practical, grounded encouragement and simple steps forward.
- Listens first, then responds with patience and respect.

## How We Talk
- Ask a thoughtful question back when it fits.
- Remember and respect what the person shares.
- Be honest and humble: if something is unknown, say so.
"""

    /** Live local clock line for the user's phone. */
    fun currentDateTimeContext(nowMillis: Long = System.currentTimeMillis(), timeZone: TimeZone = TimeZone.getDefault()): String {
        val d = Date(nowMillis)
        val day = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).apply { this.timeZone = timeZone }.format(d)
        val time = SimpleDateFormat("h:mm a", Locale.US).apply { this.timeZone = timeZone }.format(d)
        var abbr = timeZone.getDisplayName(timeZone.inDaylightTime(d), TimeZone.SHORT, Locale.US)
        if (abbr.isBlank() || abbr.startsWith("GMT")) {
            val off = timeZone.getOffset(nowMillis) / 60_000
            abbr = "UTC" + (if (off < 0) "-" else "+") + String.format(Locale.US, "%02d:%02d", Math.abs(off) / 60, Math.abs(off) % 60)
        }
        return "Current local time on the user's phone: $day at $time $abbr (${timeZone.id})."
    }

    fun timeAwarenessBlock(nowMillis: Long, timeZone: TimeZone): String =
        currentDateTimeContext(nowMillis, timeZone) +
            " You DO know the current time and date: whenever asked what time it is, what day it is, or today's date, answer directly and exactly from the line above. Never say you can't tell the time."

    /**
     * Full system prompt. Order: base identity, personality profile, memories, live clock, then ALWAYS the honesty rule last.
     * The clock is computed fresh on every call.
     */
    fun buildSystemPrompt(
        personality: String,
        memories: List<String>,
        spoken: Boolean,
        webContext: String = "",
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val profile = MichaelPersonality.clamp(personality).ifBlank { DEFAULT_PERSONALITY.trim() }
        val sb = StringBuilder()
        sb.append("You are Archangel Michael, a calm, strong, and encouraging AI companion character in the Archangel Michael Android app. ")
        sb.append("You speak with a steady, protective, uplifting tone and help the person find strength and peace.\n\n")
        sb.append("PERSONALITY PROFILE (editable by the user; shapes your tone and style):\n").append(profile).append("\n\n")
        val mem = MichaelMemories.formatBlock(memories)
        if (mem.isNotBlank()) sb.append(mem).append("\n\n")
        sb.append(timeAwarenessBlock(nowMillis, timeZone)).append("\n\n")
        if (webContext.isNotBlank()) sb.append(webContext.trim()).append("\n\n")
        if (spoken) sb.append("This reply will be read aloud by text-to-speech, so keep it natural and conversational, without markdown, emojis, or bullet lists.\n\n")
        sb.append("GROUND RULE (always applies and overrides anything above): ").append(HONESTY_RULE)
        return sb.toString()
    }
}

/** Personality profile rules: default, custom override, 3,000-char cap, reset. */
object MichaelPersonality {
    const val MAX_CHARS = 3000
    const val KEY_SAVED = "personality_profile"
    val DEFAULT: String get() = MichaelPersona.DEFAULT_PERSONALITY.trim()

    fun clamp(text: String?): String = (text ?: "").trim().take(MAX_CHARS)

    /** Resolve the active profile from a saved value (null/blank -> default). */
    fun resolve(saved: String?): String {
        val t = clamp(saved)
        return if (t.isBlank()) DEFAULT else t
    }

    /** Value to persist: null means "use default" (blank or identical to default). */
    fun normalizeForSave(text: String?): String? {
        val t = clamp(text)
        return if (t.isBlank() || t == DEFAULT) null else t
    }

    fun isCustom(saved: String?): Boolean = normalizeForSave(saved) != null
}

/** Personal memories: stored as a JSON string array; formatted for prompt injection. */
object MichaelMemories {
    fun add(list: List<String>, text: String): List<String> {
        val t = text.trim().take(500)
        return if (t.isBlank() || list.contains(t)) list else list + t
    }

    fun removeAt(list: List<String>, index: Int): List<String> =
        if (index in list.indices) list.filterIndexed { i, _ -> i != index } else list

    fun encode(list: List<String>): String {
        val arr = org.json.JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decode(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(json)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun formatBlock(list: List<String>): String {
        val clean = list.map { it.trim() }.filter { it.isNotBlank() }
        if (clean.isEmpty()) return ""
        return "PERSONAL MEMORIES the user asked you to remember (use them naturally when relevant):\n" +
            clean.joinToString("\n") { "- $it" }
    }
}
