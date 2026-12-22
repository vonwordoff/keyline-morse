package com.keyline.morse.core

import kotlin.random.Random

enum class DrillMode(val label: String) {
    KOCH("Koch"),
    LETTERS("Letters"),
    NUMBERS("Numbers"),
    WORDS("Words"),
    CALLSIGNS("QSOs"),
    WEAK("Weak Spots"),
    CUSTOM("Custom")
}

enum class PromptLength(val label: String) {
    SINGLE("Single"),
    GROUP("Group"),
    WORD("Word")
}

data class CharStat(
    val attempts: Int = 0,
    val correct: Int = 0
) {
    val accuracy: Float
        get() = if (attempts == 0) 0f else correct.toFloat() / attempts.toFloat()
}

data class TrainingPrompt(
    val text: String,
    val choices: List<String>,
    val hint: String = ""
)

object TrainingEngine {

    /**
     * Picks the weakest characters the user has actually practiced (lowest accuracy first).
     */
    fun getWeakCharacters(
        stats: Map<String, CharStat>,
        limit: Int = 6,
        minAttempts: Int = 1
    ): List<Pair<String, CharStat>> {
        return stats.entries
            .filter { it.value.attempts >= minAttempts && MorseTable.symbolByChar.containsKey(it.key) }
            .sortedWith(compareBy<Map.Entry<String, CharStat>> { it.value.accuracy }.thenByDescending { it.value.attempts })
            .take(limit)
            .map { it.key to it.value }
    }

    fun generatePrompt(
        mode: DrillMode,
        length: PromptLength,
        kochLevel: Int,
        stats: Map<String, CharStat>,
        customText: String = "",
        random: Random = Random.Default
    ): TrainingPrompt {
        if (mode == DrillMode.CUSTOM) {
            val cleaned = customText.trim().uppercase().filter {
                it.isWhitespace() || MorseTable.charToCode.containsKey(it.toString())
            }.ifBlank { "CQ DE KEYLINE" }
            val tokens = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
            val target = if (length == PromptLength.SINGLE) {
                cleaned.filter { !it.isWhitespace() }.randomOrNull(random)?.toString() ?: "S"
            } else {
                tokens.randomOrNull(random) ?: "CQ"
            }
            val pool = cleaned.filter { !it.isWhitespace() }.map { it.toString() }.distinct()
                .ifEmpty { MorseTable.kochCharsForLevel(kochLevel) }
            return TrainingPrompt(
                text = target,
                choices = buildChoices(target, pool, 6, random),
                hint = "Custom drill"
            )
        }

        val pool = when (mode) {
            DrillMode.KOCH -> MorseTable.kochCharsForLevel(kochLevel)
            DrillMode.LETTERS -> MorseTable.letters.map { it.char }
            DrillMode.NUMBERS -> MorseTable.numbers.map { it.char }
            DrillMode.WEAK -> {
                val weak = getWeakCharacters(stats, limit = 6).map { it.first }
                if (weak.size >= 2) weak else MorseTable.kochCharsForLevel(kochLevel)
            }
            DrillMode.WORDS -> MorseTable.letters.map { it.char }
            DrillMode.CALLSIGNS -> MorseTable.letters.map { it.char } + MorseTable.numbers.map { it.char }
            DrillMode.CUSTOM -> MorseTable.kochCharsForLevel(kochLevel)
        }

        val text = when {
            mode == DrillMode.WORDS -> MorseTable.commonWords.random(random)
            mode == DrillMode.CALLSIGNS -> generateCallsignOrQso(random)
            length == PromptLength.SINGLE -> pickWeightedChar(pool, stats, kochLevel, mode == DrillMode.KOCH, random)
            length == PromptLength.GROUP -> {
                val size = if (pool.size <= 3) 3 else random.nextInt(3, 5)
                buildString {
                    repeat(size) {
                        append(pickWeightedChar(pool, stats, kochLevel, mode == DrillMode.KOCH, random))
                    }
                }
            }
            else -> {
                val kochWords = MorseTable.commonWords.filter { word ->
                    word.all { ch -> ch.toString() in pool }
                }
                if (mode == DrillMode.KOCH && kochWords.isNotEmpty()) {
                    kochWords.random(random)
                } else {
                    val size = random.nextInt(3, 6)
                    buildString {
                        repeat(size) {
                            append(pickWeightedChar(pool, stats, kochLevel, mode == DrillMode.KOCH, random))
                        }
                    }
                }
            }
        }

        val hint = when (mode) {
            DrillMode.KOCH -> "Level $kochLevel · New: ${MorseTable.kochCharsForLevel(kochLevel).last()}"
            DrillMode.WEAK -> "Focus on lowest accuracy"
            DrillMode.CALLSIGNS -> "Ham QSO / Callsign"
            else -> mode.label
        }

        val choices = if (text.length == 1) {
            buildChoices(text, pool, 6, random)
        } else {
            buildStringChoices(text, mode, pool, random)
        }

        return TrainingPrompt(text = text, choices = choices, hint = hint)
    }

    private fun pickWeightedChar(
        pool: List<String>,
        stats: Map<String, CharStat>,
        kochLevel: Int,
        boostNewest: Boolean,
        random: Random
    ): String {
        if (pool.isEmpty()) return "K"
        if (pool.size == 1) return pool.first()
        val newest = pool.last()
        val weights = pool.map { ch ->
            val st = stats[ch]
            val base = when {
                st == null || st.attempts == 0 -> 1.8
                else -> (1.25 - st.accuracy).coerceIn(0.35, 1.35) * 1.8
            }
            if (boostNewest && ch == newest && kochLevel >= 1) base * 1.5 else base
        }
        val total = weights.sum()
        var r = random.nextDouble() * total
        pool.forEachIndexed { idx, ch ->
            r -= weights[idx]
            if (r <= 0.0) return ch
        }
        return pool.last()
    }

    private fun buildChoices(target: String, pool: List<String>, count: Int, random: Random): List<String> {
        val result = linkedSetOf(target)
        val candidates = (pool + MorseTable.kochOrder).distinct().filter { it != target }
        // Prioritize pool members first, then similar-length Morse codes
        val targetLen = MorseTable.charToCode[target]?.length ?: 2
        val inPool = pool.filter { it != target }.shuffled(random)
        for (c in inPool) {
            if (result.size >= count) break
            result.add(c)
        }
        if (result.size < count) {
            val similar = candidates
                .filter { it !in result }
                .sortedBy { kotlin.math.abs((MorseTable.charToCode[it]?.length ?: 2) - targetLen) }
                .take(8)
                .shuffled(random)
            for (c in similar) {
                if (result.size >= count) break
                result.add(c)
            }
        }
        return result.toList().shuffled(random)
    }

    private fun buildStringChoices(target: String, mode: DrillMode, pool: List<String>, random: Random): List<String> {
        val result = linkedSetOf(target)
        var guard = 0
        while (result.size < 4 && guard < 40) {
            guard++
            val distractor = when (mode) {
                DrillMode.WORDS -> MorseTable.commonWords.random(random)
                DrillMode.CALLSIGNS -> generateCallsignOrQso(random)
                else -> buildString {
                    repeat(target.length) { append(pool.random(random)) }
                }
            }
            if (distractor != target) result.add(distractor)
        }
        return result.toList().shuffled(random)
    }

    private fun generateCallsignOrQso(random: Random): String {
        return if (random.nextFloat() < 0.3f) {
            listOf("CQ", "QSL", "QTH", "QRS", "RST", "TNX", "599", "73", "DE", "FB", "OM").random(random)
        } else {
            val prefix = MorseTable.callsignPrefixes.random(random)
            val digit = ('0'..'9').random(random)
            val suffixLen = random.nextInt(2, 4)
            val suffix = (1..suffixLen).map { ('A'..'Z').random(random) }.joinToString("")
            "$prefix$digit$suffix"
        }
    }

    /** Scores received text against target character-by-character, returning match fraction. */
    fun scoreAccuracy(target: String, answer: String): Float {
        val t = target.trim().uppercase()
        val a = answer.trim().uppercase()
        if (t.isEmpty()) return 0f
        if (t == a) return 1f
        val maxLen = maxOf(t.length, a.length)
        var matches = 0
        for (i in 0 until minOf(t.length, a.length)) {
            if (t[i] == a[i]) matches++
        }
        return matches.toFloat() / maxLen.toFloat()
    }
}
