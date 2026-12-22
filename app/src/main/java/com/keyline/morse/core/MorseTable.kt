package com.keyline.morse.core

enum class MorseCategory {
    LETTER,
    NUMBER,
    PUNCTUATION,
    PROSIGN,
    ABBREVIATION
}

data class MorseSymbol(
    val char: String,
    val code: String,
    val category: MorseCategory,
    val mnemonic: String = "",
    val description: String = ""
)

object MorseTable {

    val letters: List<MorseSymbol> = listOf(
        MorseSymbol("A", ".-", MorseCategory.LETTER, "a-PART"),
        MorseSymbol("B", "-...", MorseCategory.LETTER, "BOOT-le-ggers"),
        MorseSymbol("C", "-.-.", MorseCategory.LETTER, "CO-ca CO-la"),
        MorseSymbol("D", "-..", MorseCategory.LETTER, "DOG did it"),
        MorseSymbol("E", ".", MorseCategory.LETTER, "eh"),
        MorseSymbol("F", "..-.", MorseCategory.LETTER, "did-she-LIKE-it"),
        MorseSymbol("G", "--.", MorseCategory.LETTER, "GOOD GRA-vy"),
        MorseSymbol("H", "....", MorseCategory.LETTER, "hi-pi-ty-hop"),
        MorseSymbol("I", "..", MorseCategory.LETTER, "aye aye"),
        MorseSymbol("J", ".---", MorseCategory.LETTER, "in JAWS THREE JAWS"),
        MorseSymbol("K", "-.-", MorseCategory.LETTER, "KANG-a-ROO"),
        MorseSymbol("L", ".-..", MorseCategory.LETTER, "li-NO-le-um"),
        MorseSymbol("M", "--", MorseCategory.LETTER, "MOW MORE"),
        MorseSymbol("N", "-.", MorseCategory.LETTER, "NO-tice"),
        MorseSymbol("O", "---", MorseCategory.LETTER, "OH MY GOD"),
        MorseSymbol("P", ".--.", MorseCategory.LETTER, "a POO-py pad"),
        MorseSymbol("Q", "--.-", MorseCategory.LETTER, "GOD SAVE the QUEEN"),
        MorseSymbol("R", ".-.", MorseCategory.LETTER, "a-RUF-fle"),
        MorseSymbol("S", "...", MorseCategory.LETTER, "si-si-si"),
        MorseSymbol("T", "-", MorseCategory.LETTER, "TALL"),
        MorseSymbol("U", "..-", MorseCategory.LETTER, "un-der-STAND"),
        MorseSymbol("V", "...-", MorseCategory.LETTER, "da-da-da-DUM"),
        MorseSymbol("W", ".--", MorseCategory.LETTER, "a WORLD WAR"),
        MorseSymbol("X", "-..-", MorseCategory.LETTER, "X-marks the SPOT"),
        MorseSymbol("Y", "-.--", MorseCategory.LETTER, "YEL-low YO-YO"),
        MorseSymbol("Z", "--..", MorseCategory.LETTER, "ZINC ZOO-keep-er")
    )

    val numbers: List<MorseSymbol> = listOf(
        MorseSymbol("0", "-----", MorseCategory.NUMBER, "5 dahs"),
        MorseSymbol("1", ".----", MorseCategory.NUMBER, "1 dit, 4 dahs"),
        MorseSymbol("2", "..---", MorseCategory.NUMBER, "2 dits, 3 dahs"),
        MorseSymbol("3", "...--", MorseCategory.NUMBER, "3 dits, 2 dahs"),
        MorseSymbol("4", "....-", MorseCategory.NUMBER, "4 dits, 1 dah"),
        MorseSymbol("5", ".....", MorseCategory.NUMBER, "5 dits"),
        MorseSymbol("6", "-....", MorseCategory.NUMBER, "1 dah, 4 dits"),
        MorseSymbol("7", "--...", MorseCategory.NUMBER, "2 dahs, 3 dits"),
        MorseSymbol("8", "---..", MorseCategory.NUMBER, "3 dahs, 2 dits"),
        MorseSymbol("9", "----.", MorseCategory.NUMBER, "4 dahs, 1 dit")
    )

    val punctuation: List<MorseSymbol> = listOf(
        MorseSymbol(".", ".-.-.-", MorseCategory.PUNCTUATION, "AAA", "Period / Full stop"),
        MorseSymbol(",", "--..--", MorseCategory.PUNCTUATION, "MIM", "Comma"),
        MorseSymbol("?", "..--..", MorseCategory.PUNCTUATION, "IMI", "Question mark"),
        MorseSymbol("/", "-..-.", MorseCategory.PUNCTUATION, "DN", "Slash / Portable"),
        MorseSymbol("=", "-...-", MorseCategory.PUNCTUATION, "BT", "Equals / Break"),
        MorseSymbol("+", ".-.-.", MorseCategory.PUNCTUATION, "AR", "Plus / End message"),
        MorseSymbol("-", "-....-", MorseCategory.PUNCTUATION, "DU", "Hyphen / Minus"),
        MorseSymbol("'", ".----.", MorseCategory.PUNCTUATION, "WG", "Apostrophe"),
        MorseSymbol(":", "---...", MorseCategory.PUNCTUATION, "OS", "Colon"),
        MorseSymbol("@", ".--.-.", MorseCategory.PUNCTUATION, "AC", "At sign")
    )

    val prosigns: List<MorseSymbol> = listOf(
        MorseSymbol("SOS", "...---...", MorseCategory.PROSIGN, "Distress", "International distress call"),
        MorseSymbol("AR", ".-.-.", MorseCategory.PROSIGN, "End msg", "End of transmission"),
        MorseSymbol("BT", "-...-", MorseCategory.PROSIGN, "Pause", "Section separator / new line"),
        MorseSymbol("SK", "...-.-", MorseCategory.PROSIGN, "Sign off", "End of contact"),
        MorseSymbol("KN", "-.--.", MorseCategory.PROSIGN, "Over to you", "Invite specific station"),
        MorseSymbol("AS", ".-...", MorseCategory.PROSIGN, "Wait", "Stand by / wait a moment")
    )

    val abbreviations: List<MorseSymbol> = listOf(
        MorseSymbol("CQ", "-.-. --.-", MorseCategory.ABBREVIATION, "Calling all", "General call to any station"),
        MorseSymbol("DE", "-.. .", MorseCategory.ABBREVIATION, "From", "This is / station identifier"),
        MorseSymbol("QSL", "--.- ... .-..", MorseCategory.ABBREVIATION, "Confirmed", "I acknowledge / confirm receipt"),
        MorseSymbol("QTH", "--.- - ....", MorseCategory.ABBREVIATION, "Location", "What is your location?"),
        MorseSymbol("QRS", "--.- .-. ...", MorseCategory.ABBREVIATION, "Slow down", "Please send more slowly"),
        MorseSymbol("QRQ", "--.- .-. --.-", MorseCategory.ABBREVIATION, "Speed up", "Send faster"),
        MorseSymbol("QRM", "--.- .-. --", MorseCategory.ABBREVIATION, "Interference", "Man-made interference"),
        MorseSymbol("RST", ".-. ... -", MorseCategory.ABBREVIATION, "Signal report", "Readability, Strength, Tone"),
        MorseSymbol("TNX", "- -. -..-", MorseCategory.ABBREVIATION, "Thanks", "Thank you"),
        MorseSymbol("73", "--... ...--", MorseCategory.ABBREVIATION, "Best regards", "Warm regards / sign-off"),
        MorseSymbol("OM", "--- --", MorseCategory.ABBREVIATION, "Operator", "Old man / fellow operator"),
        MorseSymbol("FB", "..-. -...", MorseCategory.ABBREVIATION, "Fine business", "Great / excellent")
    )

    /**
     * Standard 40-character Koch Method order (Ludwig Koch / G4FON).
     * Introduces acoustically distinct characters first, starting with K and M.
     */
    val kochOrder: List<String> = listOf(
        "K", "M", "U", "R", "E", "S", "N", "A", "P", "T",
        "L", "W", "I", ".", "J", "Z", "=", "F", "O", "Y",
        ",", "V", "G", "5", "/", "Q", "9", "2", "H", "3",
        "8", "B", "?", "4", "7", "C", "1", "D", "6", "0",
        "X"
    )

    val allEncodable: List<MorseSymbol> = letters + numbers + punctuation

    val charToCode: Map<String, String> = allEncodable.associate { it.char to it.code }
    val codeToChar: Map<String, String> = allEncodable.associate { it.code to it.char }
    val symbolByChar: Map<String, MorseSymbol> = allEncodable.associateBy { it.char }

    val commonWords: List<String> = listOf(
        "THE", "AND", "FOR", "ARE", "BUT", "NOT", "YOU", "ALL", "CAN", "HAD",
        "HER", "WAS", "ONE", "OUR", "OUT", "DAY", "GET", "HAS", "HIM", "HIS",
        "HOW", "MAN", "NEW", "NOW", "OLD", "SEE", "TWO", "WAY", "WHO", "BOY",
        "DID", "ITS", "LET", "PUT", "SAY", "SHE", "TOO", "USE", "CODE", "KEY",
        "TONE", "WAVE", "COPY", "SEND", "HEAR", "SLOW", "FAST", "TEST", "OPEN",
        "CALL", "NAME", "BAND", "MODE", "WORD", "TIME", "GOOD", "WELL", "NEXT",
        "RADIO", "MORSE", "SIGNAL", "ALPHA", "BRAVO", "DELTA", "ECHO", "OSCAR",
        "TANGO", "INDIA", "ROMEO", "ZULU", "HOTEL", "LIMA", "MIKE", "SIERRA",
        "VICTOR", "HELLO", "WORLD", "PARIS", "CQ", "DE", "QTH", "QSL", "RST", "TNX"
    )

    val callsignPrefixes: List<String> = listOf(
        "K", "W", "N", "AA", "DL", "G", "M", "VE", "VK", "JA", "F", "I", "EA", "PA", "UK", "OH", "SM", "ZL"
    )

    fun encodeChar(ch: Char): String? = charToCode[ch.uppercaseChar().toString()]

    fun encodeText(text: String): String {
        val words = text.trim().uppercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return words.joinToString(" / ") { word ->
            word.mapNotNull { ch -> encodeChar(ch) }.joinToString(" ")
        }
    }

    fun decodePattern(pattern: String): String? = codeToChar[pattern.trim()]

    fun decodeMorseString(morse: String): String {
        val normalized = morse
            .replace('·', '.')
            .replace('•', '.')
            .replace('—', '-')
            .replace('–', '-')
            .replace('_', '-')
            .trim()
        if (normalized.isEmpty()) return ""
        return normalized.split(Regex("\\s*/\\s*"))
            .joinToString(" ") { word ->
                word.trim().split(Regex("\\s+"))
                    .filter { it.isNotEmpty() }
                    .joinToString("") { token -> codeToChar[token] ?: "□" }
            }
    }

    /** Formats ASCII dots/dashes into crisp typographic glyphs for UI display. */
    fun pretty(code: String): String = code.replace('.', '·').replace('-', '—')

    /** Returns Koch characters unlocked at a given 1-based lesson level (level 1 = K, M). */
    fun kochCharsForLevel(level: Int): List<String> {
        val count = (level + 1).coerceIn(2, kochOrder.size)
        return kochOrder.take(count)
    }

    val maxKochLevel: Int = kochOrder.size - 1 // 40 levels (2..41 symbols)
}
