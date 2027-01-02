package com.expfal.yunayu.ui.screen.report

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.ui.theme.YunayuColors
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.formatCents
import java.time.LocalDate
import java.time.ZoneId

private val WEEKDAY_HEADER_LABELS = listOf("一", "二", "三", "四", "五", "六", "日")

/** 月度消费热力图单个网格单元。 */
internal data class HeatmapCell(
    val date: LocalDate?,
    val dayOfMonth: Int,
    val expenseCents: Long,
    val level: Int,
    val isToday: Boolean,
    val isFuture: Boolean,
) {
    val isClickable: Boolean
        get() = date != null && !isFuture && expenseCents > 0L
}

/** 「统」页月度消费热力图 UI 模型。 */
internal data class SwissMonthHeatmap(
    val monthStart: LocalDate,
    val cells: List<HeatmapCell>,
    val activeDays: Int,
    val incomeOnly: Boolean,
)

/** 纯整数非零日中位秩分档，将存在支出的日期映射到 `1..4` 档。 */
internal fun heatmapLevels(dailyExpenseCents: Map<Int, Long>): Map<Int, Int> {
    val nonzero = dailyExpenseCents.values.filter { it > 0L }.sorted()
    val n = nonzero.size
    if (n == 0) return emptyMap()
    val allEqual = nonzero.first() == nonzero.last()
    return dailyExpenseCents
        .filterValues { it > 0L }
        .mapValues { (_, c) ->
            when {
                n == 1 -> 4
                allEqual -> 2
                else -> {
                    val less = nonzero.count { it < c }
                    val equal = nonzero.count { it == c }
                    val midX2 = 2 * less + (equal - 1)
                    val denom = 2 * (n - 1)
                    1 + (6 * midX2 + denom) / (2 * denom)
                }
            }
        }
}

/** 构建周一开头、长度为 28 / 35 / 42 的月度热力图网格。 */
internal fun buildMonthHeatmapCells(
    monthStart: LocalDate,
    dailyExpenseCents: Map<Int, Long>,
    today: LocalDate,
): List<HeatmapCell> {
    val normalizedStart = monthStart.withDayOfMonth(1)
    val daysInMonth = normalizedStart.lengthOfMonth()
    val leading = normalizedStart.dayOfWeek.value - 1
    val rows = (leading + daysInMonth + 6) / 7
    val trailing = rows * 7 - leading - daysInMonth
    val levels = heatmapLevels(dailyExpenseCents)

    return buildList(rows * 7) {
        repeat(leading) {
            add(
                HeatmapCell(
                    date = null,
                    dayOfMonth = 0,
                    expenseCents = 0L,
                    level = 0,
                    isToday = false,
                    isFuture = false,
                ),
            )
        }
        for (day in 1..daysInMonth) {
            val date = normalizedStart.withDayOfMonth(day)
            val expenseCents = dailyExpenseCents[day] ?: 0L
            val level = if (expenseCents > 0L) (levels[day] ?: 0) else 0
            add(
                HeatmapCell(
                    date = date,
                    dayOfMonth = day,
                    expenseCents = expenseCents,
                    level = level,
                    isToday = date == today,
                    isFuture = date.isAfter(today),
                ),
            )
        }
        repeat(trailing) {
            add(
                HeatmapCell(
                    date = null,
                    dayOfMonth = 0,
                    expenseCents = 0L,
                    level = 0,
                    isToday = false,
                    isFuture = false,
                ),
            )
        }
    }
}

/** 计算单日半开区间 `[当日 00:00, 次日 00:00)`（毫秒）。 */
internal fun heatmapDayWindow(
    day: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): Pair<Long, Long> {
    val startMs = day.atStartOfDay(zone).toInstant().toEpochMilli()
    val endMs = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return startMs to endMs
}

internal fun buildHeatmapCellDescription(
    cell: HeatmapCell,
    date: LocalDate,
): String {
    val todayPrefix = if (cell.isToday) "今天，" else ""
    val dateText = "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
    return when {
        cell.isFuture -> "$todayPrefix$dateText，未来日期"
        cell.expenseCents > 0L -> "$todayPrefix$dateText，支出 ¥${formatCents(cell.expenseCents)}，点击查看当日流水"
        else -> "$todayPrefix$dateText，无支出"
    }
}

@Composable
internal fun MonthHeatmapSection(
    heatmap: SwissMonthHeatmap,
    onDayClick: ((LocalDate) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    val isLargeFontScale = LocalDensity.current.fontScale > 1.3f
    val rows = remember(heatmap.cells) { heatmap.cells.chunked(7) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.colors.paperHeader)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (isLargeFontScale) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "月度消费热力图",
                    style = tokens.typography.metaStrong,
                    color = tokens.colors.inkPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeatmapHeaderMeta(activeDays = heatmap.activeDays)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "月度消费热力图",
                    style = tokens.typography.metaStrong,
                    color = tokens.colors.inkPrimary,
                )
                HeatmapHeaderMeta(activeDays = heatmap.activeDays)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.dimens.borderStructural),
            horizontalArrangement = Arrangement.spacedBy(tokens.dimens.borderStructural),
        ) {
            WEEKDAY_HEADER_LABELS.forEach { label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(tokens.dimens.borderStructural, tokens.colors.inkPrimary, tokens.shapes.sharp)
                .clip(tokens.shapes.sharp)
                .background(tokens.colors.inkPrimary)
                .padding(tokens.dimens.borderStructural),
            verticalArrangement = Arrangement.spacedBy(tokens.dimens.borderStructural),
        ) {
            rows.forEach { weekCells ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(tokens.dimens.borderStructural),
                ) {
                    weekCells.forEach { cell ->
                        HeatmapGridCell(
                            cell = cell,
                            onDayClick = onDayClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 44.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = if (heatmap.incomeOnly) "本期只有收入，没有支出" else "点击有支出的日期查看当日明细",
            style = tokens.typography.metaMono,
            color = tokens.colors.inkMuted,
        )
    }
}

@Composable
private fun HeatmapHeaderMeta(activeDays: Int) {
    val tokens = YunayuTheme.tokens
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "$activeDays 天有支出",
            style = tokens.typography.metaMono,
            color = tokens.colors.inkSecondary,
            maxLines = 1,
            softWrap = false,
        )
        HeatmapLegend()
    }
}

@Composable
private fun HeatmapLegend() {
    val tokens = YunayuTheme.tokens
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "颜色越深，当日支出越高"
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "少",
            style = tokens.typography.metaMono,
            color = tokens.colors.inkSecondary,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.width(2.dp))
        (1..4).forEach { level ->
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(heatmapLevelBackground(level, tokens.colors))
                    .border(tokens.dimens.borderStructural, tokens.colors.inkPrimary),
            )
        }
        Spacer(Modifier.width(2.dp))
        Text(
            text = "多",
            style = tokens.typography.metaMono,
            color = tokens.colors.inkSecondary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun HeatmapGridCell(
    cell: HeatmapCell,
    onDayClick: ((LocalDate) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    val date = cell.date
    if (date == null) {
        Box(
            modifier = modifier
                .background(tokens.colors.canvasStone)
                .clearAndSetSemantics { },
        )
        return
    }

    val (bgColor, textColor) = heatmapCellColors(
        level = cell.level,
        isFuture = cell.isFuture,
        colors = tokens.colors,
    )
    val canClick = cell.isClickable && onDayClick != null
    val interactionSource = remember { MutableInteractionSource() }
    val todayBorderColor = if (cell.level == 4 && !cell.isFuture) {
        tokens.colors.inkOnDark
    } else {
        tokens.colors.inkPrimary
    }
    val a11yDescription = buildHeatmapCellDescription(cell, date)

    Box(
        modifier = modifier
            .background(bgColor)
            .then(
                if (cell.isToday) {
                    Modifier.border(tokens.dimens.barHighlightStroke, todayBorderColor)
                } else {
                    Modifier
                },
            )
            .then(
                if (canClick) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = { onDayClick.invoke(date) },
                    )
                } else {
                    Modifier
                },
            )
            .semantics(mergeDescendants = true) {
                contentDescription = a11yDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = cell.dayOfMonth.toString(),
            style = tokens.typography.metaMono,
            color = textColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun heatmapCellColors(
    level: Int,
    isFuture: Boolean,
    colors: YunayuColors,
): Pair<Color, Color> = when {
    isFuture -> colors.canvasStone to colors.inkSecondary
    level <= 0 -> colors.paperPure to colors.inkSecondary
    else -> heatmapLevelBackground(level, colors) to heatmapLevelTextColor(level, colors)
}

private fun heatmapLevelBackground(
    level: Int,
    colors: YunayuColors,
): Color = when (level) {
    1 -> colors.chartLightGrey
    2 -> colors.chartMidGrey
    3 -> colors.inkSecondary
    4 -> colors.inkPrimary
    else -> colors.paperPure
}

private fun heatmapLevelTextColor(
    level: Int,
    colors: YunayuColors,
): Color = when (level) {
    1 -> colors.inkPrimary
    2, 3, 4 -> colors.inkOnDark
    else -> colors.inkSecondary
}
