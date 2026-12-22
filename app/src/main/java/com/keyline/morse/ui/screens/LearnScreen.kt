package com.keyline.morse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keyline.morse.core.DrillMode
import com.keyline.morse.core.MorseTable
import com.keyline.morse.core.TrainingEngine
import com.keyline.morse.data.AppState
import com.keyline.morse.ui.components.AccuracyRing
import com.keyline.morse.ui.components.MorseGlyphRow
import com.keyline.morse.ui.theme.Keyline
import com.keyline.morse.ui.theme.MorseMono
import kotlin.math.roundToInt

@Composable
fun LearnScreen(
    state: AppState,
    onPlayChar: (String) -> Unit,
    onStartReceive: (DrillMode) -> Unit,
    onStartSend: (DrillMode) -> Unit,
    onSelectKochLevel: (Int) -> Unit
) {
    val colors = Keyline.colors
    val currentPool = MorseTable.kochCharsForLevel(state.kochLevel)
    val weakChars = TrainingEngine.getWeakCharacters(state.combinedStats, limit = 4)
    val levels = (1..MorseTable.maxKochLevel).toList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero dashboard card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.surfaceBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "KOCH LEVEL ${state.kochLevel} / ${MorseTable.maxKochLevel}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MorseMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.accent
                        )
                        Text(
                            text = "Active: ${currentPool.takeLast(4).joinToString("  ")}",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MorseMono),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${currentPool.size} symbols unlocked · ${state.charWpm}/${state.effectiveWpm} WPM",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "${state.dailyStreak}d",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MorseMono),
                            color = colors.accent
                        )
                    }
                }

                // Accuracy rings & totals
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccuracyRing(
                            progress = state.overallReceiveAccuracy,
                            label = "${(state.overallReceiveAccuracy * 100).roundToInt()}%",
                            size = 58.dp,
                            accentColor = colors.accent
                        )
                        Column {
                            Text("Receive", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("${state.totalReceived} copied", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccuracyRing(
                            progress = state.overallSendAccuracy,
                            label = "${(state.overallSendAccuracy * 100).roundToInt()}%",
                            size = 58.dp,
                            accentColor = colors.success
                        )
                        Column {
                            Text("Send", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("${state.totalSent} keyed", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        }
                    }
                }

                // Dual primary CTAs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent)
                            .clickable { onStartReceive(DrillMode.KOCH) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Hearing, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Practice Copy",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.onAccent
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceRaised)
                            .border(1.dp, colors.surfaceBorder, RoundedCornerShape(12.dp))
                            .clickable { onStartSend(DrillMode.KOCH) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Practice Key",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Weak-character spotlight
        if (weakChars.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.surfaceBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Focus Spots", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        Text(
                            "Drill →",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent,
                            modifier = Modifier.clickable { onStartReceive(DrillMode.WEAK) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        weakChars.forEach { (ch, st) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceRaised)
                                    .clickable { onPlayChar(ch) }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = ch,
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MorseMono),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "${(st.accuracy * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MorseMono),
                                    color = if (st.accuracy < 0.7f) colors.error else colors.accent
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Koch Method Path",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Text(
                    "Tap any level to jump",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            }
        }

        items(levels) { level ->
            val chars = MorseTable.kochCharsForLevel(level)
            val newChar = chars.last()
            val code = MorseTable.charToCode[newChar] ?: ""
            val isCurrent = level == state.kochLevel
            val isMastered = (state.combinedStats[newChar]?.attempts ?: 0) >= 5 &&
                (state.combinedStats[newChar]?.accuracy ?: 0f) >= 0.85f
            val stat = state.combinedStats[newChar]

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isCurrent) colors.accentSoft else colors.surface)
                    .border(
                        width = if (isCurrent) 1.5.dp else 1.dp,
                        color = if (isCurrent) colors.accent else colors.surfaceBorder,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable {
                        onSelectKochLevel(level)
                        onPlayChar(newChar)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCurrent) colors.accent else colors.surfaceRaised),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = newChar,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = MorseMono),
                        color = if (isCurrent) colors.onAccent else colors.textPrimary
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (level == 1) "Level 1 · K & M" else "Level $level · Add $newChar",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        if (isMastered) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Mastered",
                                tint = colors.success,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    MorseGlyphRow(
                        pattern = code,
                        dotSize = 6.dp,
                        dashWidth = 18.dp,
                        spacing = 4.dp,
                        color = if (isCurrent) colors.accent else colors.textSecondary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    if (stat != null && stat.attempts > 0) {
                        Text(
                            text = "${(stat.accuracy * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MorseMono),
                            color = if (stat.accuracy >= 0.85f) colors.success else colors.textSecondary
                        )
                    } else {
                        Icon(
                            Icons.Rounded.VolumeUp,
                            contentDescription = "Hear sound",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
