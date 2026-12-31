package com.expfal.yunayu.ui.screen.home

import com.expfal.yunayu.domain.model.AccountBalance
import com.expfal.yunayu.domain.model.MonthlyBudgetSnapshot
import com.expfal.yunayu.domain.model.RecentTransaction
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetUiState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId

/** [mapToOverviewUiState] 纯映射单测：正常态 / 超支态 / 未设预算 / 0 支出 / 跨周过滤。 */
class OverviewMapperTest {

    private val zone = ZoneId.of("UTC")
    private val thursday = LocalDate.of(2026, 12, 31)

    private fun millis(date: LocalDate): Long =
        date.atStartOfDay(zone).plusHours(12).toInstant().toEpochMilli()

    @Test
    fun `maps normal weekly budget and filters previous week transactions`() {
        val homeState = HomeUiState(
            loading = false,
            accountsReady = true,
            heldCents = 482_050L,
            heldByAccount = listOf(AccountBalance(1L, "微信零钱", 482_050L)),
            recent = listOf(
                // 上周记录应被过滤
                RecentTransaction(1L, 99_900L, TransactionType.EXPENSE, "旧", millis(thursday.minusDays(7)), "上周支出"),
                RecentTransaction(2L, 12_800L, TransactionType.EXPENSE, "餐饮", millis(thursday.minusDays(1)), "聚餐火锅"),
                RecentTransaction(3L, 3_000L, TransactionType.EXPENSE, "饮品", millis(thursday), "咖啡"),
                RecentTransaction(4L, 12_000L, TransactionType.INCOME, "兼职", millis(thursday.minusDays(1)), "海报设计"),
            ),
        )
        val budgetState = MonthlyBudgetUiState(
            loading = false,
            budgetCents = 200_000L,
            snapshot = MonthlyBudgetSnapshot(
                monthlyBudgetCents = 200_000L,
                spentCents = 15_800L,
                remainingCents = 184_200L,
                remainingDays = 1,
                weeklyQuotaCents = 60_000L,
                spentThisWeekCents = 15_800L,
                weeklyRemainingCents = 44_200L,
            ),
        )

        val result = mapToOverviewUiState(homeState, budgetState, fundsExpanded = false, today = thursday, zoneId = zone)

        assertFalse(result.isOverBudget)
        assertTrue(result.budgetConfigured)
        assertEquals("本周还可花", result.heroLabel)
        assertEquals("¥", result.heroSign)
        assertEquals("442", result.heroInt)
        assertEquals(".00", result.heroDecimal)
        assertEquals("¥158.00 · 2 笔", result.weeklyExpenseSummary)
        assertEquals("聚餐火锅", result.dominantBlock?.title)
        assertEquals("咖啡", result.secondaryLeftBlock?.title)
        assertNull(result.secondaryRightBlock)
        assertEquals("+¥120.00", result.weeklyIncomeAmount)
        assertEquals("¥4,820.50", result.heldTotalText)
        assertEquals("四", result.todayDayLabel)
    }

    @Test
    fun `detects over budget state with percentage badge`() {
        val homeState = HomeUiState(
            loading = false,
            accountsReady = true,
            heldCents = 100_000L,
            recent = listOf(
                RecentTransaction(1L, 64_260L, TransactionType.EXPENSE, "餐饮", millis(thursday), "聚餐"),
            ),
        )
        val budgetState = MonthlyBudgetUiState(
            loading = false,
            budgetCents = 200_000L,
            snapshot = MonthlyBudgetSnapshot(
                monthlyBudgetCents = 200_000L,
                spentCents = 64_260L,
                remainingCents = 135_740L,
                remainingDays = 1,
                weeklyQuotaCents = 60_000L,
                spentThisWeekCents = 64_260L,
                weeklyRemainingCents = 0L,
            ),
        )

        val result = mapToOverviewUiState(homeState, budgetState, fundsExpanded = false, today = thursday, zoneId = zone)

        assertTrue(result.isOverBudget)
        assertEquals("▲ 本周已超", result.heroLabel)
        assertEquals("-¥", result.heroSign)
        assertEquals("42", result.heroInt)
        assertEquals(".60", result.heroDecimal)
        assertEquals("超出 7%", result.monthRemainingOrOverBadge)
        assertTrue(result.dailyBars[3].isOverBudget)
    }

    @Test
    fun `handles unconfigured budget and zero expenses gracefully`() {
        val homeState = HomeUiState(loading = false, accountsReady = true, heldCents = 0L)
        val budgetState = MonthlyBudgetUiState(loading = false, budgetCents = 0L, snapshot = null)

        val result = mapToOverviewUiState(homeState, budgetState, fundsExpanded = false, today = thursday, zoneId = zone)

        assertFalse(result.budgetConfigured)
        assertFalse(result.isOverBudget)
        assertNull(result.dominantBlock)
        assertEquals("¥0.00 · 0 笔", result.weeklyExpenseSummary)
        assertNotNull(result.weekCode)
    }
}
