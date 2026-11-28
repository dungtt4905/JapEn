package com.funnylanguage.app.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrammarSessionTest {
    private val questions = (1..20).associate { p -> "n:$p" to (1..4).map { "n:$p#$it" } }

    private fun plan(
        new: List<String> = emptyList(),
        due: List<String> = emptyList(),
        learned: List<String> = emptyList(),
        counts: Map<String, Int> = emptyMap(),
        seed: Int = 1,
    ) = GrammarPlans.n2(new, due, learned, questions, counts, Random(seed))

    @Test
    fun newPatternsGetTwoQuestionsAndTheFirstDecidesTheLevel() {
        repeat(40) { seed ->
            val plan = plan(new = listOf("n:1", "n:2"), due = listOf("n:3"), seed = seed)
            assertEquals(listOf("n:1", "n:2"), plan.lessons)
            assertEquals(5, plan.tasks.size)
            listOf("n:1", "n:2").forEach { id ->
                val own = plan.tasks.filter { it.itemId == id }
                assertEquals(listOf(AnswerContext.SCHEDULED, AnswerContext.PRACTICE), own.map { it.context })
                assertEquals(listOf("$id#1", "$id#2"), own.map { it.questionId })
            }
        }
    }

    @Test
    fun duePatternsRotateThroughTheirQuestions() {
        (0..7).forEach { answered ->
            val task = plan(due = listOf("n:3"), counts = mapOf("n:3" to answered)).tasks.single()
            assertEquals("n:3#${answered % 4 + 1}", task.questionId)
            assertEquals(AnswerContext.SCHEDULED, task.context)
        }
    }

    @Test
    fun practiceFiveRandomPatternsOnlyWhenNothingNewOrDue() {
        val learned = (1..9).map { "n:$it" }
        val practice = plan(learned = learned)
        assertEquals(GrammarPlans.N2_PRACTICE, practice.tasks.size)
        assertEquals(5, practice.tasks.map { it.itemId }.toSet().size)
        assertTrue(practice.tasks.all { it.context == AnswerContext.PRACTICE })
        assertEquals(1, plan(due = listOf("n:1"), learned = learned).tasks.size)
    }

    @Test
    fun retryUsesAQuestionNotYetAskedInTheSession() {
        val ids = questions.getValue("n:1")
        assertEquals("n:1#3", retryQuestionId(ids, "n:1#1", setOf("n:1#1", "n:1#2")))
        assertEquals("n:1#2", retryQuestionId(ids, "n:1#1", setOf("n:1#1")))
        assertEquals("n:1#1", retryQuestionId(ids, "n:1#4", ids.toSet()))
    }

    @Test
    fun toeicTakesDueQuestionsFirst() {
        val plan = GrammarPlans.toeic(3, listOf("g:d1", "g:d2"), listOf("g:n1", "g:n2"))
        assertEquals(listOf("g:d1", "g:d2", "g:n1"), plan.tasks.map { it.itemId })
        assertEquals(2, GrammarPlans.toeic(2, listOf("g:d1", "g:d2", "g:d3"), listOf("g:n1")).tasks.size)
        assertTrue(GrammarPlans.toeic(0, listOf("g:d1"), listOf("g:n1")).isEmpty)
    }

    @Test
    fun lessonsThenQuestionsThenOneRetryPerWrongItem() {
        val session = GrammarSession(plan(new = listOf("n:1"), due = listOf("n:3"))) { "${it.itemId}#9" }
        assertEquals(GrammarStep.Lesson("n:1", 1, 1), session.current())
        session.nextLesson()
        val asked = mutableListOf<GrammarTask>()
        while (session.current() is GrammarStep.Ask) asked += session.answer(false)
        assertEquals(5, asked.size) // 3 câu và mỗi mẫu sai làm lại đúng một lần
        assertEquals(setOf("n:1#9", "n:3#9"), asked.drop(3).map { it.questionId }.toSet())
        assertTrue(asked.drop(3).all { it.context == AnswerContext.RETRY })
        assertEquals(3, session.wrongCount)
        assertEquals(GrammarStep.Done, session.current())
    }
}
