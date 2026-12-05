package com.funnylanguage.app.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrambleTest {
    private fun ja(text: String, target: String) = ScrambleSource("j:x", text, "dịch", target, SpeechLanguage.JA)
    private fun en(text: String, target: String) = ScrambleSource("e:x", text, "dịch", target, SpeechLanguage.EN)

    @Test
    fun japaneseSplitsAfterParticlesAndKeepsTargetWhole() {
        val split = SentenceChunks.split(
            ja("入学{にゅうがく}に際{さい}して、必要{ひつよう}な書類{しょるい}を提出{ていしゅつ}してください。", "に際{さい}して")
        )
        assertEquals(
            listOf("入学{にゅうがく}", "に際{さい}して、", "必要{ひつよう}な書類{しょるい}を", "提出{ていしゅつ}してください"),
            split.chunks,
        )
        assertEquals("。", split.tail)
    }

    @Test
    fun japaneseShortSentenceIsSplitToMinimum() {
        val split = SentenceChunks.split(ja("皮膚{ひふ}が赤{あか}くなった。", "皮膚{ひふ}"))
        assertTrue(split.chunks.size >= SentenceChunks.MIN_CHUNKS)
        assertEquals("皮膚が赤くなった", split.chunks.joinToString("") { Furigana.plain(it) })
    }

    @Test
    fun englishKeepsTargetPhraseTogether() {
        val split = SentenceChunks.split(en("All suppliers must comply with the new rules.", "comply with"))
        assertEquals(listOf("All", "suppliers", "must", "comply with", "the", "new", "rules"), split.chunks)
        assertEquals(".", split.tail)
    }

    @Test
    fun fitMergesShortestNeighbours() {
        val fitted = SentenceChunks.fit(listOf("All", "suppliers", "must", "comply with", "the", "new", "rules"), 4)
        assertEquals(4, fitted.size)
        assertEquals("All suppliers must comply with the new rules", fitted.joinToString(" "))
    }

    @Test
    fun boardLocksCorrectSlotsAndReturnsWrongOnes() {
        val sentence = SentenceChunks.split(en("The board will allocate more funds.", "allocate"))
        val puzzle = ScramblePuzzles.build(sentence, emptyList(), solved = 0, index = 0, random = Random(1))
        var board = ScrambleBoard(puzzle)
        // Đặt đúng ô đầu, các ô sau đặt ngược.
        val byText = puzzle.pieces.associateBy { it.text }
        board = board.place(byText.getValue(puzzle.answer[0]).id)
        puzzle.answer.drop(1).reversed().forEach { board = board.place(byText.getValue(it).id) }
        assertTrue(board.full)
        assertFalse(board.solved)
        board = board.check()
        assertTrue(0 in board.locked)
        assertEquals(1, board.attempts)
        // Ô đã khóa không gỡ được.
        assertEquals(board, board.remove(0))
        board.pool.sortedBy { p -> puzzle.answer.indexOf(p.text) }.forEach { board = board.place(it.id) }
        assertTrue(board.solved)
    }

    @Test
    fun revealPlacesRightPiece() {
        val sentence = SentenceChunks.split(en("The board will allocate more funds.", "allocate"))
        val puzzle = ScramblePuzzles.build(sentence, emptyList(), solved = 0, index = 0, random = Random(2))
        val board = ScrambleBoard(puzzle).revealNext()
        assertEquals(puzzle.answer[0], board.piece(0)?.text)
        assertTrue(0 in board.locked)
    }

    @Test
    fun difficultyAddsDecoysAndGoldenRounds() {
        val target = SentenceChunks.split(en("The board will allocate more funds to research.", "allocate"))
        val other = SentenceChunks.split(en("Each team was given a separate meeting room.", "separate"))
        val easy = ScramblePuzzles.build(target, listOf(other), solved = 0, index = 0, random = Random(3))
        val hard = ScramblePuzzles.build(target, listOf(other), solved = 10, index = 1, random = Random(3))
        assertEquals(easy.answer.size, easy.pieces.size)
        assertEquals(hard.answer.size + 2, hard.pieces.size)
        assertFalse(hard.showTranslation)
        assertTrue(ScramblePuzzles.build(target, emptyList(), 0, index = 4, random = Random(3)).golden)
    }

    @Test
    fun comboMultiplierIsCapped() {
        assertEquals(1, ScrambleRules.multiplier(0))
        assertEquals(2, ScrambleRules.multiplier(2))
        assertEquals(ScrambleRules.MAX_MULTIPLIER, ScrambleRules.multiplier(50))
        assertEquals(40 * 3 * 3, ScrambleRules.points(4, combo = 4, golden = true, firstTry = true))
        assertEquals(40, ScrambleRules.points(4, combo = 4, golden = false, firstTry = false))
    }
}
