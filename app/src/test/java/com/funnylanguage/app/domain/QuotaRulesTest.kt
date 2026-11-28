package com.funnylanguage.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuotaRulesTest {
    private val today = LocalDate.of(2026, 12, 1)

    @Test
    fun japanesePresetsMatchSpecTable() {
        assertEquals(DailyQuota(3, 0, 20), QuotaRules.quota(Area.JA, StudyLevel.BUSY))
        assertEquals(DailyQuota(7, 0, 45), QuotaRules.quota(Area.JA, StudyLevel.NORMAL))
        assertEquals(DailyQuota(15, 0, 90), QuotaRules.quota(Area.JA, StudyLevel.FREE))
    }

    @Test
    fun englishPresetsMatchSpecTable() {
        assertEquals(DailyQuota(2, 3, 20), QuotaRules.quota(Area.EN, StudyLevel.BUSY))
        assertEquals(DailyQuota(3, 5, 45), QuotaRules.quota(Area.EN, StudyLevel.NORMAL))
        assertEquals(DailyQuota(5, 10, 90), QuotaRules.quota(Area.EN, StudyLevel.FREE))
    }

    @Test
    fun customReviewLimitIsSixTimesNewItemsOfTheArea() {
        val custom = CustomAmount(newWords = 8, grammarQuestions = 6)
        // Khu Nhật chỉ tính từ mới; khu Anh tính từ mới và câu ngữ pháp.
        assertEquals(DailyQuota(8, 0, 48), QuotaRules.quota(Area.JA, StudyLevel.CUSTOM, custom))
        assertEquals(DailyQuota(8, 6, 84), QuotaRules.quota(Area.EN, StudyLevel.CUSTOM, custom))
    }

    @Test
    fun customReviewLimitIsAtLeastTwenty() {
        assertEquals(20, QuotaRules.quota(Area.JA, StudyLevel.CUSTOM, CustomAmount(0, 0)).reviewLimit)
        assertEquals(20, QuotaRules.quota(Area.JA, StudyLevel.CUSTOM, CustomAmount(3, 0)).reviewLimit)
        assertEquals(24, QuotaRules.quota(Area.JA, StudyLevel.CUSTOM, CustomAmount(4, 0)).reviewLimit)
    }

    @Test
    fun customValuesAreClamped() {
        val quota = QuotaRules.quota(Area.EN, StudyLevel.CUSTOM, CustomAmount(-5, 1000))
        assertEquals(0, quota.newWords)
        assertEquals(QuotaRules.MAX_CUSTOM, quota.grammarQuestions)
    }

    @Test
    fun changingLevelMidDaySubtractsWhatWasLearned() {
        assertEquals(4, QuotaRules.remainingNew(quota = 7, introducedToday = 3))
        assertEquals(0, QuotaRules.remainingNew(quota = 3, introducedToday = 7))
    }

    @Test
    fun finishDateCountsTodaysRemainingQuota() {
        assertEquals(today, QuotaRules.finishDate(0, 3, 0, today))
        assertEquals(today, QuotaRules.finishDate(3, 3, 0, today))
        assertEquals(today.plusDays(1), QuotaRules.finishDate(4, 3, 0, today))
        assertEquals(today.plusDays(1), QuotaRules.finishDate(3, 3, 3, today))
        assertEquals(today.plusDays(2), QuotaRules.finishDate(6, 3, 3, today))
        assertNull(QuotaRules.finishDate(10, 0, 0, today))
    }
}
