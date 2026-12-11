package com.funnylanguage.app.domain

import kotlin.random.Random

enum class TaskMode { QUIZ, FLASHCARD }

data class SessionTask(val itemId: String, val mode: TaskMode, val context: AnswerContext)

sealed interface SessionStep {
    /** Xem flashcard của từ mới; không ghi nhận gì vào lịch ôn. */
    data class Preview(val itemId: String, val position: Int, val total: Int) : SessionStep
    data class Task(val task: SessionTask, val position: Int, val total: Int) : SessionStep
    data object Done : SessionStep
}

/**
 * Trình tự một phiên: flashcard từ mới → câu hỏi từ mới trộn với mục ôn → làm lại mục sai một lượt.
 */
class VocabSession(newIds: List<String>, private val reviewIds: List<String>, private val random: Random) {
    private val previews = newIds.toMutableList()
    private var previewIndex = 0
    private var tasks: MutableList<SessionTask>? = null
    private var taskIndex = 0
    private val wrong = mutableListOf<String>()
    private var retryAdded = false

    var correctCount = 0
        private set
    var wrongCount = 0
        private set

    val newItemIds: List<String> get() = previews.toList()

    fun current(): SessionStep {
        if (previewIndex < previews.size) {
            return SessionStep.Preview(previews[previewIndex], previewIndex + 1, previews.size)
        }
        val list = tasks ?: buildTasks().also { tasks = it }
        if (taskIndex >= list.size && !retryAdded) {
            retryAdded = true
            list += wrong.map { SessionTask(it, TaskMode.QUIZ, AnswerContext.RETRY) }
        }
        val task = list.getOrNull(taskIndex) ?: return SessionStep.Done
        return SessionStep.Task(task, taskIndex + 1, list.size)
    }

    fun nextPreview() {
        check(current() is SessionStep.Preview)
        previewIndex++
    }

    /** "Biết rồi": bỏ từ đang xem và thế bằng [replacement] nếu còn từ chưa học. */
    fun replaceKnown(replacement: String?) {
        check(current() is SessionStep.Preview)
        if (replacement != null) previews[previewIndex] = replacement else previews.removeAt(previewIndex)
    }

    fun answer(correct: Boolean): SessionTask {
        val step = current()
        check(step is SessionStep.Task)
        val task = step.task
        if (task.context == AnswerContext.SCHEDULED) {
            if (correct) correctCount++ else {
                wrongCount++
                wrong += task.itemId
            }
        }
        taskIndex++
        return task
    }

    /** Câu vừa trả lời đúng được người học nhận là đoán: tính như sai và hỏi lại một lượt. */
    fun guessed(task: SessionTask) {
        if (task.context != AnswerContext.SCHEDULED) return
        correctCount--
        wrongCount++
        wrong += task.itemId
    }

    private fun buildTasks(): MutableList<SessionTask> {
        // Mục ôn xen flashcard và trắc nghiệm; từ mới luôn là trắc nghiệm.
        val offset = random.nextInt(2)
        val reviews = reviewIds.shuffled(random).mapIndexed { i, id ->
            val mode = if ((i + offset) % 2 == 0) TaskMode.FLASHCARD else TaskMode.QUIZ
            SessionTask(id, mode, AnswerContext.SCHEDULED)
        }
        val fresh = previews.map { SessionTask(it, TaskMode.QUIZ, AnswerContext.SCHEDULED) }
        return (reviews + fresh).shuffled(random).toMutableList()
    }
}

data class WeakCandidate(val itemId: String, val wrongCount: Int, val level: Int)

object Challenge {
    const val MAX_WORDS = 5
    const val MIN_WORDS = 3

    /** Từ yếu là từ từng trả lời sai; yếu nhất trước. Ít hơn [MIN_WORDS] thì không chạy Thử thách. */
    fun pick(candidates: List<WeakCandidate>): List<String> {
        val weak = candidates.filter { it.wrongCount > 0 }
            .sortedWith(compareByDescending<WeakCandidate> { it.wrongCount }.thenBy { it.level }.thenBy { it.itemId })
            .take(MAX_WORDS)
        return if (weak.size < MIN_WORDS) emptyList() else weak.map { it.itemId }
    }
}

/** Chuỗi trả lời đúng liên tiếp trong Thử thách. */
data class Combo(val current: Int = 0, val best: Int = 0) {
    fun answer(correct: Boolean): Combo {
        val next = if (correct) current + 1 else 0
        return Combo(next, maxOf(best, next))
    }
}
