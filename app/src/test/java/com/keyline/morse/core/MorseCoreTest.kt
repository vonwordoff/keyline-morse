package com.keyline.morse.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MorseCoreTest {

    @Test
    fun encodeAndDecodeRoundTripAllLettersAndNumbers() {
        val sample = "THE QUICK BROWN FOX JUMPS OVER 1234567890"
        val encoded = MorseTable.encodeText(sample)
        val decoded = MorseTable.decodeMorseString(encoded)
        assertEquals(sample, decoded)
    }

    @Test
    fun kochOrderStartsWithKAndMAndHasFullLevels() {
        assertEquals(listOf("K", "M"), MorseTable.kochCharsForLevel(1))
        assertEquals(listOf("K", "M", "U"), MorseTable.kochCharsForLevel(2))
        assertTrue(MorseTable.maxKochLevel >= 40)
        assertEquals(MorseTable.kochOrder.size, MorseTable.kochCharsForLevel(MorseTable.maxKochLevel).size)
    }

    @Test
    fun parisTimingAndFarnsworthSpacingAreConsistent() {
        assertEquals(60.0, MorseTiming.ditMs(20), 0.01)
        assertEquals(180.0, MorseTiming.dahMs(20), 0.01)

        val standardCharGap = MorseTiming.charGapMs(20, 20)
        val farnsworthCharGap = MorseTiming.charGapMs(20, 10)
        assertTrue("Farnsworth gap should be longer than standard", farnsworthCharGap > standardCharGap)
        assertEquals(standardCharGap, 180.0, 0.01)
        assertTrue("Word gap > char gap", MorseTiming.wordGapMs(20, 10) > farnsworthCharGap)
    }

    @Test
    fun compileTextCreatesAccurateElementSequence() {
        val events = MorseTiming.compileText("A", charWpm = 20, effectiveWpm = 20, leadingSilenceMs = 0L)
        // A = .- => tone(60), silence(60), tone(180)
        assertEquals(3, events.size)
        assertTrue(events[0].isToneOn)
        assertEquals(60L, events[0].durationMs)
        assertEquals(".", events[0].symbol)
        assertEquals(false, events[1].isToneOn)
        assertEquals(60L, events[1].durationMs)
        assertTrue(events[2].isToneOn)
        assertEquals(180L, events[2].durationMs)
        assertEquals("-", events[2].symbol)
    }

    @Test
    fun decoderDecodesSosWithFixedWpm() {
        val decoder = MorseTimingDecoder(initialWpm = 20, adaptive = false)
        val dit = 60L
        val dah = 180L
        var t = 100L
        val chars = mutableListOf<String>()

        fun key(pattern: String) {
            pattern.forEachIndexed { idx, elem ->
                val outDown = decoder.keyDown(t)
                chars.addAll(outDown.committedChars)
                t += if (elem == '.') dit else dah
                decoder.keyUp(t)
                if (idx < pattern.lastIndex) t += dit
            }
            t += dit * 3
            chars.addAll(decoder.tick(t).committedChars)
        }

        key("...") // S
        key("---") // O
        key("...") // S

        assertEquals(listOf("S", "O", "S"), chars)
    }

    @Test
    fun decoderTracksAdaptiveJitter() {
        val decoder = MorseTimingDecoder(initialWpm = 15, adaptive = true)
        var t = 0L
        // User keys slightly faster than 15 WPM (~100ms dit vs 80ms)
        decoder.keyDown(t); t += 65L; decoder.keyUp(t) // .
        t += 65L
        decoder.keyDown(t); t += 200L; decoder.keyUp(t) // -
        val result = decoder.flushNow()
        assertEquals("A", result)
        assertTrue("Adaptive WPM should shift upward", decoder.measuredWpm >= 15)
    }

    @Test
    fun iambicKeyerModeBAlternatesAndRemembersRelease() {
        val keyer = IambicKeyer(KeyerMode.IAMBIC_B)
        keyer.setDitPressed(true)
        keyer.setDahPressed(true)
        assertEquals(".", keyer.nextElement())
        assertEquals("-", keyer.nextElement())
        // Release both paddles simultaneously after squeezing
        keyer.setDitPressed(false)
        keyer.setDahPressed(false)
        // Mode B emits the remembered opposite element (.)
        assertEquals(".", keyer.nextElement())
        assertNull(keyer.nextElement())

        // Mode A stops cleanly when both paddles are released
        val modeA = IambicKeyer(KeyerMode.IAMBIC_A)
        modeA.setDitPressed(true)
        modeA.setDahPressed(true)
        assertEquals(".", modeA.nextElement())
        assertEquals("-", modeA.nextElement())
        modeA.setDitPressed(false)
        modeA.setDahPressed(false)
        assertNull(modeA.nextElement())
    }

    @Test
    fun trainingEngineRespectsKochLevelAndGeneratesValidChoices() {
        val rng = Random(42)
        val prompt = TrainingEngine.generatePrompt(
            mode = DrillMode.KOCH,
            length = PromptLength.SINGLE,
            kochLevel = 2,
            stats = emptyMap(),
            random = rng
        )
        assertTrue(prompt.text in listOf("K", "M", "U"))
        assertTrue(prompt.choices.contains(prompt.text))
        assertEquals(6, prompt.choices.distinct().size)
        assertNotNull(MorseTable.encodeText(prompt.text))
    }

    @Test
    fun scoreAccuracyComputesPartialMatch() {
        assertEquals(1f, TrainingEngine.scoreAccuracy("CQ", "cq"), 0.001f)
        assertEquals(0.5f, TrainingEngine.scoreAccuracy("AB", "AX"), 0.001f)
        assertEquals(0f, TrainingEngine.scoreAccuracy("SOS", "   "), 0.001f)
    }
}
