package com.chucky795.archangelmichael

import android.content.Context
import android.content.SharedPreferences

/** All app settings live only in this app's private SharedPreferences on the phone. No keys are embedded in the app. */
class Settings(ctx: Context) {
    private val p: SharedPreferences = ctx.applicationContext.getSharedPreferences("archangel_michael_settings", Context.MODE_PRIVATE)

    var provider: Provider
        get() = Provider.from(p.getString("provider", null))
        set(v) = p.edit().putString("provider", v.id).apply()

    fun apiKey(provider: Provider): String = p.getString("key_" + provider.id, "") ?: ""
    fun setApiKey(provider: Provider, key: String) = p.edit().putString("key_" + provider.id, key.trim()).apply()

    fun model(provider: Provider): String =
        AiClient.cleanModel(p.getString("model_" + provider.id, null), AiClient.defaultModel(provider))
    fun setModel(provider: Provider, model: String) = p.edit().putString("model_" + provider.id, model.trim()).apply()

    var autoSpeak: Boolean
        get() = p.getBoolean("auto_speak", true)
        set(v) = p.edit().putBoolean("auto_speak", v).apply()
    var pitch: Float
        get() = p.getFloat("pitch", 0.82f)
        set(v) = p.edit().putFloat("pitch", v).apply()
    var rate: Float
        get() = p.getFloat("rate", 0.92f)
        set(v) = p.edit().putFloat("rate", v).apply()
    var webAccess: Boolean
        get() = p.getBoolean("web_access", true)
        set(v) = p.edit().putBoolean("web_access", v).apply()

    fun savedPersonality(): String? = p.getString(MichaelPersonality.KEY_SAVED, null)
    fun personality(): String = MichaelPersonality.resolve(savedPersonality())
    fun savePersonality(text: String) {
        val n = MichaelPersonality.normalizeForSave(text)
        if (n == null) resetPersonality() else p.edit().putString(MichaelPersonality.KEY_SAVED, n).apply()
    }
    fun resetPersonality() = p.edit().remove(MichaelPersonality.KEY_SAVED).apply()

    fun memories(): List<String> = MichaelMemories.decode(p.getString("memories", null))
    fun setMemories(list: List<String>) = p.edit().putString("memories", MichaelMemories.encode(list)).apply()

    fun chatHistory(): List<ChatMsg> = ChatHistory.decode(p.getString("chat_history", null))
    fun setChatHistory(list: List<ChatMsg>) = p.edit().putString("chat_history", ChatHistory.encode(list)).apply()
}
