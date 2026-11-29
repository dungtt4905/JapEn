package com.funnylanguage.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TreeStageTest {
    @Test
    fun treeGrowsWithTheStreak() {
        val expected = mapOf(
            0 to TreeStage.SEED,
            1 to TreeStage.SPROUT,
            6 to TreeStage.SPROUT,
            7 to TreeStage.SAPLING,
            29 to TreeStage.SAPLING,
            30 to TreeStage.TREE,
            400 to TreeStage.TREE,
        )
        expected.forEach { (days, stage) -> assertEquals("$days ngày", stage, TreeStage.of(days)) }
    }

    @Test
    fun theBiggestTreeHasNoNextStage() {
        assertEquals(TreeStage.SPROUT, TreeStage.SEED.next)
        assertNull(TreeStage.TREE.next)
    }
}
