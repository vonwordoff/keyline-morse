package com.keyline.morse.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keyline.morse.core.DrillMode
import com.keyline.morse.core.MorseTable
import com.keyline.morse.core.PromptLength
import com.keyline.morse.core.TrainingEngine
import com.keyline.morse.core.TrainingPrompt
import com.keyline.morse.data.AppState
import com.keyline.morse.ui.components.FilterPillRow
import com.keyline.morse.ui.components.MorseGlyphRow
import com.keyline.morse.ui.components.SignalLamp
import com.keyline.morse.ui.components.SignalTapeStrip
import com.keyline.morse.ui.components.StatBadge
import com.keyline.morse.ui.theme.Keyline
import com.keyline.morse.ui.theme.MorseMono
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class ReceiveInputMode(val label: String) {
    CHOICES("Tap Choices"),
    TYPE("Type Answer")
}

@Composable
fun ReceiveScreen(
    state: AppState,
    initialMode: DrillMode,
    isToneActive: Boolean,
    tapeSamples: List<Float>,
    onPlayText: (text: String, charWpm: Int, effWpm: Int) -> Unit,
    onStopAudio: () -> Unit,
    onAnswerSubmitted: (target: String, answer: String, correct: Boolean) -> Unit,
    onToggleShowMorse: (Boolean) -> Unit,
    onAdvanceKochLevel: () -> Unit
) {
    val colors = Keyline.colors
    val scope = rememberCoroutineScope()

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var length by remember { mutableStateOf(PromptLength.SINGLE) }
    var inputMode by remember { mutableStateOf(ReceiveInputMode.CHOICES) }
    var customText by remember { mutableStateOf("CQ DE KEYLINE PARIS") }

    var prompt by remember {
        mutableStateOf(
            TrainingEngine.generatePrompt(mode, length, state.kochLevel, state.receiveStats, customText)
        )
    }
    var typedAnswer by remember { mutableStateOf("") }
    var selectedChoice by remember { mutableStateOf<String?>(null) }
    var revealed by remember { mutableStateOf(false) }
    var sessionAttempts by remember { mutableIntStateOf(0) }
    var sessionCorrect by remember { mutableIntStateOf(0) }
    var sessionStreak by remember { mutableIntStateOf(0) }
    val recentMissed = remember { mutableStateListOf<String>() }

    fun loadNext(autoPlay: Boolean = true) {
        onStopAudio()
        val effectiveLength = if (mode == DrillMode.WORDS || mode == DrillMode.CALLSIGNS) PromptLength.WORD else length
        val next = TrainingEngine.generatePrompt(mode, effectiveLength, state.kochLevel, state.receiveStats, customText)
        prompt = next
        typedAnswer = ""
        selectedChoice = null
        revealed = false
        if (autoPlay) {
            onPlayText(next.text, state.charWpm, state.effectiveWpm)
        }
    }

    LaunchedEffect(mode, length) {
        sessionAttempts = 0
        sessionCorrect = 0
        sessionStreak = 0
        loadNext(autoPlay = true)
    }

    fun submit(answer: String) {
        if (selectedChoice != null || revealed) return
        val cleanAnswer = answer.trim().uppercase()
        if (cleanAnswer.isEmpty()) return
        selectedChoice = cleanAnswer
        val isExact = cleanAnswer == prompt.text.uppercase()
        sessionAttempts++
        if (isExact) {
            sessionCorrect++
            sessionStreak++
        } else {
            sessionStreak = 0
            recentMissed.add(0, prompt.text)
            if (recentMissed.size > 4) recentMissed.removeAt(recentMissed.lastIndex)
        }
        onAnswerSubmitted(prompt.text, cleanAnswer, isExact)

        if (isExact && state.autoAdvanceReceive) {
            scope.launch {
                delay(780L)
                if (selectedChoice == cleanAnswer) {
                    loadNext(autoPlay = true)
                }
            }
        }
    }

    val isAnswered = selectedChoice != null || revealed
    val isCorrect = selectedChoice?.uppercase() == prompt.text.uppercase()
    val sessionAcc = if (sessionAttempts == 0) 0 else ((sessionCorrect.toFloat() / sessionAttempts) * 100).roundToInt()
    val canLevelUp = mode == DrillMode.KOCH && sessionAttempts >= 10 && sessionAcc >= 90 && state.kochLevel < MorseTable.maxKochLevel

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mode pills
        FilterPillRow(
            items = DrillMode.entries,
            selected = mode,
            label = { it.label },
            onSelect = { mode = it }
        )

        // Custom text editor when Custom mode is active
        if (mode == DrillMode.CUSTOM) {
            OutlinedTextField(
                value = customText,
                onValueChange = { customText = it.uppercase() },
                label = { Text("Practice text (words or characters)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.surfaceBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                )
            )
        }

        // Session stats + length selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatBadge("ACC", "$sessionAcc%", valueColor = if (sessionAcc >= 85 && sessionAttempts > 0) colors.success else colors.textPrimary)
                StatBadge("STREAK", "$sessionStreak", valueColor = colors.accent)
            }
            if (mode == DrillMode.KOCH || mode == DrillMode.LETTERS || mode == DrillMode.NUMBERS) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.surfaceBorder, RoundedCornerShape(10.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    PromptLength.entries.forEach { l ->
                        val active = l == length
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.surfaceRaised else colors.surface)
                                .clickable { length = l }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                l.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                color = if (active) colors.accent else colors.textMuted
                            )
                        }
                    }
                }
            }
        }

        // Level up suggestion banner
        AnimatedVisibility(visible = canLevelUp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.successSoft)
                    .border(1.dp, colors.success.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .clickable {
                        onAdvanceKochLevel()
                        sessionAttempts = 0
                        sessionCorrect = 0
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = colors.success)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Ready for Koch Level ${state.kochLevel + 1}!", style = MaterialTheme.typography.titleMedium, color = colors.success)
                        Text(
                            "$sessionAcc% accuracy · Unlock '${MorseTable.kochCharsForLevel(state.kochLevel + 1).last()}'",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                Text("Unlock →", style = MaterialTheme.typography.labelLarge, color = colors.success)
            }
        }

        // Signal visualizer card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(
                    width = 1.5.dp,
                    color = when {
                        isAnswered && isCorrect -> colors.success.copy(alpha = 0.7f)
                        isAnswered && !revealed -> colors.error.copy(alpha = 0.7f)
                        else -> colors.surfaceBorder
                    },
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = prompt.hint,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MorseMono),
                    color = colors.textMuted
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceRaised)
                        .clickable { onToggleShowMorse(!state.showLiveMorseInReceive) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (state.showLiveMorseInReceive) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (state.showLiveMorseInReceive) "Dots Shown" else "Ear Only",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }

            // Central interactive lamp
            Box(
                modifier = Modifier
                    .clickable { onPlayText(prompt.text, state.charWpm, state.effectiveWpm) },
                contentAlignment = Alignment.Center
            ) {
                SignalLamp(
                    isActive = isToneActive,
                    flashEnabled = state.lightFlashEnabled,
                    size = 96.dp
                )
            }

            SignalTapeStrip(
                samples = tapeSamples,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                activeColor = when {
                    isAnswered && isCorrect -> colors.success
                    isAnswered && !revealed -> colors.error
                    else -> colors.accent
                }
            )

            // Answer or pattern preview
            if (isAnswered) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = prompt.text,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = MorseMono,
                            fontSize = if (prompt.text.length > 4) 30.sp else 40.sp
                        ),
                        color = when {
                            isCorrect -> colors.success
                            revealed -> colors.accent
                            else -> colors.error
                        }
                    )
                    MorseGlyphRow(
                        pattern = MorseTable.encodeText(prompt.text),
                        color = colors.textSecondary,
                        dotSize = 7.dp,
                        dashWidth = 20.dp
                    )
                    Text(
                        text = when {
                            isCorrect -> "Copied cleanly!"
                            revealed -> "Revealed · listen again to lock it in"
                            else -> "You picked ${selectedChoice} · target was ${prompt.text}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (state.showLiveMorseInReceive) {
                MorseGlyphRow(
                    pattern = MorseTable.encodeText(prompt.text),
                    color = colors.accent,
                    dotSize = 8.dp,
                    dashWidth = 24.dp
                )
            } else {
                Text(
                    text = "Tap the lamp or Play to replay · ${state.charWpm}/${state.effectiveWpm} WPM",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            }

            // Playback controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionButton(
                    icon = Icons.Rounded.Replay,
                    label = "Play",
                    highlighted = true,
                    modifier = Modifier.weight(1.2f)
                ) {
                    onPlayText(prompt.text, state.charWpm, state.effectiveWpm)
                }
                ActionButton(
                    icon = Icons.Rounded.SlowMotionVideo,
                    label = "Slower",
                    modifier = Modifier.weight(1f)
                ) {
                    val slowC = (state.charWpm - 5).coerceAtLeast(6)
                    val slowE = (state.effectiveWpm - 4).coerceAtLeast(5).coerceAtMost(slowC)
                    onPlayText(prompt.text, slowC, slowE)
                }
                if (!isAnswered) {
                    ActionButton(
                        icon = Icons.Rounded.Visibility,
                        label = "Reveal",
                        modifier = Modifier.weight(1f)
                    ) {
                        revealed = true
                    }
                } else {
                    ActionButton(
                        icon = Icons.Rounded.ArrowForward,
                        label = "Next",
                        highlighted = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        loadNext(autoPlay = true)
                    }
                }
            }
        }

        // Input mode toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("What did you hear?", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.surfaceBorder, RoundedCornerShape(10.dp))
                    .padding(2.dp)
            ) {
                ReceiveInputMode.entries.forEach { m ->
                    val active = m == inputMode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) colors.accent else colors.surface)
                            .clickable { inputMode = m }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            m.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) colors.onAccent else colors.textSecondary
                        )
                    }
                }
            }
        }

        if (inputMode == ReceiveInputMode.CHOICES) {
            val cols = if (prompt.text.length > 2) 2 else 3
            val rows = prompt.choices.chunked(cols)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { option ->
                            val isThisTarget = option.uppercase() == prompt.text.uppercase()
                            val isThisPicked = option == selectedChoice
                            val bgColor = when {
                                isAnswered && isThisTarget -> colors.successSoft
                                isAnswered && isThisPicked && !isThisTarget -> colors.errorSoft
                                else -> colors.surface
                            }
                            val borderColor = when {
                                isAnswered && isThisTarget -> colors.success
                                isAnswered && isThisPicked && !isThisTarget -> colors.error
                                else -> colors.surfaceBorder
                            }
                            val txtColor = when {
                                isAnswered && isThisTarget -> colors.success
                                isAnswered && isThisPicked && !isThisTarget -> colors.error
                                else -> colors.textPrimary
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (cols == 3) 64.dp else 56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgColor)
                                    .border(if (isAnswered && (isThisTarget || isThisPicked)) 1.8.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isAnswered) { submit(option) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = MorseMono,
                                        fontSize = if (option.length > 3) 17.sp else 24.sp
                                    ),
                                    color = txtColor
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = typedAnswer,
                    onValueChange = { typedAnswer = it.uppercase() },
                    placeholder = { Text("Type copied letters or word...") },
                    singleLine = true,
                    enabled = !isAnswered,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit(typedAnswer) }),
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = MorseMono, color = colors.textPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.surfaceBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (!isAnswered) colors.accent else colors.surfaceRaised)
                        .clickable {
                            if (isAnswered) loadNext(autoPlay = true) else submit(typedAnswer)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (isAnswered) Icons.Rounded.ArrowForward else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (!isAnswered) colors.onAccent else colors.textPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isAnswered) "Next Prompt" else "Check Answer",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (!isAnswered) colors.onAccent else colors.textPrimary
                        )
                    }
                }
            }
        }

        if (recentMissed.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Review:", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                recentMissed.forEach { item ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.errorSoft)
                            .clickable { onPlayText(item, state.charWpm, state.effectiveWpm) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "$item  ${MorseTable.pretty(MorseTable.encodeText(item))}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MorseMono),
                            color = colors.error
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = Keyline.colors
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (highlighted) colors.accent else colors.surfaceRaised)
            .border(1.dp, if (highlighted) colors.accent else colors.surfaceBorder, RoundedCornerShape(11.dp))
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (highlighted) colors.onAccent else colors.textPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (highlighted) colors.onAccent else colors.textPrimary
        )
    }
}
