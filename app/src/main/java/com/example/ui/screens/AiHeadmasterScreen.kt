package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.UserSettings
import com.example.model.CoachLanguage
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.FixedSegmentedTabBar
import com.example.ui.components.PinnedBottomActionDock
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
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
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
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

    val selectedLangIdx = CoachLanguage.entries.indexOf(state.settings.coachLanguage).coerceAtLeast(0)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Fixed Top Header + Segmented Language Selector (prevents clipping on narrow screens)
        FixedScreenHeader(
            title = strings.hubCoach,
            leadingIcon = Icons.Default.Psychology,
            titleBlockBox = true,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = state.settings.offlineCoachOnly,
                        onClick = { onUpdateSettings { it.copy(offlineCoachOnly = !it.offlineCoachOnly) } },
                        label = { Text(strings.coachOfflineLabel, maxLines = 1) }
                    )
                    IconButton(
                        onClick = onStopSpeaking,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stop_tts_button")
                    ) {
                        Icon(Icons.Default.StopCircle, contentDescription = "Stop voice speech", tint = palette.amberWarning)
                    }
                }
            },
            bottomContent = {
                FixedSegmentedTabBar(
                    tabs = listOf("বাংলা", "English", "Banglish"),
                    selectedIndex = selectedLangIdx,
                    onSelect = { idx ->
                        val chosen = CoachLanguage.entries[idx]
                        onUpdateSettings { it.copy(coachLanguage = chosen, ttsLanguage = chosen) }
                    }
                )
            }
        )

        // Conversation Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }
            items(messages, key = { it.id }) { msg ->
                HeadmasterMessageBubble(
                    message = msg,
                    speakLabel = strings.coachSpeakBtn,
                    onSpeak = { onSpeakText(msg.text) }
                )
            }

            when (coachUiState) {
                is CoachUiState.Loading -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = palette.card),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.tealPrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.tealPrimary)
                                Text("...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                is CoachUiState.Streaming -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = palette.card),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.tealPrimary.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(strings.hubCoach, style = MaterialTheme.typography.labelSmall, color = palette.tealPrimary)
                                Text(coachUiState.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                is CoachUiState.Error -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = palette.crimsonContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.crimsonError.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = palette.crimsonError, modifier = Modifier.size(18.dp))
                                Text(coachUiState.message, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                            }
                        }
                    }
                }
                else -> Unit
            }
            item { Spacer(Modifier.height(6.dp)) }
        }

        // Fixed Bottom Composer Dock
        PinnedBottomActionDock {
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
                FilterChip(
                    selected = speakRepliesAutomatically,
                    onClick = { speakRepliesAutomatically = !speakRepliesAutomatically },
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(if (speakRepliesAutomatically) strings.coachVoiceLabel else strings.coachMutedLabel) }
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
                    placeholder = { Text(strings.coachPlaceholder) },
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
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt to AI Headmaster", tint = palette.tealPrimary)
                }
            }
        }
    }
}

@Composable
private fun HeadmasterMessageBubble(
    message: CoachMessage,
    speakLabel: String,
    onSpeak: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val bg = if (message.isUser) palette.blueContainer else palette.card
    val border = if (message.isUser) palette.tealPrimary.copy(alpha = 0.4f) else palette.outline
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
                        tint = if (message.isUser) palette.blueSecondary else palette.tealPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            message.isUser -> "YOU"
                            message.isOfflineFallback -> "COACH (OFFLINE)"
                            else -> "AI COACH"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (message.isUser) palette.blueSecondary else palette.tealPrimary
                    )
                }
                if (!message.isUser) {
                    TextButton(
                        onClick = onSpeak,
                        modifier = Modifier.testTag("speak_msg_${message.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = speakLabel, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(speakLabel)
                    }
                }
            }
            Text(message.text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
