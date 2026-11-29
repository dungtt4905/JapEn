package com.funnylanguage.app.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyWordTest {
    private val word = Word(
        id = "j:test", headword = "環境", kana = "かんきょう", pos = "n", hanViet = "HOÀN CẢNH",
        meaningVi = "môi trường", meaningEn = "environment",
        examples = listOf(WordExample("環境{かんきょう}を守{まも}る。", "Bảo vệ môi trường.", "環境{かんきょう}")),
    )

    @Test
    fun hiddenCardSendsOnlyTheWord() {
        val text = CopyText.word(word, revealed = false)
        assertTrue("環境" in text)
        assertFalse("かんきょう" in text)
        assertFalse("môi trường" in text)
    }

    @Test
    fun flippedCardSendsReadingMeaningAndPlainExample() {
        val text = CopyText.word(word, revealed = true)
        assertTrue("かんきょう" in text)
        assertTrue("môi trường (environment)" in text)
        assertTrue("環境を守る。" in text)
    }
}
