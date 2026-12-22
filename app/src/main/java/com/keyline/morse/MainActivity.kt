package com.keyline.morse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keyline.morse.audio.CwAudioEngine
import com.keyline.morse.audio.FeedbackEngine
import com.keyline.morse.core.DrillMode
import com.keyline.morse.core.MorseCategory
import com.keyline.morse.core.MorseTable
import com.keyline.morse.core.MorseTiming
import com.keyline.morse.core.MorseTimingDecoder
import com.keyline.morse.data.SettingsStore
import com.keyline.morse.ui.components.SettingsSheet
import com.keyline.morse.ui.screens.ChartScreen
import com.keyline.morse.ui.screens.LearnScreen
import com.keyline.morse.ui.screens.ReceiveScreen
import com.keyline.morse.ui.screens.SendScreen
import com.keyline.morse.ui.theme.Keyline
import com.keyline.morse.ui.theme.KeylineTheme
import com.keyline.morse.ui.theme.MorseMono
import kotlinx.coroutines.delay

enum class AppTab(val label: String, val icon: ImageVector) {
    LEARN("Learn", Icons.Rounded.School),
    RECEIVE("Receive", Icons.Rounded.Hearing),
    SEND("Send", Icons.Rounded.Keyboard),
    CHART("Chart", Icons.Rounded.MenuBook)
}

class MainActivity : ComponentActivity() {

    private lateinit var audioEngine: CwAudioEngine
    private lateinit var feedbackEngine: FeedbackEngine
    private lateinit var settingsStore: SettingsStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        audioEngine = CwAudioEngine()
        feedbackEngine = FeedbackEngine(applicationContext)
        settingsStore = SettingsStore(applicationContext)

        setContent {
            val state by settingsStore.state.collectAsState()

            LaunchedEffect(state.toneHz, state.volume, state.soundEnabled) {
                audioEngine.setFrequency(state.toneHz)
                audioEngine.setVolume(state.volume)
                audioEngine.setSoundEnabled(state.soundEnabled)
            }

            KeylineTheme(darkTheme = state.darkTheme) {
                KeylineApp(
                    store = settingsStore,
                    audioEngine = audioEngine,
                    feedbackEngine = feedbackEngine
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        audioEngine.start()
    }

    override fun onPause() {
        audioEngine.stopSequence()
        audioEngine.setLiveTone(false)
        feedbackEngine.setTorch(false)
        super.onPause()
    }

    override fun onDestroy() {
        audioEngine.release()
        feedbackEngine.release()
        super.onDestroy()
    }
}

@Composable
private fun KeylineApp(
    store: SettingsStore,
    audioEngine: CwAudioEngine,
    feedbackEngine: FeedbackEngine
) {
    val state by store.state.collectAsState()
    val colors = Keyline.colors

    var currentTab by remember { mutableStateOf(AppTab.LEARN) }
    var receiveModeSeed by remember { mutableStateOf(DrillMode.KOCH) }
    var sendModeSeed by remember { mutableStateOf(DrillMode.KOCH) }
    var showSettings by remember { mutableStateOf(false) }

    var isSeqToneOn by remember { mutableStateOf(false) }
    var isLiveToneOn by remember { mutableStateOf(false) }
    var isPlayingSequence by remember { mutableStateOf(false) }
    val activeTone = isSeqToneOn || isLiveToneOn

    // Live scrolling oscilloscope sample buffer
    val tapeSamples = remember {
        mutableStateListOf<Float>().apply { repeat(52) { add(0f) } }
    }

    // Shared real-time Morse decoder for the Send tab
    val decoder = remember { MorseTimingDecoder(state.charWpm, state.adaptiveDecode) }
    var partialPattern by remember { mutableStateOf("") }
    var decodedStream by remember { mutableStateOf("") }
    var measuredWpm by remember { mutableIntStateOf(state.charWpm) }
    var commitCounter by remember { mutableIntStateOf(0) }
    var lastCommittedChar by remember { mutableStateOf<Pair<Int, String>?>(null) }

    LaunchedEffect(state.charWpm, state.adaptiveDecode) {
        decoder.targetWpm = state.charWpm
        decoder.adaptive = state.adaptiveDecode
    }

    // Sync rear flashlight torch with active CW tone if enabled
    LaunchedEffect(activeTone, state.torchEnabled) {
        feedbackEngine.setTorch(activeTone && state.torchEnabled)
    }

    // Oscilloscope & decoder polling ticker (every 30 ms)
    LaunchedEffect(Unit) {
        while (true) {
            delay(30L)
            tapeSamples.removeAt(0)
            tapeSamples.add(if (activeTone) 1f else 0f)

            val out = decoder.tick(System.currentTimeMillis(), emitWordSpace = true)
            if (out.committedChars.isNotEmpty()) {
                out.committedChars.forEach { ch ->
                    decodedStream += ch
                    commitCounter++
                    lastCommittedChar = commitCounter to ch
                }
            }
            if (out.wordSpaceAdded && decodedStream.isNotEmpty() && !decodedStream.endsWith(" ")) {
                decodedStream += " "
            }
            partialPattern = decoder.partialPattern
            measuredWpm = decoder.measuredWpm
        }
    }

    fun stopAllAudio() {
        audioEngine.stopSequence()
        audioEngine.setLiveTone(false)
        isSeqToneOn = false
        isLiveToneOn = false
        isPlayingSequence = false
        feedbackEngine.setTorch(false)
    }

    fun playText(text: String, charWpm: Int = state.charWpm, effWpm: Int = state.effectiveWpm) {
        if (text.isBlank()) return
        val events = MorseTiming.compileText(text, charWpm, effWpm, leadingSilenceMs = 60L)
        isPlayingSequence = true
        audioEngine.playSequence(
            events = events,
            onEvent = { ev ->
                isSeqToneOn = ev.isToneOn
                if (ev.isToneOn && state.hapticsEnabled) {
                    feedbackEngine.pulseHaptic(ev.durationMs.coerceIn(18L, 120L), 75)
                }
            },
            onDone = {
                isSeqToneOn = false
                isPlayingSequence = false
            }
        )
    }

    fun playRawPattern(pattern: String) {
        val events = MorseTiming.compileRawPattern(pattern, state.charWpm)
        isPlayingSequence = true
        audioEngine.playSequence(
            events = events,
            onEvent = { ev -> isSeqToneOn = ev.isToneOn },
            onDone = {
                isSeqToneOn = false
                isPlayingSequence = false
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose { stopAllAudio() }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        containerColor = colors.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.bg)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accentSoft)
                            .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "K",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MorseMono,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = colors.accent
                        )
                    }
                    Column {
                        Text(
                            text = "Keyline",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${state.charWpm}/${state.effectiveWpm} WPM · ${state.toneHz} Hz",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MorseMono),
                            color = colors.textMuted
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.surfaceBorder, RoundedCornerShape(12.dp))
                        .clickable { showSettings = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = "Settings",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .border(width = 1.dp, color = colors.surfaceBorder, shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AppTab.entries.forEach { tab ->
                    val active = tab == currentTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) colors.accentSoft else colors.surface)
                            .clickable {
                                if (currentTab != tab) {
                                    stopAllAudio()
                                    currentTab = tab
                                }
                            }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = if (active) colors.accent else colors.textMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) colors.accent else colors.textMuted
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppTab.LEARN -> LearnScreen(
                    state = state,
                    onPlayChar = { ch -> playText(ch, state.charWpm, state.effectiveWpm) },
                    onStartReceive = { mode ->
                        receiveModeSeed = mode
                        currentTab = AppTab.RECEIVE
                    },
                    onStartSend = { mode ->
                        sendModeSeed = mode
                        currentTab = AppTab.SEND
                    },
                    onSelectKochLevel = { lvl ->
                        store.update { it.copy(kochLevel = lvl) }
                    }
                )

                AppTab.RECEIVE -> ReceiveScreen(
                    state = state,
                    initialMode = receiveModeSeed,
                    isToneActive = activeTone,
                    tapeSamples = tapeSamples,
                    onPlayText = { text, cWpm, eWpm -> playText(text, cWpm, eWpm) },
                    onStopAudio = { stopAllAudio() },
                    onAnswerSubmitted = { target, answer, correct ->
                        store.recordReceiveResult(target, answer)
                        if (state.hapticsEnabled) {
                            feedbackEngine.clickHaptic(correct)
                        }
                    },
                    onToggleShowMorse = { show ->
                        store.update { it.copy(showLiveMorseInReceive = show) }
                    },
                    onAdvanceKochLevel = {
                        store.update { it.copy(kochLevel = (it.kochLevel + 1).coerceAtMost(MorseTable.maxKochLevel)) }
                    }
                )

                AppTab.SEND -> SendScreen(
                    state = state,
                    initialMode = sendModeSeed,
                    isToneActive = activeTone,
                    tapeSamples = tapeSamples,
                    partialPattern = partialPattern,
                    decodedStream = decodedStream,
                    measuredWpm = measuredWpm,
                    lastCommittedChar = lastCommittedChar,
                    onKeyDown = {
                        audioEngine.stopSequence()
                        isSeqToneOn = false
                        isPlayingSequence = false
                        isLiveToneOn = true
                        audioEngine.setLiveTone(true)
                        if (state.hapticsEnabled) feedbackEngine.pulseHaptic(18L, 125)
                        val out = decoder.keyDown(System.currentTimeMillis())
                        if (out.committedChars.isNotEmpty()) {
                            out.committedChars.forEach { ch ->
                                decodedStream += ch
                                commitCounter++
                                lastCommittedChar = commitCounter to ch
                            }
                        }
                        if (out.wordSpaceAdded && decodedStream.isNotEmpty() && !decodedStream.endsWith(" ")) {
                            decodedStream += " "
                        }
                        partialPattern = decoder.partialPattern
                    },
                    onKeyUp = {
                        isLiveToneOn = false
                        audioEngine.setLiveTone(false)
                        decoder.keyUp(System.currentTimeMillis())
                        partialPattern = decoder.partialPattern
                        measuredWpm = decoder.measuredWpm
                    },
                    onPushElement = { elem ->
                        decoder.pushExactElement(elem, System.currentTimeMillis())
                        partialPattern = decoder.partialPattern
                    },
                    onFlushNow = {
                        val ch = decoder.flushNow()
                        if (ch != null) {
                            decodedStream += ch
                            commitCounter++
                            lastCommittedChar = commitCounter to ch
                        }
                        partialPattern = ""
                    },
                    onAddSpace = {
                        val pending = decoder.flushNow()
                        if (pending != null) decodedStream += pending
                        if (!decodedStream.endsWith(" ")) decodedStream += " "
                        partialPattern = ""
                    },
                    onBackspace = {
                        if (partialPattern.isNotEmpty()) {
                            decoder.reset()
                            partialPattern = ""
                        } else if (decodedStream.isNotEmpty()) {
                            decodedStream = decodedStream.dropLast(1)
                        }
                    },
                    onClearDecoded = {
                        decoder.reset()
                        decodedStream = ""
                        partialPattern = ""
                    },
                    onPlayText = { text, cWpm, eWpm -> playText(text, cWpm, eWpm) },
                    onSetLiveTone = { on ->
                        isLiveToneOn = on
                        audioEngine.setLiveTone(on)
                        if (on && state.hapticsEnabled) feedbackEngine.pulseHaptic(14L, 100)
                    },
                    onSelectKeyerMode = { m ->
                        store.update { it.copy(keyerMode = m) }
                    },
                    onSendCharResult = { targetChar, correct ->
                        store.recordSendResult(targetChar, correct)
                        if (state.hapticsEnabled) feedbackEngine.clickHaptic(correct)
                    }
                )

                AppTab.CHART -> ChartScreen(
                    state = state,
                    isPlayingSequence = isPlayingSequence,
                    onPlaySymbol = { sym ->
                        if (sym.category == MorseCategory.PROSIGN) {
                            playRawPattern(sym.code)
                        } else {
                            playText(sym.char, state.charWpm, state.effectiveWpm)
                        }
                    },
                    onPlayText = { text -> playText(text, state.charWpm, state.effectiveWpm) },
                    onStopAudio = { stopAllAudio() }
                )
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            state = state,
            hasTorch = feedbackEngine.hasTorch,
            onDismiss = { showSettings = false },
            onUpdate = { transform -> store.update(transform) },
            onTestTone = { playText("CQ", state.charWpm, state.effectiveWpm) },
            onResetProgress = { store.resetProgress() }
        )
    }
}
