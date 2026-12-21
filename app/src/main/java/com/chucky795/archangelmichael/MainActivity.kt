package com.chucky795.archangelmichael

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private lateinit var settings: Settings
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null

    val voiceState = mutableStateOf(MichaelState.IDLE)
    val voiceCaption = mutableStateOf("")
    val voiceHeard = mutableStateOf("")
    val voiceNote = mutableStateOf("")
    val speakingReply = mutableStateOf<String?>(null)
    val chat = mutableStateListOf<ChatMsg>()
    val chatBusy = mutableStateOf(false)
    var pendingForceWeb = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        settings = Settings(this)
        chat.addAll(settings.chatHistory())
        tts = TextToSpeech(this, this)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Gold, onPrimary = NavyDeep, secondary = GoldLight, background = NavyDeep,
                    surface = Navy, onBackground = Ivory, onSurface = Ivory, surfaceVariant = NavyCard,
                )
            ) { AppRoot(this) }
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val t = tts ?: return
        t.language = Locale.US
        // Prefer a male-sounding English voice when the engine labels one.
        runCatching {
            val voices: Set<Voice> = t.voices ?: emptySet()
            val male = voices.filter { it.locale.language == "en" && !it.isNetworkConnectionRequired }
                .firstOrNull { v -> val n = v.name.lowercase(); n.contains("male") && !n.contains("female") }
            if (male != null) t.voice = male
        }
        applyVoiceSettings()
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { runOnUiThread { onSpeechFinished() } }
            @Deprecated("Deprecated in Java") override fun onError(utteranceId: String?) { runOnUiThread { onSpeechFinished() } }
        })
    }

    private fun onSpeechFinished() {
        speakingReply.value = null
        if (voiceState.value == MichaelState.SPEAKING) voiceState.value = MichaelState.IDLE
    }

    fun applyVoiceSettings() {
        tts?.setPitch(settings.pitch)
        tts?.setSpeechRate(settings.rate)
    }

    fun speak(text: String, fromVoice: Boolean) {
        val clean = text.replace(Regex("[*_#`]"), "").trim()
        if (clean.isEmpty()) return
        applyVoiceSettings()
        speakingReply.value = text
        if (fromVoice) voiceState.value = MichaelState.SPEAKING
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "michael_" + System.currentTimeMillis())
    }

    fun stopSpeaking() {
        tts?.stop()
        onSpeechFinished()
    }

    fun testVoice() = speak("Peace be with you. I am Archangel Michael, here to help you find strength and calm.", false)

    fun hasMicPermission() = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun startListening(forceWeb: Boolean) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            voiceNote.value = "Speech recognition isn't available on this phone. You can still use the Chat tab."
            return
        }
        stopSpeaking()
        pendingForceWeb = forceWeb
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { voiceState.value = MichaelState.LISTENING; voiceNote.value = "" }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { voiceState.value = MichaelState.THINKING }
                override fun onError(error: Int) {
                    voiceState.value = MichaelState.IDLE
                    voiceNote.value = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I didn't catch that. Tap the mic and try again."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed to listen."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech recognition needs a network connection."
                        else -> "Couldn't listen right now (error $error). Tap the mic to try again."
                    }
                }
                override fun onResults(results: Bundle?) {
                    val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                    if (heard.isEmpty()) { voiceState.value = MichaelState.IDLE; return }
                    voiceHeard.value = heard
                    respondVoice(heard, pendingForceWeb)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { voiceHeard.value = it }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        voiceHeard.value = ""
        voiceState.value = MichaelState.LISTENING
        recognizer?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        })
    }

    fun stopAll() {
        recognizer?.cancel()
        stopSpeaking()
        voiceState.value = MichaelState.IDLE
    }

    fun respondVoice(text: String, forceWeb: Boolean) {
        voiceState.value = MichaelState.THINKING
        voiceNote.value = ""
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { MichaelBrain.respond(settings, chat.toList(), text, spoken = true, forceWeb = forceWeb) }
            }
            result.onSuccess { r ->
                voiceCaption.value = r.reply
                chat.add(ChatMsg("user", text)); chat.add(ChatMsg("assistant", r.reply))
                settings.setChatHistory(chat.toList())
                if (settings.autoSpeak) speak(r.reply, true) else voiceState.value = MichaelState.IDLE
            }.onFailure { e ->
                voiceCaption.value = e.message ?: "Something went wrong."
                voiceState.value = MichaelState.IDLE
            }
        }
    }

    fun sendChat(text: String, forceWeb: Boolean, onDone: (String?) -> Unit) {
        val t = text.trim()
        if (t.isEmpty() || chatBusy.value) return
        chat.add(ChatMsg("user", t))
        settings.setChatHistory(chat.toList())
        chatBusy.value = true
        lifecycleScope.launch {
            val history = chat.toList().dropLast(1)
            val result = withContext(Dispatchers.IO) {
                runCatching { MichaelBrain.respond(settings, history, t, spoken = false, forceWeb = forceWeb) }
            }
            chatBusy.value = false
            result.onSuccess { r ->
                chat.add(ChatMsg("assistant", r.reply))
                settings.setChatHistory(chat.toList())
                onDone(if (settings.autoSpeak) r.reply else null)
            }.onFailure { e ->
                chat.add(ChatMsg("assistant", "⚠ " + (e.message ?: "Something went wrong.")))
                onDone(null)
            }
        }
    }

    fun clearChat() {
        chat.clear()
        settings.setChatHistory(emptyList())
    }

    fun settings() = settings

    override fun onStop() {
        super.onStop()
        recognizer?.cancel()
        tts?.stop()
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun AppRoot(activity: MainActivity) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) activity.startListening(activity.pendingForceWeb)
        else activity.voiceNote.value = "Microphone permission was denied. Allow it in Android Settings → Apps → Archangel Michael → Permissions to use Voice."
    }
    val requestListen: (Boolean) -> Unit = { force ->
        activity.pendingForceWeb = force
        if (activity.hasMicPermission()) activity.startListening(force) else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    Scaffold(
        containerColor = NavyDeep,
        bottomBar = {
            NavigationBar(containerColor = Navy) {
                val colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = NavyDeep, selectedTextColor = GoldLight, indicatorColor = Gold,
                    unselectedIconColor = Ivory.copy(alpha = 0.6f), unselectedTextColor = Ivory.copy(alpha = 0.6f),
                )
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Filled.Mic, null) }, label = { Text("Voice") }, colors = colors)
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Filled.Chat, null) }, label = { Text("Chat") }, colors = colors)
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Filled.Settings, null) }, label = { Text("Settings") }, colors = colors)
            }
        }
    ) { pad ->
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(NavyDeep, Navy, NavyDeep))).padding(pad)
        ) {
            when (tab) {
                0 -> VoiceScreen(activity, requestListen)
                1 -> ChatScreen(activity)
                else -> SettingsScreen(activity)
            }
        }
    }
}
