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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keyline.morse.core.MorseCategory
import com.keyline.morse.core.MorseSymbol
import com.keyline.morse.core.MorseTable
import com.keyline.morse.data.AppState
import com.keyline.morse.ui.components.FilterPillRow
import com.keyline.morse.ui.components.MorseGlyphRow
import com.keyline.morse.ui.theme.Keyline
import com.keyline.morse.ui.theme.MorseMono
import kotlin.math.roundToInt

private enum class ChartTab(val label: String) {
    LETTERS("Letters"),
    NUMBERS("Numbers"),
    PUNCT("Punctuation"),
    PROSIGNS("Prosigns"),
    QCODES("Q-Codes")
}

@Composable
fun ChartScreen(
    state: AppState,
    isPlayingSequence: Boolean,
    onPlaySymbol: (MorseSymbol) -> Unit,
    onPlayText: (String) -> Unit,
    onStopAudio: () -> Unit
) {
    val colors = Keyline.colors
    val clipboard = LocalClipboardManager.current

    var selectedTab by remember { mutableStateOf(ChartTab.LETTERS) }
    var translatorInput by remember { mutableStateOf("HELLO WORLD") }

    val encodedPreview = MorseTable.encodeText(translatorInput)
    val symbols: List<MorseSymbol> = when (selectedTab) {
        ChartTab.LETTERS -> MorseTable.letters
        ChartTab.NUMBERS -> MorseTable.numbers
        ChartTab.PUNCT -> MorseTable.punctuation
        ChartTab.PROSIGNS -> MorseTable.prosigns
        ChartTab.QCODES -> MorseTable.abbreviations
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Text -> Morse Beacon Translator
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.surfaceBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Text → Morse Beacon",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                OutlinedTextField(
                    value = translatorInput,
                    onValueChange = { translatorInput = it.uppercase() },
                    placeholder = { Text("Type any message to transmit...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MorseMono, color = colors.textPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.surfaceBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                if (encodedPreview.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.bg)
                            .border(1.dp, colors.surfaceBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = MorseTable.pretty(encodedPreview),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MorseMono),
                            color = colors.accent
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1.4f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isPlayingSequence) colors.error else colors.accent)
                            .clickable {
                                if (isPlayingSequence) onStopAudio() else onPlayText(translatorInput)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            if (isPlayingSequence) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (isPlayingSequence) colors.textPrimary else colors.onAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isPlayingSequence) "Stop TX" else "Transmit CW",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isPlayingSequence) colors.textPrimary else colors.onAccent
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.surfaceRaised)
                            .border(1.dp, colors.surfaceBorder, RoundedCornerShape(11.dp))
                            .clickable { clipboard.setText(AnnotatedString(encodedPreview)) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Copy Code", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }
                }
            }
        }

        // Category pills
        item {
            FilterPillRow(
                items = ChartTab.entries,
                selected = selectedTab,
                label = { it.label },
                onSelect = { selectedTab = it }
            )
        }

        if (selectedTab == ChartTab.LETTERS || selectedTab == ChartTab.NUMBERS) {
            items(symbols.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { sym ->
                        val st = state.combinedStats[sym.char]
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.surfaceBorder, RoundedCornerShape(14.dp))
                                .clickable { onPlaySymbol(sym) }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sym.char,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MorseMono),
                                    color = colors.textPrimary
                                )
                                if (st != null && st.attempts > 0) {
                                    Text(
                                        "${(st.accuracy * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MorseMono),
                                        color = if (st.accuracy >= 0.85f) colors.success else colors.accent
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.VolumeUp,
                                        contentDescription = "Play",
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            MorseGlyphRow(
                                pattern = sym.code,
                                dotSize = 6.dp,
                                dashWidth = 17.dp,
                                spacing = 4.dp,
                                color = colors.accent
                            )
                            Text(
                                text = sym.mnemonic,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(symbols) { sym ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.surfaceBorder, RoundedCornerShape(14.dp))
                        .clickable { onPlaySymbol(sym) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = sym.char,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MorseMono, fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = sym.description.ifBlank { sym.mnemonic },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        if (sym.category == MorseCategory.PUNCTUATION) {
                            MorseGlyphRow(pattern = sym.code, dotSize = 6.dp, dashWidth = 16.dp, spacing = 3.dp)
                        } else {
                            Text(
                                text = MorseTable.pretty(sym.code),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MorseMono),
                                color = colors.accent
                            )
                        }
                    }
                    Icon(Icons.Rounded.VolumeUp, contentDescription = "Play", tint = colors.textMuted)
                }
            }
        }
    }
}
