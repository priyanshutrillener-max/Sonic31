package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PresetEntity
import com.example.model.EqState
import com.example.model.IsoFrequencies
import com.example.ui.components.FrequencyResponseCurve
import com.example.ui.components.VerticalEqFader
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSlate
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SignalMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun EqualizerScreen(
    eqState: EqState,
    presets: List<PresetEntity>,
    canUndo: Boolean,
    onBandDragStart: () -> Unit,
    onBandGainChange: (Int, Float) -> Unit,
    onSelectPreset: (PresetEntity) -> Unit,
    onUndo: () -> Unit,
    onFlatten: () -> Unit,
    onInvert: () -> Unit,
    onOpenSaveDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeBandIndex by remember { mutableStateOf<Int?>(null) }
    val faderListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val peakBoost = remember(eqState.bands) {
        eqState.bands.maxOrNull() ?: 0f
    }
    val peakCut = remember(eqState.bands) {
        eqState.bands.minOrNull() ?: 0f
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Live Frequency Response Curve Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp),
            shape = RoundedCornerShape(20.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, if (eqState.isEnabled) BorderGlass else BorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (eqState.isEnabled) NeonCyan else TextMuted)
                        )
                        Text(
                            text = activeBandIndex?.let {
                                "${IsoFrequencies.labels[it]} Hz · ${IsoFrequencies.formatDb(eqState.bands[it])} dB"
                            } ?: eqState.activePresetName,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (activeBandIndex != null) NeonCyan else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MetricPill(
                            label = "PRE ${IsoFrequencies.formatDb(eqState.preAmpDb)}",
                            accent = if (eqState.preAmpDb > 4f) ElectricViolet else TextSecondary
                        )
                        if (eqState.bassBoost > 0.01f) {
                            MetricPill(
                                label = "BASS ${(eqState.bassBoost * 100).toInt()}%",
                                accent = NeonCyan
                            )
                        }
                        if (eqState.spatialEnabled) {
                            MetricPill(label = "3D", accent = SignalMint)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                FrequencyResponseCurve(
                    bands = eqState.bands,
                    isEnabled = eqState.isEnabled,
                    highlightedBandIndex = activeBandIndex,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }

        // 2. Quick-select Preset Chip Strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(presets, key = { it.id }) { preset ->
                val isSelected = eqState.activePresetName.equals(preset.name, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (isSelected) NeonCyan.copy(alpha = 0.16f) else ElevatedSlate,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) NeonCyan else BorderSubtle
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onSelectPreset(preset) }
                        .testTag("quick_preset_${preset.name.lowercase().replace(" ", "_")}")
                ) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) NeonCyan else TextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        maxLines = 1
                    )
                }
            }
        }

        // 3. 31-Band ISO Vertical Fader Bank
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, BorderGlass)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header row: region quick-jump anchors + utility icon actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IsoFrequencies.regions.forEach { region ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CardSlate.copy(alpha = 0.65f))
                                    .clickable {
                                        coroutineScope.launch {
                                            faderListState.animateScrollToItem(region.startIndex)
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("jump_region_${region.label.lowercase()}")
                            ) {
                                Text(
                                    text = region.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onUndo,
                            enabled = canUndo,
                            modifier = Modifier.testTag("eq_undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo last curve change",
                                tint = if (canUndo) TextPrimary else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onInvert,
                            modifier = Modifier.testTag("eq_invert_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Invert EQ curve",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onFlatten,
                            modifier = Modifier.testTag("eq_flatten_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HorizontalRule,
                                contentDescription = "Flatten all 31 bands to zero dB",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Micro status hint row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ISO 1/3-OCT · 20 Hz – 20 kHz (scroll horizontally)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = "PK ${IsoFrequencies.formatDb(peakBoost)} / ${IsoFrequencies.formatDb(peakCut)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                // Horizontal scrollable 31 vertical sliders
                LazyRow(
                    state = faderListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    items(IsoFrequencies.BAND_COUNT) { idx ->
                        VerticalEqFader(
                            bandIndex = idx,
                            frequencyLabel = IsoFrequencies.labels[idx],
                            gainDb = eqState.bands.getOrElse(idx) { 0f },
                            isEnabled = eqState.isEnabled,
                            isHighlighted = activeBandIndex == idx,
                            onDragStart = {
                                activeBandIndex = idx
                                onBandDragStart()
                            },
                            onGainChange = { newGain ->
                                onBandGainChange(idx, newGain)
                            },
                            onDragEnd = {
                                activeBandIndex = null
                            }
                        )
                    }
                }
            }
        }

        // 4. Compact Bottom Quick Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ElevatedSlate,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onFlatten() }
                    .testTag("bottom_reset_flat_button")
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Double-tap any band to zero",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NeonCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenSaveDialog() }
                    .testTag("bottom_save_preset_button")
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Save preset",
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}
