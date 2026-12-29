package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.AiTuneMessage
import com.example.ui.AiUiState
import com.example.ui.components.MiniCurvePreview
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSlate
import com.example.ui.theme.ClipRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SignalMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

private val QuickPrompts = listOf(
    "Deep punchy bass for Phonk with crisp vocals",
    "Clear dialogue for movies",
    "Warm vinyl late-night jazz",
    "Crisp footsteps for competitive FPS"
)

@Composable
fun AiAssistantScreen(
    uiState: AiUiState,
    messages: List<AiTuneMessage>,
    onSendPrompt: (String) -> Unit,
    onApplyMessage: (Long) -> Unit,
    onSaveMessage: (Long) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var promptInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = uiState is AiUiState.Loading || uiState is AiUiState.Streaming

    LaunchedEffect(messages.size, uiState) {
        if (messages.isNotEmpty() || uiState !is AiUiState.Idle) {
            listState.animateScrollToItem(
                index = (messages.size + if (uiState !is AiUiState.Idle) 1 else 0).coerceAtLeast(0)
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        // Conversation or welcome state
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AiHeaderCard()
            }

            if (messages.isEmpty() && uiState is AiUiState.Idle) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Try a tuning goal",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary
                        )
                        QuickPrompts.forEach { sample ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedSlate,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSendPrompt(sample) }
                                    .testTag("ai_prompt_chip_${sample.take(12).lowercase().replace(" ", "_")}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = ElectricViolet,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = sample,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                AiTuneMessageItem(
                    message = msg,
                    onApply = { onApplyMessage(msg.id) },
                    onSave = { onSaveMessage(msg.id) }
                )
            }

            when (uiState) {
                is AiUiState.Loading, is AiUiState.Streaming -> {
                    item {
                        AiLoadingCard(
                            statusText = if (uiState is AiUiState.Streaming) {
                                "Shaping 31-band ISO curve…"
                            } else {
                                "Analyzing target sound signature…"
                            }
                        )
                    }
                }
                is AiUiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ClipRed.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, ClipRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = ClipRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Tuning Failed",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ClipRed
                                    )
                                }
                                Text(
                                    text = uiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val retryPrompt = uiState.lastPrompt
                                            onClearError()
                                            onSendPrompt(retryPrompt)
                                        },
                                        border = BorderStroke(1.dp, ClipRed.copy(alpha = 0.6f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = TextPrimary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Retry", color = TextPrimary)
                                    }
                                    OutlinedButton(
                                        onClick = onClearError,
                                        border = BorderStroke(1.dp, BorderGlass)
                                    ) {
                                        Text("Dismiss", color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
                is AiUiState.Idle -> Unit
            }
        }

        // Quick horizontal chips when conversation has started
        if (messages.isNotEmpty() && !isBusy) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                items(QuickPrompts) { suggestion ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ElevatedSlate,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSendPrompt(suggestion) }
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Bottom prompt composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = promptInput,
                onValueChange = { promptInput = it },
                placeholder = {
                    Text(
                        text = "Describe the sound you want…",
                        color = TextMuted
                    )
                },
                enabled = !isBusy,
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = BorderGlass,
                    cursorColor = NeonCyan
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (promptInput.isNotBlank() && !isBusy) {
                            val toSend = promptInput
                            promptInput = ""
                            onSendPrompt(toSend)
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input")
            )

            IconButton(
                onClick = {
                    if (promptInput.isNotBlank() && !isBusy) {
                        val toSend = promptInput
                        promptInput = ""
                        onSendPrompt(toSend)
                    }
                },
                enabled = promptInput.isNotBlank() && !isBusy,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        if (promptInput.isNotBlank() && !isBusy) {
                            Brush.linearGradient(listOf(NeonCyan, ElectricViolet))
                        } else {
                            Brush.linearGradient(listOf(CardSlate, CardSlate))
                        }
                    )
                    .testTag("ai_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Generate EQ curve with Gemini AI",
                    tint = if (promptInput.isNotBlank() && !isBusy) VoidBlack else TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun AiHeaderCard() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ElectricViolet.copy(alpha = 0.14f),
                            NeonCyan.copy(alpha = 0.06f)
                        )
                    )
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(listOf(ElectricViolet, NeonCyan))
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = VoidBlack,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI Sound Engineer",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Describe a genre, mood, or headphone target to auto-tune all 31 ISO bands via structured JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun AiTuneMessageItem(
    message: AiTuneMessage,
    onApply: () -> Unit,
    onSave: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // User bubble aligned end
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                color = CardSlate,
                border = BorderStroke(1.dp, BorderGlass)
            ) {
                Text(
                    text = message.userPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // Generated AI Preset Result Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianSurface,
            border = BorderStroke(
                1.dp,
                if (message.isApplied) NeonCyan.copy(alpha = 0.7f) else BorderGlass
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message.preset.presetName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (message.isApplied) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Applied",
                                tint = SignalMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "APPLIED",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SignalMint
                            )
                        }
                    }
                }

                Text(
                    text = message.preset.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                MiniCurvePreview(
                    bands = message.preset.bands,
                    isActive = message.isApplied,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ElevatedSlate.copy(alpha = 0.7f))
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoTag(
                        label = "BASS BOOST ${(message.preset.bassBoost * 100).toInt()}%",
                        color = NeonCyan
                    )
                    InfoTag(
                        label = if (message.preset.spatialSound) "SPATIAL ON" else "SPATIAL OFF",
                        color = if (message.preset.spatialSound) SignalMint else TextMuted
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onApply,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (message.isApplied) CardSlate else NeonCyan,
                            contentColor = if (message.isApplied) TextPrimary else VoidBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_apply_preset_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (message.isApplied) "Re-apply" else "Apply")
                    }
                    OutlinedButton(
                        onClick = onSave,
                        enabled = !message.isSaved,
                        border = BorderStroke(
                            1.dp,
                            if (message.isSaved) SignalMint.copy(alpha = 0.5f) else BorderGlass
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_save_preset_${message.id}")
                    ) {
                        Icon(
                            imageVector = if (message.isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            tint = if (message.isSaved) SignalMint else TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (message.isSaved) "Saved" else "Save",
                            color = if (message.isSaved) SignalMint else TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiLoadingCard(statusText: String) {
    val transition = rememberInfiniteTransition(label = "ai_bars")
    val barCount = 5
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(24.dp)
            ) {
                for (i in 0 until barCount) {
                    val h by transition.animateFloat(
                        initialValue = 6f,
                        targetValue = 22f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                durationMillis = 480 + i * 90,
                                easing = LinearEasing
                            ),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "bar_$i"
                    )
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(h.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (i % 2 == 0) NeonCyan else ElectricViolet)
                    )
                }
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Start
            )
        }
    }
}

@Composable
private fun InfoTag(label: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
