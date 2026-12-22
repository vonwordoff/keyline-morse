package com.keyline.morse.core

import kotlin.math.roundToLong

/**
 * Single timed element in a CW transmission.
 * @param symbol Display hint: ".", "-", or " " for silence gap.
 */
data class MorseEvent(
    val isToneOn: Boolean,
    val durationMs: Long,
    val symbol: String,
    val charIndex: Int = -1
)

/**
 * Standard PARIS & ARRL Farnsworth Morse timing calculations.
 *
 * One word "PARIS" = 50 dit units.
 * At character speed c (WPM): dit = 1200 / c ms.
 * With Farnsworth effective speed f < c (WPM):
 *   t_a = (60 / f - 37.2 / c) / 19   (seconds per stretched spacing unit)
 *   inter-character gap = 3 * t_a
 *   inter-word gap      = 7 * t_a
 */
object MorseTiming {

    fun ditMs(charWpm: Int): Double {
        val c = charWpm.coerceIn(5, 50).toDouble()
        return 1200.0 / c
    }

    fun dahMs(charWpm: Int): Double = ditMs(charWpm) * 3.0

    fun farnsworthUnitMs(charWpm: Int, effectiveWpm: Int): Double {
        val c = charWpm.coerceIn(5, 50).toDouble()
        val f = effectiveWpm.coerceIn(5, 50).toDouble().coerceAtMost(c)
        if (f >= c) return ditMs(charWpm)
        val taSeconds = (60.0 / f - 37.2 / c) / 19.0
        return (taSeconds * 1000.0).coerceAtLeast(ditMs(charWpm))
    }

    fun charGapMs(charWpm: Int, effectiveWpm: Int): Double =
        farnsworthUnitMs(charWpm, effectiveWpm) * 3.0

    fun wordGapMs(charWpm: Int, effectiveWpm: Int): Double =
        farnsworthUnitMs(charWpm, effectiveWpm) * 7.0

    /**
     * Compiles arbitrary text into a sample/millisecond-accurate list of CW events.
     * Each event tracks the originating character index for live highlighting.
     */
    fun compileText(
        text: String,
        charWpm: Int,
        effectiveWpm: Int = charWpm,
        leadingSilenceMs: Long = 80L
    ): List<MorseEvent> {
        val dit = ditMs(charWpm)
        val dah = dahMs(charWpm)
        val cGap = charGapMs(charWpm, effectiveWpm)
        val wGap = wordGapMs(charWpm, effectiveWpm)

        val events = mutableListOf<MorseEvent>()
        if (leadingSilenceMs > 0) {
            events.add(MorseEvent(false, leadingSilenceMs, " ", -1))
        }

        val upper = text.uppercase()
        var i = 0
        var lastWasChar = false
        while (i < upper.length) {
            val ch = upper[i]
            if (ch.isWhitespace()) {
                if (lastWasChar && i < upper.lastIndex) {
                    events.add(MorseEvent(false, wGap.roundToLong(), " / ", i))
                    lastWasChar = false
                }
                i++
                continue
            }
            val code = MorseTable.encodeChar(ch)
            if (code == null) {
                i++
                continue
            }
            if (lastWasChar) {
                events.add(MorseEvent(false, cGap.roundToLong(), " ", i))
            }
            code.forEachIndexed { elemIdx, elem ->
                val dur = if (elem == '.') dit else dah
                events.add(MorseEvent(true, dur.roundToLong(), elem.toString(), i))
                if (elemIdx < code.lastIndex) {
                    events.add(MorseEvent(false, dit.roundToLong(), "", i))
                }
            }
            lastWasChar = true
            i++
        }
        return events
    }

    /** Compiles a raw Morse pattern such as ".-." directly for prosigns or quick previews. */
    fun compileRawPattern(pattern: String, charWpm: Int): List<MorseEvent> {
        val dit = ditMs(charWpm)
        val dah = dahMs(charWpm)
        val events = mutableListOf<MorseEvent>()
        val clean = pattern.trim()
        clean.forEachIndexed { idx, ch ->
            when (ch) {
                '.', '·' -> {
                    events.add(MorseEvent(true, dit.roundToLong(), ".", 0))
                    if (idx < clean.lastIndex && (clean[idx + 1] == '.' || clean[idx + 1] == '-')) {
                        events.add(MorseEvent(false, dit.roundToLong(), "", 0))
                    }
                }
                '-', '—' -> {
                    events.add(MorseEvent(true, dah.roundToLong(), "-", 0))
                    if (idx < clean.lastIndex && (clean[idx + 1] == '.' || clean[idx + 1] == '-')) {
                        events.add(MorseEvent(false, dit.roundToLong(), "", 0))
                    }
                }
                ' ' -> events.add(MorseEvent(false, (dit * 3).roundToLong(), " ", 0))
                '/' -> events.add(MorseEvent(false, (dit * 7).roundToLong(), " / ", 0))
            }
        }
        return events
    }

    fun totalDurationMs(events: List<MorseEvent>): Long = events.sumOf { it.durationMs }
}
