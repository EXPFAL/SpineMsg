package com.expfal.yunayu.ui.screen.report

import com.expfal.yunayu.domain.model.MonthlyBudgetSnapshot
import com.expfal.yunayu.domain.report.model.CategoryShare
import com.expfal.yunayu.domain.report.model.ReportPeriodType
import com.expfal.yunayu.domain.stats.PeriodStats
import com.expfal.yunayu.domain.stats.PeriodTrendPoint
import com.expfal.yunayu.domain.stats.RootCategoryShare
import com.expfal.yunayu.ui.util.BudgetLineMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ReportMapperTest {

    @Test
    fun `categories up to five are all listed without rest row`() {
        listOf(1, 4, 5).forEach { count ->
            val roots = (1..count).map { idx ->
                RootCategoryShare(
                    rootTagId = idx.toLong(),
                    rootName = "大类$idx",
                    cents = (1000L * (count - idx + 1)),
                    percent = 0,
                    leafTagIds = setOf(idx.toLong() * 10L),
                )
            }
            val section = buildCategorySection(baseStats(expenseRootCategories = roots))
            assertEquals(SwissCategorySectionState.CONTENT, section.state)
            assertEquals("共 $count 类", section.countText)
            assertEquals(count, section.rows.size)
            assertTrue(section.rows.all { it.children.isEmpty() && it.restCount == 0 })
        }
    }

    @Test
    fun `six or more categories collapse into top four plus rest`() {
        val sixSection = buildCategorySection(baseStats(expenseRootCategories = makeRoots(6)))
        assertEquals(5, sixSection.rows.size)
        assertEquals("其余 2 类", sixSection.rows.last().label)
        assertEquals(2, sixSection.rows.last().children.size)
        assertEquals(2, sixSection.rows.last().restCount)

        val eightSection = buildCategorySection(baseStats(expenseRootCategories = makeRoots(8)))
        assertEquals(5, eightSection.rows.size)
        assertEquals("其余 4 类", eightSection.rows.last().label)
        assertEquals(4, eightSection.rows.last().children.size)
        assertEquals(4, eightSection.rows.last().restCount)
    }

    @Test
    fun `rest children keep overall descending order and continue rank`() {
        val roots = makeRoots(7)
        val section = buildCategorySection(baseStats(expenseRootCategories = roots))
        val children = section.rows.last().children
        assertEquals(listOf("05", "06", "07"), children.map { it.rankText })
        assertEquals(listOf("大类5", "大类6", "大类7"), children.map { it.label })
        assertEquals(listOf("¥300.00", "¥200.00", "¥100.00"), children.map { it.amountText })
    }

    @Test
    fun `display percents sum to 100 with largest remainder`() {
        val allocated = allocatePercents(listOf(100L, 100L, 100L))
        assertEquals(listOf(34, 33, 33), allocated)
        assertEquals(100, allocated.sum())

        val roots = listOf(
            RootCategoryShare(1L, "餐饮", 505L, 0, setOf(11L)),
            RootCategoryShare(2L, "设备", 205L, 0, setOf(21L)),
            RootCategoryShare(3L, "学习", 105L, 0, setOf(31L)),
            RootCategoryShare(4L, "娱乐", 85L, 0, setOf(41L)),
            RootCategoryShare(5L, "交通", 45L, 0, setOf(51L)),
            RootCategoryShare(6L, "日用", 35L, 0, setOf(61L)),
            RootCategoryShare(7L, "其他", 20L, 0, setOf(71L)),
        )
        val section = buildCategorySection(baseStats(expenseRootCategories = roots))
        assertEquals(100, section.rows.sumOf { it.percent })
        val restRow = section.rows.last()
        assertEquals(restRow.percent, restRow.children.sumOf { it.percent })
    }

    @Test
    fun `shareFraction is unclamped and sums to one`() {
        val roots = listOf(
            RootCategoryShare(1L, "主类", 9960L, 0, setOf(11L)),
            RootCategoryShare(2L, "微类", 40L, 0, setOf(21L)),
        )
        val section = buildCategorySection(baseStats(expenseRootCategories = roots))
        val tiny = section.rows[1]
        assertTrue(tiny.shareFraction < 0.01f)
        assertEquals(0.004f, tiny.shareFraction, 0.0001f)
        assertEquals(1.0f, section.rows.sumOf { it.shareFraction.toDouble() }.toFloat(), 0.0001f)
    }

    @Test
    fun `rest row has no drill and category rows carry leaf tag ids`() {
        val roots = makeRoots(6)
        val section = buildCategorySection(baseStats(expenseRootCategories = roots))
        val first = section.rows.first()
        assertNotNull(first.drill)
        assertEquals(roots.first().leafTagIds, first.drill?.tagIds)
        assertFalse(first.drill!!.uncategorizedOnly)

        val rest = section.rows.last()
        assertNull(rest.drill)
        assertEquals(roots[4].leafTagIds, rest.children[0].drill?.tagIds)
    }

    @Test
    fun `uncategorized root drills with uncategorizedOnly`() {
        val roots = listOf(
            RootCategoryShare(
                rootTagId = null,
                rootName = "未分类",
                cents = 5000L,
                percent = 100,
                leafTagIds = emptySet(),
            ),
        )
        val section = buildCategorySection(baseStats(expenseRootCategories = roots))
        val drill = section.rows.single().drill
        assertNotNull(drill)
        assertEquals(emptySet<Long>(), drill?.tagIds)
        assertTrue(drill!!.uncategorizedOnly)
    }

    @Test
    fun `falls back to leaf categories when root categories are empty`() {
        val leaves = listOf(
            CategoryShare(tagName = "咖啡", cents = 3000L, percent = 60, tagId = 101L),
            CategoryShare(tagName = null, cents = 2000L, percent = 40, tagId = null),
        )
        val section = buildCategorySection(
            baseStats(
                expenseRootCategories = emptyList(),
                categories = leaves,
            ),
        )
        assertEquals("共 2 类", section.countText)
        assertEquals(listOf("咖啡", "未分类"), section.rows.map { it.label })
        assertEquals(setOf(101L), section.rows[0].drill?.tagIds)
        assertFalse(section.rows[0].drill!!.uncategorizedOnly)
        assertEquals(emptySet<Long>(), section.rows[1].drill?.tagIds)
        assertTrue(section.rows[1].drill!!.uncategorizedOnly)
    }

    @Test
    fun `annual trend keeps all twelve months`() {
        val annualTrend = (1..12).map { month ->
            PeriodTrendPoint(
                periodKey = "2026-%02d".format(month),
                shortLabel = "${month}月",
                anchorDate = LocalDate.of(2026, month, 1),
                expenseCents = month * 1000L,
                isSelected = month == 3,
            )
        }
        val state = mapStatsToSwissUiState(
            baseStats(
                periodType = ReportPeriodType.ANNUAL,
                anchorDate = LocalDate.of(2026, 1, 1),
                trend = annualTrend,
            ),
        )
        assertEquals(12, state.trendPoints.size)
        assertEquals((1..12).map { it.toString() }, state.trendPoints.map { it.axisLabel })
        assertTrue(state.trendPoints[2].isCurrent)
    }

    @Test
    fun `trend source index equals display index for every period`() {
        ReportPeriodType.entries.forEach { period ->
            (0 until 12).forEach { idx ->
                assertEquals(idx, trendSourceIndex(period, idx))
            }
        }
        assertEquals(0, trendSourceIndex(ReportPeriodType.ANNUAL, 0))
        assertEquals(6, trendSourceIndex(ReportPeriodType.ANNUAL, 6))
    }

    @Test
    fun `trend title follows period type`() {
        assertEquals("近 6 周支出趋势", trendTitle(ReportPeriodType.WEEKLY))
        assertEquals("近 6 月支出趋势", trendTitle(ReportPeriodType.MONTHLY))
        assertEquals("全年各月支出趋势", trendTitle(ReportPeriodType.ANNUAL))
    }

    @Test
    fun `empty ledger title follows period type`() {
        assertEquals("还没有本周流水", emptyLedgerTitle(ReportPeriodType.WEEKLY))
        assertEquals("还没有本月流水", emptyLedgerTitle(ReportPeriodType.MONTHLY))
        assertEquals("还没有本年流水", emptyLedgerTitle(ReportPeriodType.ANNUAL))
    }

    @Test
    fun `income only period is detected`() {
        assertTrue(isIncomeOnlyPeriod(baseStats(incomeCents = 50_000L, expenseCents = 0L)))
        assertFalse(isIncomeOnlyPeriod(baseStats(incomeCents = 0L, expenseCents = 0L)))
        assertFalse(isIncomeOnlyPeriod(baseStats(incomeCents = 50_000L, expenseCents = 100L)))
    }

    @Test
    fun `income only period yields no-expense category section`() {
        val section = buildCategorySection(
            baseStats(
                incomeCents = 50_000L,
                expenseCents = 0L,
                expenseRootCategories = emptyList(),
                categories = emptyList(),
            ),
        )
        assertEquals(SwissCategorySectionState.NO_EXPENSE, section.state)
        assertEquals("共 0 类", section.countText)
        assertEquals("本期只有收入，没有支出", section.emptyText)
        assertTrue(section.rows.isEmpty())
    }

    @Test
    fun `expense delta text handles null zero and signs`() {
        assertEquals("较上月 —", formatExpenseDelta(ReportPeriodType.MONTHLY, null))
        assertEquals("较上月 +12%", formatExpenseDelta(ReportPeriodType.MONTHLY, 12))
        assertEquals("较上月 -5%", formatExpenseDelta(ReportPeriodType.MONTHLY, -5))
        assertEquals("较上月 0%", formatExpenseDelta(ReportPeriodType.MONTHLY, 0))

        assertEquals("较上周 +3%", formatExpenseDelta(ReportPeriodType.WEEKLY, 3))
        assertEquals("较上年 -10%", formatExpenseDelta(ReportPeriodType.ANNUAL, -10))
    }

    @Test
    fun `maps budget line mode and legend when snapshot is provided and defaults to NONE`() {
        val stats = baseStats(
            periodType = ReportPeriodType.MONTHLY,
            trend = listOf(
                PeriodTrendPoint("2026-11", "11月", LocalDate.of(2026, 11, 1), 60_000L, false),
                PeriodTrendPoint("2026-12", "12月", LocalDate.of(2026, 12, 1), 80_000L, true),
            ),
        )
        val withoutBudget = mapStatsToSwissUiState(stats, today = LocalDate.of(2027, 1, 15))
        assertEquals(BudgetLineMode.NONE, withoutBudget.budgetLineMode)
        assertNull(withoutBudget.budgetLineFractionFromBottom)
        assertEquals("", withoutBudget.budgetLegendText)

        val snapshot = MonthlyBudgetSnapshot(
            monthlyBudgetCents = 100_000L,
            spentCents = 50_000L,
            remainingCents = 50_000L,
            remainingDays = 17,
            weeklyQuotaCents = 25_000L,
            spentThisWeekCents = 10_000L,
            weeklyRemainingCents = 15_000L,
        )
        val monthlyWithBudget = mapStatsToSwissUiState(
            stats = stats,
            today = LocalDate.of(2027, 1, 15),
            budgetSnapshot = snapshot,
        )
        assertEquals(BudgetLineMode.INSIDE, monthlyWithBudget.budgetLineMode)
        assertEquals(0.96f, monthlyWithBudget.budgetLineFractionFromBottom!!, 0.0001f)
        assertEquals("当前月预算 ¥1,000.00", monthlyWithBudget.budgetLegendText)

        val weeklyStats = baseStats(
            periodType = ReportPeriodType.WEEKLY,
            trend = listOf(
                PeriodTrendPoint("2027-W01", "W01", LocalDate.of(2027, 1, 4), 10_000L, false),
                PeriodTrendPoint("2027-W02", "W02", LocalDate.of(2027, 1, 11), 12_000L, true),
            ),
        )
        // 100_000 * 7 / 31 = 22_580 (> 1.5 * 12_000 = 18_000) -> PINNED_TOP
        val weeklyWithBudget = mapStatsToSwissUiState(
            stats = weeklyStats,
            today = LocalDate.of(2027, 1, 15),
            budgetSnapshot = snapshot,
        )
        assertEquals(BudgetLineMode.PINNED_TOP, weeklyWithBudget.budgetLineMode)
        assertNull(weeklyWithBudget.budgetLineFractionFromBottom)
        assertEquals("↑ 当前周预算 ¥225.80", weeklyWithBudget.budgetLegendText)
    }

    private fun makeRoots(count: Int): List<RootCategoryShare> =
        (1..count).map { idx ->
            RootCategoryShare(
                rootTagId = idx.toLong(),
                rootName = "大类$idx",
                cents = (count - idx + 1) * 10000L,
                percent = 0,
                leafTagIds = setOf(idx.toLong() * 100L, idx.toLong() * 100L + 1L),
            )
        }

    private fun baseStats(
        periodType: ReportPeriodType = ReportPeriodType.MONTHLY,
        anchorDate: LocalDate = LocalDate.of(2026, 12, 1),
        incomeCents: Long = 100_000L,
        expenseCents: Long = 50_000L,
        expenseDeltaPercent: Int? = null,
        trend: List<PeriodTrendPoint> = listOf(
            PeriodTrendPoint("2026-12", "12月", LocalDate.of(2026, 12, 1), expenseCents, true),
        ),
        categories: List<CategoryShare> = emptyList(),
        expenseRootCategories: List<RootCategoryShare> = emptyList(),
    ): PeriodStats = PeriodStats(
        periodType = periodType,
        periodKey = "2026-12",
        label = "本月",
        anchorDate = anchorDate,
        windowStartMs = 1_700_000_000_000L,
        windowEndMs = 1_702_592_000_000L,
        isCurrentPeriod = true,
        incomeCents = incomeCents,
        expenseCents = expenseCents,
        netCents = incomeCents - expenseCents,
        dailyAvgExpenseCents = expenseCents / 30L,
        prevExpenseCents = 0L,
        expenseDeltaPercent = expenseDeltaPercent,
        trend = trend,
        categories = categories,
        expenseRootCategories = expenseRootCategories,
        incomeCategories = emptyList(),
        topExpenses = emptyList(),
    )
}
