package com.keyline.morse.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keyline.morse.core.KeyerMode
import com.keyline.morse.data.AppState
import com.keyline.morse.ui.theme.Keyline
import com.keyline.morse.ui.theme.MorseMono
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: AppState,
    hasTorch: Boolean,
    onDismiss: () -> Unit,
    onUpdate: ((AppState) -> AppState) -> Unit,
    onTestTone: () -> Unit,
    onResetProgress: () -> Unit
) {
    val colors = Keyline.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showResetConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Radio & Trainer Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accentSoft)
                        .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .clickable { onTestTone() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.height(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "Test Tone",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent
                        )
                    }
                }
            }

            SectionLabel("SPEED & TONE (FARNSWORTH)")

            LabeledSlider(
                title = "Character Speed",
                valueLabel = "${state.charWpm} WPM",
                value = state.charWpm.toFloat(),
                range = 5f..40f,
                onValueChange = { v ->
                    val c = v.roundToInt()
                    onUpdate { s -> s.copy(charWpm = c, effectiveWpm = s.effectiveWpm.coerceAtMost(c)) }
                }
            )
            LabeledSlider(
                title = "Effective Spacing Speed",
                valueLabel = "${state.effectiveWpm} WPM",
                subtitle = if (state.effectiveWpm < state.charWpm) "Stretched gaps between characters (great for learning by ear)" else "Standard PARIS timing",
                value = state.effectiveWpm.toFloat(),
                range = 5f..state.charWpm.toFloat().coerceAtLeast(5f),
                onValueChange = { v ->
                    onUpdate { it.copy(effectiveWpm = v.roundToInt()) }
                }
            )
            LabeledSlider(
                title = "Tone Pitch",
                valueLabel = "${state.toneHz} Hz",
                value = state.toneHz.toFloat(),
                range = 350f..1000f,
                onValueChange = { v -> onUpdate { it.copy(toneHz = (v / 10f).roundToInt() * 10) } }
            )
            LabeledSlider(
                title = "Audio Volume",
                valueLabel = "${(state.volume * 100).roundToInt()}%",
                value = state.volume,
                range = 0f..1f,
                onValueChange = { v -> onUpdate { it.copy(volume = v) } }
            )

            HorizontalDivider(color = colors.surfaceBorder)
            SectionLabel("FEEDBACK OUTPUTS")

            ToggleRow("Audio Tone", "Smooth 5 ms shaped CW sine wave", state.soundEnabled) { on ->
                onUpdate { it.copy(soundEnabled = on) }
            }
            ToggleRow("Haptic Vibration", "Tactile click on dits and dahs", state.hapticsEnabled) { on ->
                onUpdate { it.copy(hapticsEnabled = on) }
            }
            ToggleRow("Screen Signal Lamp", "Glow amber lamp with transmissions", state.lightFlashEnabled) { on ->
                onUpdate { it.copy(lightFlashEnabled = on) }
            }
            if (hasTorch) {
                ToggleRow("Camera Flashlight", "Key rear LED torch in sync with CW", state.torchEnabled) { on ->
                    onUpdate { it.copy(torchEnabled = on) }
                }
            }

            HorizontalDivider(color = colors.surfaceBorder)
            SectionLabel("KEYER & DRILLS")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeyerMode.entries.forEach { mode ->
                    val selected = mode == state.keyerMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.accent else colors.surfaceRaised)
                            .border(
                                1.dp,
                                if (selected) colors.accent else colors.surfaceBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onUpdate { it.copy(keyerMode = mode) } }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) colors.onAccent else colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            ToggleRow("Adaptive Timing Decoder", "Auto-adjusts to your natural straight-key speed", state.adaptiveDecode) { on ->
                onUpdate { it.copy(adaptiveDecode = on) }
            }
            ToggleRow("Swap Iambic Paddles", "Put DAH on the left, DIT on the right", state.reversePaddles) { on ->
                onUpdate { it.copy(reversePaddles = on) }
            }
            ToggleRow("Auto-Advance Receive", "Move to next prompt after a correct answer", state.autoAdvanceReceive) { on ->
                onUpdate { it.copy(autoAdvanceReceive = on) }
            }
            ToggleRow("Dark Field-Radio Theme", "Switch between dark slate and warm parchment", state.darkTheme) { on ->
                onUpdate { it.copy(darkTheme = on) }
            }

            HorizontalDivider(color = colors.surfaceBorder)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.errorSoft)
                    .clickable { showResetConfirm = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = colors.error)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Reset Learning Progress",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.error
                )
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = colors.surfaceRaised,
            title = { Text("Reset progress?", color = colors.textPrimary) },
            text = {
                Text(
                    "This clears your Koch level, daily streak, and per-character receive/send accuracy stats. Your audio settings will be kept.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onResetProgress()
                }) {
                    Text("Reset", color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = Keyline.colors.accent,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun LabeledSlider(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    subtitle: String? = null
) {
    val colors = Keyline.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MorseMono),
                color = colors.accent
            )
        }
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.surfaceBorder
            )
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = Keyline.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surfaceRaised,
                uncheckedBorderColor = colors.surfaceBorder
            )
        )
    }
}
