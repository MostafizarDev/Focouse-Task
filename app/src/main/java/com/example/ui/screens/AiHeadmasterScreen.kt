package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserSettings
import com.example.model.CoachLanguage
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.CoachMessage
import com.example.viewmodel.CoachUiState
import com.example.viewmodel.MainUiState

@Composable
fun AiHeadmasterScreen(
    state: MainUiState,
    messages: List<CoachMessage>,
    coachUiState: CoachUiState,
    onSendMessage: (String, Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var speakRepliesAutomatically by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, coachUiState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val quickPrompts = remember {
        listOf(
            "Morning Briefing" to "Give me a strict morning discipline briefing for my tasks today.",
            "Stop Distraction" to "I feel like scrolling Reels or YouTube Shorts right now. Stop me firmly.",
            "Evening Plan" to "Help me structure my remaining evening work blocks before 11 PM.",
            "Daily Review" to "Evaluate my focus score and tell me what to fix tomorrow.",
            "Break 2-Day Cycle" to "I always quit after 2-3 days. Give me an accountability command."
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Headmaster", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = if (state.settings.offlineCoachOnly) {
                            "Offline Headmaster Engine • ${state.settings.coachLanguage.label}"
                        } else {
                            "Gemini (${state.settings.primaryGeminiModel}) + Offline Fallback • ${state.settings.coachLanguage.label}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onStopSpeaking,
                    modifier = Modifier.testTag("stop_tts_button")
                ) {
                    Icon(Icons.Default.StopCircle, contentDescription = "Stop voice speech", tint = AmberWarning)
                }
            }

            // Language & Offline Coach Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoachLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = state.settings.coachLanguage == lang,
                        onClick = {
                            onUpdateSettings { it.copy(coachLanguage = lang, ttsLanguage = lang) }
                        },
                        label = {
                            Text(
                                when (lang) {
                                    CoachLanguage.BENGALI -> "বাংলা (Default)"
                                    CoachLanguage.ENGLISH -> "English"
                                    CoachLanguage.BILINGUAL -> "Bilingual"
                                }
                            )
                        }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Offline", style = MaterialTheme.typography.labelMedium)
                    Switch(
                        checked = state.settings.offlineCoachOnly,
                        onCheckedChange = { offline -> onUpdateSettings { it.copy(offlineCoachOnly = offline) } }
                    )
                }
            }

            // Quick Directives
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { (chipLabel, prompt) ->
                    AssistChip(
                        onClick = { onSendMessage(prompt, speakRepliesAutomatically) },
                        label = { Text(chipLabel) }
                    )
                }
            }

            // TTS Availability Banner if Bengali voice absent
            if (!state.ttsStatus.bengaliVoiceAvailable && state.settings.ttsLanguage != CoachLanguage.ENGLISH) {
                Text(
                    text = state.ttsStatus.statusDetail,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberWarning,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            // Conversation Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    HeadmasterMessageBubble(
                        message = msg,
                        onSpeak = { onSpeakText(msg.text) }
                    )
                }

                when (coachUiState) {
                    is CoachUiState.Loading -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NavyCard),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, TealPrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TealPrimary)
                                    Text("Headmaster is reviewing your focus & task queue...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    is CoachUiState.Streaming -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NavyCard),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, TealPrimary.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("HEADMASTER (LIVE)", style = MaterialTheme.typography.labelSmall, color = TealPrimary)
                                    Text(coachUiState.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    is CoachUiState.Error -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, CrimsonError.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                    Text(coachUiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }

            // Composer Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Note: AI Coach cannot unlock entertainment or alter proof rules.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = speakRepliesAutomatically,
                        onClick = { speakRepliesAutomatically = !speakRepliesAutomatically },
                        label = { Text(if (speakRepliesAutomatically) "Auto-Voice On" else "Auto-Voice Off") }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Ask Headmaster in বাংলা or English...") },
                        maxLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_prompt_input")
                    )
                    IconButton(
                        onClick = {
                            val prompt = inputText.trim()
                            if (prompt.isNotEmpty()) {
                                onSendMessage(prompt, speakRepliesAutomatically)
                                inputText = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt to AI Headmaster", tint = TealPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeadmasterMessageBubble(
    message: CoachMessage,
    onSpeak: () -> Unit
) {
    val bg = if (message.isUser) BlueContainer else NavyCard
    val border = if (message.isUser) TealPrimary.copy(alpha = 0.4f) else NavyOutline
    Card(
        colors = CardDefaults.cardColors(containerColor = bg),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, border, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        tint = if (message.isUser) MaterialTheme.colorScheme.secondary else TealPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            message.isUser -> "YOU"
                            message.isOfflineFallback -> "HEADMASTER (OFFLINE)"
                            else -> "AI HEADMASTER"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (message.isUser) MaterialTheme.colorScheme.secondary else TealPrimary
                    )
                }
                if (!message.isUser) {
                    TextButton(
                        onClick = onSpeak,
                        modifier = Modifier.testTag("speak_msg_${message.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak message", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Speak")
                    }
                }
            }
            Text(message.text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
