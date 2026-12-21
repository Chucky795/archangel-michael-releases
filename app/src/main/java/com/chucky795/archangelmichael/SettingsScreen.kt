package com.chucky795.archangelmichael

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Gold, unfocusedBorderColor = Gold.copy(alpha = 0.4f),
    focusedTextColor = Ivory, unfocusedTextColor = Ivory, cursorColor = GoldLight,
    focusedLabelColor = GoldLight, unfocusedLabelColor = Ivory.copy(alpha = 0.6f),
    focusedContainerColor = NavyCard, unfocusedContainerColor = NavyCard,
)

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(18.dp)).background(Navy.copy(alpha = 0.85f))
            .border(1.dp, Gold.copy(alpha = 0.3f), RoundedCornerShape(18.dp)).padding(16.dp)
    ) {
        Text(title, color = GoldLight, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = NavyCard, labelColor = Ivory.copy(alpha = 0.75f), selectedContainerColor = Gold, selectedLabelColor = NavyDeep,
)

@Composable
fun SettingsScreen(activity: MainActivity) {
    val s = activity.settings()
    val scope = rememberCoroutineScope()

    var provider by remember { mutableStateOf(s.provider) }
    var key by remember(provider) { mutableStateOf(s.apiKey(provider)) }
    var showKey by remember { mutableStateOf(false) }
    var model by remember(provider) { mutableStateOf(s.model(provider)) }
    var testResult by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }

    var autoSpeak by remember { mutableStateOf(s.autoSpeak) }
    var pitch by remember { mutableFloatStateOf(s.pitch) }
    var rate by remember { mutableFloatStateOf(s.rate) }
    var web by remember { mutableStateOf(s.webAccess) }

    val memories = remember { mutableStateListOf<String>().apply { addAll(s.memories()) } }
    var newMemory by remember { mutableStateOf("") }

    var profile by remember { mutableStateOf(s.personality()) }
    var profileStatus by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text("Settings", color = Ivory, fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, modifier = Modifier.padding(vertical = 6.dp))

        Section("AI Provider & Key") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Provider.entries.forEach { p ->
                    FilterChip(selected = provider == p, onClick = {
                        provider = p; s.provider = p; testResult = ""
                    }, label = { Text(p.label) }, colors = chipColors(), border = BorderStroke(1.dp, Gold.copy(alpha = 0.45f)))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it; s.setApiKey(provider, it); testResult = "" },
                    label = { Text("${provider.label} API key") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f), colors = settingsFieldColors(),
                )
                TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide" else "Show", color = GoldLight) }
            }
            Text(
                if (provider == Provider.OPENROUTER) "Get a key at openrouter.ai/keys. It stays only on this phone."
                else "Get a free key at aistudio.google.com/apikey. It stays only on this phone.",
                color = Ivory.copy(alpha = 0.55f), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text("Model presets", color = Ivory.copy(alpha = 0.8f), fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                AiClient.presets(provider).forEach { preset ->
                    FilterChip(
                        selected = model.trim() == preset.model,
                        onClick = { model = preset.model; s.setModel(provider, preset.model); testResult = "" },
                        label = { Text(preset.label + if (preset.label == "Balanced") " ★" else "", fontSize = 13.sp) },
                        colors = chipColors(), border = BorderStroke(1.dp, Gold.copy(alpha = 0.45f)),
                    )
                }
            }
            OutlinedTextField(
                value = model,
                onValueChange = { model = it; s.setModel(provider, it); testResult = "" },
                label = { Text("Model") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), colors = settingsFieldColors(),
            )
            Text(
                AiClient.presets(provider).joinToString("  ·  ") { "${it.label}: ${it.model}" } + ". You can type any other model ID.",
                color = Ivory.copy(alpha = 0.55f), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        testing = true; testResult = ""
                        val p = provider; val k = key.trim(); val m = model
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                runCatching { AiClient.chat(p, k, m, "You are a connection test.", listOf(ChatMsg("user", "Reply with the single word: OK"))) }
                            }
                            testing = false
                            testResult = res.fold({ "✅ Connected to ${p.label} (${AiClient.cleanModel(m, AiClient.defaultModel(p))})." }, { "❌ " + (it.message ?: "Connection failed.") })
                        }
                    },
                    enabled = !testing, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = NavyDeep),
                ) { Text("Test Connection", fontWeight = FontWeight.SemiBold) }
                if (testing) { Spacer(Modifier.width(12.dp)); CircularProgressIndicator(color = Gold, modifier = Modifier.size(22.dp)) }
            }
            if (testResult.isNotBlank()) Text(testResult, color = if (testResult.startsWith("✅")) Color(0xFF9BE39B) else Color(0xFFFF9B9B), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        }

        Section("Web Access") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("🌐 Live web access", color = Ivory, fontSize = 15.sp)
                    Text("Lets Michael search the web and read websites you mention.", color = Ivory.copy(alpha = 0.55f), fontSize = 12.sp)
                }
                Switch(checked = web, onCheckedChange = { web = it; s.webAccess = it }, colors = SwitchDefaults.colors(checkedThumbColor = NavyDeep, checkedTrackColor = Gold))
            }
        }

        Section("Voice Settings") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Auto-speak replies", color = Ivory, modifier = Modifier.weight(1f))
                Switch(checked = autoSpeak, onCheckedChange = { autoSpeak = it; s.autoSpeak = it }, colors = SwitchDefaults.colors(checkedThumbColor = NavyDeep, checkedTrackColor = Gold))
            }
            Text("Pitch: " + String.format(java.util.Locale.US, "%.2f", pitch), color = Ivory, fontSize = 14.sp)
            Slider(value = pitch, onValueChange = { pitch = it; s.pitch = it; activity.applyVoiceSettings() }, valueRange = 0.5f..1.5f, colors = SliderDefaults.colors(thumbColor = GoldLight, activeTrackColor = Gold))
            Text("Speed: " + String.format(java.util.Locale.US, "%.2f", rate), color = Ivory, fontSize = 14.sp)
            Slider(value = rate, onValueChange = { rate = it; s.rate = it; activity.applyVoiceSettings() }, valueRange = 0.5f..1.5f, colors = SliderDefaults.colors(thumbColor = GoldLight, activeTrackColor = Gold))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { activity.testVoice() }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = NavyDeep)) { Text("Test Voice", fontWeight = FontWeight.SemiBold) }
                OutlinedButton(onClick = { pitch = 0.82f; rate = 0.92f; s.pitch = pitch; s.rate = rate; activity.applyVoiceSettings() }, border = BorderStroke(1.dp, Gold.copy(alpha = 0.6f))) { Text("Reset Voice", color = GoldLight) }
            }
        }

        Section("Memories") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = newMemory, onValueChange = { newMemory = it }, label = { Text("Add a memory") }, modifier = Modifier.weight(1f), colors = settingsFieldColors())
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    val updated = MichaelMemories.add(memories.toList(), newMemory)
                    memories.clear(); memories.addAll(updated); s.setMemories(updated); newMemory = ""
                }, enabled = newMemory.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = NavyDeep)) { Text("Add") }
            }
            if (memories.isEmpty()) Text("No memories yet.", color = Ivory.copy(alpha = 0.5f), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            memories.forEachIndexed { i, m ->
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(NavyCard).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(m, color = Ivory, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                    IconButton(onClick = {
                        val updated = MichaelMemories.removeAt(memories.toList(), i)
                        memories.clear(); memories.addAll(updated); s.setMemories(updated)
                    }) { Icon(Icons.Filled.Delete, contentDescription = "Delete memory", tint = GoldLight) }
                }
            }
        }

        Section("Personality Profile") {
            OutlinedTextField(
                value = profile,
                onValueChange = { profile = it.take(MichaelPersonality.MAX_CHARS); profileStatus = "" },
                modifier = Modifier.fillMaxWidth().height(320.dp),
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = Ivory),
                colors = settingsFieldColors(),
            )
            Text("${profile.length} / ${MichaelPersonality.MAX_CHARS}", color = Ivory.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            Text("The grounded AI honesty rule is always added after this profile.", color = Ivory.copy(alpha = 0.5f), fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { s.savePersonality(profile); profile = s.personality(); profileStatus = "Saved ✓" }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = NavyDeep)) { Text("Save", fontWeight = FontWeight.SemiBold) }
                OutlinedButton(onClick = { s.resetPersonality(); profile = MichaelPersonality.DEFAULT; profileStatus = "Reset to default ✓" }, border = BorderStroke(1.dp, Gold.copy(alpha = 0.6f))) { Text("Reset to Default", color = GoldLight) }
                if (profileStatus.isNotBlank()) Text(profileStatus, color = Color(0xFF9BE39B), fontSize = 14.sp)
            }
        }

        Text("Archangel Michael v1.0 · A creative AI character, not a real angel.", color = Ivory.copy(alpha = 0.4f), fontSize = 11.sp, modifier = Modifier.padding(vertical = 12.dp).align(Alignment.CenterHorizontally))
    }
}
