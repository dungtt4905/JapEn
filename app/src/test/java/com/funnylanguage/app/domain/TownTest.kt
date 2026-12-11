package com.funnylanguage.app.domain

import kotlin.random.Random
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TownTest {
    private val areas = listOf(Area.JA, Area.EN, Area.BJT)

    @Test
    fun everyPlaceAndLevelBuildsAFullShiftWithSolvableTasks() {
        for (area in areas) for (place in TownPlace.entries) for (level in 1..TownRules.maxLevel(area)) {
            repeat(20) { seed ->
                val tasks = TownContent.shift(place, area, level, Random(seed))
                assertEquals("$area $place $level", TownRules.SHIFT, tasks.size)
                assertEquals(tasks.size, tasks.map { it.speech }.distinct().size)
                tasks.forEach { task ->
                    assertTrue(task.speech.isNotBlank() && task.meaning.isNotBlank())
                    when (task) {
                        is FormTask -> {
                            val answer = task.fields.map { field ->
                                when (field) {
                                    is ChoiceField -> listOf(field.answer)
                                    is CountField -> listOf(field.answer)
                                    is ItemsField -> field.answer
                                }
                            }
                            assertTrue(task.isCorrect(answer))
                            assertFalse(task.isCorrect(task.fields.map { it.blank() }))
                            task.fields.filterIsInstance<CountField>().forEach { assertTrue(it.answer in 0..it.max) }
                            task.fields.filterIsInstance<ItemsField>().forEach { f -> assertTrue(f.answer.all { it in 0..f.max }) }
                        }
                        is PayTask -> {
                            assertTrue(task.amount > 0)
                            assertTrue(task.isCorrect(listOf(task.amount)))
                            assertFalse(task.isCorrect(listOf(task.amount + 1)))
                            // Trả đúng được bằng các mệnh giá có sẵn.
                            assertTrue(task.money.any { it.value == 1 })
                        }
                        is WayTask -> {
                            assertEquals(4, task.spots.size)
                            assertTrue(task.isCorrect(task.answer))
                            task.route.forEach { assertTrue(it.x in 0 until task.columns && it.y in -1 until task.rows) }
                            task.spots.forEach { assertTrue(it.x >= -0.5f && it.x <= task.columns - 0.5f && it.y >= -0.5f && it.y <= task.rows - 0.5f) }
                            // Các nút trên bản đồ không chồng lên nhau.
                            for (i in task.spots.indices) for (j in i + 1 until task.spots.size) {
                                val d = kotlin.math.hypot(task.spots[i].x - task.spots[j].x, task.spots[i].y - task.spots[j].y)
                                assertTrue(d >= 0.44f)
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun japaneseSpeechHasNoBrokenFurigana() {
        repeat(30) { seed ->
            for (area in listOf(Area.JA, Area.BJT)) for (place in TownPlace.entries) for (level in 1..TownRules.maxLevel(area)) {
                val task = TownContent.task(place, area, level, Random(seed))
                val plain = Furigana.plain(task.speech)
                assertFalse(task.speech, plain.contains('{') || plain.contains('}'))
            }
        }
    }

    @Test
    fun everyKanjiInJapaneseTownHasFurigana() {
        val annotated = Regex("""[\x{3400}-\x{9fff}\x{3005}]+\{[^{}]*\}""")
        val missing = sortedSetOf<String>()
        fun check(text: String) {
            if (Furigana.hasKanji(annotated.replace(text, ""))) missing += text
        }
        for (area in listOf(Area.JA, Area.BJT)) for (place in TownPlace.entries) for (level in 1..TownRules.maxLevel(area)) {
            repeat(200) { seed ->
                val task = TownContent.task(place, area, level, Random(seed))
                check(task.speech)
                (task as? FormTask)?.fields?.forEach { field ->
                    when (field) {
                        is ChoiceField -> field.options.forEach(::check)
                        is ItemsField -> field.items.forEach { check(it.name) }
                        is CountField -> Unit
                    }
                }
            }
        }
        assertTrue(missing.joinToString("\n"), missing.isEmpty())
    }

    @Test
    fun placesHaveManyDifferentLines() {
        // Mỗi nơi, mỗi cấp phải đủ đa dạng để chơi lại không lặp khuôn.
        for (area in listOf(Area.JA, Area.EN)) for (place in TownPlace.entries) for (level in 1..TownRules.maxLevel(area)) {
            val shapes = (0 until 300).map { seed ->
                Furigana.plain(TownContent.task(place, area, level, Random(seed)).speech)
            }.toSet()
            assertTrue("$area $place $level: ${shapes.size}", shapes.size >= 6)
        }
    }

    @Test
    fun wayTaskTargetMatchesDirections() {
        // Cấp 1 đi thẳng: đích nằm trên đoạn phố dọc x = 2.
        repeat(30) { seed ->
            val task = TownWay.task(ja = false, level = 1, random = Random(seed))
            val target = task.spots[task.answer]
            assertEquals(2f, target.x, 0.31f)
            val last = task.route.last()
            assertEquals(last.y + 0.5f, target.y, 0.01f)
            val right = task.meaning.endsWith("phải.")
            assertEquals(right, target.x > 2f)
        }
    }

    @Test
    fun levelsGrowWithShiftsAndStopAtMax() {
        assertEquals(1, TownRules.level(0, Area.JA))
        assertEquals(1, TownRules.level(1, Area.JA))
        assertEquals(2, TownRules.level(2, Area.JA))
        assertEquals(3, TownRules.level(4, Area.JA))
        assertEquals(4, TownRules.level(40, Area.JA))
        assertEquals(4, TownRules.level(40, Area.EN))
        assertEquals(3, TownRules.level(40, Area.BJT))
    }

    @Test
    fun coinsRewardListeningAndPerfectShifts() {
        assertEquals(30, TownRules.earned(3, 5, listenOnly = false))
        assertEquals(60, TownRules.earned(3, 5, listenOnly = true))
        assertEquals(70, TownRules.earned(5, 5, listenOnly = false))
        val state = TownState().finishShift(TownPlace.FOOD, 5, 5)
        assertEquals(70, state.coins)
        assertEquals(1, state.shiftsAt(TownPlace.FOOD))
    }

    @Test
    fun unlockSpendsCoinsOnlyWhenAffordable() {
        val poor = TownState(coins = 50)
        assertNull(poor.unlock(TownPlace.TRAVEL))
        assertNull(poor.unlock(TownPlace.FOOD))
        val rich = TownState(coins = 100).unlock(TownPlace.TRAVEL)!!
        assertEquals(20, rich.coins)
        assertTrue(rich.isOpen(TownPlace.TRAVEL))
        assertNull(rich.unlock(TownPlace.TRAVEL))
    }

    @Test
    fun listeningSetsAreComplete() {
        val sets = ToeicListening.sets
        assertEquals(sets.size, sets.map { it.id }.toSet().size)
        assertEquals(6, sets.count { it.part == 3 })
        assertEquals(6, sets.count { it.part == 4 })
        for (set in sets) {
            assertEquals(set.id, 3, set.questions.size)
            assertEquals(set.id, 1, set.questions.count { it.graphic })
            assertTrue(set.id, set.graphic.rows.all { it.size == set.graphic.header.size })
            // Bài đủ dài để luyện nghe như đề thật.
            assertTrue(set.id, set.lines.sumOf { it.text.split(' ').size } >= 90)
            set.questions.forEach { q ->
                assertEquals(set.id, 4, q.options.toSet().size)
                assertTrue(set.id, q.answer in 0..3)
            }
            val shuffled = set.shuffled(Random(7))
            set.questions.zip(shuffled.questions).forEach { (a, b) ->
                assertEquals(a.options[a.answer], b.options[b.answer])
                if (a.graphic) assertEquals(a.options, b.options)
            }
        }
    }

    @Test
    fun listeningPaysOnlyForImprovement() {
        val first = TownState().finishListening("a", 2, 3)
        assertEquals(40, first.coins)
        assertEquals(0, first.listeningReward("a", 2, 3))
        val better = first.finishListening("a", 3, 3)
        assertEquals(40 + 20 + TownRules.PERFECT_BONUS, better.coins)
        assertEquals(3, better.finishListening("a", 1, 3).heard["a"])
    }

    @Test
    fun stateSurvivesJson() {
        val state = TownState(coins = 42, unlocked = setOf(TownPlace.HOTEL), shifts = mapOf(TownPlace.WAY to 3), listenOnly = true)
        assertEquals(state, Json.decodeFromString<TownState>(Json.encodeToString(state)))
    }

    @Test
    fun shiftAcceptsOneAnswerPerCustomer() {
        val tasks = TownContent.shift(TownPlace.FOOD, Area.EN, 1, Random(1))
        val shift = TownShift(tasks)
        shift.next()
        assertEquals(0, shift.index)
        shift.submit(true)
        shift.submit(false)
        assertEquals(listOf(true), shift.results)
        repeat(tasks.size) { shift.submit(false); shift.next() }
        assertTrue(shift.finished)
        assertEquals(1, shift.correct)
    }
}
