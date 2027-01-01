package com.expfal.yunayu.ui.screen.home

import com.expfal.yunayu.domain.model.AccountBalance
import com.expfal.yunayu.domain.model.MonthlyBudgetSnapshot
import com.expfal.yunayu.domain.model.RecentTransaction
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetUiState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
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
        assertEquals("聚餐火锅", result.weightBlocks.getOrNull(0)?.title)
        assertEquals("咖啡", result.weightBlocks.getOrNull(1)?.title)
        assertEquals(2, result.weightBlocks.size)
        assertEquals(12_800f / 15_800f, result.weightBlocks[0].shareFraction, 0.0001f)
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
        assertTrue(result.weightBlocks.isEmpty())
        assertEquals("¥0.00 · 0 笔", result.weeklyExpenseSummary)
        assertNotNull(result.weekCode)
    }

    @Test
    fun `planMondrianMosaic returns Empty for no blocks`() {
        val plan = planMondrianMosaic(emptyList(), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Empty, plan.mode)
    }

    @Test
    fun `planMondrianMosaic returns Single for one block`() {
        val plan = planMondrianMosaic(listOf(1.0f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Single, plan.mode)
        assertEquals(144f, plan.canvasHeightDp, 0.1f)
    }

    @Test
    fun `planMondrianMosaic keeps right column at least 112dp for 80-20 pair`() {
        val plan = planMondrianMosaic(listOf(0.80f, 0.20f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Pair, plan.mode)
        assertEquals(112f, plan.rightWidthDp, 0.1f)
        assertEquals(169f, plan.leftWidthDp, 0.1f)
    }

    @Test
    fun `planMondrianMosaic splits 55-45 pair by share`() {
        val plan = planMondrianMosaic(listOf(0.55f, 0.45f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Pair, plan.mode)
        assertEquals(126.45f, plan.rightWidthDp, 0.1f)
        assertEquals(154.55f, plan.leftWidthDp, 0.1f)
    }

    @Test
    fun `planMondrianMosaic stacks two right tiles for three blocks`() {
        val plan = planMondrianMosaic(listOf(0.60f, 0.25f, 0.15f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Triple, plan.mode)
        assertEquals(208f, plan.canvasHeightDp, 0.1f)
        assertEquals(2, plan.rightStackHeightsDp.size)
        assertEquals(206f, plan.rightStackHeightsDp.sum() + 1f, 0.1f)
    }

    @Test
    fun `planMondrianMosaic uses Column for 72-16-8-4`() {
        val plan = planMondrianMosaic(listOf(0.72f, 0.16f, 0.08f, 0.04f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Column, plan.mode)
        assertEquals(3, plan.rightStackHeightsDp.size)
        assertEquals(125.3f, plan.rightStackHeightsDp[0], 0.1f)
        assertEquals(62.7f, plan.rightStackHeightsDp[1], 0.1f)
        assertEquals(48.0f, plan.rightStackHeightsDp[2], 0.1f)
    }

    @Test
    fun `planMondrianMosaic uses Column for 40-25-20-15`() {
        val plan = planMondrianMosaic(listOf(0.40f, 0.25f, 0.20f, 0.15f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Column, plan.mode)
    }

    @Test
    fun `planMondrianMosaic uses Stagger for 34-28-20-18`() {
        val plan = planMondrianMosaic(listOf(0.34f, 0.28f, 0.20f, 0.18f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Stagger, plan.mode)
    }

    @Test
    fun `planMondrianMosaic uses Stagger for 28-26-24-22`() {
        val plan = planMondrianMosaic(listOf(0.28f, 0.26f, 0.24f, 0.22f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Stagger, plan.mode)
        assertEquals(163.0f, plan.leftWidthDp, 0.1f)
        assertEquals(118.0f, plan.bottomLeftWidthDp, 0.1f)
    }

    @Test
    fun `planMondrianMosaic treats exact thresholds as Column`() {
        val atFirstThreshold = planMondrianMosaic(listOf(0.35f, 0.28f, 0.20f, 0.17f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Column, atFirstThreshold.mode)

        val atDiffThreshold = planMondrianMosaic(listOf(0.34f, 0.26f, 0.22f, 0.18f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Column, atDiffThreshold.mode)
    }

    @Test
    fun `allocateWithMin never returns below minimum and preserves total`() {
        val total = 236f
        val min = 48f
        val allocated = allocateWithMin(listOf(0.80f, 0.02f, 0.01f), totalDp = total, minDp = min)
        assertEquals(3, allocated.size)
        assertTrue(allocated.all { it + 0.001f >= min })
        assertEquals(total, allocated.sum(), 0.1f)
    }

    @Test
    fun `mapToOverviewUiState stores unclamped shareFraction for tiny expense`() {
        val homeState = HomeUiState(
            loading = false,
            accountsReady = true,
            heldCents = 100_000L,
            recent = listOf(
                RecentTransaction(1L, 9_800L, TransactionType.EXPENSE, "餐饮", millis(thursday), "聚餐"),
                RecentTransaction(2L, 200L, TransactionType.EXPENSE, "交通", millis(thursday), "公交"),
            ),
        )
        val budgetState = MonthlyBudgetUiState(loading = false, budgetCents = 0L, snapshot = null)

        val result = mapToOverviewUiState(homeState, budgetState, fundsExpanded = false, today = thursday, zoneId = zone)

        assertEquals(2, result.weightBlocks.size)
        val tiny = result.weightBlocks[1]
        assertTrue(tiny.shareFraction < 0.05f)
        assertEquals(200f / 10_000f, tiny.shareFraction, 0.0001f)
    }

    @Test
    fun `populates week window and daily rhythm drill-down metadata`() {
        val wednesday = thursday.minusDays(1)
        val homeState = HomeUiState(
            loading = false,
            accountsReady = true,
            heldCents = 100_000L,
            recent = listOf(
                RecentTransaction(1L, 12_800L, TransactionType.EXPENSE, "餐饮", millis(wednesday), "午餐"),
                RecentTransaction(2L, 3_000L, TransactionType.EXPENSE, "饮品", millis(thursday), "咖啡"),
                RecentTransaction(3L, 2_000L, TransactionType.EXPENSE, "交通", millis(thursday), "地铁"),
            ),
        )
        val budgetState = MonthlyBudgetUiState(loading = false, budgetCents = 0L, snapshot = null)

        val result = mapToOverviewUiState(homeState, budgetState, fundsExpanded = false, today = thursday, zoneId = zone)

        val monday = LocalDate.of(2026, 12, 28)
        assertEquals(monday.atStartOfDay(zone).toInstant().toEpochMilli(), result.weekStartMs)
        assertEquals(monday.plusDays(7).atStartOfDay(zone).toInstant().toEpochMilli(), result.weekEndMs)
        assertEquals(7, result.dailyBars.size)

        val monBar = result.dailyBars[0]
        assertEquals("周一", monBar.dayLabel)
        assertEquals("12.28", monBar.dateLabel)
        assertEquals("—", monBar.amountText)
        assertEquals(0, monBar.expenseCount)

        val wedBar = result.dailyBars[2]
        assertEquals("周三", wedBar.dayLabel)
        assertEquals("12.30", wedBar.dateLabel)
        assertEquals("¥128.00", wedBar.amountText)
        assertEquals(1, wedBar.expenseCount)
        assertEquals(wednesday.atStartOfDay(zone).toInstant().toEpochMilli(), wedBar.startMs)
        assertEquals(wednesday.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(), wedBar.endMs)

        val thuBar = result.dailyBars[3]
        assertEquals("今日", thuBar.dayLabel)
        assertEquals("12.31", thuBar.dateLabel)
        assertEquals("¥50.00", thuBar.amountText)
        assertEquals(2, thuBar.expenseCount)
        assertTrue(thuBar.isToday)
        assertEquals(thursday.atStartOfDay(zone).toInstant().toEpochMilli(), thuBar.startMs)
        assertEquals(thursday.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(), thuBar.endMs)
    }
}
