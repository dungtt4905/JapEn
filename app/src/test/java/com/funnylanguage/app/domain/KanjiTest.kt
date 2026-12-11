package com.funnylanguage.app.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Dữ liệu CHỈ dùng cho test. */
class KanjiTest {
    private fun kanji(char: String, hanViet: String, meaning: String, mnemonic: String = "") =
        Kanji("k:N2:$char", char, hanViet, meaning, "オン", listOf(mnemonic), JlptLevel.N2)

    private val holding = kanji("握", "ÁC", "nắm", "tay (扌) và nhà (屋)")
    private val pool = listOf(
        holding,
        kanji("扱", "TRÁP", "đối xử", "tay (扌) và (及)"),
        kanji("屋", "ỐC", "nhà"),
        kanji("依", "Ỷ", "ỷ lại"),
        kanji("威", "UY", "uy lực"),
    )

    @Test
    fun partsComeFromBothKindsOfParentheses() {
        val item = kanji("鑑", "GIÁM", "giám sát", "1 (一）vị thần （臣） nằm (nằm)")
        assertEquals(setOf('一', '臣'), item.parts)
    }

    @Test
    fun searchIgnoresVietnameseMarks() {
        assertTrue(holding.matches("握"))
        assertTrue(holding.matches("ac"))
        assertTrue(holding.matches("nam"))
        assertTrue(!holding.matches("uy"))
    }

    @Test
    fun confusableCharactersAreOfferedFirst() {
        repeat(20) { seed ->
            val question = KanjiQuiz.generate(holding, pool, Random(seed))!!
            assertEquals(4, question.options.toSet().size)
            // 屋 nằm trong 握 và 扱 chung bộ 扌.
            assertTrue(question.options.any { "屋" in it || "ỐC" in it })
            assertTrue(question.options.any { "扱" in it || "TRÁP" in it })
        }
    }

    @Test
    fun charactersOutsideTheBasicPlaneDoNotCrash() {
        val scold = kanji("𠮟", "SẤT", "mắng", "miệng (口)")
        assertEquals(0, KanjiQuiz.similarity(scold, holding))
        assertEquals(4, KanjiQuiz.generate(scold, pool + scold, Random(1))!!.options.size)
    }

    @Test
    fun tooFewDistractorsGivesNoQuestion() {
        assertNull(KanjiQuiz.generate(holding, pool.take(3), Random(1)))
    }

    @Test
    fun customQuotaUsesNewWordSetting() {
        assertEquals(6, KanjiRules.quota(StudyLevel.NORMAL).newWords)
        val none = KanjiRules.quota(StudyLevel.CUSTOM, CustomAmount(newWords = 0))
        assertEquals(0, none.newWords)
        assertEquals(20, none.reviewLimit)
    }
}
