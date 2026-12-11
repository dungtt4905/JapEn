package com.funnylanguage.app.domain

import kotlin.random.Random

data class GrammarTask(val itemId: String, val questionId: String, val context: AnswerContext)

data class GrammarPlan(val lessons: List<String>, val tasks: List<GrammarTask>) {
    val isEmpty: Boolean get() = tasks.isEmpty()
}

object GrammarPlans {
    const val N2_NEW = 2
    const val N2_DUE = 8
    const val N2_PRACTICE = 5

    /**
     * Buổi ngữ pháp N2. Mẫu mới làm 2 câu, câu đầu quyết định bậc. Mẫu đến hạn làm 1 câu,
     * xoay vòng theo số lần đã trả lời. Không có cả hai thì luyện lại ngẫu nhiên, không đổi lịch.
     */
    fun n2(
        newIds: List<String>,
        dueIds: List<String>,
        learnedIds: List<String>,
        questions: Map<String, List<String>>,
        answerCounts: Map<String, Int>,
        random: Random,
    ): GrammarPlan {
        fun question(pattern: String, turn: Int) = questions.getValue(pattern).let { it[turn % it.size] }
        if (newIds.isEmpty() && dueIds.isEmpty()) {
            val practice = learnedIds.shuffled(random).take(N2_PRACTICE).map {
                GrammarTask(it, questions.getValue(it).random(random), AnswerContext.PRACTICE)
            }
            return GrammarPlan(emptyList(), practice)
        }
        val tasks = buildList {
            newIds.forEach {
                add(GrammarTask(it, question(it, 0), AnswerContext.SCHEDULED))
                add(GrammarTask(it, question(it, 1), AnswerContext.PRACTICE))
            }
            dueIds.forEach {
                add(GrammarTask(it, question(it, answerCounts[it] ?: 0), AnswerContext.SCHEDULED))
            }
        }.shuffled(random).toMutableList()
        // Câu quyết định bậc của mẫu mới phải được hỏi trước câu luyện thêm.
        for (id in newIds) {
            val first = tasks.indexOfFirst { it.itemId == id }
            val scheduled = tasks.indexOfFirst { it.itemId == id && it.context == AnswerContext.SCHEDULED }
            if (first != scheduled) tasks[first] = tasks[scheduled].also { tasks[scheduled] = tasks[first] }
        }
        return GrammarPlan(newIds, tasks)
    }

    /**
     * Ngữ pháp TOEIC: câu đến hạn trước, thiếu mới lấy câu mới. Câu đánh dấu sao ([starred]) được chọn
     * trước nhưng chỉ chiếm tối đa một nửa, trừ khi không đủ câu khác, để vẫn gặp câu mới.
     */
    fun toeic(
        remaining: Int,
        dueIds: List<String>,
        newIds: List<String>,
        starred: Set<String> = emptySet(),
    ): GrammarPlan {
        val (marked, normal) = dueIds.partition { it in starred }
        val forMarked = marked.take(maxOf(remaining / 2, remaining - normal.size - newIds.size))
            .take(remaining)
        val due = forMarked + normal.take(remaining - forMarked.size)
        val chosen = due + newIds.take(remaining - due.size)
        return GrammarPlan(emptyList(), chosen.map { GrammarTask(it, it, AnswerContext.SCHEDULED) })
    }
}

sealed interface GrammarStep {
    data class Lesson(val itemId: String, val position: Int, val total: Int) : GrammarStep
    data class Ask(val task: GrammarTask, val position: Int, val total: Int) : GrammarStep
    data object Done : GrammarStep
}

/**
 * Chọn câu làm lại: câu đầu tiên sau câu đã sai (xoay vòng) chưa được hỏi trong buổi;
 * đã hỏi hết thì lấy câu kế tiếp.
 */
fun retryQuestionId(ids: List<String>, failed: String, asked: Set<String>): String {
    val rotated = (1..ids.size).map { ids[(ids.indexOf(failed) + it) % ids.size] }
    return rotated.firstOrNull { it !in asked } ?: rotated.first()
}

/** Trình tự buổi ngữ pháp: học mẫu mới → câu hỏi → làm lại mục sai một lượt. */
class GrammarSession(private val plan: GrammarPlan, private val retryQuestion: (GrammarTask) -> String) {
    private var lessonIndex = 0
    private var taskIndex = 0
    private val tasks = plan.tasks.toMutableList()
    private val wrong = linkedMapOf<String, GrammarTask>()
    private var retryAdded = false

    var correctCount = 0
        private set
    var wrongCount = 0
        private set

    fun current(): GrammarStep {
        if (lessonIndex < plan.lessons.size) {
            return GrammarStep.Lesson(plan.lessons[lessonIndex], lessonIndex + 1, plan.lessons.size)
        }
        if (taskIndex >= tasks.size && !retryAdded) {
            retryAdded = true
            tasks += wrong.values.map {
                GrammarTask(it.itemId, retryQuestion(it), AnswerContext.RETRY)
            }
        }
        val task = tasks.getOrNull(taskIndex) ?: return GrammarStep.Done
        return GrammarStep.Ask(task, taskIndex + 1, tasks.size)
    }

    fun nextLesson() {
        check(current() is GrammarStep.Lesson)
        lessonIndex++
    }

    fun answer(correct: Boolean): GrammarTask {
        val step = current()
        check(step is GrammarStep.Ask)
        val task = step.task
        if (task.context != AnswerContext.RETRY) {
            if (correct) correctCount++ else {
                wrongCount++
                wrong.putIfAbsent(task.itemId, task)
            }
        }
        taskIndex++
        return task
    }

    /** Câu vừa trả lời đúng được người học nhận là đoán: tính như sai và hỏi lại một lượt. */
    fun guessed(task: GrammarTask) {
        if (task.context == AnswerContext.RETRY) return
        correctCount--
        wrongCount++
        wrong.putIfAbsent(task.itemId, task)
    }
}
