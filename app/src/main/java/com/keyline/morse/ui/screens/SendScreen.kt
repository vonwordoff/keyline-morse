package com.keyline.morse.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keyline.morse.core.DrillMode
import com.keyline.morse.core.IambicKeyer
import com.keyline.morse.core.KeyerMode
import com.keyline.morse.core.MorseTable
import com.keyline.morse.core.MorseTiming
import com.keyline.morse.core.PromptLength
import com.keyline.morse.core.TrainingEngine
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

private enum class SendSubMode(val label: String) {
    GUIDED("Guided Drill"),
    FREE("Free Key")
}

@Composable
fun SendScreen(
    state: AppState,
    initialMode: DrillMode,
    isToneActive: Boolean,
    tapeSamples: List<Float>,
    partialPattern: String,
    decodedStream: String,
    measuredWpm: Int,
    lastCommittedChar: Pair<Int, String>?,
    onKeyDown: () -> Unit,
    onKeyUp: () -> Unit,
    onPushElement: (String) -> Unit,
    onFlushNow: () -> Unit,
    onAddSpace: () -> Unit,
    onBackspace: () -> Unit,
    onClearDecoded: () -> Unit,
    onPlayText: (text: String, charWpm: Int, effWpm: Int) -> Unit,
    onSetLiveTone: (Boolean) -> Unit,
    onSelectKeyerMode: (KeyerMode) -> Unit,
    onSendCharResult: (targetChar: String, correct: Boolean) -> Unit
) {
    val colors = Keyline.colors
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var subMode by remember { mutableStateOf(SendSubMode.GUIDED) }
    var drillMode by remember(initialMode) { mutableStateOf(initialMode) }
    var showHintPattern by remember { mutableStateOf(true) }

    var targetText by remember {
        mutableStateOf(
            TrainingEngine.generatePrompt(
                mode = drillMode,
                length = if (drillMode == DrillMode.WORDS || drillMode == DrillMode.CALLSIGNS) PromptLength.WORD else PromptLength.SINGLE,
                kochLevel = state.kochLevel,
                stats = state.sendStats
            ).text
        )
    }
    var charCursor by remember { mutableIntStateOf(0) }
    var lastFeedback by remember { mutableStateOf<String?>(null) }
    var lastFeedbackOk by remember { mutableStateOf(true) }
    var sessionAttempts by remember { mutableIntStateOf(0) }
    var sessionCorrect by remember { mutableIntStateOf(0) }
    var copiedBanner by remember { mutableStateOf(false) }

    // Keyer pad touch state
    var straightPressed by remember { mutableStateOf(false) }
    var ditPressed by remember { mutableStateOf(false) }
    var dahPressed by remember { mutableStateOf(false) }
    val iambic = remember { IambicKeyer(state.keyerMode) }

    LaunchedEffect(state.keyerMode) {
        iambic.mode = if (state.keyerMode == KeyerMode.IAMBIC_A) KeyerMode.IAMBIC_A else KeyerMode.IAMBIC_B
    }

    fun nextTarget() {
        val nextLen = if (drillMode == DrillMode.WORDS || drillMode == DrillMode.CALLSIGNS) PromptLength.WORD else PromptLength.SINGLE
        targetText = TrainingEngine.generatePrompt(drillMode, nextLen, state.kochLevel, state.sendStats).text
        charCursor = 0
        onClearDecoded()
    }

    LaunchedEffect(drillMode) {
        nextTarget()
    }

    // Score each committed character in Guided Drill mode
    LaunchedEffect(lastCommittedChar) {
        if (subMode != SendSubMode.GUIDED || lastCommittedChar == null) return@LaunchedEffect
        val keyed = lastCommittedChar.second.uppercase()
        val expected = targetText.getOrNull(charCursor)?.toString()?.uppercase() ?: return@LaunchedEffect
        val ok = keyed == expected
        sessionAttempts++
        if (ok) sessionCorrect++
        onSendCharResult(expected, ok)

        if (ok) {
            lastFeedback = "✓ Sent $expected cleanly!"
            lastFeedbackOk = true
            if (charCursor + 1 >= targetText.length) {
                scope.launch {
                    delay(650L)
                    nextTarget()
                }
            } else {
                charCursor++
            }
        } else {
            val expectedCode = MorseTable.pretty(MorseTable.charToCode[expected] ?: "")
            lastFeedback = "Heard $keyed · $expected is $expectedCode"
            lastFeedbackOk = false
        }
    }

    // Iambic dual-paddle oscillator loop (does not cancel mid-element on squeeze or paddle release)
    var iambicLoopActive by remember { mutableStateOf(false) }
    val currentCharWpm = androidx.compose.runtime.rememberUpdatedState(state.charWpm)
    val currentKeyerMode = androidx.compose.runtime.rememberUpdatedState(state.keyerMode)
    val currentDitPressed = androidx.compose.runtime.rememberUpdatedState(ditPressed)
    val currentDahPressed = androidx.compose.runtime.rememberUpdatedState(dahPressed)
    val currentOnSetLiveTone = androidx.compose.runtime.rememberUpdatedState(onSetLiveTone)
    val currentOnPushElement = androidx.compose.runtime.rememberUpdatedState(onPushElement)

    LaunchedEffect(ditPressed, dahPressed, state.keyerMode) {
        if ((ditPressed || dahPressed) &&
            !iambicLoopActive &&
            (state.keyerMode == KeyerMode.IAMBIC_A || state.keyerMode == KeyerMode.IAMBIC_B)
        ) {
            iambicLoopActive = true
        }
    }

    LaunchedEffect(iambicLoopActive) {
        if (!iambicLoopActive) return@LaunchedEffect
        try {
            while (true) {
                val modeNow = currentKeyerMode.value
                if (modeNow != KeyerMode.IAMBIC_A && modeNow != KeyerMode.IAMBIC_B) break
                iambic.mode = modeNow
                val elem = iambic.nextElement() ?: break
                val ditMs = MorseTiming.ditMs(currentCharWpm.value).toLong().coerceAtLeast(25L)
                val dur = if (elem == ".") ditMs else ditMs * 3
                currentOnSetLiveTone.value(true)
                delay(dur)
                currentOnSetLiveTone.value(false)
                currentOnPushElement.value(elem)
                delay(ditMs)
                if (!currentDitPressed.value && !currentDahPressed.value && modeNow != KeyerMode.IAMBIC_B) break
            }
        } finally {
            currentOnSetLiveTone.value(false)
            iambicLoopActive = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onSetLiveTone(false)
            iambic.reset()
        }
    }

    val expectedChar = targetText.getOrNull(charCursor)?.toString()?.uppercase() ?: ""
    val expectedCode = MorseTable.charToCode[expectedChar] ?: ""
    val sessionAcc = if (sessionAttempts == 0) 0 else ((sessionCorrect.toFloat() / sessionAttempts) * 100).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top sub-mode switcher + live WPM
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.surfaceBorder, RoundedCornerShape(10.dp))
                    .padding(2.dp)
            ) {
                SendSubMode.entries.forEach { sm ->
                    val active = sm == subMode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) colors.accent else colors.surface)
                            .clickable {
                                subMode = sm
                                onClearDecoded()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            sm.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) colors.onAccent else colors.textSecondary
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatBadge("KEY", "$measuredWpm WPM", valueColor = colors.accent)
                if (subMode == SendSubMode.GUIDED) {
                    StatBadge("ACC", "$sessionAcc%", valueColor = if (sessionAcc >= 85 && sessionAttempts > 0) colors.success else colors.textPrimary)
                }
            }
        }

        if (subMode == SendSubMode.GUIDED) {
            FilterPillRow(
                items = listOf(DrillMode.KOCH, DrillMode.LETTERS, DrillMode.NUMBERS, DrillMode.WORDS, DrillMode.CALLSIGNS, DrillMode.WEAK),
                selected = drillMode,
                label = { it.label },
                onSelect = { drillMode = it }
            )
        }

        // Main Display Panel (Target Prompt or Free-Key Transcript)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.surfaceBorder, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (subMode == SendSubMode.GUIDED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SignalLamp(
                            isActive = isToneActive,
                            flashEnabled = state.lightFlashEnabled,
                            size = 54.dp
                        )
                        Column {
                            Text(
                                "SEND THIS CHARACTER",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                targetText.forEachIndexed { idx, ch ->
                                    val color = when {
                                        idx < charCursor -> colors.success
                                        idx == charCursor -> colors.accent
                                        else -> colors.textSecondary
                                    }
                                    Text(
                                        text = ch.toString(),
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontFamily = MorseMono,
                                            fontSize = if (targetText.length > 4) 28.sp else 38.sp
                                        ),
                                        color = color
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallIconChip(
                            icon = Icons.Rounded.VolumeUp,
                            desc = "Hear target"
                        ) { onPlayText(expectedChar, state.charWpm, state.effectiveWpm) }
                        SmallIconChip(
                            icon = if (showHintPattern) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            desc = "Toggle hint"
                        ) { showHintPattern = !showHintPattern }
                        SmallIconChip(
                            icon = Icons.Rounded.SkipNext,
                            desc = "Skip target"
                        ) { nextTarget() }
                    }
                }

                // Pattern hint or live partial pattern
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showHintPattern && expectedCode.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Hint:", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            MorseGlyphRow(pattern = expectedCode, dotSize = 7.dp, dashWidth = 20.dp, color = colors.accent.copy(alpha = 0.8f))
                        }
                    } else {
                        Text("Memory mode (hint hidden)", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }

                    if (partialPattern.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.accentSoft)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = MorseTable.pretty(partialPattern),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MorseMono),
                                color = colors.accent
                            )
                        }
                    }
                }

                if (lastFeedback != null) {
                    Text(
                        text = lastFeedback!!,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (lastFeedbackOk) colors.success else colors.error
                    )
                }
            } else {
                // Free Key live decoder box
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SignalLamp(isActive = isToneActive, flashEnabled = state.lightFlashEnabled, size = 42.dp)
                        Column {
                            Text("LIVE DECODER", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                            Text(
                                text = if (partialPattern.isNotEmpty()) "Keying: ${MorseTable.pretty(partialPattern)}" else "Tap key to decode...",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MorseMono),
                                color = colors.textSecondary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallIconChip(Icons.Rounded.PlayArrow, "Play decoded") {
                            if (decodedStream.isNotBlank()) {
                                onPlayText(decodedStream, state.charWpm, state.effectiveWpm)
                            }
                        }
                        SmallIconChip(Icons.Rounded.ContentCopy, "Copy") {
                            clipboard.setText(AnnotatedString(decodedStream))
                            copiedBanner = true
                            scope.launch {
                                delay(1400L)
                                copiedBanner = false
                            }
                        }
                        SmallIconChip(Icons.Rounded.DeleteOutline, "Clear") { onClearDecoded() }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.bg)
                        .border(1.dp, colors.surfaceBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    Text(
                        text = when {
                            copiedBanner -> "Copied to clipboard!"
                            decodedStream.isEmpty() -> "SOS · CQ · HELLO — pause between letters"
                            else -> decodedStream + if (partialPattern.isNotEmpty()) "▏" else ""
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = MorseMono),
                        color = when {
                            copiedBanner -> colors.success
                            decodedStream.isEmpty() -> colors.textMuted
                            else -> colors.textPrimary
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SignalTapeStrip(
                samples = tapeSamples,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                activeColor = colors.accent
            )
        }

        // Keyer mode selector bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KeyerMode.entries.forEach { mode ->
                val selected = mode == state.keyerMode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.accentSoft else colors.surface)
                        .border(
                            1.dp,
                            if (selected) colors.accent else colors.surfaceBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectKeyerMode(mode) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        mode.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) colors.accent else colors.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // Tactile keying area fills remaining height for comfortable thumbs
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when (state.keyerMode) {
                KeyerMode.STRAIGHT -> {
                    val scale by animateFloatAsState(
                        targetValue = if (straightPressed) 0.96f else 1f,
                        animationSpec = tween(45),
                        label = "keyScale"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(scale)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (straightPressed) colors.accentSoft else colors.surface)
                            .border(
                                width = if (straightPressed) 3.dp else 1.5.dp,
                                color = if (straightPressed) colors.accent else colors.surfaceBorder,
                                shape = RoundedCornerShape(24.dp)
                            )
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val anyDown = event.changes.any { it.pressed }
                                        event.changes.forEach { it.consume() }
                                        if (anyDown && !straightPressed) {
                                            straightPressed = true
                                            onKeyDown()
                                        } else if (!anyDown && straightPressed) {
                                            straightPressed = false
                                            onKeyUp()
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .background(if (straightPressed) colors.accent else colors.surfaceRaised)
                                    .border(
                                        width = 4.dp,
                                        color = if (straightPressed) colors.lampGlow else colors.accent.copy(alpha = 0.55f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "KEY",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = MorseMono,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = if (straightPressed) colors.onAccent else colors.accent
                                )
                            }
                            Text(
                                text = "Short tap = DIT (·)   ·   Long press = DAH (—)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (state.adaptiveDecode) "Adaptive timing ON" else "Fixed ${state.charWpm} WPM timing",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MorseMono),
                                color = colors.textMuted
                            )
                        }
                    }
                }

                KeyerMode.IAMBIC_A, KeyerMode.IAMBIC_B -> {
                    val leftIsDah = state.reversePaddles
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(leftIsDah) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val midX = size.width / 2f
                                        var wantLeft = false
                                        var wantRight = false
                                        event.changes.forEach { change ->
                                            if (change.pressed) {
                                                if (change.position.x < midX) wantLeft = true else wantRight = true
                                            }
                                            change.consume()
                                        }
                                        val nextDit = if (leftIsDah) wantRight else wantLeft
                                        val nextDah = if (leftIsDah) wantLeft else wantRight
                                        if (nextDit != ditPressed) {
                                            ditPressed = nextDit
                                            iambic.setDitPressed(nextDit)
                                        }
                                        if (nextDah != dahPressed) {
                                            dahPressed = nextDah
                                            iambic.setDahPressed(nextDah)
                                        }
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PaddleSurface(
                                label = if (leftIsDah) "DAH" else "DIT",
                                symbol = if (leftIsDah) "—" else "·",
                                active = if (leftIsDah) dahPressed else ditPressed,
                                modifier = Modifier.weight(1f).fillMaxSize()
                            )
                            PaddleSurface(
                                label = if (leftIsDah) "DIT" else "DAH",
                                symbol = if (leftIsDah) "·" else "—",
                                active = if (leftIsDah) ditPressed else dahPressed,
                                modifier = Modifier.weight(1f).fillMaxSize()
                            )
                        }
                    }
                }

                KeyerMode.TAP -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TapElementButton(
                                label = "DIT",
                                glyph = "·",
                                modifier = Modifier.weight(1f).fillMaxSize()
                            ) {
                                onPushElement(".")
                                scope.launch {
                                    onSetLiveTone(true)
                                    delay(MorseTiming.ditMs(state.charWpm).toLong().coerceAtLeast(35L))
                                    onSetLiveTone(false)
                                }
                            }
                            TapElementButton(
                                label = "DAH",
                                glyph = "—",
                                modifier = Modifier.weight(1f).fillMaxSize()
                            ) {
                                onPushElement("-")
                                scope.launch {
                                    onSetLiveTone(true)
                                    delay(MorseTiming.dahMs(state.charWpm).toLong().coerceAtLeast(100L))
                                    onSetLiveTone(false)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.accentSoft)
                                    .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    .clickable { onFlushNow() },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text("Commit Letter", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(0.8f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.surfaceBorder, RoundedCornerShape(14.dp))
                                    .clickable { onAddSpace() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.SpaceBar, contentDescription = "Space", tint = colors.textPrimary)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(0.8f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.surfaceBorder, RoundedCornerShape(14.dp))
                                    .clickable { onBackspace() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Backspace, contentDescription = "Backspace", tint = colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaddleSurface(
    label: String,
    symbol: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = Keyline.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (active) colors.accentSoft else colors.surface)
            .border(if (active) 3.dp else 1.5.dp, if (active) colors.accent else colors.surfaceBorder, RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp, fontFamily = MorseMono),
                color = if (active) colors.accent else colors.textPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MorseMono),
                color = if (active) colors.accent else colors.textMuted
            )
            Text(
                text = "Hold or squeeze both",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun TapElementButton(
    label: String,
    glyph: String,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    val colors = Keyline.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.5.dp, colors.surfaceBorder, RoundedCornerShape(20.dp))
            .clickable { onTap() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = glyph,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp, fontFamily = MorseMono),
                color = colors.accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MorseMono),
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun SmallIconChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit
) {
    val colors = Keyline.colors
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceRaised)
            .border(1.dp, colors.surfaceBorder, RoundedCornerShape(10.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
    }
}
