package com.expfal.yunayu.ui.util

import com.expfal.yunayu.domain.model.MonthlyBudgetSnapshot
import com.expfal.yunayu.domain.report.model.ReportPeriodType
import java.math.BigInteger
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 预算周节奏四态（加上未设预算 [UNSET]）。 */
enum class BudgetPaceStatus {
    UNSET,
    NO_QUOTA,
    NORMAL,
    FAST,
    OVER,
}

/** 「览」页预算节奏标尺的纯 UI 模型。 */
data class OverviewPacingUi(
    val status: BudgetPaceStatus,
    val spendFillFraction: Float,
    val timeTickFraction: Float,
    val leftText: String,
    val rightText: String,
    val contentDescription: String,
)

/** 「统」页趋势图预算基准线展示模式。 */
internal enum class BudgetLineMode {
    NONE,
    INSIDE,
    PINNED_TOP,
}

/** 「统」页趋势图预算基准线缩放结果。 */
internal data class TrendBudgetScale(
    val mode: BudgetLineMode,
    val barFractions: List<Float>,
    val meanFraction: Float,
    val budgetFraction: Float?,
    val budgetLegendText: String,
)

internal const val PACE_FAST_MARGIN_PERCENT = 15L

private const val PERCENT_SCALE = 100L
private const val DAYS_IN_WEEK = 7L
private const val TREND_BAR_MIN_POSITIVE_FRACTION = 0.12f
private const val TREND_BAR_ZERO_FRACTION = 0.05f
private const val TREND_BAR_MAX_FRACTION = 0.96f
private const val TREND_MEAN_MIN_POSITIVE_FRACTION = 0.08f

/** 预算周起点：`[max(本周一, 本月1日), min(下周一, 下月1日))`。 */
internal fun budgetWeekStart(today: LocalDate): LocalDate =
    maxOf(today.with(DayOfWeek.MONDAY), today.withDayOfMonth(1))

/** 预算周排他终点：`min(下周一, 下月1日)`。 */
internal fun budgetWeekEndExclusive(today: LocalDate): LocalDate =
    minOf(today.with(DayOfWeek.MONDAY).plusDays(DAYS_IN_WEEK), today.withDayOfMonth(1).plusMonths(1))

/** 预算周总天数，范围 `1..7`。 */
internal fun budgetWeekTotalDays(today: LocalDate): Int =
    ChronoUnit.DAYS.between(budgetWeekStart(today), budgetWeekEndExclusive(today)).toInt()

/** 含今天的预算周剩余天数，范围 `1..T`。 */
internal fun budgetWeekDaysLeft(today: LocalDate): Int =
    ChronoUnit.DAYS.between(today, budgetWeekEndExclusive(today)).toInt().coerceAtLeast(1)

/** 含今天的预算周已过天数，范围 `1..T`。 */
internal fun budgetWeekElapsedDays(today: LocalDate): Int =
    ChronoUnit.DAYS.between(budgetWeekStart(today), today).toInt() + 1

/** 本周净消耗（分），对齐周额度与本周抵消收入。 */
internal fun netUsedWeekCents(
    snapshot: MonthlyBudgetSnapshot,
    isOverBudget: Boolean,
): Long {
    val quota = snapshot.weeklyQuotaCents
    if (quota <= 0L) return snapshot.spentThisWeekCents.coerceAtLeast(0L)
    return when {
        snapshot.weeklyRemainingCents > 0L -> (quota - snapshot.weeklyRemainingCents).coerceAtLeast(0L)
        isOverBudget -> snapshot.spentThisWeekCents.coerceAtLeast(0L)
        else -> quota
    }
}

/** 判定预算节奏状态：首日（`elapsedDays < 2`）不报偏快，使用 `BigInteger` 交叉相乘防止溢出与浮点抖动。 */
internal fun paceStatus(
    budgetConfigured: Boolean,
    isOverBudget: Boolean,
    quotaCents: Long,
    netUsedCents: Long,
    elapsedDays: Int,
    totalDays: Int,
): BudgetPaceStatus {
    if (!budgetConfigured) return BudgetPaceStatus.UNSET
    if (quotaCents <= 0L) return BudgetPaceStatus.NO_QUOTA
    if (isOverBudget) return BudgetPaceStatus.OVER
    val fast = elapsedDays >= 2 &&
        totalDays > 0 &&
        netUsedCents > 0L &&
        BigInteger.valueOf(netUsedCents) * BigInteger.valueOf(totalDays.toLong() * PERCENT_SCALE) >
        BigInteger.valueOf(quotaCents) * BigInteger.valueOf(
            elapsedDays.toLong() * PERCENT_SCALE + PACE_FAST_MARGIN_PERCENT * totalDays.toLong(),
        )
    return if (fast) BudgetPaceStatus.FAST else BudgetPaceStatus.NORMAL
}

/** 计算含今天的预算周日均安全可花额（分），向下取整。 */
internal fun dailySafeCents(
    snapshot: MonthlyBudgetSnapshot,
    today: LocalDate,
    isOverBudget: Boolean,
): Long {
    if (isOverBudget) return 0L
    val pool = minOf(snapshot.weeklyRemainingCents, snapshot.remainingCents).coerceAtLeast(0L)
    return pool / budgetWeekDaysLeft(today).coerceAtLeast(1)
}

/** 仅在 `FAST` 且 `2 <= elapsed < T` 时给出线性烧钱预测（分）；其余情况返回 `null`。 */
internal fun projectedWeekSpendCents(
    netUsedCents: Long,
    elapsedDays: Int,
    totalDays: Int,
    status: BudgetPaceStatus = BudgetPaceStatus.FAST,
): Long? {
    if (status != BudgetPaceStatus.FAST) return null
    if (elapsedDays < 2 || elapsedDays >= totalDays) return null
    if (netUsedCents <= 0L) return null
    val projected = BigInteger.valueOf(netUsedCents)
        .multiply(BigInteger.valueOf(totalDays.toLong()))
        .divide(BigInteger.valueOf(elapsedDays.toLong()))
    return if (projected > BigInteger.valueOf(Long.MAX_VALUE)) {
        Long.MAX_VALUE
    } else {
        projected.toLong()
    }
}

/** 构建「览」页预算节奏标尺 UI 模型；未设预算时返回 `null`。 */
internal fun buildOverviewPacing(
    snapshot: MonthlyBudgetSnapshot?,
    budgetConfigured: Boolean,
    isOverBudget: Boolean,
    today: LocalDate,
): OverviewPacingUi? {
    if (!budgetConfigured || snapshot == null) return null
    val totalDays = budgetWeekTotalDays(today).coerceAtLeast(1)
    val elapsedDays = budgetWeekElapsedDays(today).coerceIn(1, totalDays)
    val timeTickFraction = (elapsedDays.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
    val quotaCents = snapshot.weeklyQuotaCents
    val netUsedCents = netUsedWeekCents(snapshot, isOverBudget)
    val status = paceStatus(
        budgetConfigured = true,
        isOverBudget = isOverBudget,
        quotaCents = quotaCents,
        netUsedCents = netUsedCents,
        elapsedDays = elapsedDays,
        totalDays = totalDays,
    )
    if (status == BudgetPaceStatus.UNSET) return null

    val spendFillFraction = when (status) {
        BudgetPaceStatus.OVER -> 1f
        BudgetPaceStatus.NO_QUOTA -> 0f
        BudgetPaceStatus.NORMAL, BudgetPaceStatus.FAST ->
            (netUsedCents.toFloat() / quotaCents.toFloat()).coerceIn(0f, 1f)
        BudgetPaceStatus.UNSET -> 0f
    }

    val dailySafe = dailySafeCents(snapshot, today, isOverBudget)
    val projected = projectedWeekSpendCents(netUsedCents, elapsedDays, totalDays, status)
    val timePercent = ((elapsedDays.toLong() * PERCENT_SCALE) / totalDays.toLong()).toInt()
    val spendPercent = if (quotaCents > 0L) {
        (
            BigInteger.valueOf(netUsedCents.coerceAtLeast(0L)) * BigInteger.valueOf(PERCENT_SCALE) /
                BigInteger.valueOf(quotaCents)
            ).toLong().coerceIn(0L, PERCENT_SCALE).toInt()
    } else {
        0
    }

    return when (status) {
        BudgetPaceStatus.UNSET -> null
        BudgetPaceStatus.NORMAL -> {
            val dailyText = "日均 ¥${formatCents(dailySafe)}"
            OverviewPacingUi(
                status = status,
                spendFillFraction = spendFillFraction,
                timeTickFraction = timeTickFraction,
                leftText = "节奏正常",
                rightText = dailyText,
                contentDescription = "本周预算节奏正常，已用 $spendPercent%，时间进度 $timePercent%，日均安全 ¥${formatCents(dailySafe)}",
            )
        }
        BudgetPaceStatus.FAST -> {
            val rightText = if (projected != null) {
                "照此约 ¥${formatCents(projected)}"
            } else {
                "日均 ¥${formatCents(dailySafe)}"
            }
            val desc = if (projected != null) {
                "本周预算消耗偏快，照此本周约花 ¥${formatCents(projected)}"
            } else {
                "本周预算消耗偏快，日均安全 ¥${formatCents(dailySafe)}"
            }
            OverviewPacingUi(
                status = status,
                spendFillFraction = spendFillFraction,
                timeTickFraction = timeTickFraction,
                leftText = "偏快",
                rightText = rightText,
                contentDescription = desc,
            )
        }
        BudgetPaceStatus.OVER -> OverviewPacingUi(
            status = status,
            spendFillFraction = spendFillFraction,
            timeTickFraction = timeTickFraction,
            leftText = "本周已超",
            rightText = "日均 ¥${formatCents(0L)}",
            contentDescription = "本周预算已超",
        )
        BudgetPaceStatus.NO_QUOTA -> {
            val monthRemainText = "月剩 ¥${formatCents(snapshot.remainingCents)}"
            OverviewPacingUi(
                status = status,
                spendFillFraction = spendFillFraction,
                timeTickFraction = timeTickFraction,
                leftText = "本周无可用额度",
                rightText = monthRemainText,
                contentDescription = "本周无可用额度，$monthRemainText",
            )
        }
    }
}

/** 计算「统」页趋势图各周期的预算基准值（分）。 */
internal fun trendBudgetReferenceCents(
    monthlyBudgetCents: Long,
    periodType: ReportPeriodType,
    today: LocalDate,
): Long {
    if (monthlyBudgetCents <= 0L) return 0L
    return when (periodType) {
        ReportPeriodType.MONTHLY, ReportPeriodType.ANNUAL -> monthlyBudgetCents
        ReportPeriodType.WEEKLY -> {
            val daysInMonth = today.lengthOfMonth().toLong().coerceAtLeast(1L)
            (
                BigInteger.valueOf(monthlyBudgetCents) * BigInteger.valueOf(DAYS_IN_WEEK) /
                    BigInteger.valueOf(daysInMonth)
                ).toLong()
        }
    }
}

/** 按防压扁规则计算趋势柱、均值线与预算基准线的纵轴比例。 */
internal fun scaleTrendWithBudget(
    expenses: List<Long>,
    periodType: ReportPeriodType,
    budgetSnapshot: MonthlyBudgetSnapshot?,
    today: LocalDate,
    legacyBarFractions: List<Float>,
    legacyMeanFraction: Float,
): TrendBudgetScale {
    val monthlyBudgetCents = budgetSnapshot?.monthlyBudgetCents ?: 0L
    val budgetRef = trendBudgetReferenceCents(monthlyBudgetCents, periodType, today)
    if (budgetRef <= 0L) {
        return TrendBudgetScale(
            mode = BudgetLineMode.NONE,
            barFractions = legacyBarFractions,
            meanFraction = legacyMeanFraction,
            budgetFraction = null,
            budgetLegendText = "",
        )
    }

    val baseLegend = when (periodType) {
        ReportPeriodType.WEEKLY -> "当前周预算 ¥${formatCents(budgetRef)}"
        ReportPeriodType.MONTHLY, ReportPeriodType.ANNUAL -> "当前月预算 ¥${formatCents(budgetRef)}"
    }

    val maxBar = expenses.maxOrNull() ?: 0L
    if (maxBar <= 0L) {
        return TrendBudgetScale(
            mode = BudgetLineMode.INSIDE,
            barFractions = legacyBarFractions,
            meanFraction = legacyMeanFraction,
            budgetFraction = TREND_BAR_MAX_FRACTION,
            budgetLegendText = baseLegend,
        )
    }

    val inside = BigInteger.valueOf(budgetRef) * BigInteger.valueOf(2L) <=
        BigInteger.valueOf(maxBar) * BigInteger.valueOf(3L)

    if (!inside) {
        return TrendBudgetScale(
            mode = BudgetLineMode.PINNED_TOP,
            barFractions = legacyBarFractions,
            meanFraction = legacyMeanFraction,
            budgetFraction = null,
            budgetLegendText = "↑ $baseLegend",
        )
    }

    if (budgetRef <= maxBar) {
        return TrendBudgetScale(
            mode = BudgetLineMode.INSIDE,
            barFractions = legacyBarFractions,
            meanFraction = legacyMeanFraction,
            budgetFraction = (budgetRef.toFloat() / maxBar.toFloat()).coerceIn(0f, TREND_BAR_MAX_FRACTION),
            budgetLegendText = baseLegend,
        )
    }

    val axisMax = budgetRef.toFloat()
    val avg = if (expenses.isNotEmpty()) {
        (
            expenses.fold(BigInteger.ZERO) { acc, v -> acc + BigInteger.valueOf(v.coerceAtLeast(0L)) } /
                BigInteger.valueOf(expenses.size.toLong())
            ).toLong()
    } else {
        0L
    }
    val newBars = expenses.map { expense ->
        if (expense > 0L) {
            (expense.toFloat() / axisMax).coerceIn(TREND_BAR_MIN_POSITIVE_FRACTION, TREND_BAR_MAX_FRACTION)
        } else {
            TREND_BAR_ZERO_FRACTION
        }
    }
    val newMean = if (avg > 0L) {
        (avg.toFloat() / axisMax).coerceIn(TREND_MEAN_MIN_POSITIVE_FRACTION, TREND_BAR_MAX_FRACTION)
    } else {
        0f
    }
    return TrendBudgetScale(
        mode = BudgetLineMode.INSIDE,
        barFractions = newBars,
        meanFraction = newMean,
        budgetFraction = TREND_BAR_MAX_FRACTION,
        budgetLegendText = baseLegend,
    )
}
