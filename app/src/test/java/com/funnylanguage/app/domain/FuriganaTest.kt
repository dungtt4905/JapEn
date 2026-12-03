package com.funnylanguage.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FuriganaTest {
    private fun units(text: String) =
        Furigana.units(Furigana.parse(text)).map { unit -> unit.joinToString("") { it.base } }

    @Test
    fun parsesAnnotatedRuns() {
        assertEquals(
            listOf(RubySegment("部屋", "へや"), RubySegment("の"), RubySegment("電気", "でんき")),
            Furigana.parse("部屋{へや}の電気{でんき}"),
        )
    }

    @Test
    fun plainRemovesReadingsAndBraces() {
        assertEquals("部屋の電気", Furigana.plain("部屋{へや}の電気{でんき}"))
        assertEquals("abc", Furigana.plain("a{b}c"))
    }

    @Test
    fun spokenUsesReadings() {
        assertEquals("へやの電気", Furigana.spoken("部屋{へや}の電気"))
        assertEquals("Hello", Furigana.spoken("Hello"))
    }

    @Test
    fun annotateSplitsOkurigana() {
        assertEquals("引{ひ}っ掛{か}かる", Furigana.annotate("引っ掛かる", "ひっかかる"))
        assertEquals("作者{さくしゃ}", Furigana.annotate("作者", "さくしゃ"))
        assertEquals("お手伝{てつだ}いさん", Furigana.annotate("お手伝いさん", "おてつだいさん"))
        assertEquals("若々{わかわか}しい", Furigana.annotate("若々しい", "わかわかしい"))
        assertEquals("モーター", Furigana.annotate("モーター", "モーター"))
    }

    @Test
    fun unitsNeverStartALineWithPunctuationOrEndWithOpeningBracket() {
        assertEquals(listOf("部屋", "の", "「あ」", "。"), units("部屋{へや}の「あ」").plus("。"))
        assertEquals(listOf("本。", "（二）"), units("本{ほん}。（二{に}）"))
    }

    @Test
    fun latinWordsAndNumbersStayTogether() {
        assertEquals(listOf("2026", "年", "の", "N2"), units("2026年{ねん}のN2"))
    }

    @Test
    fun vietnameseWordsAreNotSplit() {
        assertEquals(listOf("Đứng", " ", "trước", " ", "際。"), units("Đứng trước 際{さい}。"))
    }

    @Test
    fun unitsKeepAllText() {
        val text = "彼{かれ}は「早口{はやくち}」だ。ずっと、そうだ！"
        assertEquals(Furigana.plain(text), units(text).joinToString(""))
    }
}
