package com.expfal.yunayu.ui.screen.report

import com.expfal.yunayu.domain.report.model.ReportPeriodType
import com.expfal.yunayu.domain.stats.PeriodStats
import com.expfal.yunayu.domain.stats.PeriodTrendPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId

class ReportHeatmapTest {

    @Test
    fun `grid length matches 4 5 and 6 row months including leap february`() {
        val today = LocalDate.of(2027, 6, 1)

        assertEquals(28, buildMonthHeatmapCells(LocalDate.of(2027, 2, 1), emptyMap(), today).size)
        val leapFeb = buildMonthHeatmapCells(LocalDate.of(2024, 2, 1), emptyMap(), today)
        assertEquals(35, leapFeb.size)
        assertTrue(leapFeb.any { it.date == LocalDate.of(2024, 2, 29) && it.dayOfMonth == 29 })

        assertEquals(35, buildMonthHeatmapCells(LocalDate.of(2026, 2, 1), emptyMap(), today).size)
        assertEquals(35, buildMonthHeatmapCells(LocalDate.of(2027, 1, 1), emptyMap(), today).size)
        assertEquals(42, buildMonthHeatmapCells(LocalDate.of(2026, 8, 1), emptyMap(), today).size)
        assertEquals(42, buildMonthHeatmapCells(LocalDate.of(2026, 11, 1), emptyMap(), today).size)
    }

    @Test
    fun `monday first places day 1 at leading index`() {
        val today = LocalDate.of(2027, 6, 1)

        val feb2027 = buildMonthHeatmapCells(LocalDate.of(2027, 2, 1), emptyMap(), today)
        assertEquals(LocalDate.of(2027, 2, 1), feb2027.first().date)
        assertEquals(1, feb2027.first().dayOfMonth)
        assertEquals(28, feb2027.last().dayOfMonth)

        val nov2026 = buildMonthHeatmapCells(LocalDate.of(2026, 11, 1), emptyMap(), today)
        assertTrue(nov2026.take(6).all { it.date == null && it.dayOfMonth == 0 })
        assertEquals(LocalDate.of(2026, 11, 1), nov2026[6].date)
        assertEquals(1, nov2026[6].dayOfMonth)
        assertEquals(42, nov2026.size)
        assertEquals(6, nov2026.chunked(7).size)
    }

    @Test
    fun `leading plus days plus trailing equals rows times 7`() {
        val today = LocalDate.of(2027, 6, 1)
        val months = listOf(
            LocalDate.of(2027, 2, 1),
            LocalDate.of(2024, 2, 1),
            LocalDate.of(2026, 8, 1),
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2027, 1, 1),
        )
        months.forEach { monthStart ->
            val cells = buildMonthHeatmapCells(monthStart, emptyMap(), today)
            val rows = cells.chunked(7)
            assertTrue(rows.size in 4..6)
            assertTrue(rows.all { it.size == 7 })
            val leading = monthStart.dayOfWeek.value - 1
            val daysInMonth = monthStart.lengthOfMonth()
            val trailing = cells.drop(leading + daysInMonth).size
            assertEquals(rows.size * 7, leading + daysInMonth + trailing)
            assertEquals(daysInMonth, cells.count { it.date != null })
        }
    }

    @Test
    fun `isToday and isFuture handle past current and future months`() {
        val monthStart = LocalDate.of(2027, 1, 1)

        val pastMonthCells = buildMonthHeatmapCells(monthStart, emptyMap(), LocalDate.of(2027, 2, 10))
            .filter { it.date != null }
        assertTrue(pastMonthCells.none { it.isToday })
        assertTrue(pastMonthCells.none { it.isFuture })

        val currentMonthCells = buildMonthHeatmapCells(monthStart, emptyMap(), LocalDate.of(2027, 1, 15))
            .filter { it.date != null }
        assertEquals(1, currentMonthCells.count { it.isToday })
        assertTrue(currentMonthCells.first { it.dayOfMonth == 15 }.isToday)
        assertFalse(currentMonthCells.first { it.dayOfMonth == 15 }.isFuture)
        assertTrue(currentMonthCells.filter { it.dayOfMonth < 15 }.none { it.isFuture })
        assertTrue(currentMonthCells.filter { it.dayOfMonth > 15 }.all { it.isFuture })

        val futureMonthCells = buildMonthHeatmapCells(monthStart, emptyMap(), LocalDate.of(2026, 12, 20))
            .filter { it.date != null }
        assertTrue(futureMonthCells.none { it.isToday })
        assertTrue(futureMonthCells.all { it.isFuture })
    }

    @Test
    fun `heatmapLevels matches spec sample table and stays in 1 to 4`() {
        assertTrue(heatmapLevels(emptyMap()).isEmpty())
        assertTrue(heatmapLevels(mapOf(1 to 0L, 2 to 0L)).isEmpty())

        assertEquals(mapOf(1 to 4), heatmapLevels(mapOf(1 to 8_800L)))

        assertEquals(
            mapOf(1 to 2, 2 to 2, 3 to 2),
            heatmapLevels(mapOf(1 to 3_000L, 2 to 3_000L, 3 to 3_000L)),
        )

        assertEquals(
            mapOf(1 to 1, 2 to 4),
            heatmapLevels(mapOf(1 to 2_000L, 2 to 8_000L)),
        )

        assertEquals(
            mapOf(1 to 1, 2 to 3, 3 to 4),
            heatmapLevels(mapOf(1 to 1_000L, 2 to 2_000L, 3 to 3_000L)),
        )

        assertEquals(
            mapOf(1 to 1, 2 to 2, 3 to 3, 4 to 4),
            heatmapLevels(mapOf(1 to 1_000L, 2 to 2_000L, 3 to 3_000L, 4 to 4_000L)),
        )

        assertEquals(
            mapOf(1 to 2, 2 to 2, 3 to 2, 4 to 4),
            heatmapLevels(mapOf(1 to 2_000L, 2 to 2_000L, 3 to 2_000L, 4 to 300_000L)),
        )

        val outlierDaily = (1..20).associateWith { day -> (20L + day) * 100L } + (21 to 300_000L)
        val outlierLevels = heatmapLevels(outlierDaily)
        assertTrue(outlierLevels.values.all { it in 1..4 })
        assertEquals(4, outlierLevels[21])
        val routineLevels = (1..20).mapNotNull { outlierLevels[it] }.toSet()
        assertTrue(routineLevels.containsAll(setOf(1, 2, 3, 4)))
    }

    @Test
    fun `isClickable is true only for non-future in-month days with expense`() {
        val cells = buildMonthHeatmapCells(
            monthStart = LocalDate.of(2027, 1, 1),
            dailyExpenseCents = mapOf(
                5 to 1_200L,
                15 to 2_400L,
                20 to 9_900L,
            ),
            today = LocalDate.of(2027, 1, 15),
        )

        val outOfMonth = cells.first { it.date == null }
        val pastWithExpense = cells.first { it.dayOfMonth == 5 }
        val pastNoExpense = cells.first { it.dayOfMonth == 6 }
        val todayWithExpense = cells.first { it.dayOfMonth == 15 }
        val futureWithExpense = cells.first { it.dayOfMonth == 20 }
        val futureNoExpense = cells.first { it.dayOfMonth == 21 }

        assertFalse(outOfMonth.isClickable)
        assertTrue(pastWithExpense.isClickable)
        assertFalse(pastNoExpense.isClickable)
        assertTrue(todayWithExpense.isClickable)
        assertFalse(futureWithExpense.isClickable)
        assertFalse(futureNoExpense.isClickable)
    }

    @Test
    fun `heatmapDayWindow uses half-open day bounds across month and year boundaries`() {
        val zone = ZoneId.systemDefault()

        val midMonth = LocalDate.of(2027, 1, 15)
        val (midStart, midEnd) = heatmapDayWindow(midMonth, zone)
        assertEquals(midMonth.atStartOfDay(zone).toInstant().toEpochMilli(), midStart)
        assertEquals(LocalDate.of(2027, 1, 16).atStartOfDay(zone).toInstant().toEpochMilli(), midEnd)
        assertTrue(midStart < midEnd)

        val leapEnd = LocalDate.of(2024, 2, 29)
        val (leapStartMs, leapEndMs) = heatmapDayWindow(leapEnd, zone)
        assertEquals(LocalDate.of(2024, 3, 1).atStartOfDay(zone).toInstant().toEpochMilli(), leapEndMs)
        assertTrue(leapStartMs < leapEndMs)

        val yearEnd = LocalDate.of(2026, 12, 31)
        val (yearStartMs, yearEndMs) = heatmapDayWindow(yearEnd, zone)
        assertEquals(LocalDate.of(2027, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli(), yearEndMs)
        assertTrue(yearStartMs < yearEndMs)
    }

    @Test
    fun `mapStatsToSwissUiState populates heatmap only for monthly period`() {
        val today = LocalDate.of(2027, 1, 15)
        val monthlyState = mapStatsToSwissUiState(
            stats = baseStats(
                periodType = ReportPeriodType.MONTHLY,
                anchorDate = LocalDate.of(2027, 1, 1),
                dailyExpenseCents = mapOf(3 to 1_500L, 15 to 3_000L),
            ),
            today = today,
        )
        val heatmap = monthlyState.heatmap
        assertNotNull(heatmap)
        assertEquals(LocalDate.of(2027, 1, 1), heatmap?.monthStart)
        assertEquals(35, heatmap?.cells?.size)
        assertEquals(2, heatmap?.activeDays)
        assertFalse(heatmap!!.incomeOnly)

        val incomeOnlyState = mapStatsToSwissUiState(
            stats = baseStats(
                periodType = ReportPeriodType.MONTHLY,
                anchorDate = LocalDate.of(2027, 1, 1),
                incomeCents = 80_000L,
                expenseCents = 0L,
                dailyExpenseCents = emptyMap(),
            ),
            today = today,
        )
        val incomeOnlyHeatmap = incomeOnlyState.heatmap
        assertNotNull(incomeOnlyHeatmap)
        assertTrue(incomeOnlyHeatmap!!.incomeOnly)
        assertEquals(0, incomeOnlyHeatmap.activeDays)

        val weeklyState = mapStatsToSwissUiState(
            stats = baseStats(
                periodType = ReportPeriodType.WEEKLY,
                anchorDate = LocalDate.of(2027, 1, 11),
                dailyExpenseCents = mapOf(11 to 1_000L),
            ),
            today = today,
        )
        assertNull(weeklyState.heatmap)

        val annualState = mapStatsToSwissUiState(
            stats = baseStats(
                periodType = ReportPeriodType.ANNUAL,
                anchorDate = LocalDate.of(2027, 1, 1),
                dailyExpenseCents = mapOf(11 to 1_000L),
            ),
            today = today,
        )
        assertNull(annualState.heatmap)
    }

    @Test
    fun `buildHeatmapCellDescription follows accessibility format`() {
        val date = LocalDate.of(2027, 1, 15)
        assertEquals(
            "2027年1月15日，支出 ¥89.70，点击查看当日流水",
            buildHeatmapCellDescription(
                HeatmapCell(date, 15, 8_970L, level = 2, isToday = false, isFuture = false),
                date,
            ),
        )
        assertEquals(
            "今天，2027年1月15日，支出 ¥89.70，点击查看当日流水",
            buildHeatmapCellDescription(
                HeatmapCell(date, 15, 8_970L, level = 2, isToday = true, isFuture = false),
                date,
            ),
        )
        assertEquals(
            "2027年1月16日，无支出",
            buildHeatmapCellDescription(
                HeatmapCell(LocalDate.of(2027, 1, 16), 16, 0L, level = 0, isToday = false, isFuture = false),
                LocalDate.of(2027, 1, 16),
            ),
        )
        assertEquals(
            "2027年1月20日，未来日期",
            buildHeatmapCellDescription(
                HeatmapCell(LocalDate.of(2027, 1, 20), 20, 0L, level = 0, isToday = false, isFuture = true),
                LocalDate.of(2027, 1, 20),
            ),
        )
    }

    private fun baseStats(
        periodType: ReportPeriodType,
        anchorDate: LocalDate,
        incomeCents: Long = 100_000L,
        expenseCents: Long = 50_000L,
        dailyExpenseCents: Map<Int, Long> = emptyMap(),
    ): PeriodStats = PeriodStats(
        periodType = periodType,
        periodKey = "2027-01",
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
        expenseDeltaPercent = null,
        trend = listOf(
            PeriodTrendPoint("2027-01", "1月", anchorDate, expenseCents, true),
        ),
        categories = emptyList(),
        expenseRootCategories = emptyList(),
        incomeCategories = emptyList(),
        topExpenses = emptyList(),
        dailyExpenseCents = dailyExpenseCents,
    )
}
