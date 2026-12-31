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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expfal.yunayu.domain.report.model.ReportPeriodType
import com.expfal.yunayu.domain.stats.PeriodStats
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.screen.home.currentIsoWeekCode
import com.expfal.yunayu.ui.screen.stream.StreamDrillRequest
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.formatCents
import com.expfal.yunayu.ui.util.formatDate
import kotlin.math.abs
import kotlin.math.roundToInt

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
            periodSwitcher = periodSwitcher,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            embeddedInSpine = embeddedInSpine,
        )
        return
    }

    val swissState = remember(stats) { mapStatsToSwissUiState(stats) }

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
            val point = stats.trend.getOrNull(index) ?: return@ReportSwissContent
            if (stats.periodType == ReportPeriodType.ANNUAL) {
                reportViewModel.openMonth(point.anchorDate)
            } else {
                reportViewModel.selectAnchorDate(point.anchorDate)
            }
        },
        onTopExpenseClick = { index ->
            stats.topExpenses.getOrNull(index)?.id?.let(onEditTransaction)
        },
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

private fun mapStatsToSwissUiState(stats: PeriodStats): ReportSwissUiState {
    val netSign = if (stats.netCents >= 0L) "+¥" else "-¥"
    val titlePrefix = when (stats.periodType) {
        ReportPeriodType.WEEKLY -> "本周支出统计"
        ReportPeriodType.MONTHLY -> "${stats.anchorDate.monthValue} 月支出统计"
        ReportPeriodType.ANNUAL -> "${stats.anchorDate.year} 年度支出统计"
    }

    val trendList = stats.trend.takeLast(6)
    val maxTrend = trendList.maxOfOrNull { it.expenseCents }?.coerceAtLeast(1L) ?: 1L
    val avgTrend = if (trendList.isNotEmpty()) trendList.sumOf { it.expenseCents } / trendList.size else 0L
    val trendPoints = trendList.map { pt ->
        SwissTrendPoint(
            label = pt.shortLabel,
            heightFraction = if (pt.expenseCents > 0L) {
                (pt.expenseCents.toFloat() / maxTrend).coerceIn(0.12f, 0.96f)
            } else {
                0.05f
            },
            isCurrent = pt.isSelected,
        )
    }
    val meanFrac = if (avgTrend > 0L) (avgTrend.toFloat() / maxTrend).coerceIn(0.08f, 0.96f) else 0f

    // 优先使用大类，空则回退细项；合并为 Top 3 + 其余 = 100%
    val sourceCats = if (stats.expenseRootCategories.isNotEmpty()) {
        stats.expenseRootCategories.map { it.rootName to it.cents }
    } else {
        stats.categories.map { (it.tagName ?: "未分类") to it.cents }
    }
    val totalCatCents = sourceCats.sumOf { it.second }.coerceAtLeast(1L)
    val segments = if (sourceCats.size <= 4) {
        val raw = sourceCats.map { (name, cents) ->
            name to ((cents.toDouble() / totalCatCents) * 100.0).roundToInt()
        }
        val diff = 100 - raw.sumOf { it.second }
        raw.mapIndexed { idx, (name, pct) ->
            SwissCategorySegment(name, if (idx == 0) (pct + diff).coerceAtLeast(0) else pct.coerceAtLeast(0))
        }
    } else {
        val top3 = sourceCats.take(3).map { (name, cents) ->
            SwissCategorySegment(name, ((cents.toDouble() / totalCatCents) * 100.0).roundToInt().coerceAtLeast(0))
        }
        val restCount = sourceCats.size - 3
        val restPct = (100 - top3.sumOf { it.percent }).coerceAtLeast(0)
        top3 + SwissCategorySegment("其余 $restCount 类", restPct)
    }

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

    return ReportSwissUiState(
        weekCode = currentIsoWeekCode(),
        title = titlePrefix,
        totalExpenseText = "¥${formatCents(stats.expenseCents)}",
        balanceBadgeText = "结余 $netSign${formatCents(abs(stats.netCents))}",
        trendAverageText = "均 ¥${formatCents(avgTrend)}",
        meanLineFractionFromBottom = meanFrac,
        trendPoints = trendPoints,
        categoryCountText = "共 ${sourceCats.size} 类",
        segments = segments,
        topShareText = "占 $topShare%",
        topExpenses = topRows,
        footerSummaryText = "日均 ¥${formatCents(stats.dailyAvgExpenseCents)} · 共 ${sourceCats.size} 类",
        topSectionTitle = "本期大额 Top ${topRows.size}",
    )
}
