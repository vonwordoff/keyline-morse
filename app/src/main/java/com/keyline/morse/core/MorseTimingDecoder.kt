package com.keyline.morse.core

import kotlin.math.roundToInt

data class DecoderOutput(
    val newElements: List<String> = emptyList(),
    val committedChars: List<String> = emptyList(),
    val wordSpaceAdded: Boolean = false
)

/**
 * Pure, unit-testable CW keying decoder.
 * Turns key-down / key-up timestamps (ms) into dits, dahs, decoded characters,
 * and word spaces, with optional adaptive dit-length tracking for human keying.
 */
class MorseTimingDecoder(
    initialWpm: Int = 15,
    var adaptive: Boolean = true
) {
    var targetWpm: Int = initialWpm.coerceIn(5, 45)
        set(value) {
            field = value.coerceIn(5, 45)
            estimatedDitMs = MorseTiming.ditMs(field)
        }

    var estimatedDitMs: Double = MorseTiming.ditMs(initialWpm)
        private set

    var isKeyDown: Boolean = false
        private set

    private var lastDownMs: Long = 0L
    private var lastUpMs: Long = 0L
    private val currentPattern = StringBuilder()
    private var hasCommittedAnyInWord: Boolean = false
    private var wordSpaceEmittedForGap: Boolean = false

    val partialPattern: String
        get() = currentPattern.toString()

    val measuredWpm: Int
        get() = (1200.0 / estimatedDitMs.coerceIn(26.0, 260.0)).roundToInt().coerceIn(5, 45)

    fun reset() {
        isKeyDown = false
        lastDownMs = 0L
        lastUpMs = 0L
        currentPattern.clear()
        hasCommittedAnyInWord = false
        wordSpaceEmittedForGap = false
        estimatedDitMs = MorseTiming.ditMs(targetWpm)
    }

    /** Call when the telegraph key is pressed down at timestamp [nowMs]. */
    fun keyDown(nowMs: Long): DecoderOutput {
        if (isKeyDown) return DecoderOutput()
        val committed = mutableListOf<String>()
        var addedSpace = false

        if (lastUpMs > 0L) {
            val gapMs = (nowMs - lastUpMs).coerceAtLeast(0L).toDouble()
            val dit = activeDitMs()
            if (currentPattern.isNotEmpty() && gapMs >= dit * 2.2) {
                committed.add(flushPattern())
            }
            if (hasCommittedAnyInWord && !wordSpaceEmittedForGap && gapMs >= dit * 5.8) {
                addedSpace = true
                hasCommittedAnyInWord = false
                wordSpaceEmittedForGap = true
            }
        }

        isKeyDown = true
        lastDownMs = nowMs
        return DecoderOutput(committedChars = committed, wordSpaceAdded = addedSpace)
    }

    /** Call when the telegraph key is released at timestamp [nowMs]. */
    fun keyUp(nowMs: Long): DecoderOutput {
        if (!isKeyDown) return DecoderOutput()
        isKeyDown = false
        val durationMs = (nowMs - lastDownMs).coerceAtLeast(10L).toDouble()
        lastUpMs = nowMs

        val threshold = activeDitMs() * 2.05
        val symbol = if (durationMs < threshold) "." else "-"
        currentPattern.append(symbol)
        wordSpaceEmittedForGap = false

        if (adaptive) {
            val impliedDit = if (symbol == ".") durationMs else durationMs / 3.0
            // Clamp outliers so an accidental long hold doesn't corrupt speed tracking
            val clamped = impliedDit.coerceIn(30.0, 260.0)
            if (clamped in (estimatedDitMs * 0.45)..(estimatedDitMs * 2.1)) {
                estimatedDitMs = estimatedDitMs * 0.72 + clamped * 0.28
            }
        }

        return DecoderOutput(newElements = listOf(symbol))
    }

    /**
     * Call periodically (e.g. every 30-50 ms) while idle to flush characters
     * and word spaces automatically after natural CW pauses.
     */
    fun tick(nowMs: Long, emitWordSpace: Boolean = true): DecoderOutput {
        if (isKeyDown || lastUpMs <= 0L) return DecoderOutput()
        val gapMs = (nowMs - lastUpMs).coerceAtLeast(0L).toDouble()
        val dit = activeDitMs()
        val committed = mutableListOf<String>()
        var addedSpace = false

        if (currentPattern.isNotEmpty() && gapMs >= dit * 2.45) {
            committed.add(flushPattern())
        }
        if (emitWordSpace && currentPattern.isEmpty() && hasCommittedAnyInWord && !wordSpaceEmittedForGap && gapMs >= dit * 6.2) {
            addedSpace = true
            hasCommittedAnyInWord = false
            wordSpaceEmittedForGap = true
        }

        return DecoderOutput(committedChars = committed, wordSpaceAdded = addedSpace)
    }

    /** Immediately commits any pending partial pattern and returns the decoded character (or null). */
    fun flushNow(): String? {
        if (currentPattern.isEmpty()) return null
        return flushPattern()
    }

    /** Records an exact pre-classified element (used by iambic paddles & tap buttons). */
    fun pushExactElement(symbol: String, nowMs: Long): DecoderOutput {
        val clean = if (symbol == "." || symbol == "·") "." else "-"
        currentPattern.append(clean)
        lastUpMs = nowMs
        wordSpaceEmittedForGap = false
        return DecoderOutput(newElements = listOf(clean))
    }

    private fun flushPattern(): String {
        val pattern = currentPattern.toString()
        currentPattern.clear()
        val decoded = MorseTable.decodePattern(pattern) ?: "?"
        hasCommittedAnyInWord = true
        return decoded
    }

    private fun activeDitMs(): Double =
        if (adaptive) estimatedDitMs else MorseTiming.ditMs(targetWpm)
}
