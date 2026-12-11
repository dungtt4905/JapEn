package com.funnylanguage.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.content.ContentParser
import com.funnylanguage.app.data.content.GrammarGuide
import com.funnylanguage.app.data.content.GuideBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Sổ tay ngữ pháp đọc được và khớp với ngân hàng câu TOEIC. */
@RunWith(RobolectricTestRunner::class)
class GrammarGuideTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun read(path: String) = context.assets.open("content/$path").bufferedReader().use { it.readText() }

    private val guide = GrammarGuide.read(::read)
    private val bundle = ContentParser(::read).let { it.parse(it.manifest()) }

    @Test
    fun groupsPointAtRealTopics() {
        val topics = bundle.toeicTopics.map { it.id }.filter { it.startsWith("g:") }.toSet()
        guide.groups.forEach { assertTrue(it.topicId, it.topicId in topics) }
        assertEquals("Mọi chủ điểm TOEIC đều có bài", topics, guide.groups.map { it.topicId }.toSet())
        val tenses = guide.group("g:topic:verb-tense")
        assertNotNull(tenses)
        assertEquals("12 thì tách riêng", 12, tenses!!.lessons.size)
    }

    @Test
    fun businessGuidePointsAtBjtTopics() {
        val bjt = GrammarGuide.read(::read, GrammarGuide.BJT_PATHS)
        val topics = bundle.toeicTopics.map { it.id }.filter { it.startsWith("bt:") }.toSet()
        assertTrue(bjt.groups.isNotEmpty())
        bjt.groups.forEach { g ->
            assertTrue(g.topicId, g.topicId in topics)
            assertTrue(g.topicId, g.lessons.isNotEmpty())
        }
        assertEquals("Mọi chủ điểm BJT đều có bài", topics, bjt.groups.map { it.topicId }.toSet())
        assertNotNull(bjt.lessonFor("bt:topic:sonkeigo", "bq:sonkeigo-01"))
        // Câu luyện nào cũng gắn với một bài cùng chủ điểm, nên đọc đủ bài thì mở đủ câu.
        val questions = bundle.toeicQuestions.associateBy { it.id }
        val mapped = bjt.mappedQuestions()
        questions.values.filter { it.topicId.startsWith("bt:") }.forEach { q ->
            assertEquals(q.id, q.topicId, bjt.lesson(mapped.getValue(q.id))!!.topicId)
        }
        // Bài nào cũng có quiz cuối bài và có từ vựng; mỗi từ BJT thuộc đúng một bài.
        bjt.order.forEach { lesson ->
            val quiz = bjt.quizFor(lesson)
            assertTrue(lesson, quiz.size >= 2)
            quiz.forEach { assertTrue(it, it.startsWith("bb:") && it in questions) }
            assertTrue(lesson, bjt.lesson(lesson)!!.words.isNotEmpty())
        }
        val assigned = bjt.order.flatMap { bjt.lesson(it)!!.words }
        assertEquals("Từ nằm ở hai bài", assigned.size, assigned.toSet().size)
        assertEquals(bundle.jaWords.map { it.id }.filter { it.startsWith("b:") }.toSet(), assigned.toSet())
    }

    @Test
    fun logisticsGuidePointsAtLogiTopics() {
        val logi = GrammarGuide.read(::read, GrammarGuide.LOGI_PATHS)
        val topics = bundle.toeicTopics.map { it.id }.filter { it.startsWith("lt:") }.toSet()
        assertEquals("Mọi chủ điểm Logistics đều có bài", topics, logi.groups.map { it.topicId }.toSet())
        logi.groups.forEach { assertTrue(it.topicId, it.lessons.isNotEmpty()) }
        assertNotNull(logi.lessonFor("lt:topic:incoterms", "lq:incoterms-01"))
        // Bài nào cũng có quiz cuối bài, câu quiz có thật và mở đúng bài của nó.
        val questions = bundle.toeicQuestions.associateBy { it.id }
        logi.order.forEach { lesson ->
            val quiz = logi.quizFor(lesson)
            assertTrue(lesson, quiz.size >= 2)
            quiz.forEach { id ->
                assertTrue(id, id in questions)
                assertEquals(id, lesson, logi.lessonFor(questions.getValue(id).topicId, id)?.id)
            }
        }
    }

    @Test
    fun everyQuestionOfSplitTopicsOpensItsOwnLesson() {
        // Chủ điểm chỉ có một bài thì không cần gắn từng câu.
        val covered = guide.groups.filter { it.lessons.size > 1 }.map { it.topicId }.toSet()
        val questions = bundle.toeicQuestions.filter { it.topicId in covered }
        val mapped = guide.mappedQuestions()
        questions.forEach { q ->
            val lessonId = mapped[q.id]
            assertNotNull("Câu ${q.id} chưa gắn bài", lessonId)
            assertEquals(q.id, q.topicId, guide.lesson(lessonId!!)!!.topicId)
            assertEquals(lessonId, guide.lessonFor(q.topicId, q.id)!!.id)
        }
        val ids = bundle.toeicQuestions.map { it.id }.toSet()
        mapped.keys.forEach { assertTrue("Không có câu $it", it in ids) }
    }

    @Test
    fun blocksAreWellFormed() {
        guide.groups.flatMap { it.lessons }.map { guide.lesson(it)!! }.forEach { lesson ->
            assertTrue(lesson.id, lesson.summary.isNotBlank() && lesson.blocks.isNotEmpty())
            assertTrue("${lesson.id} thiếu ví dụ", lesson.blocks.any { it is GuideBlock.Examples })
            lesson.blocks.forEach { block ->
                when (block) {
                    is GuideBlock.Examples -> block.items.forEach {
                        assertTrue("${lesson.id}: ${it.target}", it.target in it.text)
                    }
                    is GuideBlock.Timeline -> {
                        val points = block.events.flatMap { listOf(it.from, it.to) } + block.marks.map { it.at }
                        points.forEach { assertTrue(lesson.id, it in -1f..1f) }
                        block.events.forEach { assertTrue(lesson.id, it.from <= it.to && it.lane in 0..1) }
                    }
                    is GuideBlock.Bars -> block.items.forEach { assertTrue(lesson.id, it.value in 0f..1f) }
                    is GuideBlock.Transform -> block.links.forEach {
                        assertEquals(2, it.size)
                        assertTrue(lesson.id, it[0] in block.from.indices && it[1] in block.to.indices)
                    }
                    else -> Unit
                }
            }
        }
    }

    @Test
    fun singleLessonTopicOpensItsLesson() {
        val group = guide.groups.first { it.lessons.size == 1 }
        assertEquals(group.lessons.single(), guide.lessonFor(group.topicId, "g:bat-ky")!!.id)
        assertEquals(null, guide.lessonFor("g:topic:khong-co"))
    }
}
