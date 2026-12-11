package com.funnylanguage.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.content.ContentBundle
import com.funnylanguage.app.data.content.ContentParser
import com.funnylanguage.app.domain.CopyText
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.JlptLevel
import com.funnylanguage.app.domain.Kanji
import com.funnylanguage.app.domain.KanjiQuiz
import com.funnylanguage.app.domain.Question
import com.funnylanguage.app.domain.QuestionKind
import com.funnylanguage.app.domain.QuizGenerator
import com.funnylanguage.app.domain.ScrambleSource
import com.funnylanguage.app.domain.SentenceChunks
import com.funnylanguage.app.domain.SpeechLanguage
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
                w.collocations, w.synonyms, level = w.level,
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
        assertTrue("N2: ${ja.size}", ja.count { it.level == JlptLevel.N2 } >= 1700)
        assertTrue("N1: ${ja.size}", ja.count { it.level == JlptLevel.N1 } >= 2900)
        assertTrue("TOEIC: ${en.size}", en.size >= 50)
    }

    @Test
    fun everyEnglishWordHasIpa() {
        val bad = bundle().enWords.filter { it.id.startsWith("e:") }.filterNot { w -> w.ipa?.let { it.length > 2 && it.startsWith("/") && it.endsWith("/") } == true }
        assertEquals(emptyList<String>(), bad.map { it.word })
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
        assertEquals(100, bundle.patterns.count { it.level == JlptLevel.N1 })
        val copied = bundle.grammarQuestions.first { it.id.startsWith("n:n1:") }
        val n1 = Question(copied.id, QuestionKind.JA_GRAMMAR, copied.prompt, copied.options, copied.answerIndex)
        assertTrue("Dạng câu: Ngữ pháp N1" in CopyText.build(n1))
        bundle.patterns.forEach { pattern ->
            assertEquals(pattern.id, JlptLevel.ofGrammarId(pattern.id), pattern.level)
            val questions = bundle.grammarQuestions.count { it.patternId == pattern.id }
            assertEquals(pattern.id, 3, pattern.examples.size)
            if (pattern.level == JlptLevel.N2) assertEquals(pattern.id, 4, questions)
            else assertTrue(pattern.id, questions >= 2)
        }
        val questions = bundle.grammarQuestions.map {
            Question(it.id, QuestionKind.JA_GRAMMAR, it.prompt, it.options, it.answerIndex, context = it.context)
        } + bundle.toeicQuestions.map {
            val kind = when {
                it.id.startsWith("bq:") || it.id.startsWith("bb:") -> QuestionKind.BJT
                it.id.startsWith("lq:") || it.id.startsWith("lb:") -> QuestionKind.LOGI
                it.id.startsWith("zq:") || it.id.startsWith("zb:") -> QuestionKind.ZH
                else -> QuestionKind.TOEIC_GRAMMAR
            }
            Question(it.id, kind, it.prompt, it.options, it.answerIndex, context = it.context)
        }
        questions.forEach { q ->
            val text = CopyText.build(q)
            assertTrue(q.itemId, text.none { it == '{' || it == '}' })
            val explanation = bundle.grammarQuestions.firstOrNull { it.id == q.itemId }?.explanation
                ?: bundle.toeicQuestions.first { it.id == q.itemId }.explanation
            assertTrue(q.itemId, Furigana.plain(explanation) !in text)
            val language = when {
                q.itemId.startsWith("n:") || q.itemId.startsWith("bq:") || q.itemId.startsWith("bb:") -> "tiếng Nhật"
                q.itemId.startsWith("lq:") || q.itemId.startsWith("lb:") -> "logistics"
                q.itemId.startsWith("zq:") || q.itemId.startsWith("zb:") -> "tiếng Trung"
                else -> "tiếng Anh"
            }
            assertTrue(q.itemId, language in text.lineSequence().first())
        }
    }

    @Test
    fun everyKanjiHasMnemonicAndQuestion() {
        val all = bundle().kanji.map {
            Kanji(it.id, it.kanji, it.hanViet, it.meaning, it.onReading, it.mnemonics, it.level)
        }
        assertEquals(995, all.count { it.level == JlptLevel.N2 })
        assertEquals(530, all.count { it.level == JlptLevel.N1 })
        val random = Random(5)
        all.groupBy { it.level }.values.forEach { level ->
            level.forEach { kanji ->
                assertTrue(kanji.id, kanji.mnemonics.isNotEmpty() && kanji.mnemonics.none { it.isBlank() })
                val question = KanjiQuiz.generate(kanji, level, random)!!
                assertEquals(kanji.id, 4, question.options.toSet().size)
            }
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
                // Chỉ có vài tiền tố nên không đủ đáp án nhiễu cùng loại; chúng vẫn có câu cách đọc.
                if (word.pos == "tiền tố") return@forEach
                val expected = mutableListOf(QuestionKind.MEANING, QuestionKind.WORD)
                // Câu ví dụ N1 không xác định được đoạn chứa từ thì không có câu điền từ.
                if (word.level != JlptLevel.N1 || word.examples.any { it.target.isNotEmpty() }) {
                    expected += QuestionKind.CLOZE
                }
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
                    // Danh sách N1 lớn: một lượt mỗi dạng là đủ.
                    repeat(if (word.level == JlptLevel.N1) 1 else 5) {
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

    /** Trò xếp câu: ghép các cụm lại đúng nguyên câu, và đa số câu cắt được đủ cụm để chơi. */
    @Test
    fun scrambleChunksRebuildEverySentence() {
        val bundle = bundle()
        val sources = bundle.jaWords.filterNot { it.id.startsWith("z:") }.flatMap { w -> w.examples.map { ScrambleSource(w.id, it.text, it.translation, it.target, SpeechLanguage.JA) } } +
            bundle.patterns.flatMap { p -> p.examples.map { ScrambleSource(p.id, it.text, it.translation, it.target, SpeechLanguage.JA) } } +
            bundle.enWords.flatMap { w -> w.examples.map { ScrambleSource(w.id, it.text, it.translation, it.target, SpeechLanguage.EN) } }
        var playable = 0
        for (source in sources) {
            val split = SentenceChunks.split(source)
            val joiner = if (source.language == SpeechLanguage.JA) "" else " "
            assertEquals(source.text.trim(), split.chunks.joinToString(joiner) + split.tail)
            assertTrue(split.chunks.none { it.isBlank() })
            if (split.chunks.size >= SentenceChunks.MIN_CHUNKS) playable++
        }
        assertTrue("chỉ $playable/${sources.size} câu chơi được", playable > sources.size * 0.9)
    }
}
