package com.expfal.yunayu.ui.util

import com.expfal.yunayu.domain.model.MonthlyBudgetSnapshot
import com.expfal.yunayu.domain.report.model.ReportPeriodType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class BudgetPacingTest {

    // 1. 2027-01-01（周五）→ T = 3, elapsed = 1, daysLeft = 3
    @Test
    fun `budget week on 2027-01-01 friday is clamped to 3 days with elapsed 1`() {
        val today = LocalDate.of(2027, 1, 1)
        assertEquals(3, budgetWeekTotalDays(today))
        assertEquals(1, budgetWeekElapsedDays(today))
        assertEquals(3, budgetWeekDaysLeft(today))
    }

    // 2. 2027-01-02 → T = 3, elapsed = 2, daysLeft = 2
    @Test
    fun `budget week on 2027-01-02 saturday has elapsed 2 and daysLeft 2`() {
        val today = LocalDate.of(2027, 1, 2)
        assertEquals(3, budgetWeekTotalDays(today))
        assertEquals(2, budgetWeekElapsedDays(today))
        assertEquals(2, budgetWeekDaysLeft(today))
    }

    // 3. 2026-12-29 → T = 4, elapsed = 2, daysLeft = 3
    @Test
    fun `budget week on 2026-12-29 tuesday is clamped to month end`() {
        val today = LocalDate.of(2026, 12, 29)
        assertEquals(4, budgetWeekTotalDays(today))
        assertEquals(2, budgetWeekElapsedDays(today))
        assertEquals(3, budgetWeekDaysLeft(today))
    }

    // 4. 2026-03-01（周日）→ T = 1, elapsed = 1, daysLeft = 1, 永不 FAST
    @Test
    fun `single-day month start sunday has T 1 and never reports fast`() {
        val today = LocalDate.of(2026, 3, 1)
        assertEquals(1, budgetWeekTotalDays(today))
        assertEquals(1, budgetWeekElapsedDays(today))
        assertEquals(1, budgetWeekDaysLeft(today))

        val status = paceStatus(
            budgetConfigured = true,
            isOverBudget = false,
            quotaCents = 10_000L,
            netUsedCents = 9_999L,
            elapsedDays = 1,
            totalDays = 1,
        )
        assertEquals(BudgetPaceStatus.NORMAL, status)
    }

    // 5. 2026-03-30 / 03-31 → T = 2; 03-31 daysLeft = 1
    @Test
    fun `month end monday and tuesday have T 2 and daysLeft 1 on 03-31`() {
        val mar30 = LocalDate.of(2026, 3, 30)
        val mar31 = LocalDate.of(2026, 3, 31)
        assertEquals(2, budgetWeekTotalDays(mar30))
        assertEquals(1, budgetWeekElapsedDays(mar30))
        assertEquals(2, budgetWeekDaysLeft(mar30))

        assertEquals(2, budgetWeekTotalDays(mar31))
        assertEquals(2, budgetWeekElapsedDays(mar31))
        assertEquals(1, budgetWeekDaysLeft(mar31))
    }

    // 6. 2026-03-11 → T = 7, elapsed = 3, daysLeft = 5
    @Test
    fun `mid-month wednesday has full 7 day week with elapsed 3 and daysLeft 5`() {
        val today = LocalDate.of(2026, 3, 11)
        assertEquals(7, budgetWeekTotalDays(today))
        assertEquals(3, budgetWeekElapsedDays(today))
        assertEquals(5, budgetWeekDaysLeft(today))
    }

    // 7. 时间进度端点：第 1 天 1/T，末日 1f
    @Test
    fun `time tick fraction starts at 1 over T and ends at 1f`() {
        val day1Snapshot = MonthlyBudgetSnapshot(
            monthlyBudgetCents = 300_000L,
            spentCents = 0L,
            remainingCents = 300_000L,
            remainingDays = 31,
            weeklyQuotaCents = 30_000L,
            spentThisWeekCents = 0L,
            weeklyRemainingCents = 30_000L,
        )
        val day1 = buildOverviewPacing(
            snapshot = day1Snapshot,
            budgetConfigured = true,
            isOverBudget = false,
            today = LocalDate.of(2027, 1, 1),
        )
        assertNotNull(day1)
        assertEquals(1f / 3f, day1!!.timeTickFraction, 0.0001f)

        val lastDay = buildOverviewPacing(
            snapshot = day1Snapshot,
            budgetConfigured = true,
            isOverBudget = false,
            today = LocalDate.of(2027, 1, 31),
        )
        assertNotNull(lastDay)
        assertEquals(1f, lastDay!!.timeTickFraction, 0.0001f)
    }

    // 8. 第 1 天花掉 60% 额度、未超支 → NORMAL
    @Test
    fun `spending 60 percent on day 1 without overspending stays NORMAL`() {
        val status = paceStatus(
            budgetConfigured = true,
            isOverBudget = false,
            quotaCents = 100_000L,
            netUsedCents = 60_000L,
            elapsedDays = 1,
            totalDays = 7,
        )
        assertEquals(BudgetPaceStatus.NORMAL, status)
    }

    // 9. T = 7 第 2 天，净消耗 43% / 44% → 43% NORMAL, 44% FAST
    @Test
    fun `T 7 day 2 transitions from NORMAL at 43 percent to FAST at 44 percent`() {
        val normal = paceStatus(
            budgetConfigured = true,
            isOverBudget = false,
            quotaCents = 100_000L,
            netUsedCents = 43_000L,
            elapsedDays = 2,
            totalDays = 7,
        )
        val fast = paceStatus(
            budgetConfigured = true,
            isOverBudget = false,
            quotaCents = 100_000L,
            netUsedCents = 44_000L,
            elapsedDays = 2,
            totalDays = 7,
        )
        assertEquals(BudgetPaceStatus.NORMAL, normal)
        assertEquals(BudgetPaceStatus.FAST, fast)
    }

    // 10. T = 7 第 6、7 天，未超支 → NORMAL
    @Test
    fun `T 7 days 6 and 7 never trigger FAST when not over budget`() {
        listOf(6, 7).forEach { elapsed ->
            val status = paceStatus(
                budgetConfigured = true,
                isOverBudget = false,
                quotaCents = 100_000L,
                netUsedCents = 100_000L,
                elapsedDays = elapsed,
                totalDays = 7,
            )
            assertEquals(BudgetPaceStatus.NORMAL, status)
        }
    }

    // 11. 恰好等于阈值 → NORMAL
    @Test
    fun `exact fast threshold is still NORMAL`() {
        // elapsed=2, T=5 -> 2/5 + 0.15 = 0.40 + 0.15 = 0.55 exact
        val status = paceStatus(
            budgetConfigured = true,
            isOverBudget = false,
            quotaCents = 100_000L,
            netUsedCents = 55_000L,
            elapsedDays = 2,
            totalDays = 5,
        )
        assertEquals(BudgetPaceStatus.NORMAL, status)
    }

    // 12. isOverBudget = true → OVER, dailySafe = 0, 填充 1f
    @Test
    fun `over budget produces OVER status with zero daily safe and full fill`() {
        val today = LocalDate.of(2026, 3, 11)
        val snapshot = MonthlyBudgetSnapshot(
            monthlyBudgetCents = 200_000L,
            spentCents = 70_000L,
            remainingCents = 130_000L,
            remainingDays = 21,
            weeklyQuotaCents = 60_000L,
            spentThisWeekCents = 70_000L,
            weeklyRemainingCents = 0L,
        )
        val pacing = buildOverviewPacing(
            snapshot = snapshot,
            budgetConfigured = true,
            isOverBudget = true,
            today = today,
        )
        assertNotNull(pacing)
        assertEquals(BudgetPaceStatus.OVER, pacing!!.status)
        assertEquals(1f, pacing.spendFillFraction, 0.0001f)
        assertEquals("本周已超", pacing.leftText)
        assertEquals("日均 ¥0.00", pacing.rightText)
        assertEquals(0L, dailySafeCents(snapshot, today, isOverBudget = true))
    }

    // 13. budgetConfigured = false 或 snapshot null → buildOverviewPacing 返回 null
    @Test
    fun `unconfigured budget or null snapshot returns null pacing`() {
        val today = LocalDate.of(2026, 3, 11)
        val snapshot = MonthlyBudgetSnapshot(
            monthlyBudgetCents = 200_000L,
            spentCents = 0L,
            remainingCents = 200_000L,
            remainingDays = 21,
            weeklyQuotaCents = 50_000L,
            spentThisWeekCents = 0L,
            weeklyRemainingCents = 50_000L,
        )
        assertNull(buildOverviewPacing(snapshot, budgetConfigured = false, isOverBudget = false, today = today))
        assertNull(buildOverviewPacing(null, budgetConfigured = true, isOverBudget = false, today = today))
    }

    // 14. weeklyQuotaCents = 0 且已设预算 → NO_QUOTA，无除零
    @Test
    fun `zero weekly quota enters NO_QUOTA without division by zero`() {
        val today = LocalDate.of(2026, 3, 11)
        val snapshot = MonthlyBudgetSnapshot(
            monthlyBudgetCents = 200_000L,
            spentCents = 200_000L,
            remainingCents = 0L,
            remainingDays = 21,
            weeklyQuotaCents = 0L,
            spentThisWeekCents = 10_000L,
            weeklyRemainingCents = 0L,
        )
        val pacing = buildOverviewPacing(
            snapshot = snapshot,
            budgetConfigured = true,
            isOverBudget = false,
            today = today,
        )
        assertNotNull(pacing)
        assertEquals(BudgetPaceStatus.NO_QUOTA, pacing!!.status)
        assertEquals(0f, pacing.spendFillFraction, 0.0001f)
        assertEquals("本周无可用额度", pacing.leftText)
        assertEquals("月剩 ¥0.00", pacing.rightText)
    }

    // 15. 日均安全额：min(weeklyRemaining, remaining) / daysLeft，向下取整
    @Test
    fun `daily safe cents uses minimum of weekly and monthly remaining rounded down`() {
        val today = LocalDate.of(2026, 3, 11) // daysLeft = 5
        val cappedByMonthly = MonthlyBudgetSnapshot(
            monthlyBudgetCents = 200_000L,
            spentCents = 180_000L,
            remainingCents = 20_003L,
            remainingDays = 21,
            weeklyQuotaCents = 50_000L,
            spentThisWeekCents = 10_000L,
            weeklyRemainingCents = 40_000L,
        )
        assertEquals(4_000L, dailySafeCents(cappedByMonthly, today, isOverBudget = false))

        val cappedByWeekly = cappedByMonthly.copy(
            remainingCents = 100_000L,
            weeklyRemainingCents = 20_004L,
        )
        assertEquals(4_000L, dailySafeCents(cappedByWeekly, today, isOverBudget = false))
    }

    // 16. 预测：FAST 且 elapsed >= 2 且非末日才非 null；netUsed * T / elapsed
    @Test
    fun `projected spend is computed only when FAST and 2 less-equal elapsed less than T`() {
        assertEquals(70_000L, projectedWeekSpendCents(20_000L, elapsedDays = 2, totalDays = 7, BudgetPaceStatus.FAST))
        assertNull(projectedWeekSpendCents(20_000L, elapsedDays = 1, totalDays = 7, BudgetPaceStatus.FAST))
        assertNull(projectedWeekSpendCents(20_000L, elapsedDays = 7, totalDays = 7, BudgetPaceStatus.FAST))
        assertNull(projectedWeekSpendCents(20_000L, elapsedDays = 2, totalDays = 7, BudgetPaceStatus.NORMAL))
        assertNull(projectedWeekSpendCents(20_000L, elapsedDays = 2, totalDays = 7, BudgetPaceStatus.OVER))
    }

    // 17. 大金额 Long 接近上限：判定不溢出
    @Test
    fun `huge long amounts near Long MAX_VALUE do not overflow paceStatus`() {
        val quota = Long.MAX_VALUE / 2L
        val usedNormal = quota / 4L // 25% on day 2 of 7 (< 43.6%)
        val usedFast = quota / 2L // 50% on day 2 of 7 (> 43.6%)

        assertEquals(
            BudgetPaceStatus.NORMAL,
            paceStatus(
                budgetConfigured = true,
                isOverBudget = false,
                quotaCents = quota,
                netUsedCents = usedNormal,
                elapsedDays = 2,
                totalDays = 7,
            ),
        )
        assertEquals(
            BudgetPaceStatus.FAST,
            paceStatus(
                budgetConfigured = true,
                isOverBudget = false,
                quotaCents = quota,
                netUsedCents = usedFast,
                elapsedDays = 2,
                totalDays = 7,
            ),
        )
    }

    // 18. 周基准：月预算 300000，2027-01 → 67741；2027-02 → 75000
    @Test
    fun `weekly trend budget reference scales by 7 over days in current month`() {
        assertEquals(
            67_741L,
            trendBudgetReferenceCents(300_000L, ReportPeriodType.WEEKLY, LocalDate.of(2027, 1, 15)),
        )
        assertEquals(
            75_000L,
            trendBudgetReferenceCents(300_000L, ReportPeriodType.WEEKLY, LocalDate.of(2027, 2, 15)),
        )
    }

    // 19. 纵轴 NONE：柱与均值逐值等于 legacy
    @Test
    fun `trend scale NONE preserves legacy fractions verbatim`() {
        val legacyBars = listOf(0.12f, 0.50f, 0.96f)
        val legacyMean = 0.42f
        val scaled = scaleTrendWithBudget(
            expenses = listOf(10_000L, 40_000L, 80_000L),
            periodType = ReportPeriodType.MONTHLY,
            budgetSnapshot = null,
            today = LocalDate.of(2027, 1, 15),
            legacyBarFractions = legacyBars,
            legacyMeanFraction = legacyMean,
        )
        assertEquals(BudgetLineMode.NONE, scaled.mode)
        assertEquals(legacyBars, scaled.barFractions)
        assertEquals(legacyMean, scaled.meanFraction)
        assertNull(scaled.budgetFraction)
        assertEquals("", scaled.budgetLegendText)
    }

    // 20. 纵轴 budget <= maxBar：柱与均值等于 legacy，预算线 = budget / maxBar，低于 0.08 也不抬高
    @Test
    fun `trend scale INSIDE when budget at most maxBar preserves legacy and allows budget below 0_08`() {
        val expenses = listOf(20_000L, 80_000L)
        val legacyBars = listOf(0.25f, 0.96f)
        val legacyMean = 0.625f
        val snapshot = snapshotWithBudget(4_000L) // 4_000 / 80_000 = 0.05 < 0.08
        val scaled = scaleTrendWithBudget(
            expenses = expenses,
            periodType = ReportPeriodType.MONTHLY,
            budgetSnapshot = snapshot,
            today = LocalDate.of(2027, 1, 15),
            legacyBarFractions = legacyBars,
            legacyMeanFraction = legacyMean,
        )
        assertEquals(BudgetLineMode.INSIDE, scaled.mode)
        assertEquals(legacyBars, scaled.barFractions)
        assertEquals(legacyMean, scaled.meanFraction)
        assertEquals(0.05f, scaled.budgetFraction!!, 0.0001f)
    }

    // 21. 纵轴 maxBar < budget <= 1.5 * maxBar：INSIDE，最高柱 >= 0.64
    @Test
    fun `trend scale INSIDE when budget between maxBar and 1_5x maxBar keeps max bar at least 0_64`() {
        val expenses = listOf(40_000L, 80_000L)
        val snapshot = snapshotWithBudget(120_000L) // exact 1.5x
        val scaled = scaleTrendWithBudget(
            expenses = expenses,
            periodType = ReportPeriodType.MONTHLY,
            budgetSnapshot = snapshot,
            today = LocalDate.of(2027, 1, 15),
            legacyBarFractions = listOf(0.50f, 0.96f),
            legacyMeanFraction = 0.75f,
        )
        assertEquals(BudgetLineMode.INSIDE, scaled.mode)
        assertTrue(scaled.barFractions.max() >= 0.64f)
        assertEquals(0.96f, scaled.budgetFraction!!, 0.0001f)
        assertEquals("当前月预算 ¥1,200.00", scaled.budgetLegendText)
    }

    // 22. 纵轴 budget > 1.5 * maxBar：PINNED_TOP，柱与均值等于 legacy
    @Test
    fun `trend scale PINNED_TOP when budget exceeds 1_5x maxBar keeps legacy bars and prefixes arrow`() {
        val expenses = listOf(40_000L, 80_000L)
        val legacyBars = listOf(0.50f, 0.96f)
        val legacyMean = 0.75f
        val snapshot = snapshotWithBudget(120_001L)
        val scaled = scaleTrendWithBudget(
            expenses = expenses,
            periodType = ReportPeriodType.MONTHLY,
            budgetSnapshot = snapshot,
            today = LocalDate.of(2027, 1, 15),
            legacyBarFractions = legacyBars,
            legacyMeanFraction = legacyMean,
        )
        assertEquals(BudgetLineMode.PINNED_TOP, scaled.mode)
        assertEquals(legacyBars, scaled.barFractions)
        assertEquals(legacyMean, scaled.meanFraction)
        assertNull(scaled.budgetFraction)
        assertEquals("↑ 当前月预算 ¥1,200.01", scaled.budgetLegendText)
    }

    // 23. 纵轴 maxBar = 0：INSIDE，柱 0.05，预算线 0.96
    @Test
    fun `trend scale when all expenses are zero places budget line at 0_96`() {
        val legacyBars = listOf(0.05f, 0.05f, 0.05f)
        val scaled = scaleTrendWithBudget(
            expenses = listOf(0L, 0L, 0L),
            periodType = ReportPeriodType.MONTHLY,
            budgetSnapshot = snapshotWithBudget(300_000L),
            today = LocalDate.of(2027, 1, 15),
            legacyBarFractions = legacyBars,
            legacyMeanFraction = 0f,
        )
        assertEquals(BudgetLineMode.INSIDE, scaled.mode)
        assertEquals(legacyBars, scaled.barFractions)
        assertEquals(0f, scaled.meanFraction)
        assertEquals(0.96f, scaled.budgetFraction!!, 0.0001f)
    }

    // 24. 年视图基准：等于 monthlyBudgetCents，不等于 * 12
    @Test
    fun `annual trend budget reference equals monthlyBudgetCents and not times 12`() {
        val today = LocalDate.of(2027, 1, 15)
        val ref = trendBudgetReferenceCents(300_000L, ReportPeriodType.ANNUAL, today)
        assertEquals(300_000L, ref)

        val scaled = scaleTrendWithBudget(
            expenses = listOf(200_000L, 350_000L),
            periodType = ReportPeriodType.ANNUAL,
            budgetSnapshot = snapshotWithBudget(300_000L),
            today = today,
            legacyBarFractions = listOf(200_000f / 350_000f, 0.96f),
            legacyMeanFraction = 275_000f / 350_000f,
        )
        assertEquals(BudgetLineMode.INSIDE, scaled.mode)
        assertEquals("当前月预算 ¥3,000.00", scaled.budgetLegendText)
    }

    private fun snapshotWithBudget(monthlyBudgetCents: Long): MonthlyBudgetSnapshot = MonthlyBudgetSnapshot(
        monthlyBudgetCents = monthlyBudgetCents,
        spentCents = 0L,
        remainingCents = monthlyBudgetCents,
        remainingDays = 15,
        weeklyQuotaCents = 0L,
        spentThisWeekCents = 0L,
        weeklyRemainingCents = 0L,
    )
}
