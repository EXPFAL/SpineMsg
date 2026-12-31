package com.expfal.yunayu.ui.screen.report

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissSpineScaffold
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding

/** 近 6 月趋势柱点。 */
data class SwissTrendPoint(
    val label: String,
    val heightFraction: Float,
    val isCurrent: Boolean = false,
)

/** 大类堆叠构成段。 */
data class SwissCategorySegment(
    val label: String,
    val percent: Int,
)

/** 本期大额记录行。 */
data class SwissTopExpenseRow(
    val title: String,
    val meta: String,
    val amountText: String,
)

/** 切片 3A：「统」极限密度 UI 快照。 */
data class ReportSwissUiState(
    val weekCode: String,
    val title: String,
    val totalExpenseText: String,
    val balanceBadgeText: String,
    val trendAverageText: String,
    val meanLineFractionFromBottom: Float,
    val trendPoints: List<SwissTrendPoint>,
    val categoryCountText: String,
    val segments: List<SwissCategorySegment>,
    val topShareText: String,
    val topExpenses: List<SwissTopExpenseRow>,
    val footerSummaryText: String,
    val topSectionTitle: String = "本期大额 Top 3",
)

/** 切片 3A：极限密度月度统计页。 */
@Composable
fun ReportSwissContent(
    state: ReportSwissUiState,
    onNavSelect: (SwissNavDestination) -> Unit,
    onViewDetailsClick: () -> Unit,
    modifier: Modifier = Modifier,
    periodSwitcher: (@Composable () -> Unit)? = null,
    onTrendPointClick: ((Int) -> Unit)? = null,
    onTopExpenseClick: ((Int) -> Unit)? = null,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    embeddedInSpine: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    val displayStyle = tokens.typography.displayStat

    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(tokens.colors.paperHeader)) {
            if (periodSwitcher != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.paperHeader),
                ) {
                    periodSwitcher()
                }
            }
            // 可滚动主体
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                // 顶部月度汇总（单行左右对齐）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.paperHeader)
                        .padding(
                            start = 16.dp,
                            top = if (periodSwitcher == null) 12.dp else 10.dp,
                            end = 16.dp,
                            bottom = 12.dp,
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.title,
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = state.totalExpenseText,
                            style = displayStyle,
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(tokens.colors.canvasStone, tokens.shapes.sharp)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = state.balanceBadgeText,
                            style = tokens.typography.metaMono.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.inkPrimary,
                )

                // 近 6 月柱图 + 分段高对比虚线均值参考线（黑柱用白虚线，白底与亮黄柱用深黑虚线）
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.surfaceMuted)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "近 6 月支出趋势",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkPrimary,
                        )
                        Text(
                            text = state.trendAverageText,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val barGap = 8.dp
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(),
                                horizontalArrangement = Arrangement.spacedBy(barGap),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                state.trendPoints.forEachIndexed { index, point ->
                                    val barModifier = if (point.isCurrent) {
                                        Modifier
                                            .weight(1f)
                                            .fillMaxHeight(point.heightFraction.coerceIn(0.05f, 1f))
                                            .background(tokens.colors.volt)
                                            .border(tokens.dimens.barHighlightStroke, tokens.colors.voltStroke)
                                            .let { m ->
                                                if (onTrendPointClick != null) {
                                                    m.clickable { onTrendPointClick(index) }
                                                } else {
                                                    m
                                                }
                                            }
                                    } else {
                                        Modifier
                                            .weight(1f)
                                            .fillMaxHeight(point.heightFraction.coerceIn(0.05f, 1f))
                                            .background(tokens.colors.inkPrimary)
                                            .let { m ->
                                                if (onTrendPointClick != null) {
                                                    m.clickable { onTrendPointClick(index) }
                                                } else {
                                                    m
                                                }
                                            }
                                    }
                                    Box(modifier = barModifier)
                                }
                            }

                            val darkLine = tokens.colors.inkPrimary
                            val whiteLine = tokens.colors.paperPure
                            val meanFrac = state.meanLineFractionFromBottom.coerceIn(0f, 1f)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(),
                            ) {
                                val y = size.height * (1f - meanFrac)
                                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                                val strokePx = 1.5.dp.toPx()
                                // 先画全宽深墨黑虚线（在浅底和亮黄柱上锐利清晰）
                                drawLine(
                                    color = darkLine,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokePx,
                                    pathEffect = dash,
                                )
                                // 仅在被穿过的黑柱区域内覆盖白色虚线
                                val count = state.trendPoints.size
                                if (count > 0) {
                                    val gapPx = barGap.toPx()
                                    val barW = (size.width - gapPx * (count - 1)) / count
                                    state.trendPoints.forEachIndexed { idx, pt ->
                                        val isCrossedDarkBar = !pt.isCurrent && pt.heightFraction >= meanFrac
                                        if (isCrossedDarkBar) {
                                            val left = idx * (barW + gapPx)
                                            clipRect(
                                                left = left,
                                                top = 0f,
                                                right = left + barW,
                                                bottom = size.height,
                                            ) {
                                                drawLine(
                                                    color = whiteLine,
                                                    start = Offset(0f, y),
                                                    end = Offset(size.width, y),
                                                    strokeWidth = strokePx,
                                                    pathEffect = dash,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(barGap),
                        ) {
                            state.trendPoints.forEach { point ->
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = point.label,
                                        style = tokens.typography.metaMono.copy(
                                            fontWeight = if (point.isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (point.isCurrent) {
                                            tokens.colors.inkPrimary
                                        } else {
                                            tokens.colors.inkSecondary
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = tokens.colors.dividerSoft)

                // 支出大类构成
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.paperHeader)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "支出大类构成",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkPrimary,
                        )
                        Text(
                            text = state.categoryCountText,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    val segmentColors = listOf(
                        tokens.colors.inkPrimary,
                        tokens.colors.volt,
                        tokens.colors.chartMidGrey,
                        tokens.colors.chartLightGrey,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        state.segments.forEachIndexed { index, seg ->
                            val color = segmentColors.getOrElse(index) { tokens.colors.chartLightGrey }
                            val stroke = if (index == 1) {
                                Modifier.border(tokens.dimens.borderStructural, tokens.colors.voltStroke)
                            } else {
                                Modifier
                            }
                            Box(
                                modifier = Modifier
                                    .weight(seg.percent.coerceAtLeast(1).toFloat())
                                    .fillMaxHeight()
                                    .background(color)
                                    .then(stroke),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        state.segments.chunked(2).forEachIndexed { rowIndex, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEachIndexed { colIndex, seg ->
                                    val idx = rowIndex * 2 + colIndex
                                    val swatchColor = segmentColors.getOrElse(idx) { tokens.colors.chartLightGrey }
                                    LegendSwatchItem(
                                        color = swatchColor,
                                        bordered = idx == 1,
                                        text = "${seg.label} ${seg.percent}%",
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = tokens.colors.dividerSoft)

                // 本期大额 Top 3（单行俐落排布）
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.paperHeader)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = state.topSectionTitle,
                            style = tokens.typography.bodyStrong,
                            color = tokens.colors.inkPrimary,
                            modifier = Modifier.alignByBaseline(),
                        )
                        Text(
                            text = state.topShareText,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkMuted,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    state.topExpenses.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .let { m ->
                                    if (onTopExpenseClick != null) {
                                        m.clickable { onTopExpenseClick(index) }
                                    } else {
                                        m
                                    }
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = tokens.typography.bodyStrong,
                                    color = tokens.colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.meta,
                                    style = tokens.typography.metaMono,
                                    color = tokens.colors.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.amountText,
                                style = tokens.typography.bodyStrong.copy(
                                    fontWeight = FontWeight.Black,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = tokens.colors.inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        if (index < state.topExpenses.lastIndex) {
                            HorizontalDivider(color = tokens.colors.dividerSoft)
                        }
                    }
                }
            }

            // 固定页脚（留出舒适底边距）
            HorizontalDivider(color = tokens.colors.dividerSoft)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperHeader)
                    .padding(
                        start = 16.dp,
                        top = 10.dp,
                        end = 16.dp,
                        bottom = smartNavBarBottomPadding(realExtra = 4.dp, fallback = 14.dp),
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.footerSummaryText,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "查看明细",
                    style = tokens.typography.metaStrong.copy(
                        textDecoration = TextDecoration.Underline,
                    ),
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.clickable(onClick = onViewDetailsClick),
                )
            }
        }
    }
    if (embeddedInSpine) {
        body()
    } else {
        SwissSpineScaffold(
            active = SwissNavDestination.REPORT,
            weekCode = state.weekCode,
            onSelect = onNavSelect,
            containerColor = tokens.colors.paperHeader,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            modifier = modifier,
            content = body,
        )
    }
}

@Composable
private fun LegendSwatchItem(
    color: Color,
    bordered: Boolean,
    text: String,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color)
                .then(
                    if (bordered) {
                        Modifier.border(tokens.dimens.borderStructural, tokens.colors.voltStroke)
                    } else {
                        Modifier
                    },
                ),
        )
        Text(
            text = text,
            style = tokens.typography.metaMono,
            color = tokens.colors.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 切片 3B：精修空态（R20 隐藏一切空壳图表与筛选器，文案对齐统计语境）。 */
@Composable
fun EmptyLedgerContent(
    weekCode: String,
    periodLabel: String,
    onNavSelect: (SwissNavDestination) -> Unit,
    onSetupBudgetClick: () -> Unit,
    onQuickAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    periodSwitcher: (@Composable () -> Unit)? = null,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    embeddedInSpine: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(tokens.colors.paperHeader)) {
            if (periodSwitcher != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.paperHeader),
                ) {
                    periodSwitcher()
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        top = 16.dp,
                        end = 20.dp,
                        bottom = smartNavBarBottomPadding(realExtra = 6.dp, fallback = 16.dp),
                    ),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = periodLabel,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkMuted,
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "¥0",
                        style = tokens.typography.ghostZero,
                        color = tokens.colors.ghostZero,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "还没有本月流水",
                        style = tokens.typography.tileTitle.copy(fontSize = 20.sp),
                        color = tokens.colors.inkPrimary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "记下第一笔，\n趋势与构成就会在这里铺开。",
                        style = tokens.typography.body,
                        color = tokens.colors.inkSecondary,
                    )
                    Spacer(Modifier.height(20.dp))
                    Surface(
                        onClick = onQuickAddClick,
                        shape = tokens.shapes.sharp,
                        color = tokens.colors.volt,
                        border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.voltStroke),
                    ) {
                        Text(
                            text = "记第一笔",
                            style = tokens.typography.bodyStrong.copy(fontWeight = FontWeight.Black),
                            color = tokens.colors.voltStroke,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "先设定本周预算",
                        style = tokens.typography.metaMono.copy(textDecoration = TextDecoration.Underline),
                        color = tokens.colors.inkSecondary,
                        modifier = Modifier.clickable(onClick = onSetupBudgetClick),
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
    if (embeddedInSpine) {
        body()
    } else {
        SwissSpineScaffold(
            active = SwissNavDestination.REPORT,
            weekCode = weekCode,
            onSelect = onNavSelect,
            containerColor = tokens.colors.paperHeader,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            modifier = modifier,
            content = body,
        )
    }
}
