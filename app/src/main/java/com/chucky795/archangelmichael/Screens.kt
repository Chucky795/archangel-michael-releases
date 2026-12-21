package com.chucky795.archangelmichael

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Gold, unfocusedBorderColor = Gold.copy(alpha = 0.4f),
    focusedTextColor = Ivory, unfocusedTextColor = Ivory, cursorColor = GoldLight,
    focusedLabelColor = GoldLight, unfocusedLabelColor = Ivory.copy(alpha = 0.6f),
    focusedContainerColor = NavyCard, unfocusedContainerColor = NavyCard,
)

@Composable
private fun GoldButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = NavyDeep)) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------- Voice (Sanctuary)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceScreen(activity: MainActivity, requestListen: (Boolean) -> Unit) {
    val state by activity.voiceState
    val caption by activity.voiceCaption
    val heard by activity.voiceHeard
    val note by activity.voiceNote
    var webChip by rememberSaveable { mutableStateOf(false) }
    val busy = state == MichaelState.LISTENING || state == MichaelState.SPEAKING

    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("SANCTUARY", color = Gold, fontSize = 13.sp, letterSpacing = 4.sp)
        Text("Archangel Michael", color = Ivory, fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.clip(RoundedCornerShape(50)).background(NavyCard)
                .border(1.dp, Gold.copy(alpha = 0.6f), RoundedCornerShape(50)).padding(horizontal = 18.dp, vertical = 6.dp)
        ) { Text(state.label, color = GoldLight, fontSize = 15.sp, fontWeight = FontWeight.Medium) }

        MichaelAvatar(state, Modifier.fillMaxWidth().weight(1f))

        if (heard.isNotBlank() && state != MichaelState.IDLE) {
            Text("You: $heard", color = Ivory.copy(alpha = 0.7f), fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 2)
            Spacer(Modifier.height(6.dp))
        }
        if (caption.isNotBlank()) {
            Box(
                Modifier.fillMaxWidth().heightIn(max = 170.dp).clip(RoundedCornerShape(18.dp)).background(NavyCard.copy(alpha = 0.9f))
                    .border(1.dp, Gold.copy(alpha = 0.35f), RoundedCornerShape(18.dp)).padding(14.dp).verticalScroll(rememberScrollState())
            ) { Text(caption, color = Ivory, fontSize = 16.sp, lineHeight = 22.sp) }
            Spacer(Modifier.height(8.dp))
        }
        if (note.isNotBlank()) {
            Text(note, color = GoldLight, fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth()) {
            listOf("Give me strength today", "Help me stay calm", "What time is it?").forEach { chip ->
                AssistChip(
                    onClick = { activity.voiceHeard.value = chip; activity.respondVoice(chip, webChip) },
                    enabled = state != MichaelState.THINKING,
                    label = { Text(chip, fontSize = 13.sp) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = NavyCard, labelColor = GoldLight),
                    border = BorderStroke(1.dp, Gold.copy(alpha = 0.45f)),
                )
            }
            FilterChip(
                selected = webChip, onClick = { webChip = !webChip },
                label = { Text("🌐 Web", fontSize = 13.sp) },
                colors = FilterChipDefaults.filterChipColors(containerColor = NavyCard, labelColor = Ivory.copy(alpha = 0.7f), selectedContainerColor = Gold, selectedLabelColor = NavyDeep),
                border = BorderStroke(1.dp, Gold.copy(alpha = 0.45f)),
            )
        }
        Spacer(Modifier.height(12.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(88.dp).clip(CircleShape)
                    .background(Brush.radialGradient(listOf(GoldLight, Gold, Color(0xFFB8862E))))
                    .clickable(enabled = state != MichaelState.THINKING) {
                        if (busy) activity.stopAll() else requestListen(webChip)
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (state == MichaelState.THINKING) CircularProgressIndicator(color = NavyDeep, modifier = Modifier.size(36.dp))
                else Icon(if (busy) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = if (busy) "Stop" else "Tap to speak", tint = NavyDeep, modifier = Modifier.size(44.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                when (state) { MichaelState.LISTENING -> "Listening… tap to stop"; MichaelState.SPEAKING -> "Speaking… tap to stop"; MichaelState.THINKING -> "Thinking…"; else -> "Tap to Speak" },
                color = GoldLight, fontSize = 14.sp,
            )
        }
    }
}

// ---------------------------------------------------------------- Chat

@Composable
fun ChatScreen(activity: MainActivity) {
    val chat = activity.chat
    val busy by activity.chatBusy
    var input by rememberSaveable { mutableStateOf("") }
    var webChip by rememberSaveable { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(chat.size, busy) {
        val n = chat.size + if (busy) 1 else 0
        if (n > 0) listState.animateScrollToItem(n - 1)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Chat with Michael", color = Ivory, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, modifier = Modifier.weight(1f))
            TextButton(onClick = { confirmClear = true }, enabled = chat.isNotEmpty()) {
                Icon(Icons.Filled.Delete, null, tint = GoldLight, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear", color = GoldLight)
            }
        }
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (chat.isEmpty()) item {
                Text("Peace be with you. Ask me anything, or share what's on your mind.", color = Ivory.copy(alpha = 0.6f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 40.dp))
            }
            items(chat) { m ->
                val mine = m.role == "user"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom) {
                    Box(
                        Modifier.widthIn(max = 320.dp).clip(
                            RoundedCornerShape(18.dp, 18.dp, if (mine) 4.dp else 18.dp, if (mine) 18.dp else 4.dp)
                        ).background(if (mine) Gold else NavyCard)
                            .border(1.dp, if (mine) GoldLight else Gold.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) { Text(m.text, color = if (mine) NavyDeep else Ivory, fontSize = 16.sp, lineHeight = 22.sp) }
                    if (!mine) IconButton(onClick = { activity.speak(m.text.removePrefix("⚠ "), false) }) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read aloud", tint = GoldLight)
                    }
                }
            }
            if (busy) item { Text("Michael is thinking…", color = GoldLight.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp)) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = webChip, onClick = { webChip = !webChip },
                label = { Text("🌐", fontSize = 14.sp) },
                colors = FilterChipDefaults.filterChipColors(containerColor = NavyCard, selectedContainerColor = Gold),
                border = BorderStroke(1.dp, Gold.copy(alpha = 0.45f)),
            )
            Spacer(Modifier.width(6.dp))
            OutlinedTextField(
                value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                placeholder = { Text(if (webChip) "Search the web with Michael…" else "Message Michael…", color = Ivory.copy(alpha = 0.4f)) },
                shape = RoundedCornerShape(24.dp), colors = fieldColors(), maxLines = 5,
            )
            IconButton(
                onClick = {
                    val t = input
                    input = ""
                    activity.sendChat(t, webChip) { spoken -> if (spoken != null) activity.speak(spoken, false) }
                },
                enabled = input.isNotBlank() && !busy,
            ) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = if (input.isNotBlank() && !busy) Gold else Gold.copy(alpha = 0.3f)) }
        }
    }

    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        containerColor = Navy,
        title = { Text("Clear chat?", color = Ivory) },
        text = { Text("This deletes the saved chat history on this phone.", color = Ivory.copy(alpha = 0.8f)) },
        confirmButton = { TextButton(onClick = { activity.clearChat(); confirmClear = false }) { Text("Clear", color = Gold) } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = Ivory) } },
    )
}
