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

    @Test
    fun `planSecondaryWeightRows stacks skewed weights instead of squeezing smaller tile`() {
        val blocks = listOf(
            ExpenseWeightBlock("晚餐 KFC", "32%", "-¥89.70", 0.32f, weightRatio = 32f),
            ExpenseWeightBlock("追放 月卡", "11%", "-¥30.00", 0.11f, weightRatio = 12f),
            ExpenseWeightBlock("午餐 青椒肉丝盖饭", "6%", "-¥16.00", 0.06f, weightRatio = 6f),
        )

        val rows = planSecondaryWeightRows(blocks, availableWidthDp = 300f, fontScale = 1f)

        assertEquals(3, rows.size)
        val first = rows[0] as ExpenseWeightRow.Full
        val second = rows[1] as ExpenseWeightRow.Full
        val third = rows[2] as ExpenseWeightRow.Full
        assertEquals("晚餐 KFC", first.block.title)
        assertTrue(first.emphasized)
        assertEquals("追放 月卡", second.block.title)
        assertFalse(second.emphasized)
        assertEquals("午餐 青椒肉丝盖饭", third.block.title)
        assertFalse(third.emphasized)
    }

    @Test
    fun `planSecondaryWeightRows pairs balanced short-title weights`() {
        val blocks = listOf(
            ExpenseWeightBlock("咖啡", "17%", "-¥30.00", 0.17f, weightRatio = 17f),
            ExpenseWeightBlock("食堂午餐", "10%", "-¥18.50", 0.10f, weightRatio = 12f),
            ExpenseWeightBlock("地铁通勤", "2%", "-¥4.00", 0.06f, weightRatio = 2f),
        )

        val rows = planSecondaryWeightRows(blocks, availableWidthDp = 296f, fontScale = 1f)

        assertEquals(2, rows.size)
        val pair = rows[0] as ExpenseWeightRow.Pair
        assertEquals("咖啡", pair.left.title)
        assertEquals("食堂午餐", pair.right.title)
        assertTrue(pair.leftWeight in 0.42f..0.62f)
        assertEquals(1f, pair.leftWeight + pair.rightWeight, 0.0001f)
        val last = rows[1] as ExpenseWeightRow.Full
        assertEquals("地铁通勤", last.block.title)
        assertFalse(last.emphasized)
    }

    @Test
    fun `planSecondaryWeightRows stacks balanced weights when titles are too long`() {
        val blocks = listOf(
            ExpenseWeightBlock("很长的一笔聚餐费用记录", "25%", "-¥125.00", 0.25f, weightRatio = 25f),
            ExpenseWeightBlock("追放 月卡", "22%", "-¥110.00", 0.22f, weightRatio = 22f),
        )

        val rows = planSecondaryWeightRows(blocks, availableWidthDp = 296f, fontScale = 1f)

        assertEquals(2, rows.size)
        assertTrue(rows.all { it is ExpenseWeightRow.Full })
        assertTrue((rows[0] as ExpenseWeightRow.Full).emphasized)
        assertTrue((rows[1] as ExpenseWeightRow.Full).emphasized)
    }

    @Test
    fun `planSecondaryWeightRows falls back to stacked rows under large fontScale`() {
        val blocks = listOf(
            ExpenseWeightBlock("咖啡", "17%", "-¥30.00", 0.17f, weightRatio = 17f),
            ExpenseWeightBlock("食堂午餐", "10%", "-¥18.50", 0.10f, weightRatio = 12f),
        )

        val rows = planSecondaryWeightRows(blocks, availableWidthDp = 296f, fontScale = 1.5f)

        assertEquals(2, rows.size)
        assertTrue(rows.all { it is ExpenseWeightRow.Full })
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
