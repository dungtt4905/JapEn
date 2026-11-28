package com.funnylanguage.app.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTest {
    private fun session(new: List<String>, reviews: List<String>, seed: Int = 1) =
        VocabSession(new, reviews, Random(seed))

    private fun VocabSession.preview() {
        while (current() is SessionStep.Preview) nextPreview()
    }

    private fun VocabSession.answerAll(wrong: Set<String> = emptySet()): List<SessionTask> {
        val done = mutableListOf<SessionTask>()
        while (true) {
            val step = current() as? SessionStep.Task ?: return done
            done += answer(step.task.context != AnswerContext.SCHEDULED || step.task.itemId !in wrong)
        }
    }

    @Test
    fun previewsComeFirstThenMixedQuestions() {
        val session = session(listOf("a", "b"), listOf("r1", "r2", "r3", "r4"))
        assertEquals(SessionStep.Preview("a", 1, 2), session.current())
        session.preview()
        val tasks = session.answerAll()
        assertEquals(listOf("a", "b", "r1", "r2", "r3", "r4"), tasks.map { it.itemId }.sorted())
        assertTrue(tasks.filter { it.itemId in listOf("a", "b") }.all { it.mode == TaskMode.QUIZ })
        val reviews = tasks.filter { it.itemId.startsWith("r") }
        assertEquals(2, reviews.count { it.mode == TaskMode.FLASHCARD })
        assertEquals(2, reviews.count { it.mode == TaskMode.QUIZ })
        assertEquals(SessionStep.Done, session.current())
    }

    @Test
    fun knownWordIsReplacedOrRemoved() {
        val session = session(listOf("a", "b"), emptyList())
        session.replaceKnown("c")
        assertEquals(SessionStep.Preview("c", 1, 2), session.current())
        session.replaceKnown(null)
        assertEquals(SessionStep.Preview("b", 1, 1), session.current())
        session.preview()
        assertEquals(listOf("b"), session.answerAll().map { it.itemId })
    }

    @Test
    fun wrongItemsAreRetriedExactlyOnceAtTheEnd() {
        val session = session(listOf("a", "b"), listOf("r"))
        session.preview()
        val tasks = mutableListOf<SessionTask>()
        while (session.current() is SessionStep.Task) {
            val task = (session.current() as SessionStep.Task).task
            // Sai cả ở lượt làm lại: không được hỏi thêm lần nữa.
            tasks += session.answer(task.itemId == "b")
        }
        assertEquals(5, tasks.size)
        val retry = tasks.drop(3)
        assertEquals(setOf("a", "r"), retry.map { it.itemId }.toSet())
        assertTrue(retry.all { it.context == AnswerContext.RETRY && it.mode == TaskMode.QUIZ })
        assertEquals(1, session.correctCount)
        assertEquals(2, session.wrongCount)
    }

    @Test
    fun emptySessionIsDone() {
        assertEquals(SessionStep.Done, session(emptyList(), emptyList()).current())
    }

    @Test
    fun challengePicksAtMostFiveWeakest() {
        val words = (1..8).map { WeakCandidate("w$it", wrongCount = it, level = 0) }
        assertEquals(listOf("w8", "w7", "w6", "w5", "w4"), Challenge.pick(words))
        val tie = listOf(WeakCandidate("a", 1, 3), WeakCandidate("b", 1, 0), WeakCandidate("c", 2, 5))
        assertEquals(listOf("c", "b", "a"), Challenge.pick(tie))
    }

    @Test
    fun challengeNeedsThreeWeakWords() {
        val two = listOf(WeakCandidate("a", 1, 0), WeakCandidate("b", 1, 0), WeakCandidate("c", 0, 0))
        assertEquals(emptyList<String>(), Challenge.pick(two))
    }

    @Test
    fun comboResetsOnMistake() {
        val combo = listOf(true, true, false, true).fold(Combo()) { c, correct -> c.answer(correct) }
        assertEquals(Combo(current = 1, best = 2), combo)
    }
}
