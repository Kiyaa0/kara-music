package com.kana.lyrics

import java.util.concurrent.ConcurrentHashMap

/**
 * Japanese Kana & Kanji to Romaji Transliteration Engine.
 * Leverages Google Translate's deep transliteration model to accurately Romanize both
 * Kanji and Kana (with Hepburn fallback for offline use).
 */
object RomajiConverter {

    private val memoryCache = ConcurrentHashMap<String, String>()

    /**
     * Converts Japanese text (including Kanji) into accurate Romaji using Google Translate.
     * Automatically falls back to offline Hepburn Kana transliteration if unavailable.
     */
    suspend fun toRomajiGoogle(text: String): String {
        if (text.isBlank()) return text
        memoryCache[text]?.let { return it }

        val googleRomaji = GoogleLyricsTranslator.getRomaji(text)
        val result = if (!googleRomaji.isNullOrBlank()) googleRomaji else toRomaji(text)
        memoryCache[text] = result
        return result
    }

    private val DIGRAPHS = mapOf(
        // Hiragana digraphs
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "じゃ" to "ja",  "じゅ" to "ju",  "じょ" to "jo",
        "ぢゃ" to "ja",  "ぢゅ" to "ju",  "ぢょ" to "jo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
        "ふぁ" to "fa",  "ふぃ" to "fi",  "ふぇ" to "fe", "ふぉ" to "fo",
        "てぃ" to "ti",  "でぃ" to "di",

        // Katakana digraphs
        "キャ" to "kya", "キュ" to "kyu", "キョ" to "kyo",
        "シャ" to "sha", "シュ" to "shu", "ショ" to "sho",
        "チャ" to "cha", "チュ" to "chu", "チョ" to "cho",
        "ニャ" to "nya", "ニュ" to "nyu", "ニョ" to "nyo",
        "ヒャ" to "hya", "ヒュ" to "hyu", "ヒョ" to "hyo",
        "ミャ" to "mya", "ミュ" to "myu", "ミョ" to "myo",
        "リャ" to "rya", "リュ" to "ryu", "リョ" to "ryo",
        "ギャ" to "gya", "ギュ" to "gyu", "ギョ" to "gyo",
        "ジャ" to "ja",  "ジュ" to "ju",  "ジョ" to "jo",
        "ビャ" to "bya", "ビュ" to "byu", "ビョ" to "byo",
        "ピャ" to "pya", "ピュ" to "pyu", "ピョ" to "pyo",
        "ファ" to "fa",  "フィ" to "fi",  "フェ" to "fe", "フォ" to "fo",
        "ティ" to "ti",  "ディ" to "di",  "デュ" to "dyu",
        "ウィ" to "wi",  "ウェ" to "we",  "ウォ" to "wo",
        "ヴァ" to "va",  "ヴィ" to "vi",  "ヴ"   to "vu", "ヴェ" to "ve", "ヴォ" to "vo",
        "シェ" to "she", "ジェ" to "je",  "チェ" to "che"
    )

    private val SINGLE_KANA = mapOf(
        // Hiragana
        "あ" to "a",  "い" to "i",  "う" to "u",  "え" to "e",  "お" to "o",
        "か" to "ka", "き" to "ki", "く" to "ku", "け" to "ke", "こ" to "ko",
        "さ" to "sa", "し" to "shi","す" to "su", "せ" to "se", "そ" to "so",
        "た" to "ta", "ち" to "chi","つ" to "tsu","て" to "te", "と" to "to",
        "な" to "na", "に" to "ni", "ぬ" to "nu", "ね" to "ne", "の" to "no",
        "は" to "ha", "ひ" to "hi", "ふ" to "fu", "へ" to "he", "ほ" to "ho",
        "ま" to "ma", "み" to "mi", "む" to "mu", "め" to "me", "も" to "mo",
        "や" to "ya", "ゆ" to "yu", "よ" to "yo",
        "ら" to "ra", "り" to "ri", "る" to "ru", "れ" to "re", "ろ" to "ro",
        "わ" to "wa", "を" to "o",  "ん" to "n",
        "が" to "ga", "ぎ" to "gi", "ぐ" to "gu", "げ" to "ge", "ご" to "go",
        "ざ" to "za", "じ" to "ji", "ず" to "zu", "ぜ" to "ze", "ぞ" to "zo",
        "だ" to "da", "ぢ" to "ji", "づ" to "zu", "で" to "de", "ど" to "do",
        "ば" to "ba", "び" to "bi", "ぶ" to "bu", "べ" to "be", "ぼ" to "bo",
        "ぱ" to "pa", "ぴ" to "pi", "ぷ" to "pu", "ぺ" to "pe", "ぽ" to "po",
        "ぁ" to "a",  "ぃ" to "i",  "ぅ" to "u",  "ぇ" to "e",  "ぉ" to "o",

        // Katakana
        "ア" to "a",  "イ" to "i",  "ウ" to "u",  "エ" to "e",  "オ" to "o",
        "カ" to "ka", "キ" to "ki", "ク" to "ku", "ケ" to "ke", "コ" to "ko",
        "サ" to "sa", "シ" to "shi","ス" to "su", "セ" to "se", "ソ" to "so",
        "タ" to "ta", "チ" to "chi","ツ" to "tsu","テ" to "te", "ト" to "to",
        "ナ" to "na", "ニ" to "ni", "ヌ" to "nu", "ネ" to "ne", "ノ" to "no",
        "ハ" to "ha", "ヒ" to "hi", "フ" to "fu", "ヘ" to "he", "ホ" to "ho",
        "マ" to "ma", "ミ" to "mi", "ム" to "mu", "メ" to "me", "モ" to "mo",
        "ヤ" to "ya", "ユ" to "yu", "ヨ" to "yo",
        "ラ" to "ra", "リ" to "ri", "ル" to "ru", "レ" to "re", "ロ" to "ro",
        "ワ" to "wa", "ヲ" to "o",  "ン" to "n",
        "ガ" to "ga", "ギ" to "gi", "グ" to "gu", "ゲ" to "ge", "ゴ" to "go",
        "ザ" to "za", "ジ" to "ji", "ズ" to "zu", "ゼ" to "ze", "ゾ" to "zo",
        "ダ" to "da", "ヂ" to "ji", "ヅ" to "zu", "デ" to "de", "ド" to "do",
        "バ" to "ba", "ビ" to "bi", "ブ" to "bu", "ベ" to "be", "ボ" to "bo",
        "パ" to "pa", "ピ" to "pi", "プ" to "pu", "ペ" to "pe", "ポ" to "po",
        "ァ" to "a",  "ィ" to "i",  "ゥ" to "u",  "ェ" to "e",  "ォ" to "o"
    )

    /**
     * Checks if the given string contains any Japanese Kana or Kanji characters.
     */
    fun hasJapanese(text: String): Boolean {
        for (ch in text) {
            val code = ch.code
            if (code in 0x3040..0x309F || // Hiragana
                code in 0x30A0..0x30FF || // Katakana
                code in 0x4E00..0x9FAF    // CJK Unified Ideographs (Kanji)
            ) {
                return true
            }
        }
        return false
    }

    /**
     * Transliterates Japanese Kana into Latin Romaji.
     * Non-Kana characters (English, digits, Kanji, spaces, punctuation) are preserved.
     */
    fun toRomaji(text: String): String {
        if (text.isBlank()) return text

        val sb = StringBuilder()
        var i = 0
        val len = text.length
        var sokuonPending = false
        var lastVowel = 'a'

        while (i < len) {
            // Check 2-character compound digraphs first
            if (i + 1 < len) {
                val pair = text.substring(i, i + 2)
                val digraphRomaji = DIGRAPHS[pair]
                if (digraphRomaji != null) {
                    if (sokuonPending) {
                        val firstChar = digraphRomaji.first()
                        sb.append(if (firstChar == 'c') 't' else firstChar)
                        sokuonPending = false
                    }
                    sb.append(digraphRomaji)
                    lastVowel = digraphRomaji.last()
                    i += 2
                    continue
                }
            }

            val singleChar = text[i].toString()

            // Sokuon check (little tsu: っ or ッ)
            if (singleChar == "っ" || singleChar == "ッ") {
                sokuonPending = true
                i++
                continue
            }

            // Chōonpu (prolonged sound mark: ー)
            if (singleChar == "ー") {
                sb.append(lastVowel)
                i++
                continue
            }

            val singleRomaji = SINGLE_KANA[singleChar]
            if (singleRomaji != null) {
                if (sokuonPending) {
                    val firstChar = singleRomaji.first()
                    sb.append(if (firstChar == 'c') 't' else firstChar)
                    sokuonPending = false
                }
                sb.append(singleRomaji)
                lastVowel = singleRomaji.last()
            } else {
                if (sokuonPending) {
                    sb.append("t")
                    sokuonPending = false
                }
                sb.append(singleChar)
            }
            i++
        }

        if (sokuonPending) {
            sb.append("t")
        }

        return sb.toString()
    }
}
