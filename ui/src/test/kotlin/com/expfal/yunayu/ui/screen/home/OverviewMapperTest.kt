package com.expfal.yunayu.ui.screen.home

import com.expfal.yunayu.domain.model.AccountBalance
import com.expfal.yunayu.domain.model.MonthlyBudgetSnapshot
import com.expfal.yunayu.domain.model.RecentTransaction
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetUiState
import com.expfal.yunayu.ui.screen.stream.StreamDrillRequest
import com.expfal.yunayu.ui.util.BudgetPaceStatus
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
    fun `planMondrianMosaic keeps right column at least 118dp for 80-20 pair`() {
        val plan = planMondrianMosaic(listOf(0.80f, 0.20f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Pair, plan.mode)
        assertEquals(118f, plan.rightWidthDp, 0.1f)
        assertEquals(163f, plan.leftWidthDp, 0.1f)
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
        assertTrue(plan.rightStackHeightsDp.all { it + 0.01f >= 72f })
    }

    @Test
    fun `planMondrianMosaic uses Column for 72-16-8-4`() {
        val plan = planMondrianMosaic(listOf(0.72f, 0.16f, 0.08f, 0.04f), canvasWidthDp = 284f)
        assertEquals(MondrianMode.Column, plan.mode)
        assertEquals(3, plan.rightStackHeightsDp.size)
        assertEquals(92.0f, plan.rightStackHeightsDp[0], 0.1f)
        assertEquals(72.0f, plan.rightStackHeightsDp[1], 0.1f)
        assertEquals(72.0f, plan.rightStackHeightsDp[2], 0.1f)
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

    @Test
    fun `right column scales to 40 percent on wide canvas`() {
        val plan = planMondrianMosaic(listOf(0.49f, 0.32f, 0.11f, 0.08f), canvasWidthDp = 336f)
        assertEquals(MondrianMode.Column, plan.mode)
        assertEquals(133.2f, plan.rightWidthDp, 0.1f)
        assertEquals(199.8f, plan.leftWidthDp, 0.1f)
    }

    @Test
    fun `right column keeps 118dp minimum on 360dp canvas`() {
        val colPlan = planMondrianMosaic(listOf(0.49f, 0.32f, 0.11f, 0.08f), canvasWidthDp = 284f)
        assertEquals(118f, colPlan.rightWidthDp, 0.01f)

        val triplePlan = planMondrianMosaic(listOf(0.60f, 0.25f, 0.15f), canvasWidthDp = 284f)
        assertEquals(118f, triplePlan.rightWidthDp, 0.01f)
    }

    @Test
    fun `right column is capped at 156dp`() {
        val plan = planMondrianMosaic(listOf(0.49f, 0.32f, 0.11f, 0.08f), canvasWidthDp = 600f)
        assertEquals(156f, plan.rightWidthDp, 0.01f)
    }

    @Test
    fun `column canvas grows with available height up to 460`() {
        val midPlan = planMondrianMosaic(
            shares = listOf(0.49f, 0.32f, 0.11f, 0.08f),
            canvasWidthDp = 336f,
            availableCanvasHeightDp = 409f,
        )
        assertEquals(409f, midPlan.canvasHeightDp, 0.1f)

        val maxPlan = planMondrianMosaic(
            shares = listOf(0.49f, 0.32f, 0.11f, 0.08f),
            canvasWidthDp = 336f,
            availableCanvasHeightDp = 505f,
        )
        assertEquals(460f, maxPlan.canvasHeightDp, 0.1f)
    }

    @Test
    fun `column canvas never shrinks below 240`() {
        val plan = planMondrianMosaic(
            shares = listOf(0.49f, 0.32f, 0.11f, 0.08f),
            canvasWidthDp = 284f,
            availableCanvasHeightDp = 180f,
        )
        assertEquals(240f, plan.canvasHeightDp, 0.1f)
    }

    @Test
    fun `stagger rows keep 104 to 96 ratio when canvas grows`() {
        val plan = planMondrianMosaic(
            shares = listOf(0.28f, 0.26f, 0.24f, 0.22f),
            canvasWidthDp = 336f,
            availableCanvasHeightDp = 400f,
        )
        assertEquals(MondrianMode.Stagger, plan.mode)
        assertEquals(400f, plan.canvasHeightDp, 0.1f)
        assertEquals(206.44f, plan.topRowHeightDp, 0.1f)
        assertEquals(190.56f, plan.bottomRowHeightDp, 0.1f)
    }

    @Test
    fun `min segment height is 72 at canvas 240 and 90 at canvas 460`() {
        assertEquals(60f, mosaicMinSegmentHeightDp(208f, 1f), 0.01f)
        assertEquals(72f, mosaicMinSegmentHeightDp(240f, 1f), 0.01f)
        assertEquals(90f, mosaicMinSegmentHeightDp(460f, 1f), 0.01f)
    }

    @Test
    fun `available canvas height subtracts chrome`() {
        val withoutBackup = availableCanvasHeightDp(
            viewportHeightDp = 560f,
            fontScale = 1f,
            showBackupReminder = false,
        )
        assertEquals(397f, withoutBackup, 0.1f)

        val withBackup = availableCanvasHeightDp(
            viewportHeightDp = 560f,
            fontScale = 1f,
            showBackupReminder = true,
        )
        assertEquals(353f, withBackup, 0.1f)
    }

    @Test
    fun `fontScale above 1 scales minimum canvas height`() {
        val plan = planMondrianMosaic(
            shares = listOf(0.49f, 0.32f, 0.11f, 0.08f),
            canvasWidthDp = 284f,
            fontScale = 1.3f,
            availableCanvasHeightDp = 100f,
        )
        assertEquals(312f, plan.canvasHeightDp, 0.1f)
    }

    @Test
    fun `five expenses are all mapped individually`() {
        val homeState = HomeUiState(
            loading = false,
            accountsReady = true,
            heldCents = 100_000L,
            recent = listOf(
                RecentTransaction(1L, 13_500L, TransactionType.EXPENSE, "订阅", millis(thursday), "订阅：Google AI Pro"),
                RecentTransaction(2L, 8_970L, TransactionType.EXPENSE, "餐饮", millis(thursday), "晚餐 KFC"),
                RecentTransaction(3L, 3_000L, TransactionType.EXPENSE, "娱乐", millis(thursday), "追放 月卡"),
                RecentTransaction(4L, 1_600L, TransactionType.EXPENSE, "餐饮", millis(thursday), "午餐 青椒肉丝盖饭"),
                RecentTransaction(5L, 700L, TransactionType.EXPENSE, "日用", millis(thursday), "矿泉水"),
            ),
        )
        val budgetState = MonthlyBudgetUiState(loading = false, budgetCents = 0L, snapshot = null)
        val result = mapToOverviewUiState(homeState, budgetState, fundsExpanded = false, today = thursday, zoneId = zone)

        assertEquals(5, result.weightBlocks.size)
        assertTrue(result.weightBlocks.none { it.isRemainder })
        assertTrue(result.weightBlocks.all { it.transactionId != null })
    }

    @Test
    fun `six expenses map top four plus remainder`() {
        val homeState = HomeUiState(
            loading = false,
            accountsReady = true,
            heldCents = 100_000L,
            recent = listOf(
                RecentTransaction(1L, 13_500L, TransactionType.EXPENSE, "订阅", millis(thursday), "一"),
                RecentTransaction(2L, 8_970L, TransactionType.EXPENSE, "餐饮", millis(thursday), "二"),
                RecentTransaction(3L, 3_000L, TransactionType.EXPENSE, "娱乐", millis(thursday), "三"),
                RecentTransaction(4L, 1_600L, TransactionType.EXPENSE, "餐饮", millis(thursday), "四"),
                RecentTransaction(5L, 500L, TransactionType.EXPENSE, "日用", millis(thursday), "五"),
                RecentTransaction(6L, 200L, TransactionType.EXPENSE, "日用", millis(thursday), "六"),
            ),
        )
        val budgetState = MonthlyBudgetUiState(loading = false, budgetCents = 0L, snapshot = null)
        val result = mapToOverviewUiState(homeState, budgetState, fundsExpanded = false, today = thursday, zoneId = zone)

        assertEquals(5, result.weightBlocks.size)
        val remainder = result.weightBlocks[4]
        assertTrue(remainder.isRemainder)
        assertEquals(2, remainder.remainderCount)
        assertEquals("其余 2 笔", remainder.title)
        assertEquals("-¥7.00", remainder.amountText)
    }

    @Test
    fun `largest remainder percentages sum to 100`() {
        val percents = largestRemainderPercents(
            parts = listOf(13_500L, 8_970L, 3_000L, 1_600L, 700L),
            denom = 27_770L,
        )
        assertEquals(listOf(49, 32, 11, 6, 2), percents)
        assertEquals(100, percents.sum())
    }

    @Test
    fun `remainder block has null transactionId`() {
        val homeState = HomeUiState(
            loading = false,
            accountsReady = true,
            heldCents = 100_000L,
            recent = (1L..6L).map { idx ->
                RecentTransaction(idx, (7L - idx) * 1_000L, TransactionType.EXPENSE, "餐饮", millis(thursday), "消费$idx")
            },
        )
        val budgetState = MonthlyBudgetUiState(loading = false, budgetCents = 0L, snapshot = null)
        val result = mapToOverviewUiState(homeState, budgetState, fundsExpanded = false, today = thursday, zoneId = zone)

        assertEquals(5, result.weightBlocks.size)
        assertTrue(result.weightBlocks[4].isRemainder)
        assertNull(result.weightBlocks[4].transactionId)
    }

    @Test
    fun `displayed share fractions sum to one`() {
        val homeState = HomeUiState(
            loading = false,
            accountsReady = true,
            heldCents = 100_000L,
            recent = listOf(
                RecentTransaction(1L, 13_500L, TransactionType.EXPENSE, "订阅", millis(thursday), "一"),
                RecentTransaction(2L, 8_970L, TransactionType.EXPENSE, "餐饮", millis(thursday), "二"),
                RecentTransaction(3L, 3_000L, TransactionType.EXPENSE, "娱乐", millis(thursday), "三"),
                RecentTransaction(4L, 1_600L, TransactionType.EXPENSE, "餐饮", millis(thursday), "四"),
                RecentTransaction(5L, 500L, TransactionType.EXPENSE, "日用", millis(thursday), "五"),
                RecentTransaction(6L, 200L, TransactionType.EXPENSE, "日用", millis(thursday), "六"),
            ),
        )
        val budgetState = MonthlyBudgetUiState(loading = false, budgetCents = 0L, snapshot = null)
        val result = mapToOverviewUiState(homeState, budgetState, fundsExpanded = false, today = thursday, zoneId = zone)

        val shareSum = result.weightBlocks.sumOf { it.shareFraction.toDouble() }.toFloat()
        assertEquals(1f, shareSum, 0.001f)
    }

    @Test
    fun `five skewed uses FiveColumn`() {
        val shares = listOf(
            13_500f / 27_770f,
            8_970f / 27_770f,
            3_000f / 27_770f,
            1_600f / 27_770f,
            700f / 27_770f,
        )
        val plan = planMondrianMosaic(shares, canvasWidthDp = 284f)
        assertEquals(MondrianMode.FiveColumn, plan.mode)
        assertEquals(293f, plan.canvasHeightDp, 0.1f)
    }

    @Test
    fun `five even uses FiveSplit`() {
        val plan = planMondrianMosaic(
            shares = listOf(0.24f, 0.22f, 0.20f, 0.18f, 0.16f),
            canvasWidthDp = 336f,
            availableCanvasHeightDp = 460f,
        )
        assertEquals(MondrianMode.FiveSplit, plan.mode)
        assertEquals(460f, plan.canvasHeightDp, 0.1f)
        assertEquals(2, plan.leftStackHeightsDp.size)
        assertEquals(3, plan.rightStackHeightsDp.size)
        assertTrue(plan.leftStackHeightsDp[0] != plan.rightStackHeightsDp[0])
    }

    @Test
    fun `five column segments respect minimum height`() {
        val shares = listOf(
            13_500f / 27_770f,
            8_970f / 27_770f,
            3_000f / 27_770f,
            1_600f / 27_770f,
            700f / 27_770f,
        )
        val compactPlan = planMondrianMosaic(shares, canvasWidthDp = 284f, availableCanvasHeightDp = 293f)
        assertEquals(4, compactPlan.rightStackHeightsDp.size)
        assertTrue(compactPlan.rightStackHeightsDp.all { it + 0.01f >= 72f })

        val tallPlan = planMondrianMosaic(shares, canvasWidthDp = 336f, availableCanvasHeightDp = 500f)
        assertEquals(4, tallPlan.rightStackHeightsDp.size)
        assertTrue(tallPlan.rightStackHeightsDp.all { it + 0.01f >= 90f })

        // Boundary 360-365dp must not throw when minSeg transitions from 72 to 90
        val boundaryPlan = planMondrianMosaic(shares, canvasWidthDp = 336f, availableCanvasHeightDp = 362f)
        assertEquals(4, boundaryPlan.rightStackHeightsDp.size)
        assertEquals(357f, boundaryPlan.rightStackHeightsDp.sum(), 0.1f)
    }

    @Test
    fun `resolveOverviewBlockClick drills into weekly expenses for remainder with valid range`() {
        val block = ExpenseWeightBlock(
            title = "其余 2 笔",
            percentText = "5%",
            amountText = "-¥7.00",
            barFraction = 0.05f,
            transactionId = null,
            shareFraction = 0.05f,
            isRemainder = true,
            remainderCount = 2,
        )
        val weekStartMs = 1_766_880_000_000L
        val weekEndMs = weekStartMs + 7L * 24L * 60L * 60L * 1000L

        val action = resolveOverviewBlockClick(block, weekStartMs, weekEndMs)

        assertEquals(
            OverviewBlockClickAction.DrillToStream(
                StreamDrillRequest(
                    startMs = weekStartMs,
                    endMs = weekEndMs,
                    typeFilter = TransactionType.EXPENSE,
                ),
            ),
            action,
        )
    }

    @Test
    fun `resolveOverviewBlockClick opens stream for remainder with invalid range`() {
        val block = ExpenseWeightBlock(
            title = "其余 2 笔",
            percentText = "5%",
            amountText = "-¥7.00",
            barFraction = 0.05f,
            transactionId = null,
            shareFraction = 0.05f,
            isRemainder = true,
            remainderCount = 2,
        )
        val weekStartMs = 1_766_880_000_000L

        assertEquals(
            OverviewBlockClickAction.OpenStream,
            resolveOverviewBlockClick(block, weekStartMs, weekStartMs),
        )
        assertEquals(
            OverviewBlockClickAction.OpenStream,
            resolveOverviewBlockClick(block, weekStartMs, weekStartMs - 1L),
        )
    }

    @Test
    fun `resolveOverviewBlockClick opens edit for individual fifth expense`() {
        val block = ExpenseWeightBlock(
            title = "矿泉水",
            percentText = "2%",
            amountText = "-¥7.00",
            barFraction = 0.05f,
            transactionId = 5L,
            shareFraction = 0.025f,
            isRemainder = false,
            remainderCount = 0,
        )
        val weekStartMs = 1_766_880_000_000L
        val weekEndMs = weekStartMs + 7L * 24L * 60L * 60L * 1000L

        val action = resolveOverviewBlockClick(block, weekStartMs, weekEndMs)

        assertEquals(OverviewBlockClickAction.EditTransaction(5L), action)
    }

    @Test
    fun `maps pacing status and texts across normal fast over and unset budget states`() {
        val wednesday = LocalDate.of(2026, 12, 30) // budget week 12-28..01-01: T=4, elapsed=3, daysLeft=2
        val homeState = HomeUiState(loading = false, accountsReady = true, heldCents = 100_000L)

        // NORMAL: 25% used on day 3 of 4 (time 75%)
        val normalBudget = MonthlyBudgetUiState(
            loading = false,
            budgetCents = 200_000L,
            snapshot = MonthlyBudgetSnapshot(
                monthlyBudgetCents = 200_000L,
                spentCents = 10_000L,
                remainingCents = 190_000L,
                remainingDays = 2,
                weeklyQuotaCents = 40_000L,
                spentThisWeekCents = 10_000L,
                weeklyRemainingCents = 30_000L,
            ),
        )
        val normalUi = mapToOverviewUiState(homeState, normalBudget, false, today = wednesday, zoneId = zone)
        val normalPacing = requireNotNull(normalUi.pacing)
        assertEquals(BudgetPaceStatus.NORMAL, normalPacing.status)
        assertEquals("节奏正常", normalPacing.leftText)
        assertEquals("日均 ¥150.00", normalPacing.rightText)

        // FAST: Tuesday (elapsed=2, T=7) with 60% used (> 2/7 + 0.15 = 43.6%)
        val tuesdayMidMonth = LocalDate.of(2026, 3, 10)
        val fastBudget = MonthlyBudgetUiState(
            loading = false,
            budgetCents = 200_000L,
            snapshot = MonthlyBudgetSnapshot(
                monthlyBudgetCents = 200_000L,
                spentCents = 60_000L,
                remainingCents = 140_000L,
                remainingDays = 22,
                weeklyQuotaCents = 100_000L,
                spentThisWeekCents = 60_000L,
                weeklyRemainingCents = 40_000L,
            ),
        )
        val fastUi = mapToOverviewUiState(homeState, fastBudget, false, today = tuesdayMidMonth, zoneId = zone)
        val fastPacing = requireNotNull(fastUi.pacing)
        assertEquals(BudgetPaceStatus.FAST, fastPacing.status)
        assertEquals("偏快", fastPacing.leftText)
        assertEquals("照此约 ¥2,100.00", fastPacing.rightText)

        // OVER
        val overBudget = MonthlyBudgetUiState(
            loading = false,
            budgetCents = 200_000L,
            snapshot = MonthlyBudgetSnapshot(
                monthlyBudgetCents = 200_000L,
                spentCents = 70_000L,
                remainingCents = 130_000L,
                remainingDays = 2,
                weeklyQuotaCents = 60_000L,
                spentThisWeekCents = 70_000L,
                weeklyRemainingCents = 0L,
            ),
        )
        val overUi = mapToOverviewUiState(homeState, overBudget, false, today = wednesday, zoneId = zone)
        val overPacing = requireNotNull(overUi.pacing)
        assertEquals(BudgetPaceStatus.OVER, overPacing.status)
        assertEquals("本周已超", overPacing.leftText)
        assertEquals("日均 ¥0.00", overPacing.rightText)

        // UNSET
        val unsetBudget = MonthlyBudgetUiState(loading = false, budgetCents = 0L, snapshot = null)
        val unsetUi = mapToOverviewUiState(homeState, unsetBudget, false, today = wednesday, zoneId = zone)
        assertNull(unsetUi.pacing)
    }
}
