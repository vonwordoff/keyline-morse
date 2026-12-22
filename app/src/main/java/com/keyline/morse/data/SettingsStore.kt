package com.keyline.morse.data

import android.content.Context
import com.keyline.morse.core.CharStat
import com.keyline.morse.core.KeyerMode
import com.keyline.morse.core.MorseTable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppState(
    val charWpm: Int = 18,
    val effectiveWpm: Int = 12,
    val toneHz: Int = 650,
    val volume: Float = 0.85f,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val lightFlashEnabled: Boolean = true,
    val torchEnabled: Boolean = false,
    val darkTheme: Boolean = true,
    val keyerMode: KeyerMode = KeyerMode.STRAIGHT,
    val reversePaddles: Boolean = false,
    val adaptiveDecode: Boolean = true,
    val showLiveMorseInReceive: Boolean = false,
    val autoAdvanceReceive: Boolean = true,
    val kochLevel: Int = 1,
    val dailyStreak: Int = 1,
    val totalReceived: Int = 0,
    val totalSent: Int = 0,
    val receiveStats: Map<String, CharStat> = emptyMap(),
    val sendStats: Map<String, CharStat> = emptyMap()
) {
    val overallReceiveAccuracy: Float
        get() {
            val attempts = receiveStats.values.sumOf { it.attempts }
            if (attempts == 0) return 0f
            return receiveStats.values.sumOf { it.correct }.toFloat() / attempts.toFloat()
        }

    val overallSendAccuracy: Float
        get() {
            val attempts = sendStats.values.sumOf { it.attempts }
            if (attempts == 0) return 0f
            return sendStats.values.sumOf { it.correct }.toFloat() / attempts.toFloat()
        }

    val combinedStats: Map<String, CharStat>
        get() {
            val keys = receiveStats.keys + sendStats.keys
            return keys.associateWith { k ->
                val r = receiveStats[k] ?: CharStat()
                val s = sendStats[k] ?: CharStat()
                CharStat(attempts = r.attempts + s.attempts, correct = r.correct + s.correct)
            }
        }
}

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("keyline_morse_prefs", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private fun todayStamp(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun load(): AppState {
        val modeName = prefs.getString("keyerMode", KeyerMode.STRAIGHT.name) ?: KeyerMode.STRAIGHT.name
        val mode = runCatching { KeyerMode.valueOf(modeName) }.getOrDefault(KeyerMode.STRAIGHT)
        return AppState(
            charWpm = prefs.getInt("charWpm", 18).coerceIn(5, 40),
            effectiveWpm = prefs.getInt("effectiveWpm", 12).coerceIn(5, 40),
            toneHz = prefs.getInt("toneHz", 650).coerceIn(350, 1000),
            volume = prefs.getFloat("volume", 0.85f).coerceIn(0f, 1f),
            soundEnabled = prefs.getBoolean("soundEnabled", true),
            hapticsEnabled = prefs.getBoolean("hapticsEnabled", true),
            lightFlashEnabled = prefs.getBoolean("lightFlashEnabled", true),
            torchEnabled = prefs.getBoolean("torchEnabled", false),
            darkTheme = prefs.getBoolean("darkTheme", true),
            keyerMode = mode,
            reversePaddles = prefs.getBoolean("reversePaddles", false),
            adaptiveDecode = prefs.getBoolean("adaptiveDecode", true),
            showLiveMorseInReceive = prefs.getBoolean("showLiveMorseInReceive", false),
            autoAdvanceReceive = prefs.getBoolean("autoAdvanceReceive", true),
            kochLevel = prefs.getInt("kochLevel", 1).coerceIn(1, MorseTable.maxKochLevel),
            dailyStreak = prefs.getInt("dailyStreak", 1).coerceAtLeast(1),
            totalReceived = prefs.getInt("totalReceived", 0),
            totalSent = prefs.getInt("totalSent", 0),
            receiveStats = decodeStats(prefs.getString("receiveStats", "") ?: ""),
            sendStats = decodeStats(prefs.getString("sendStats", "") ?: "")
        )
    }

    fun update(transform: (AppState) -> AppState) {
        val updated = transform(_state.value).let { s ->
            s.copy(
                charWpm = s.charWpm.coerceIn(5, 40),
                effectiveWpm = s.effectiveWpm.coerceIn(5, s.charWpm.coerceIn(5, 40)),
                toneHz = s.toneHz.coerceIn(350, 1000),
                volume = s.volume.coerceIn(0f, 1f),
                kochLevel = s.kochLevel.coerceIn(1, MorseTable.maxKochLevel)
            )
        }
        _state.value = updated
        persist(updated)
    }

    fun recordReceiveResult(target: String, userAnswer: String) {
        val t = target.trim().uppercase()
        val a = userAnswer.trim().uppercase()
        update { s ->
            val mutable = s.receiveStats.toMutableMap()
            t.forEachIndexed { idx, ch ->
                val key = ch.toString()
                if (MorseTable.charToCode.containsKey(key)) {
                    val prev = mutable[key] ?: CharStat()
                    val isMatch = idx < a.length && a[idx] == ch
                    mutable[key] = CharStat(
                        attempts = prev.attempts + 1,
                        correct = prev.correct + if (isMatch) 1 else 0
                    )
                }
            }
            val nextStreak = bumpStreak(s.dailyStreak)
            s.copy(
                receiveStats = mutable,
                totalReceived = s.totalReceived + t.length,
                dailyStreak = nextStreak
            )
        }
    }

    fun recordSendResult(targetChar: String, correct: Boolean) {
        val key = targetChar.trim().uppercase()
        if (!MorseTable.charToCode.containsKey(key)) return
        update { s ->
            val mutable = s.sendStats.toMutableMap()
            val prev = mutable[key] ?: CharStat()
            mutable[key] = CharStat(
                attempts = prev.attempts + 1,
                correct = prev.correct + if (correct) 1 else 0
            )
            val nextStreak = bumpStreak(s.dailyStreak)
            s.copy(
                sendStats = mutable,
                totalSent = s.totalSent + 1,
                dailyStreak = nextStreak
            )
        }
    }

    fun resetProgress() {
        update { s ->
            s.copy(
                kochLevel = 1,
                dailyStreak = 1,
                totalReceived = 0,
                totalSent = 0,
                receiveStats = emptyMap(),
                sendStats = emptyMap()
            )
        }
        prefs.edit().remove("lastActiveDay").apply()
    }

    private fun bumpStreak(current: Int): Int {
        val today = todayStamp()
        val last = prefs.getString("lastActiveDay", null)
        if (last == today) return current
        prefs.edit().putString("lastActiveDay", today).apply()
        return if (last == null) 1 else current + 1
    }

    private fun persist(s: AppState) {
        prefs.edit()
            .putInt("charWpm", s.charWpm)
            .putInt("effectiveWpm", s.effectiveWpm)
            .putInt("toneHz", s.toneHz)
            .putFloat("volume", s.volume)
            .putBoolean("soundEnabled", s.soundEnabled)
            .putBoolean("hapticsEnabled", s.hapticsEnabled)
            .putBoolean("lightFlashEnabled", s.lightFlashEnabled)
            .putBoolean("torchEnabled", s.torchEnabled)
            .putBoolean("darkTheme", s.darkTheme)
            .putString("keyerMode", s.keyerMode.name)
            .putBoolean("reversePaddles", s.reversePaddles)
            .putBoolean("adaptiveDecode", s.adaptiveDecode)
            .putBoolean("showLiveMorseInReceive", s.showLiveMorseInReceive)
            .putBoolean("autoAdvanceReceive", s.autoAdvanceReceive)
            .putInt("kochLevel", s.kochLevel)
            .putInt("dailyStreak", s.dailyStreak)
            .putInt("totalReceived", s.totalReceived)
            .putInt("totalSent", s.totalSent)
            .putString("receiveStats", encodeStats(s.receiveStats))
            .putString("sendStats", encodeStats(s.sendStats))
            .apply()
    }

    private fun encodeStats(map: Map<String, CharStat>): String =
        map.entries.joinToString("|") { "${it.key}\u001F${it.value.correct}\u001F${it.value.attempts}" }

    private fun decodeStats(raw: String): Map<String, CharStat> {
        if (raw.isBlank()) return emptyMap()
        val out = mutableMapOf<String, CharStat>()
        raw.split("|").forEach { entry ->
            val parts = entry.split("\u001F")
            if (parts.size == 3) {
                val c = parts[1].toIntOrNull() ?: return@forEach
                val a = parts[2].toIntOrNull() ?: return@forEach
                out[parts[0]] = CharStat(attempts = a, correct = c)
            }
        }
        return out
    }
}
