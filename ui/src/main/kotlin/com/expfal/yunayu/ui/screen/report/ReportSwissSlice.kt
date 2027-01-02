package com.expfal.yunayu.ui.screen.report

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissSpineScaffold
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding
import com.expfal.yunayu.ui.util.BudgetLineMode
import java.time.LocalDate
import kotlin.math.roundToInt

/** 趋势柱点（周/月为近 6 期，年为 1–12 月）。 */
data class SwissTrendPoint(
    val label: String,
    val heightFraction: Float,
    val isCurrent: Boolean = false,
    val axisLabel: String = label,
)

/** 构成色带 / 索引行的灰阶档位；本模块不使用 volt。 */
enum class SwissShareTone { RANK_1, RANK_2, RANK_3, RANK_4, REST }

/** 下钻目标：由 Route 转成 StreamDrillRequest。 */
data class SwissCategoryDrill(
    val tagIds: Set<Long>,
    val uncategorizedOnly: Boolean,
)

/** 支出大类构成索引行。 */
data class SwissCategoryIndexRow(
    val rankText: String,
    val label: String,
    val amountText: String,
    val percent: Int,
    val shareFraction: Float,
    val tone: SwissShareTone,
    val drill: SwissCategoryDrill?,
    val children: List<SwissCategoryIndexRow> = emptyList(),
    val restCount: Int = 0,
)

/** 支出大类构成区状态。 */
enum class SwissCategorySectionState { CONTENT, NO_EXPENSE }

/** 支出大类构成区完整 UI 模型。 */
data class SwissCategorySection(
    val state: SwissCategorySectionState,
    val countText: String,
    val rows: List<SwissCategoryIndexRow>,
    val emptyText: String = "",
)

/** 本期大额记录行。 */
data class SwissTopExpenseRow(
    val title: String,
    val meta: String,
    val amountText: String,
)

/** 切片 3A：「统」极限密度 UI 快照。 */
internal data class ReportSwissUiState(
    val weekCode: String,
    val title: String,
    val totalExpenseText: String,
    val deltaText: String = "",
    val balanceBadgeText: String,
    val trendTitle: String = "近 6 月支出趋势",
    val trendAverageText: String,
    val meanLineFractionFromBottom: Float,
    val trendPoints: List<SwissTrendPoint>,
    val categorySection: SwissCategorySection,
    val restExpanded: Boolean = false,
    val topShareText: String,
    val topExpenses: List<SwissTopExpenseRow>,
    val footerSummaryText: String,
    val topSectionTitle: String = "本期大额 Top 3",
    val topEmptyText: String = "",
    val heatmap: SwissMonthHeatmap? = null,
    val budgetLineMode: BudgetLineMode = BudgetLineMode.NONE,
    val budgetLineFractionFromBottom: Float? = null,
    val budgetLegendText: String = "",
)

/** 切片 3A：极限密度统计页。 */
@Composable
internal fun ReportSwissContent(
    state: ReportSwissUiState,
    onNavSelect: (SwissNavDestination) -> Unit,
    onViewDetailsClick: () -> Unit,
    modifier: Modifier = Modifier,
    periodSwitcher: (@Composable () -> Unit)? = null,
    onTrendPointClick: ((Int) -> Unit)? = null,
    onTopExpenseClick: ((Int) -> Unit)? = null,
    onCategoryDrill: ((SwissCategoryDrill) -> Unit)? = null,
    onHeatmapDayClick: ((LocalDate) -> Unit)? = null,
    onToggleRest: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    embeddedInSpine: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    val displayStyle = tokens.typography.displayStat
    val isLargeFontScale = LocalDensity.current.fontScale > 1.3f

    val allAmountTexts = remember(state.categorySection, state.topExpenses) {
        buildList {
            state.categorySection.rows.forEach { row ->
                add(row.amountText)
                row.children.forEach { child -> add(child.amountText) }
            }
            state.topExpenses.forEach { add(it.amountText) }
        }
    }
    val amountColumnWidth = rememberAmountColumnWidth(allAmountTexts)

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
                // 顶部周期汇总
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
                        if (state.deltaText.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = state.deltaText,
                                style = tokens.typography.metaMono,
                                color = tokens.colors.inkSecondary,
                                maxLines = if (isLargeFontScale) 2 else 1,
                            )
                        }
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

                // 趋势柱图 + 分段高对比虚线均值参考线（黑柱用白虚线，白底与亮黄柱用深黑虚线）
                TrendSection(
                    title = state.trendTitle,
                    averageText = state.trendAverageText,
                    meanLineFractionFromBottom = state.meanLineFractionFromBottom,
                    trendPoints = state.trendPoints,
                    isLargeFontScale = isLargeFontScale,
                    onTrendPointClick = onTrendPointClick,
                    budgetLineMode = state.budgetLineMode,
                    budgetLineFractionFromBottom = state.budgetLineFractionFromBottom,
                    budgetLegendText = state.budgetLegendText,
                )
                HorizontalDivider(color = tokens.colors.dividerSoft)

                if (state.heatmap != null) {
                    MonthHeatmapSection(
                        heatmap = state.heatmap,
                        onDayClick = onHeatmapDayClick,
                    )
                    HorizontalDivider(color = tokens.colors.dividerSoft)
                }

                // 支出大类构成（16dp 无字色带 + 48dp 瑞式索引表）
                CategoryCompositionSection(
                    section = state.categorySection,
                    restExpanded = state.restExpanded,
                    amountColumnWidth = amountColumnWidth,
                    onCategoryDrill = onCategoryDrill,
                    onToggleRest = onToggleRest,
                )
                HorizontalDivider(color = tokens.colors.dividerSoft)

                // 本期大额 Top N（同源索引行语法）
                TopExpenseIndexTable(
                    title = state.topSectionTitle,
                    shareText = state.topShareText,
                    rows = state.topExpenses,
                    emptyText = state.topEmptyText,
                    amountColumnWidth = amountColumnWidth,
                    onTopExpenseClick = onTopExpenseClick,
                )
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
private fun TrendSection(
    title: String,
    averageText: String,
    meanLineFractionFromBottom: Float,
    trendPoints: List<SwissTrendPoint>,
    isLargeFontScale: Boolean,
    onTrendPointClick: ((Int) -> Unit)?,
    budgetLineMode: BudgetLineMode = BudgetLineMode.NONE,
    budgetLineFractionFromBottom: Float? = null,
    budgetLegendText: String = "",
) {
    val tokens = YunayuTheme.tokens
    val barGap = if (trendPoints.size > 6) 4.dp else 8.dp
    val barAreaHeight = 88.dp
    val selectedIndex = remember(trendPoints) { trendPoints.indexOfFirst { it.isCurrent } }
    val hideOddForSelectedEven = isLargeFontScale &&
        trendPoints.size == 12 &&
        selectedIndex >= 0 &&
        (selectedIndex + 1) % 2 == 0
    val showBudgetLegend = budgetLineMode != BudgetLineMode.NONE && budgetLegendText.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.colors.surfaceMuted)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (!showBudgetLegend) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = tokens.typography.metaStrong,
                    color = tokens.colors.inkPrimary,
                )
                Text(
                    text = averageText,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                )
            }
        } else {
            TrendHeaderWithBudgetLegend(
                title = title,
                averageText = averageText,
                budgetLegendText = budgetLegendText,
                isLargeFontScale = isLargeFontScale,
            )
        }
        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(barGap),
            ) {
                trendPoints.forEachIndexed { index, point ->
                    val showLabel = if (isLargeFontScale && trendPoints.size > 6) {
                        val isOddMonth = (index + 1) % 2 == 1
                        when {
                            index == selectedIndex -> true
                            hideOddForSelectedEven && index == selectedIndex - 1 -> false
                            else -> isOddMonth
                        }
                    } else {
                        true
                    }
                    val columnModifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .let { m ->
                            if (onTrendPointClick != null) {
                                m.clickable { onTrendPointClick(index) }
                            } else {
                                m
                            }
                        }
                    Column(
                        modifier = columnModifier,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barAreaHeight),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            val barModifier = if (point.isCurrent) {
                                Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(point.heightFraction.coerceIn(0.05f, 1f))
                                    .background(tokens.colors.volt)
                                    .border(tokens.dimens.barHighlightStroke, tokens.colors.voltStroke)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(point.heightFraction.coerceIn(0.05f, 1f))
                                    .background(tokens.colors.inkPrimary)
                            }
                            Box(modifier = barModifier)
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val labelModifier = if (isLargeFontScale && trendPoints.size > 6) {
                                Modifier.wrapContentWidth(unbounded = true)
                            } else {
                                Modifier
                            }
                            Text(
                                text = if (showLabel) point.axisLabel else "",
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
                                modifier = labelModifier,
                            )
                        }
                    }
                }
            }

            val darkLine = tokens.colors.inkPrimary
            val whiteLine = tokens.colors.paperPure
            val meanFrac = meanLineFractionFromBottom.coerceIn(0f, 1f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barAreaHeight)
                    .align(Alignment.TopStart),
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
                val count = trendPoints.size
                if (count > 0) {
                    val gapPx = barGap.toPx()
                    val barW = (size.width - gapPx * (count - 1)) / count
                    trendPoints.forEachIndexed { idx, pt ->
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

            if (budgetLineMode != BudgetLineMode.NONE) {
                val budgetColor = tokens.colors.alertInk
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barAreaHeight)
                        .align(Alignment.TopStart),
                ) {
                    val strokePx = 1.5.dp.toPx()
                    val y = when (budgetLineMode) {
                        BudgetLineMode.NONE -> return@Canvas
                        BudgetLineMode.PINNED_TOP -> strokePx / 2f
                        BudgetLineMode.INSIDE -> {
                            val frac = (budgetLineFractionFromBottom ?: return@Canvas).coerceIn(0f, 1f)
                            size.height * (1f - frac)
                        }
                    }
                    drawLine(
                        color = budgetColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = strokePx,
                    )
                    val count = trendPoints.size
                    if (count > 0) {
                        val gapPx = barGap.toPx()
                        val barW = (size.width - gapPx * (count - 1)) / count
                        trendPoints.forEachIndexed { idx, pt ->
                            val barTopY = size.height * (1f - pt.heightFraction.coerceIn(0.05f, 1f))
                            val isCrossedDarkBar = !pt.isCurrent && barTopY <= y + 0.5f
                            if (isCrossedDarkBar) {
                                val left = idx * (barW + gapPx)
                                clipRect(
                                    left = left,
                                    top = barTopY,
                                    right = left + barW,
                                    bottom = size.height,
                                ) {
                                    drawLine(
                                        color = whiteLine,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = strokePx,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendHeaderWithBudgetLegend(
    title: String,
    averageText: String,
    budgetLegendText: String,
    isLargeFontScale: Boolean,
) {
    val tokens = YunayuTheme.tokens
    val titleStyle = tokens.typography.metaStrong
    val legendStyle = tokens.typography.metaMono
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val availablePx = with(density) { maxWidth.roundToPx() }
        val swatchPx = with(density) { 10.dp.roundToPx() }
        val swatchGapPx = with(density) { 4.dp.roundToPx() }
        val legendGapPx = with(density) { 10.dp.roundToPx() }
        val titleLegendGapPx = with(density) { 8.dp.roundToPx() }

        val titleWidthPx = remember(title, titleStyle, density) {
            textMeasurer.measure(title, titleStyle, softWrap = false, maxLines = 1).size.width
        }
        val avgWidthPx = remember(averageText, legendStyle, density) {
            textMeasurer.measure(averageText, legendStyle, softWrap = false, maxLines = 1).size.width
        }
        val budgetWidthPx = remember(budgetLegendText, legendStyle, density) {
            textMeasurer.measure(budgetLegendText, legendStyle, softWrap = false, maxLines = 1).size.width
        }

        val legendRowPx = swatchPx + swatchGapPx + avgWidthPx + legendGapPx +
            swatchPx + swatchGapPx + budgetWidthPx
        val fitsSingleHeaderRow = !isLargeFontScale &&
            titleWidthPx + titleLegendGapPx + legendRowPx <= availablePx

        if (fitsSingleHeaderRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = titleStyle,
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MeanLegendItem(averageText)
                    BudgetLegendItem(budgetLegendText)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = titleStyle,
                    color = tokens.colors.inkPrimary,
                )
                if (legendRowPx <= availablePx) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MeanLegendItem(averageText)
                        BudgetLegendItem(budgetLegendText)
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        MeanLegendItem(averageText)
                        BudgetLegendItem(budgetLegendText)
                    }
                }
            }
        }
    }
}

@Composable
private fun MeanLegendItem(text: String) {
    val tokens = YunayuTheme.tokens
    val lineColor = tokens.colors.inkPrimary
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(
            modifier = Modifier
                .width(10.dp)
                .height(4.dp),
        ) {
            val strokePx = 1.5.dp.toPx()
            val dashPx = 3.dp.toPx()
            val gapPx = 2.dp.toPx()
            drawLine(
                color = lineColor,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = strokePx,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, gapPx), 0f),
            )
        }
        Text(
            text = text,
            style = tokens.typography.metaMono,
            color = tokens.colors.inkSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
        )
    }
}

@Composable
private fun BudgetLegendItem(text: String) {
    val tokens = YunayuTheme.tokens
    val lineColor = tokens.colors.alertInk
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(
            modifier = Modifier
                .width(10.dp)
                .height(4.dp),
        ) {
            val strokePx = 1.5.dp.toPx()
            drawLine(
                color = lineColor,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = strokePx,
            )
        }
        Text(
            text = text,
            style = tokens.typography.metaMono,
            color = tokens.colors.alertInk,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
        )
    }
}

@Composable
private fun CategoryCompositionSection(
    section: SwissCategorySection,
    restExpanded: Boolean,
    amountColumnWidth: Dp,
    onCategoryDrill: ((SwissCategoryDrill) -> Unit)?,
    onToggleRest: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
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
                text = section.countText,
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
            )
        }
        Spacer(Modifier.height(8.dp))
        if (section.state == SwissCategorySectionState.NO_EXPENSE || section.rows.isEmpty()) {
            SectionEmptyNote(
                text = section.emptyText.ifEmpty { "本期支出暂无分类数据" },
            )
        } else {
            // 色带与索引表共用一个外框，色带底边由单个分隔线承担，不双线
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperPure, tokens.shapes.sharp)
                    .border(tokens.dimens.borderStructural, tokens.colors.inkPrimary, tokens.shapes.sharp)
                    .clip(tokens.shapes.sharp),
            ) {
                ShareRibbon(rows = section.rows)
                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.inkPrimary,
                )
                SwissIndexTable(
                    rows = section.rows,
                    restExpanded = restExpanded,
                    amountColumnWidth = amountColumnWidth,
                    onCategoryDrill = onCategoryDrill,
                    onToggleRest = onToggleRest,
                )
            }
        }
    }
}

@Composable
private fun ShareRibbon(
    rows: List<SwissCategoryIndexRow>,
) {
    val tokens = YunayuTheme.tokens
    val density = LocalDensity.current
    val minSegmentPx = with(density) { 2.dp.toPx() }
    val dividerStrokePx = with(density) { tokens.dimens.borderStructural.toPx() }
    val a11yDescription = remember(rows) {
        "支出构成：" + rows.joinToString("，") { "${it.label} ${it.percent}%" }
    }
    val fractions = remember(rows) { rows.map { it.shareFraction } }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = a11yDescription
            },
    ) {
        Layout(
            content = {
                rows.forEach { row ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(swatchColorForTone(row.tone)),
                    )
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) { measurables, constraints ->
            val totalWidth = constraints.maxWidth
            val height = constraints.maxHeight
            val widths = computeRibbonSegmentWidthsPx(
                fractions = fractions,
                totalWidthPx = totalWidth,
                minWidthPx = minSegmentPx,
            )
            val placeables = measurables.mapIndexed { idx, measurable ->
                measurable.measure(Constraints.fixed(width = widths[idx], height = height))
            }
            layout(totalWidth, height) {
                var x = 0
                placeables.forEachIndexed { idx, placeable ->
                    placeable.placeRelative(x = x, y = 0)
                    x += widths[idx]
                }
            }
        }

        val separatorColor = tokens.colors.paperPure
        Canvas(modifier = Modifier.fillMaxSize()) {
            val widths = computeRibbonSegmentWidthsPx(
                fractions = fractions,
                totalWidthPx = size.width.roundToInt(),
                minWidthPx = minSegmentPx,
            )
            var x = 0f
            for (i in 0 until widths.lastIndex) {
                x += widths[i]
                drawLine(
                    color = separatorColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = dividerStrokePx,
                )
            }
        }
    }
}

private fun computeRibbonSegmentWidthsPx(
    fractions: List<Float>,
    totalWidthPx: Int,
    minWidthPx: Float,
): IntArray {
    val count = fractions.size
    if (count == 0 || totalWidthPx <= 0) return IntArray(count)
    val sanitized = FloatArray(count) { i -> fractions[i].coerceAtLeast(0f) }
    val sum = sanitized.sum()
    val raw = FloatArray(count) { i ->
        if (sum > 0f) {
            totalWidthPx * (sanitized[i] / sum)
        } else {
            totalWidthPx.toFloat() / count
        }
    }

    if (totalWidthPx >= minWidthPx * count) {
        val widestIdx = raw.indices.maxByOrNull { raw[it] } ?: 0
        var deficit = 0f
        for (i in raw.indices) {
            if (i != widestIdx && raw[i] < minWidthPx) {
                deficit += (minWidthPx - raw[i])
                raw[i] = minWidthPx
            }
        }
        raw[widestIdx] = (raw[widestIdx] - deficit).coerceAtLeast(minWidthPx)
    }

    val widths = IntArray(count)
    var prevX = 0
    var accum = 0f
    for (i in 0 until count) {
        accum += raw[i]
        val nextX = if (i == count - 1) totalWidthPx else accum.roundToInt().coerceIn(prevX, totalWidthPx)
        widths[i] = nextX - prevX
        prevX = nextX
    }
    return widths
}

@Composable
private fun SwissIndexTable(
    rows: List<SwissCategoryIndexRow>,
    restExpanded: Boolean,
    amountColumnWidth: Dp,
    onCategoryDrill: ((SwissCategoryDrill) -> Unit)?,
    onToggleRest: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val percentColumnWidth = rememberPercentColumnWidth()
    val trailingChevronWidth = rememberTrailingChevronWidth()

    Column(modifier = Modifier.fillMaxWidth()) {
        rows.forEachIndexed { index, row ->
            val isRestRow = row.restCount > 0
            val showSubRows = isRestRow && restExpanded && row.children.isNotEmpty()
            val hasNextSibling = index < rows.lastIndex || showSubRows

            if (isRestRow) {
                SwissRestRow(
                    row = row,
                    expanded = restExpanded,
                    amountColumnWidth = amountColumnWidth,
                    percentColumnWidth = percentColumnWidth,
                    trailingChevronWidth = trailingChevronWidth,
                    onClick = onToggleRest,
                )
            } else {
                SwissIndexRow(
                    row = row,
                    amountColumnWidth = amountColumnWidth,
                    percentColumnWidth = percentColumnWidth,
                    trailingChevronWidth = trailingChevronWidth,
                    onClick = row.drill?.let { drill ->
                        onCategoryDrill?.let { callback -> { callback(drill) } }
                    },
                )
            }

            if (hasNextSibling) {
                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.dividerSoft,
                )
            }

            if (showSubRows) {
                row.children.forEachIndexed { childIndex, child ->
                    SwissIndexSubRow(
                        row = child,
                        amountColumnWidth = amountColumnWidth,
                        percentColumnWidth = percentColumnWidth,
                        trailingChevronWidth = trailingChevronWidth,
                        onClick = child.drill?.let { drill ->
                            onCategoryDrill?.let { callback -> { callback(drill) } }
                        },
                    )
                    if (childIndex < row.children.lastIndex || index < rows.lastIndex) {
                        HorizontalDivider(
                            thickness = tokens.dimens.borderStructural,
                            color = tokens.colors.dividerSoft,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwissIndexRow(
    row: SwissCategoryIndexRow,
    amountColumnWidth: Dp,
    percentColumnWidth: Dp,
    trailingChevronWidth: Dp,
    onClick: (() -> Unit)?,
) {
    SwissCategoryRowShell(
        row = row,
        baseBackground = YunayuTheme.tokens.colors.paperPure,
        startPadding = 10.dp,
        amountColumnWidth = amountColumnWidth,
        percentColumnWidth = percentColumnWidth,
        trailingChevronWidth = trailingChevronWidth,
        onClick = onClick,
    )
}

@Composable
private fun SwissIndexSubRow(
    row: SwissCategoryIndexRow,
    amountColumnWidth: Dp,
    percentColumnWidth: Dp,
    trailingChevronWidth: Dp,
    onClick: (() -> Unit)?,
) {
    SwissCategoryRowShell(
        row = row,
        baseBackground = YunayuTheme.tokens.colors.paperHeader,
        startPadding = 22.dp,
        amountColumnWidth = amountColumnWidth,
        percentColumnWidth = percentColumnWidth,
        trailingChevronWidth = trailingChevronWidth,
        onClick = onClick,
    )
}

@Composable
private fun SwissCategoryRowShell(
    row: SwissCategoryIndexRow,
    baseBackground: Color,
    startPadding: Dp,
    amountColumnWidth: Dp,
    percentColumnWidth: Dp,
    trailingChevronWidth: Dp,
    onClick: (() -> Unit)?,
) {
    val tokens = YunayuTheme.tokens
    val isLargeFontScale = LocalDensity.current.fontScale > 1.3f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val bgColor = if (isPressed) tokens.colors.surfaceMuted else baseBackground

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    if (isLargeFontScale) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .background(bgColor)
                .then(clickableModifier)
                .padding(start = startPadding, top = 6.dp, end = 10.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CategorySwatch(tone = row.tone)
                Text(
                    text = row.rankText,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.widthIn(min = 20.dp),
                )
                Text(
                    text = row.label,
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier.width(trailingChevronWidth),
                    contentAlignment = Alignment.Center,
                ) {
                    if (row.drill != null) {
                        Text(
                            text = "›",
                            style = tokens.typography.bodyStrong,
                            color = tokens.colors.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = row.amountText,
                    style = tokens.typography.amountInline,
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.End,
                )
                Text(
                    text = "${row.percent}%",
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(percentColumnWidth),
                )
                Spacer(Modifier.width(trailingChevronWidth))
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .background(bgColor)
                .then(clickableModifier)
                .padding(start = startPadding, top = 6.dp, end = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CategorySwatch(tone = row.tone)
            Text(
                text = row.rankText,
                style = tokens.typography.metaMono,
                color = tokens.colors.inkMuted,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.widthIn(min = 20.dp),
            )
            Text(
                text = row.label,
                style = tokens.typography.bodyStrong,
                color = tokens.colors.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = row.amountText,
                style = tokens.typography.amountInline,
                color = tokens.colors.inkPrimary,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                modifier = Modifier.width(amountColumnWidth),
            )
            Text(
                text = "${row.percent}%",
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                modifier = Modifier.width(percentColumnWidth),
            )
            Box(
                modifier = Modifier.width(trailingChevronWidth),
                contentAlignment = Alignment.Center,
            ) {
                if (row.drill != null) {
                    Text(
                        text = "›",
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun SwissRestRow(
    row: SwissCategoryIndexRow,
    expanded: Boolean,
    amountColumnWidth: Dp,
    percentColumnWidth: Dp,
    trailingChevronWidth: Dp,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val isLargeFontScale = LocalDensity.current.fontScale > 1.3f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val bgColor = if (isPressed) tokens.colors.surfaceMuted else tokens.colors.paperPure
    val hintText = if (expanded) "收起" else "展开 ${row.restCount} 项"
    val chevronText = if (expanded) "▴" else "▾"
    val stateDesc = if (expanded) "已展开" else "已折叠"

    val rowModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = if (isLargeFontScale) 64.dp else 48.dp)
        .background(bgColor)
        .semantics { stateDescription = stateDesc }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick,
        )
        .padding(horizontal = 10.dp, vertical = 6.dp)

    if (isLargeFontScale) {
        Column(
            modifier = rowModifier,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CategorySwatch(tone = row.tone)
                Spacer(Modifier.width(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.label,
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = hintText,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier.width(trailingChevronWidth),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = chevronText,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = row.amountText,
                    style = tokens.typography.amountInline,
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.End,
                )
                Text(
                    text = "${row.percent}%",
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(percentColumnWidth),
                )
                Spacer(Modifier.width(trailingChevronWidth))
            }
        }
    } else {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CategorySwatch(tone = row.tone)
            Spacer(Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.label,
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = hintText,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = row.amountText,
                style = tokens.typography.amountInline,
                color = tokens.colors.inkPrimary,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                modifier = Modifier.width(amountColumnWidth),
            )
            Text(
                text = "${row.percent}%",
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                modifier = Modifier.width(percentColumnWidth),
            )
            Box(
                modifier = Modifier.width(trailingChevronWidth),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = chevronText,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun CategorySwatch(tone: SwissShareTone) {
    val tokens = YunayuTheme.tokens
    val needsBorder = tone == SwissShareTone.RANK_4 || tone == SwissShareTone.REST
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(swatchColorForTone(tone))
            .then(
                if (needsBorder) {
                    Modifier.border(tokens.dimens.borderCard, tokens.colors.cardBorder)
                } else {
                    Modifier
                },
            ),
    )
}

@Composable
private fun swatchColorForTone(tone: SwissShareTone): Color {
    val colors = YunayuTheme.tokens.colors
    return when (tone) {
        SwissShareTone.RANK_1 -> colors.inkPrimary
        SwissShareTone.RANK_2 -> colors.inkSecondary
        SwissShareTone.RANK_3 -> colors.chartMidGrey
        SwissShareTone.RANK_4 -> colors.chartLightGrey
        SwissShareTone.REST -> colors.chartTrack
    }
}

@Composable
private fun TopExpenseIndexTable(
    title: String,
    shareText: String,
    rows: List<SwissTopExpenseRow>,
    emptyText: String,
    amountColumnWidth: Dp,
    onTopExpenseClick: ((Int) -> Unit)?,
) {
    val tokens = YunayuTheme.tokens
    val isLargeFontScale = LocalDensity.current.fontScale > 1.3f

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
                text = title,
                style = tokens.typography.bodyStrong,
                color = tokens.colors.inkPrimary,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                text = shareText,
                style = tokens.typography.metaMono,
                color = tokens.colors.inkMuted,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Spacer(Modifier.height(8.dp))
        if (rows.isEmpty()) {
            SectionEmptyNote(
                text = emptyText.ifEmpty { "本期没有支出记录" },
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperPure, tokens.shapes.sharp)
                    .border(tokens.dimens.borderStructural, tokens.colors.inkPrimary, tokens.shapes.sharp)
                    .clip(tokens.shapes.sharp),
            ) {
                rows.forEachIndexed { index, item ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val rowBg = if (isPressed) tokens.colors.surfaceMuted else tokens.colors.paperPure
                    val rankText = String.format(java.util.Locale.US, "%02d", index + 1)
                    val amountStyle = tokens.typography.bodyStrong.copy(
                        fontWeight = FontWeight.Black,
                        fontFeatureSettings = "tnum",
                    )

                    val rowModifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (isLargeFontScale) 64.dp else 48.dp)
                        .background(rowBg)
                        .let { m ->
                            if (onTopExpenseClick != null) {
                                m.clickable(
                                    interactionSource = interactionSource,
                                    indication = LocalIndication.current,
                                    onClick = { onTopExpenseClick(index) },
                                )
                            } else {
                                m
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)

                    if (isLargeFontScale) {
                        Column(
                            modifier = rowModifier,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = rankText,
                                    style = tokens.typography.metaMono,
                                    color = tokens.colors.inkMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(20.dp),
                                )
                                Text(
                                    text = item.title,
                                    style = tokens.typography.bodyStrong,
                                    color = tokens.colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = item.meta,
                                    style = tokens.typography.metaMono,
                                    color = tokens.colors.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = item.amountText,
                                    style = amountStyle,
                                    color = tokens.colors.inkPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.End,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = rowModifier,
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = rankText,
                                style = tokens.typography.metaMono,
                                color = tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.width(20.dp),
                            )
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
                            Text(
                                text = item.amountText,
                                style = amountStyle,
                                color = tokens.colors.inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(amountColumnWidth),
                            )
                        }
                    }
                    if (index < rows.lastIndex) {
                        HorizontalDivider(
                            thickness = tokens.dimens.borderStructural,
                            color = tokens.colors.dividerSoft,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionEmptyNote(text: String) {
    val tokens = YunayuTheme.tokens
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(tokens.colors.paperPure, tokens.shapes.sharp)
            .border(tokens.dimens.borderCard, tokens.colors.cardBorder, tokens.shapes.sharp)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            style = tokens.typography.body,
            color = tokens.colors.inkSecondary,
        )
    }
}

@Composable
private fun rememberAmountColumnWidth(texts: List<String>): Dp {
    val tokens = YunayuTheme.tokens
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val style = tokens.typography.amountInline
    return remember(texts, density, style) {
        val maxPx = texts.maxOfOrNull { text ->
            textMeasurer.measure(text = text, style = style).size.width
        } ?: 0
        with(density) { maxPx.toDp() }
    }
}

@Composable
private fun rememberPercentColumnWidth(): Dp {
    val tokens = YunayuTheme.tokens
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val style = tokens.typography.metaMono
    return remember(density, style) {
        val px = textMeasurer.measure(text = "100%", style = style).size.width
        with(density) { px.toDp() }
    }
}

@Composable
private fun rememberTrailingChevronWidth(): Dp {
    val tokens = YunayuTheme.tokens
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val chevronStyle = tokens.typography.bodyStrong
    val restChevronStyle = tokens.typography.metaMono
    return remember(density, chevronStyle, restChevronStyle) {
        val maxPx = maxOf(
            textMeasurer.measure(text = "›", style = chevronStyle).size.width,
            textMeasurer.measure(text = "▾", style = restChevronStyle).size.width,
            textMeasurer.measure(text = "▴", style = restChevronStyle).size.width,
        )
        with(density) { maxPx.toDp() }.coerceAtLeast(12.dp)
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
    emptyTitle: String = "还没有本月流水",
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
                        text = emptyTitle,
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
