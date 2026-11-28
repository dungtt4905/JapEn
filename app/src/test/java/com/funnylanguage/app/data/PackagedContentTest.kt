package com.funnylanguage.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.content.ContentBundle
import com.funnylanguage.app.data.content.ContentParser
import com.funnylanguage.app.domain.CopyText
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.Question
import com.funnylanguage.app.domain.QuestionKind
import com.funnylanguage.app.domain.QuizGenerator
import com.funnylanguage.app.domain.Word
import com.funnylanguage.app.domain.WordExample
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Kiểm tra trên mọi từ thật trong app: furigana, câu hỏi và nội dung sao chép. */
@RunWith(RobolectricTestRunner::class)
class PackagedContentTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun bundle(): ContentBundle {
        val parser = ContentParser { path ->
            context.assets.open("content/$path").bufferedReader().use { it.readText() }
        }
        return parser.parse(parser.manifest())
    }

    private fun words(): List<List<Word>> {
        val bundle = bundle()
        val ja = bundle.jaWords.map { w ->
            Word(
                w.id, w.word, w.kana, w.pos, w.hanViet, w.meaningVi, w.meaningEn,
                w.examples.map { WordExample(it.text, it.translation, it.target) },
            )
        }
        val en = bundle.enWords.map { w ->
            Word(
                w.id, w.word, null, w.pos, null, w.meaningVi, w.meaningEn,
                w.examples.map { WordExample(it.text, it.translation, it.target) },
                w.collocations, w.synonyms, w.wordFamily,
            )
        }
        return listOf(ja, en)
    }

    @Test
    fun pilotSizes() {
        val (ja, en) = words()
        assertTrue("N2: ${ja.size}", ja.size >= 200)
        assertTrue("TOEIC: ${en.size}", en.size >= 50)
    }

    @Test
    fun idsAreStableKeysWithoutMarkup() {
        val bundle = bundle()
        val ids = bundle.jaWords.map { it.id } + bundle.enWords.map { it.id } + bundle.patterns.map { it.id } +
            bundle.grammarQuestions.map { it.id } + bundle.toeicTopics.map { it.id } +
            bundle.toeicQuestions.map { it.id }
        assertEquals(emptyList<String>(), ids.filter { id -> id.any { it == '{' || it == '}' || it.isWhitespace() } })
    }

    @Test
    fun grammarPilotIsCompleteAndCopyable() {
        val bundle = bundle()
        assertTrue(bundle.patterns.size >= 10)
        assertTrue(bundle.toeicQuestions.size >= 40)
        bundle.patterns.forEach { pattern ->
            assertEquals(pattern.id, 3, pattern.examples.size)
            assertEquals(pattern.id, 4, bundle.grammarQuestions.count { it.patternId == pattern.id })
        }
        val questions = bundle.grammarQuestions.map {
            Question(it.id, QuestionKind.N2_GRAMMAR, it.prompt, it.options, it.answerIndex, context = it.context)
        } + bundle.toeicQuestions.map {
            Question(it.id, QuestionKind.TOEIC_GRAMMAR, it.prompt, it.options, it.answerIndex, context = it.context)
        }
        questions.forEach { q ->
            val text = CopyText.build(q)
            assertTrue(q.itemId, text.none { it == '{' || it == '}' })
            val explanation = bundle.grammarQuestions.firstOrNull { it.id == q.itemId }?.explanation
                ?: bundle.toeicQuestions.first { it.id == q.itemId }.explanation
            assertTrue(q.itemId, Furigana.plain(explanation) !in text)
            val language = if (q.itemId.startsWith("n:")) "tiếng Nhật" else "tiếng Anh"
            assertTrue(q.itemId, language in text.lineSequence().first())
        }
    }

    @Test
    fun headwordFuriganaIsAlignedWithKana() {
        words()[0].forEach { word ->
            assertEquals(word.id, word.headword, Furigana.plain(word.ruby))
            val spoken = Furigana.parse(word.ruby).joinToString("") { it.reading ?: it.base }
            assertEquals(word.id, word.kana, spoken)
        }
    }

    @Test
    fun everyWordSupportsEveryApplicableQuestionKind() {
        words().forEach { area ->
            area.forEach { word ->
                val expected = mutableListOf(QuestionKind.MEANING, QuestionKind.WORD, QuestionKind.CLOZE)
                if (word.kana != null && Furigana.hasKanji(word.headword)) expected += QuestionKind.READING
                if (word.kana == null) expected += QuestionKind.SYNONYM
                assertEquals(word.id, expected, QuizGenerator.kinds(word, area))
            }
        }
    }

    @Test
    fun generatedQuestionsAreWellFormed() {
        val random = Random(11)
        words().forEach { area ->
            area.forEach { word ->
                QuizGenerator.kinds(word, area).forEach { kind ->
                    repeat(5) {
                        val q = QuizGenerator.build(word, area, kind, random)!!
                        assertEquals(word.id, 4, q.options.map(Furigana::plain).toSet().size)
                        assertTrue(word.id, q.answerIndex in 0..3)
                        val text = CopyText.build(q, selected = 0)
                        assertTrue(word.id, text.none { it == '{' || it == '}' })
                        if (kind == QuestionKind.CLOZE) {
                            assertTrue(word.id, QuizGenerator.BLANK in q.prompt)
                        }
                        if (kind == QuestionKind.READING) {
                            assertTrue(word.id, (q.options + q.prompt).none { '{' in it })
                            // Đáp án đúng không được xuất hiện trong phần đề.
                            assertTrue(word.id, word.kana!! !in q.prompt || !Furigana.hasKanji(q.prompt))
                        }
                    }
                }
            }
        }
    }
}
