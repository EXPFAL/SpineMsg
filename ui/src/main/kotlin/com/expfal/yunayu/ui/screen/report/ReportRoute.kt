package com.expfal.yunayu.ui.screen.report

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expfal.yunayu.domain.model.MonthlyBudgetSnapshot
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.domain.report.model.ReportPeriodType
import com.expfal.yunayu.domain.stats.PeriodStats
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.screen.home.currentIsoWeekCode
import com.expfal.yunayu.ui.screen.stream.StreamDrillRequest
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.formatCents
import com.expfal.yunayu.ui.util.formatDate
import com.expfal.yunayu.ui.util.scaleTrendWithBudget
import java.math.BigInteger
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val TOP_CATEGORIES_COLLAPSED_COUNT = 4
private const val AUTO_EXPAND_MAX_CATEGORIES = 5

private data class CategorySourceItem(
    val label: String,
    val cents: Long,
    val drill: SwissCategoryDrill?,
)

/** 真实 ViewModel 绑定的「统」路由。 */
@Composable
internal fun ReportRoute(
    reportViewModel: ReportViewModel,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavSelect: (SwissNavDestination) -> Unit,
    onSetupBudget: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onDrillToStream: (StreamDrillRequest) -> Unit,
    embeddedInSpine: Boolean = false,
) {
    val uiState by reportViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(reportViewModel) {
        reportViewModel.ensureStarted()
    }

    val stats = uiState.stats
    val periodSwitcher: @Composable () -> Unit = {
        ReportPeriodBar(
            selectedType = uiState.periodType,
            periodLabel = stats?.label ?: "",
            canGoNext = stats != null && !stats.isCurrentPeriod,
            onSelectType = reportViewModel::selectPeriodType,
            onPrev = { reportViewModel.stepPeriod(-1) },
            onNext = { reportViewModel.stepPeriod(1) },
        )
    }

    if (stats == null || (stats.expenseCents == 0L && stats.incomeCents == 0L)) {
        EmptyLedgerContent(
            weekCode = currentIsoWeekCode(),
            periodLabel = stats?.label ?: "新账本",
            onNavSelect = onNavSelect,
            onSetupBudgetClick = onSetupBudget,
            onQuickAddClick = { onNavSelect(SwissNavDestination.COMPOSER) },
            emptyTitle = emptyLedgerTitle(uiState.periodType),
            periodSwitcher = periodSwitcher,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            embeddedInSpine = embeddedInSpine,
        )
        return
    }

    var restExpanded by rememberSaveable(stats.periodType, stats.windowStartMs) {
        mutableStateOf(false)
    }
    val today = LocalDate.now()
    val swissState = remember(stats, restExpanded, today, uiState.budgetSnapshot) {
        mapStatsToSwissUiState(stats, restExpanded, today, uiState.budgetSnapshot)
    }

    ReportSwissContent(
        state = swissState,
        onNavSelect = onNavSelect,
        onViewDetailsClick = {
            onDrillToStream(
                StreamDrillRequest(
                    startMs = stats.windowStartMs,
                    endMs = stats.windowEndMs,
                ),
            )
        },
        periodSwitcher = periodSwitcher,
        onTrendPointClick = { index ->
            val sourceIndex = trendSourceIndex(stats.periodType, index)
            val point = stats.trend.getOrNull(sourceIndex) ?: return@ReportSwissContent
            if (stats.periodType == ReportPeriodType.ANNUAL) {
                reportViewModel.openMonth(point.anchorDate)
            } else {
                reportViewModel.selectAnchorDate(point.anchorDate)
            }
        },
        onTopExpenseClick = { index ->
            stats.topExpenses.getOrNull(index)?.id?.let(onEditTransaction)
        },
        onCategoryDrill = { drill ->
            onDrillToStream(
                StreamDrillRequest(
                    startMs = stats.windowStartMs,
                    endMs = stats.windowEndMs,
                    tagIds = drill.tagIds,
                    typeFilter = TransactionType.EXPENSE,
                    uncategorizedOnly = drill.uncategorizedOnly,
                ),
            )
        },
        onHeatmapDayClick = { day ->
            val (startMs, endMs) = heatmapDayWindow(day)
            onDrillToStream(
                StreamDrillRequest(
                    startMs = startMs,
                    endMs = endMs,
                    typeFilter = TransactionType.EXPENSE,
                ),
            )
        },
        onToggleRest = { restExpanded = !restExpanded },
        isDarkTheme = isDarkTheme,
        onToggleTheme = onToggleTheme,
        embeddedInSpine = embeddedInSpine,
    )
}

@Composable
private fun ReportPeriodBar(
    selectedType: ReportPeriodType,
    periodLabel: String,
    canGoNext: Boolean,
    onSelectType: (ReportPeriodType) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Column(modifier = Modifier.fillMaxWidth().background(tokens.colors.paperHeader)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .background(tokens.colors.canvasStone, tokens.shapes.sharp)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                listOf(
                    ReportPeriodType.WEEKLY to "周",
                    ReportPeriodType.MONTHLY to "月",
                    ReportPeriodType.ANNUAL to "年",
                ).forEach { (type, text) ->
                    val selected = selectedType == type
                    Box(
                        modifier = Modifier
                            .clip(tokens.shapes.sharp)
                            .background(if (selected) tokens.colors.inkPrimary else Color.Transparent)
                            .clickable { onSelectType(type) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = text,
                            style = tokens.typography.metaStrong.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) tokens.colors.inkOnDark else tokens.colors.inkSecondary,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "‹",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    modifier = Modifier.clickable(onClick = onPrev).padding(horizontal = 6.dp, vertical = 2.dp),
                )
                Text(
                    text = periodLabel,
                    style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = "›",
                    style = tokens.typography.bodyStrong,
                    color = if (canGoNext) tokens.colors.inkPrimary else tokens.colors.inkMuted.copy(alpha = 0.4f),
                    modifier = Modifier
                        .clickable(enabled = canGoNext, onClick = onNext)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        HorizontalDivider(color = tokens.colors.dividerWarm)
    }
}

internal fun mapStatsToSwissUiState(
    stats: PeriodStats,
    restExpanded: Boolean = false,
    today: LocalDate = LocalDate.now(),
    budgetSnapshot: MonthlyBudgetSnapshot? = null,
): ReportSwissUiState {
    val netSign = if (stats.netCents >= 0L) "+¥" else "-¥"
    val titlePrefix = when (stats.periodType) {
        ReportPeriodType.WEEKLY -> "本周支出统计"
        ReportPeriodType.MONTHLY -> "${stats.anchorDate.monthValue} 月支出统计"
        ReportPeriodType.ANNUAL -> "${stats.anchorDate.year} 年度支出统计"
    }

    val trendList = stats.trend
    val maxTrend = trendList.maxOfOrNull { it.expenseCents }?.coerceAtLeast(1L) ?: 1L
    val avgTrend = if (trendList.isNotEmpty()) trendList.sumOf { it.expenseCents } / trendList.size else 0L
    val legacyBarFractions = trendList.map { pt ->
        if (pt.expenseCents > 0L) {
            (pt.expenseCents.toFloat() / maxTrend).coerceIn(0.12f, 0.96f)
        } else {
            0.05f
        }
    }
    val legacyMeanFrac = if (avgTrend > 0L) (avgTrend.toFloat() / maxTrend).coerceIn(0.08f, 0.96f) else 0f
    val budgetScale = scaleTrendWithBudget(
        expenses = trendList.map { it.expenseCents },
        periodType = stats.periodType,
        budgetSnapshot = budgetSnapshot,
        today = today,
        legacyBarFractions = legacyBarFractions,
        legacyMeanFraction = legacyMeanFrac,
    )
    val trendPoints = trendList.mapIndexed { index, pt ->
        val axisLabel = if (stats.periodType == ReportPeriodType.ANNUAL) {
            pt.anchorDate.monthValue.toString()
        } else {
            pt.shortLabel
        }
        SwissTrendPoint(
            label = pt.shortLabel,
            heightFraction = budgetScale.barFractions.getOrElse(index) { 0.05f },
            isCurrent = pt.isSelected,
            axisLabel = axisLabel,
        )
    }
    val meanFrac = budgetScale.meanFraction

    val categorySection = buildCategorySection(stats)

    val topItems = stats.topExpenses
    val topShare = if (stats.expenseCents > 0L && topItems.isNotEmpty()) {
        ((topItems.sumOf { it.amountCents }.toDouble() / stats.expenseCents) * 100.0).roundToInt()
    } else {
        0
    }

    val topRows = topItems.map { tx ->
        val title = tx.note?.takeIf { it.isNotBlank() } ?: tx.tagName ?: "未分类"
        val dateStr = formatDate(tx.occurredAt).substring(5).replace('-', '.')
        val meta = listOfNotNull(dateStr, tx.tagName ?: "未分类", tx.accountName).joinToString(" · ")
        SwissTopExpenseRow(
            title = title,
            meta = meta,
            amountText = "-¥${formatCents(tx.amountCents)}",
        )
    }

    val heatmap = if (stats.periodType == ReportPeriodType.MONTHLY) {
        val monthStart = stats.anchorDate.withDayOfMonth(1)
        SwissMonthHeatmap(
            monthStart = monthStart,
            cells = buildMonthHeatmapCells(
                monthStart = monthStart,
                dailyExpenseCents = stats.dailyExpenseCents,
                today = today,
            ),
            activeDays = stats.dailyExpenseCents.count { it.value > 0L },
            incomeOnly = isIncomeOnlyPeriod(stats),
        )
    } else {
        null
    }

    return ReportSwissUiState(
        weekCode = currentIsoWeekCode(),
        title = titlePrefix,
        totalExpenseText = "¥${formatCents(stats.expenseCents)}",
        deltaText = formatExpenseDelta(stats.periodType, stats.expenseDeltaPercent),
        balanceBadgeText = "结余 $netSign${formatCents(abs(stats.netCents))}",
        trendTitle = trendTitle(stats.periodType),
        trendAverageText = "均 ¥${formatCents(avgTrend)}",
        meanLineFractionFromBottom = meanFrac,
        trendPoints = trendPoints,
        categorySection = categorySection,
        restExpanded = restExpanded,
        topShareText = "占 $topShare%",
        topExpenses = topRows,
        footerSummaryText = "日均 ¥${formatCents(stats.dailyAvgExpenseCents)} · ${categorySection.countText}",
        topSectionTitle = "本期大额 Top ${topRows.size}",
        topEmptyText = if (topRows.isEmpty()) "本期没有支出记录" else "",
        heatmap = heatmap,
        budgetLineMode = budgetScale.mode,
        budgetLineFractionFromBottom = budgetScale.budgetFraction,
        budgetLegendText = budgetScale.budgetLegendText,
    )
}

internal fun buildCategorySection(stats: PeriodStats): SwissCategorySection {
    if (isIncomeOnlyPeriod(stats)) {
        return SwissCategorySection(
            state = SwissCategorySectionState.NO_EXPENSE,
            countText = "共 0 类",
            rows = emptyList(),
            emptyText = "本期只有收入，没有支出",
        )
    }

    val source = resolveCategorySource(stats)
    val totalCents = source.sumOf { it.cents }
    if (source.isEmpty() || totalCents <= 0L) {
        return SwissCategorySection(
            state = SwissCategorySectionState.NO_EXPENSE,
            countText = "共 0 类",
            rows = emptyList(),
            emptyText = if (stats.expenseCents > 0L) {
                "本期支出暂无分类数据"
            } else {
                "本期只有收入，没有支出"
            },
        )
    }

    val percents = allocatePercents(source.map { it.cents })
    val countText = "共 ${source.size} 类"

    if (source.size <= AUTO_EXPAND_MAX_CATEGORIES) {
        val rows = source.mapIndexed { index, item ->
            SwissCategoryIndexRow(
                rankText = formatCategoryRank(index),
                label = item.label,
                amountText = "¥${formatCents(item.cents)}",
                percent = percents[index],
                shareFraction = (item.cents.toDouble() / totalCents.toDouble()).toFloat(),
                tone = shareToneForIndex(index),
                drill = item.drill,
            )
        }
        return SwissCategorySection(
            state = SwissCategorySectionState.CONTENT,
            countText = countText,
            rows = rows,
        )
    }

    val topRows = source.take(TOP_CATEGORIES_COLLAPSED_COUNT).mapIndexed { index, item ->
        SwissCategoryIndexRow(
            rankText = formatCategoryRank(index),
            label = item.label,
            amountText = "¥${formatCents(item.cents)}",
            percent = percents[index],
            shareFraction = (item.cents.toDouble() / totalCents.toDouble()).toFloat(),
            tone = shareToneForIndex(index),
            drill = item.drill,
        )
    }

    val restItems = source.drop(TOP_CATEGORIES_COLLAPSED_COUNT)
    val children = restItems.mapIndexed { offset, item ->
        val origIndex = TOP_CATEGORIES_COLLAPSED_COUNT + offset
        SwissCategoryIndexRow(
            rankText = formatCategoryRank(origIndex),
            label = item.label,
            amountText = "¥${formatCents(item.cents)}",
            percent = percents[origIndex],
            shareFraction = (item.cents.toDouble() / totalCents.toDouble()).toFloat(),
            tone = SwissShareTone.REST,
            drill = item.drill,
        )
    }
    val restCents = restItems.sumOf { it.cents }
    val restCount = children.size
    val restRow = SwissCategoryIndexRow(
        rankText = "",
        label = "其余 $restCount 类",
        amountText = "¥${formatCents(restCents)}",
        percent = children.sumOf { it.percent },
        shareFraction = (restCents.toDouble() / totalCents.toDouble()).toFloat(),
        tone = SwissShareTone.REST,
        drill = null,
        children = children,
        restCount = restCount,
    )

    return SwissCategorySection(
        state = SwissCategorySectionState.CONTENT,
        countText = countText,
        rows = topRows + restRow,
    )
}

private fun resolveCategorySource(stats: PeriodStats): List<CategorySourceItem> =
    if (stats.expenseRootCategories.isNotEmpty()) {
        stats.expenseRootCategories.map { root ->
            val drill = when {
                root.rootTagId == null -> SwissCategoryDrill(
                    tagIds = emptySet(),
                    uncategorizedOnly = true,
                )
                root.leafTagIds.isNotEmpty() -> SwissCategoryDrill(
                    tagIds = root.leafTagIds,
                    uncategorizedOnly = false,
                )
                else -> null
            }
            CategorySourceItem(
                label = root.rootName,
                cents = root.cents,
                drill = drill,
            )
        }
    } else {
        stats.categories.map { cat ->
            val tagId = cat.tagId
            val drill = if (tagId == null) {
                SwissCategoryDrill(
                    tagIds = emptySet(),
                    uncategorizedOnly = true,
                )
            } else {
                SwissCategoryDrill(
                    tagIds = setOf(tagId),
                    uncategorizedOnly = false,
                )
            }
            CategorySourceItem(
                label = cat.tagName ?: "未分类",
                cents = cat.cents,
                drill = drill,
            )
        }
    }

private fun formatCategoryRank(index: Int): String =
    String.format(Locale.US, "%02d", index + 1)

private fun shareToneForIndex(index: Int): SwissShareTone =
    when (index) {
        0 -> SwissShareTone.RANK_1
        1 -> SwissShareTone.RANK_2
        2 -> SwissShareTone.RANK_3
        3 -> SwissShareTone.RANK_4
        else -> SwissShareTone.REST
    }

internal fun allocatePercents(cents: List<Long>): List<Int> {
    if (cents.isEmpty()) return emptyList()
    val total = cents.sum()
    if (total <= 0L) return List(cents.size) { 0 }

    val totalBig = BigInteger.valueOf(total)
    val hundredBig = BigInteger.valueOf(100L)
    val floors = IntArray(cents.size)
    val remainders = Array(cents.size) { BigInteger.ZERO }

    for (i in cents.indices) {
        val value = cents[i].coerceAtLeast(0L)
        val (quotient, remainder) = BigInteger.valueOf(value)
            .multiply(hundredBig)
            .divideAndRemainder(totalBig)
        floors[i] = quotient.toInt()
        remainders[i] = remainder
    }

    val remaining = 100 - floors.sum()
    if (remaining > 0) {
        cents.indices
            .sortedWith(compareByDescending<Int> { remainders[it] }.thenBy { it })
            .take(remaining)
            .forEach { idx -> floors[idx] += 1 }
    }
    return floors.toList()
}

internal fun trendTitle(periodType: ReportPeriodType): String =
    when (periodType) {
        ReportPeriodType.WEEKLY -> "近 6 周支出趋势"
        ReportPeriodType.MONTHLY -> "近 6 月支出趋势"
        ReportPeriodType.ANNUAL -> "全年各月支出趋势"
    }

internal fun emptyLedgerTitle(periodType: ReportPeriodType): String =
    when (periodType) {
        ReportPeriodType.WEEKLY -> "还没有本周流水"
        ReportPeriodType.MONTHLY -> "还没有本月流水"
        ReportPeriodType.ANNUAL -> "还没有本年流水"
    }

internal fun trendSourceIndex(
    periodType: ReportPeriodType,
    displayIndex: Int,
): Int = displayIndex

internal fun formatExpenseDelta(
    periodType: ReportPeriodType,
    deltaPercent: Int?,
): String {
    val prefix = when (periodType) {
        ReportPeriodType.WEEKLY -> "较上周"
        ReportPeriodType.MONTHLY -> "较上月"
        ReportPeriodType.ANNUAL -> "较上年"
    }
    val deltaPart = when {
        deltaPercent == null -> "—"
        deltaPercent > 0 -> "+$deltaPercent%"
        deltaPercent < 0 -> "$deltaPercent%"
        else -> "0%"
    }
    return "$prefix $deltaPart"
}

internal fun isIncomeOnlyPeriod(stats: PeriodStats): Boolean =
    stats.incomeCents > 0L && stats.expenseCents == 0L
