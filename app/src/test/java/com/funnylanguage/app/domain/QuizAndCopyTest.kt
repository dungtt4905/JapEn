package com.funnylanguage.app.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Dữ liệu CHỈ dùng cho test. */
class QuizAndCopyTest {
    private fun ja(word: String, kana: String, vi: String, pos: String = "n", target: String = "$word{$kana}") = Word(
        "j:$word:$kana", word, kana, pos, null, vi, "en $word",
        listOf(WordExample("これは$target。", "Dịch câu $vi", target)),
    )

    private fun en(word: String, vi: String, synonyms: List<String>, pos: String = "v", target: String = word) = Word(
        "e:$word", word, null, pos, null, vi, "en $word",
        listOf(WordExample("They $target it.", "Dịch câu $vi", target)),
        synonyms = synonyms,
    )

    private val japanese = listOf(
        ja("作者", "さくしゃ", "tác giả"),
        ja("地点", "ちてん", "địa điểm"),
        ja("生存", "せいぞん", "sinh tồn"),
        ja("溶岩", "ようがん", "dung nham"),
        ja("神話", "しんわ", "thần thoại"),
        ja("書き手", "かきて", "người viết, tác giả"),
        ja("積む", "つむ", "chất", "v", "積{つ}んだ"),
    )
    private val english = listOf(
        en("comply", "tuân thủ", listOf("conform", "obey"), target = "complied"),
        en("deduct", "khấu trừ", listOf("subtract")),
        en("unveil", "công bố", listOf("reveal")),
        en("curb", "kiềm chế", listOf("restrain")),
        en("verify", "xác minh", listOf("confirm")),
        en("abide", "chịu theo", listOf("obey")),
    )

    @Test
    fun distractorsHaveSamePosAndDifferentMeaning() {
        repeat(50) { seed ->
            val question = QuizGenerator.build(japanese[0], japanese, QuestionKind.MEANING, Random(seed))!!
            assertEquals(4, question.options.toSet().size)
            assertEquals("tác giả", question.options[question.answerIndex])
            assertFalse("người viết, tác giả" in question.options)
            assertFalse("chất" in question.options)
        }
    }

    @Test
    fun noQuestionWhenNotEnoughDistractors() {
        assertNull(QuizGenerator.build(japanese.last(), japanese, QuestionKind.MEANING, Random(1)))
    }

    @Test
    fun readingQuestionNeverShowsReading() {
        val question = QuizGenerator.build(japanese[0], japanese, QuestionKind.READING, Random(1))!!
        assertEquals("作者", question.prompt)
        assertEquals("さくしゃ", question.options[question.answerIndex])
        assertTrue((question.options + question.prompt).none { '{' in it })
        assertNull(question.hint)
    }

    @Test
    fun readingDistractorsShareOkurigana() {
        val verbs = listOf(
            ja("絞る", "しぼる", "vắt", "v"), ja("祭る", "まつる", "thờ", "v"),
            ja("配る", "くばる", "phát", "v"), ja("積む", "つむ", "chất", "v"),
        )
        val question = QuizGenerator.build(verbs[0], verbs, QuestionKind.READING, Random(3))!!
        assertTrue(question.options.toString(), question.options.all { it.endsWith("る") })
        assertEquals(4, question.options.toSet().size)
    }

    @Test
    fun clozeBlanksTheTargetAndNotesDictionaryForm() {
        val question = QuizGenerator.build(english[0], english, QuestionKind.CLOZE, Random(2))!!
        assertEquals("They ${QuizGenerator.BLANK} it.", question.prompt)
        assertEquals("Dịch câu tuân thủ", question.hint)
        assertEquals(QuizGenerator.DICTIONARY_FORM_NOTE, question.note)
        assertEquals("comply", question.options[question.answerIndex])
        assertNull(QuizGenerator.build(english[1], english, QuestionKind.CLOZE, Random(2))!!.note)
    }

    @Test
    fun synonymQuestionHasExactlyOneSynonym() {
        repeat(50) { seed ->
            val question = QuizGenerator.build(english[0], english, QuestionKind.SYNONYM, Random(seed))!!
            val synonyms = english[0].synonyms
            assertEquals(1, question.options.count { it in synonyms })
            assertTrue(question.options[question.answerIndex] in synonyms)
        }
    }

    @Test
    fun areaSpecificKinds() {
        assertTrue(QuestionKind.READING in QuizGenerator.kinds(japanese[0], japanese))
        assertFalse(QuestionKind.SYNONYM in QuizGenerator.kinds(japanese[0], japanese))
        assertFalse(QuestionKind.READING in QuizGenerator.kinds(english[0], english))
        assertTrue(QuestionKind.SYNONYM in QuizGenerator.kinds(english[0], english))
    }

    @Test
    fun generatorRotatesKinds() {
        val used = mutableMapOf<QuestionKind, Int>()
        val random = Random(4)
        val kinds = (1..8).map {
            val question = QuizGenerator.generate(japanese[0], japanese, random, used)!!
            used.merge(question.kind, 1, Int::plus)
            question.kind
        }
        assertEquals(4, kinds.take(4).toSet().size)
        assertEquals(4, kinds.drop(4).toSet().size)
    }

    @Test
    fun copyTextMatchesTemplateBeforeAndAfterAnswering() {
        val question = Question(
            "j:曖昧:あいまい", QuestionKind.CLOZE, "返事{へんじ}が＿＿＿だ。",
            listOf("曖昧{あいまい}", "正確{せいかく}", "平気{へいき}", "卑怯{ひきょう}"), 2,
            hint = "Câu trả lời mơ hồ.",
        )
        val expected = """
            Hãy chọn đáp án đúng cho câu tiếng Nhật dưới đây và giải thích bằng tiếng Việt.
            Dạng câu: Điền từ vào câu
            Dịch câu, giải thích vì sao từng từ hợp hoặc không hợp, nêu cụm từ hay đi cùng.
            Nếu có hơn một đáp án đúng hoặc đề có lỗi, hãy nói rõ.

            Câu hỏi: 返事が＿＿＿だ。
            Gợi ý: Câu trả lời mơ hồ.
            1. 曖昧
            2. 正確
            3. 平気
            4. 卑怯
        """.trimIndent()
        assertEquals(expected, CopyText.build(question))
        assertEquals(
            "$expected\n\nTôi đã chọn: 2. Nếu sai, chỉ ra tôi nhầm ở đâu.",
            CopyText.build(question, selected = 1),
        )
    }

    @Test
    fun copyTextWorksForEveryKindAndNeverRevealsTheAnswer() {
        QuestionKind.entries.forEach { kind ->
            val itemId = if (kind == QuestionKind.SYNONYM || kind == QuestionKind.TOEIC_GRAMMAR) "e:x" else "j:x:x"
            val options = listOf("甲{こう}", "乙{おつ}", "丙{へい}", "丁{てい}")
            val base = Question(itemId, kind, "問{とい}い\n＿＿＿", options, 0, context = "文脈{ぶんみゃく}")
            val text = CopyText.build(base)
            val language = if (itemId.startsWith("e:")) "tiếng Anh" else "tiếng Nhật"
            assertTrue(text.startsWith("Hãy chọn đáp án đúng cho câu $language"))
            assertTrue("Dạng câu: ${kind.label}\n${kind.explainRequest}" in text)
            assertTrue("文脈\nCâu hỏi: 問い\n＿＿＿\n1. 甲\n2. 乙\n3. 丙\n4. 丁" in text)
            assertTrue(text.none { it == '{' || it == '}' })
            assertFalse("Gợi ý" in text)
            assertFalse("Tôi đã chọn" in text)
            // Đổi đáp án đúng không làm đổi nội dung sao chép.
            assertEquals(text, CopyText.build(base.copy(answerIndex = 3)))
        }
    }

    @Test
    fun generatedOptionsAreCopiedInDisplayedOrder() {
        val question = QuizGenerator.build(japanese[0], japanese, QuestionKind.WORD, Random(7))!!
        assertNotNull(question)
        val lines = CopyText.build(question).lines()
        question.options.forEachIndexed { i, option ->
            assertTrue("${i + 1}. ${Furigana.plain(option)}" in lines)
        }
    }
}
