package com.expfal.yunayu.ui.screen.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissSpineScaffold
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding
import com.expfal.yunayu.ui.util.BudgetPaceStatus
import com.expfal.yunayu.ui.util.OverviewPacingUi
import kotlin.math.roundToInt

/** 日节奏柱状条模型。 */
data class DailyRhythmBar(
    val heightFraction: Float,
    val isActive: Boolean = false,
    val isToday: Boolean = false,
    val isOverBudget: Boolean = false,
    val dayLabel: String = "",
    val dateLabel: String = "",
    val amountText: String = "—",
    val expenseCount: Int = 0,
    val startMs: Long = 0L,
    val endMs: Long = 0L,
)

/** 支出权重块模型。 */
data class ExpenseWeightBlock(
    val title: String,
    val percentText: String,
    val amountText: String,
    val barFraction: Float,
    val weightRatio: Float = 1f,
    val detailMeta: String = "",
    val transactionId: Long? = null,
    val shareFraction: Float = barFraction,
    val isRemainder: Boolean = false,
    val remainderCount: Int = 0,
)

/** 蒙德里安通高切割布局状态。 */
internal enum class MondrianMode { Empty, Single, Pair, Triple, Column, Stagger, FiveColumn, FiveSplit }

/** 蒙德里安通高切割几何规划结果。 */
internal data class MondrianPlan(
    val mode: MondrianMode,
    val canvasHeightDp: Float,
    /** Pair / Triple / Column / FiveColumn / FiveSplit：左碑或左列宽。Stagger：上排左格宽。 */
    val leftWidthDp: Float = 0f,
    /** Pair / Triple / Column / FiveColumn / FiveSplit：右列宽。Stagger：上排右格宽。 */
    val rightWidthDp: Float = 0f,
    /** Stagger：下排左格宽（放 04）。 */
    val bottomLeftWidthDp: Float = 0f,
    /** Stagger：下排右格宽（放 03）。 */
    val bottomRightWidthDp: Float = 0f,
    /** FiveSplit：左列各段高度，顺序与 blocks[0..1] 一致。 */
    val leftStackHeightsDp: List<Float> = emptyList(),
    /** Triple / Column / FiveColumn / FiveSplit：右列各段高度，顺序与右列块一致。 */
    val rightStackHeightsDp: List<Float> = emptyList(),
    val topRowHeightDp: Float = 0f,
    val bottomRowHeightDp: Float = 0f,
)

/** 蒙德里安格内三级信息密度档位。 */
internal enum class MosaicDensity { Hero, Standard, Compact }

internal const val MOSAIC_RIGHT_MIN_DP = 118f
internal const val MOSAIC_RIGHT_MAX_DP = 156f
internal const val MOSAIC_RIGHT_FRACTION = 0.40f
internal const val MOSAIC_MIN_CELL_HEIGHT_DP = 48f

/** 计算画布可用的最大视口高度（扣除标题行、收入条、底部汇总与可选备份提醒）。 */
internal fun availableCanvasHeightDp(
    viewportHeightDp: Float,
    fontScale: Float,
    showBackupReminder: Boolean,
): Float {
    val scale = fontScale.coerceAtLeast(1f)
    val chrome = 28f + // 滚动区上下 padding 14 × 2
        18f * scale + // 标题行 bodyStrong lineHeight 18
        10f + // 标题与画布间距
        12f + // 画布与收入条间距
        (20f + 18f * scale + 2f) + // 收入条：上下 padding 10 × 2 + 行高 + 边框
        12f + // 收入条与底部汇总间距
        (1f + 6f + 8f + 16f * scale + 12f) + // 底部汇总：分割线、间距、上下 padding、行高、底部 padding
        (if (showBackupReminder) 10f + 16f + 16f * scale + 2f else 0f)
    return (viewportHeightDp - chrome).coerceAtLeast(0f)
}

/** 根据模式、可用高度与字号缩放计算蒙德里安画布高度（受各模式上下限约束）。 */
internal fun mosaicCanvasHeightDp(
    mode: MondrianMode,
    availableDp: Float,
    fontScale: Float,
): Float {
    val (baseMin, baseMax) = when (mode) {
        MondrianMode.Empty -> return 0f
        MondrianMode.Single -> 144f to 240f
        MondrianMode.Pair -> 168f to 300f
        MondrianMode.Triple -> 208f to 400f
        MondrianMode.Column -> 240f to 460f
        MondrianMode.Stagger -> 203f to 420f
        MondrianMode.FiveColumn -> 293f to 500f
        MondrianMode.FiveSplit -> 240f to 460f
    }
    val scale = fontScale.coerceAtLeast(1f)
    val minH = baseMin * scale
    val maxH = maxOf(baseMax * scale, minH)
    if (availableDp.isNaN()) return minH
    return availableDp.coerceIn(minH, maxH)
}

/** 根据画布高度与字号缩放返回右列 / 堆叠列的最小段高。 */
internal fun mosaicMinSegmentHeightDp(canvasHeightDp: Float, fontScale: Float): Float {
    val scale = fontScale.coerceAtLeast(1f)
    val base = canvasHeightDp / scale
    return when {
        base >= 360f -> 90f * scale
        base >= 232f -> 72f * scale
        else -> 60f * scale
    }
}

/** 将 [totalDp] 按 [weights] 比例分配，保证每项不低于 [minDp] 且总和守恒。 */
internal fun allocateWithMin(
    weights: List<Float>,
    totalDp: Float,
    minDp: Float,
): List<Float> {
    val n = weights.size
    if (n == 0) return emptyList()
    require(totalDp + 0.01f >= n * minDp) { "totalDp too small for minimums" }
    val result = FloatArray(n)
    val locked = BooleanArray(n)
    while (true) {
        val free = (0 until n).filter { !locked[it] }
        val lockedSum = (0 until n).filter { locked[it] }.sumOf { result[it].toDouble() }.toFloat()
        val remain = totalDp - lockedSum
        val wSum = free.sumOf { weights[it].coerceAtLeast(0f).toDouble() }.toFloat()
        var changed = false
        val raw = FloatArray(n)
        for (i in free) {
            raw[i] = if (wSum <= 0f) {
                remain / free.size
            } else {
                remain * weights[i].coerceAtLeast(0f) / wSum
            }
            if (raw[i] < minDp) {
                result[i] = minDp
                locked[i] = true
                changed = true
            }
        }
        if (!changed) {
            for (i in free) result[i] = raw[i]
            break
        }
    }
    return result.toList()
}

/** 根据已降序排列的支出占比 [shares] 与画布宽度规划蒙德里安几何。 */
internal fun planMondrianMosaic(
    shares: List<Float>,
    canvasWidthDp: Float,
    fontScale: Float = 1f,
    availableCanvasHeightDp: Float = Float.NaN,
): MondrianPlan {
    if (shares.isEmpty()) {
        return MondrianPlan(mode = MondrianMode.Empty, canvasHeightDp = 0f)
    }
    val scale = fontScale.coerceAtLeast(1f)
    val innerW = (canvasWidthDp - 2f).coerceAtLeast(0f)
    val splitW = (innerW - 1f).coerceAtLeast(0f)

    fun adaptiveRightWidth(fraction: Float): Float =
        (splitW * fraction)
            .coerceIn(MOSAIC_RIGHT_MIN_DP, MOSAIC_RIGHT_MAX_DP)
            .coerceAtMost((splitW - MOSAIC_RIGHT_MIN_DP).coerceAtLeast(0f))

    return when (shares.size) {
        1 -> MondrianPlan(
            mode = MondrianMode.Single,
            canvasHeightDp = mosaicCanvasHeightDp(MondrianMode.Single, availableCanvasHeightDp, scale),
            leftWidthDp = innerW,
        )
        2 -> {
            val base = (splitW * MOSAIC_RIGHT_FRACTION)
                .coerceIn(MOSAIC_RIGHT_MIN_DP, MOSAIC_RIGHT_MAX_DP)
            val right = maxOf(base, splitW * shares[1])
                .coerceAtMost((splitW - MOSAIC_RIGHT_MIN_DP).coerceAtLeast(0f))
            val left = (splitW - right).coerceAtLeast(0f)
            MondrianPlan(
                mode = MondrianMode.Pair,
                canvasHeightDp = mosaicCanvasHeightDp(MondrianMode.Pair, availableCanvasHeightDp, scale),
                leftWidthDp = left,
                rightWidthDp = right,
            )
        }
        3 -> {
            val canvasH = mosaicCanvasHeightDp(MondrianMode.Triple, availableCanvasHeightDp, scale)
            val right = adaptiveRightWidth(MOSAIC_RIGHT_FRACTION)
            val left = (splitW - right).coerceAtLeast(0f)
            val availableH = (canvasH - 2f - 1f).coerceAtLeast(0f)
            val minSegH = minOf(mosaicMinSegmentHeightDp(canvasH, scale), availableH / 2f)
            val rightHeights = allocateWithMin(
                weights = listOf(shares[1], shares[2]),
                totalDp = availableH,
                minDp = minSegH,
            )
            MondrianPlan(
                mode = MondrianMode.Triple,
                canvasHeightDp = canvasH,
                leftWidthDp = left,
                rightWidthDp = right,
                rightStackHeightsDp = rightHeights,
            )
        }
        4 -> {
            val first = shares[0]
            val second = shares[1]
            val stagger = first < 0.35f && (first - second) < 0.08f
            if (stagger) {
                val canvasH = mosaicCanvasHeightDp(MondrianMode.Stagger, availableCanvasHeightDp, scale)
                val inner = (canvasH - 3f).coerceAtLeast(0f)
                val topRowH = inner * (104f / 200f)
                val bottomRowH = inner - topRowH
                val topLeft = splitW * 0.58f
                val topRight = (splitW - topLeft).coerceAtLeast(0f)
                val bottomLeft = splitW * 0.42f
                val bottomRight = (splitW - bottomLeft).coerceAtLeast(0f)
                MondrianPlan(
                    mode = MondrianMode.Stagger,
                    canvasHeightDp = canvasH,
                    leftWidthDp = topLeft,
                    rightWidthDp = topRight,
                    bottomLeftWidthDp = bottomLeft,
                    bottomRightWidthDp = bottomRight,
                    topRowHeightDp = topRowH,
                    bottomRowHeightDp = bottomRowH,
                )
            } else {
                val canvasH = mosaicCanvasHeightDp(MondrianMode.Column, availableCanvasHeightDp, scale)
                val right = adaptiveRightWidth(MOSAIC_RIGHT_FRACTION)
                val left = (splitW - right).coerceAtLeast(0f)
                val availableH = (canvasH - 2f - 2f).coerceAtLeast(0f)
                val minSegH = minOf(mosaicMinSegmentHeightDp(canvasH, scale), availableH / 3f)
                val rightHeights = allocateWithMin(
                    weights = listOf(shares[1], shares[2], shares[3]),
                    totalDp = availableH,
                    minDp = minSegH,
                )
                MondrianPlan(
                    mode = MondrianMode.Column,
                    canvasHeightDp = canvasH,
                    leftWidthDp = left,
                    rightWidthDp = right,
                    rightStackHeightsDp = rightHeights,
                )
            }
        }
        else -> {
            val first = shares[0]
            val second = shares[1]
            val fiveSplit = first < 0.35f && (first - second) < 0.08f
            if (fiveSplit) {
                val canvasH = mosaicCanvasHeightDp(MondrianMode.FiveSplit, availableCanvasHeightDp, scale)
                val right = adaptiveRightWidth(0.44f)
                val left = (splitW - right).coerceAtLeast(0f)
                val leftAvailableH = (canvasH - 3f).coerceAtLeast(0f)
                val rightAvailableH = (canvasH - 4f).coerceAtLeast(0f)
                val baseMinSeg = mosaicMinSegmentHeightDp(canvasH, scale)
                val leftHeights = allocateWithMin(
                    weights = listOf(shares[0], shares[1]),
                    totalDp = leftAvailableH,
                    minDp = minOf(baseMinSeg, leftAvailableH / 2f),
                )
                val rightHeights = allocateWithMin(
                    weights = listOf(shares[2], shares[3], shares[4]),
                    totalDp = rightAvailableH,
                    minDp = minOf(baseMinSeg, rightAvailableH / 3f),
                )
                MondrianPlan(
                    mode = MondrianMode.FiveSplit,
                    canvasHeightDp = canvasH,
                    leftWidthDp = left,
                    rightWidthDp = right,
                    leftStackHeightsDp = leftHeights,
                    rightStackHeightsDp = rightHeights,
                )
            } else {
                val canvasH = mosaicCanvasHeightDp(MondrianMode.FiveColumn, availableCanvasHeightDp, scale)
                val right = adaptiveRightWidth(MOSAIC_RIGHT_FRACTION)
                val left = (splitW - right).coerceAtLeast(0f)
                val availableH = (canvasH - 2f - 3f).coerceAtLeast(0f)
                val minSegH = minOf(mosaicMinSegmentHeightDp(canvasH, scale), availableH / 4f)
                val rightHeights = allocateWithMin(
                    weights = listOf(shares[1], shares[2], shares[3], shares[4]),
                    totalDp = availableH,
                    minDp = minSegH,
                )
                MondrianPlan(
                    mode = MondrianMode.FiveColumn,
                    canvasHeightDp = canvasH,
                    leftWidthDp = left,
                    rightWidthDp = right,
                    rightStackHeightsDp = rightHeights,
                )
            }
        }
    }
}

/** 判定单个格子的信息密度档位。 */
internal fun mosaicDensity(
    rank: Int,
    contentWidthDp: Float,
    cellHeightDp: Float,
): MosaicDensity = when {
    rank == 0 && contentWidthDp >= 140f && cellHeightDp >= 96f -> MosaicDensity.Hero
    cellHeightDp < 64f || contentWidthDp < 100f -> MosaicDensity.Compact
    else -> MosaicDensity.Standard
}

/** 持有资金账户明细行。 */
data class HeldAccountLine(
    val name: String,
    val amountText: String,
)

/** 「览」切片无状态 UI 快照。 */
data class OverviewUiState(
    val weekCode: String,
    val isOverBudget: Boolean,
    val heroLabel: String,
    val heroSign: String,
    val heroInt: String,
    val heroDecimal: String,
    val monthRemainingOrOverBadge: String,
    val remainingDaysText: String,
    val dailyBars: List<DailyRhythmBar>,
    val weeklyExpenseSummary: String,
    val weightBlocks: List<ExpenseWeightBlock> = emptyList(),
    val weeklyIncomeLabel: String,
    val weeklyIncomeAmount: String,
    val footerLeftText: String,
    val footerRightNetText: String,
    val heldTotalText: String,
    val heldAccounts: List<HeldAccountLine>,
    val fundsExpanded: Boolean = false,
    val budgetConfigured: Boolean = true,
    val showBackupReminder: Boolean = false,
    val todayDayLabel: String = "四",
    val weekStartMs: Long = 0L,
    val weekEndMs: Long = 0L,
    val pacing: OverviewPacingUi? = null,
)

/** 切片 1：主焦点 · 「览」（超支原地变色，不切换页面）。 */
@Composable
fun OverviewContent(
    state: OverviewUiState,
    onNavSelect: (SwissNavDestination) -> Unit,
    onBlockClick: (ExpenseWeightBlock) -> Unit,
    onToggleFunds: () -> Unit,
    modifier: Modifier = Modifier,
    onHeroClick: () -> Unit = {},
    onDailyBarClick: (DailyRhythmBar) -> Unit = {},
    onOpenWeeklyReport: () -> Unit = {},
    onIncomeClick: () -> Unit = {},
    onFooterSummaryClick: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onDismissBackup: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    embeddedInSpine: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(tokens.colors.paperWarm)) {
            OverviewHeroRow(
                state = state,
                onHeroClick = onHeroClick,
                onDailyBarClick = onDailyBarClick,
                onOpenWeeklyReport = onOpenWeeklyReport,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(tokens.colors.canvasStone),
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    val viewportHeightDp = maxHeight.value
                    val fontScale = LocalDensity.current.fontScale
                    val availableCanvasH = availableCanvasHeightDp(
                        viewportHeightDp = viewportHeightDp,
                        fontScale = fontScale,
                        showBackupReminder = state.showBackupReminder,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                text = "本周支出权重",
                                style = tokens.typography.bodyStrong,
                                color = tokens.colors.inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.alignByBaseline(),
                            )
                            Text(
                                text = state.weeklyExpenseSummary,
                                style = tokens.typography.metaMono,
                                color = tokens.colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.alignByBaseline(),
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        if (state.weightBlocks.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = tokens.shapes.sharp,
                                color = tokens.colors.paperPure,
                                border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 22.dp),
                                ) {
                                    Text(
                                        text = "本周还没有支出",
                                        style = tokens.typography.bodyStrong,
                                        color = tokens.colors.inkPrimary,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "点左侧「记」记下第一笔开销。",
                                        style = tokens.typography.metaMono,
                                        color = tokens.colors.inkMuted,
                                    )
                                }
                            }
                        } else {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val plan = planMondrianMosaic(
                                    shares = state.weightBlocks.map { it.shareFraction },
                                    canvasWidthDp = maxWidth.value,
                                    fontScale = fontScale,
                                    availableCanvasHeightDp = availableCanvasH,
                                )
                                MondrianMosaic(
                                    blocks = state.weightBlocks,
                                    plan = plan,
                                    isOverBudget = state.isOverBudget,
                                    onBlockClick = onBlockClick,
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        IncomeSummaryStrip(
                            label = state.weeklyIncomeLabel,
                            amount = state.weeklyIncomeAmount,
                            onClick = onIncomeClick,
                        )

                        Spacer(Modifier.height(12.dp))

                        // 底部汇总（含备份提醒）：随内容排布，高屏由画布吸收空白，小屏可滚动到达
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                        ) {
                            HorizontalDivider(color = tokens.colors.dividerSubtle)
                            Spacer(Modifier.height(6.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onFooterSummaryClick)
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = state.footerLeftText,
                                    style = tokens.typography.metaMono,
                                    color = tokens.colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = state.footerRightNetText,
                                        style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.colors.inkPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Text(
                                        text = "›",
                                        style = tokens.typography.metaMono,
                                        color = tokens.colors.inkMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }

                            if (state.showBackupReminder) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = tokens.shapes.sharp,
                                    color = tokens.colors.paperPure,
                                    border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "超过 14 天未备份",
                                            style = tokens.typography.metaMono,
                                            color = tokens.colors.inkSecondary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "去备份",
                                            style = tokens.typography.metaStrong.copy(
                                                textDecoration = TextDecoration.Underline,
                                            ),
                                            color = tokens.colors.inkPrimary,
                                            modifier = Modifier.clickable(onClick = onOpenBackup),
                                        )
                                        Text(
                                            text = "忽略",
                                            style = tokens.typography.metaMono,
                                            color = tokens.colors.inkMuted,
                                            modifier = Modifier.clickable(onClick = onDismissBackup),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HeldFundsFooter(
                totalText = state.heldTotalText,
                accounts = state.heldAccounts,
                expanded = state.fundsExpanded,
                onToggle = onToggleFunds,
            )
        }
    }
    if (embeddedInSpine) {
        body()
    } else {
        SwissSpineScaffold(
            active = SwissNavDestination.OVERVIEW,
            weekCode = state.weekCode,
            onSelect = onNavSelect,
            containerColor = tokens.colors.paperWarm,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            modifier = modifier,
            content = body,
        )
    }
}

@Composable
private fun OverviewHeroRow(
    state: OverviewUiState,
    onHeroClick: () -> Unit,
    onDailyBarClick: (DailyRhythmBar) -> Unit,
    onOpenWeeklyReport: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val accentInk = if (state.isOverBudget) tokens.colors.alertInk else tokens.colors.inkPrimary
    val labelInk = if (state.isOverBudget) tokens.colors.alertInk else tokens.colors.inkSecondary
    val affixInk = if (state.isOverBudget) tokens.colors.alertInk else tokens.colors.inkSecondary
    val heroIntStyle = tokens.typography.heroInt
    var rhythmMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.colors.paperWarm)
            .padding(top = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            // 左 7 份：本周余额 / 原地超支 / 未设预算引导
            Column(
                modifier = Modifier
                    .weight(7f)
                    .fillMaxHeight()
                    .clickable(onClick = onHeroClick)
                    .padding(start = 16.dp, top = 12.dp, end = 10.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                if (!state.budgetConfigured) {
                    Text(
                        text = "尚未设定月预算",
                        style = tokens.typography.metaStrong,
                        color = tokens.colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "看清本周还可花",
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkPrimary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = onHeroClick,
                        shape = tokens.shapes.sharp,
                        color = tokens.colors.volt,
                        border = BorderStroke(tokens.dimens.borderStructural, tokens.colors.voltStroke),
                    ) {
                        Text(
                            text = "设定预算",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.voltStroke,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                } else {
                    Text(
                        text = state.heroLabel,
                        style = tokens.typography.metaStrong,
                        color = labelInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = state.heroSign,
                            style = tokens.typography.heroAffix,
                            color = affixInk,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .alignByBaseline(),
                        )
                        Text(
                            text = state.heroInt,
                            style = heroIntStyle,
                            color = accentInk,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.alignByBaseline(),
                        )
                        Text(
                            text = state.heroDecimal,
                            style = tokens.typography.heroAffix,
                            color = affixInk,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .alignByBaseline(),
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (state.isOverBudget) {
                                Box(
                                    modifier = Modifier
                                        .background(tokens.colors.alertBadgeBg, tokens.shapes.sharp)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = state.monthRemainingOrOverBadge,
                                        style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.colors.alertBadgeFg,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            } else {
                                Text(
                                    text = state.monthRemainingOrOverBadge,
                                    style = tokens.typography.metaMono,
                                    color = tokens.colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = state.remainingDaysText,
                                style = tokens.typography.metaMono,
                                color = tokens.colors.inkSecondary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }

                        if (state.pacing != null) {
                            Spacer(Modifier.height(8.dp))
                            BudgetPacingRuler(pacing = state.pacing)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(tokens.dimens.borderStructural)
                    .fillMaxHeight()
                    .background(tokens.colors.dividerWarm),
            )

            // 右 5 份：诚实 7 天日节奏（点击整块弹出本周每日支出浮卡）
            Box(
                modifier = Modifier
                    .weight(5f)
                    .fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = "查看本周每日支出节奏" }
                        .clickable { rhythmMenuExpanded = true }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "日节奏 ▾",
                        style = tokens.typography.metaStrong,
                        color = tokens.colors.inkSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        state.dailyBars.forEach { bar ->
                            val fill = when {
                                bar.isOverBudget -> tokens.colors.alertBarFill
                                bar.isToday -> tokens.colors.volt
                                bar.isActive -> tokens.colors.inkPrimary
                                else -> tokens.colors.chartTrack
                            }
                            val strokeModifier = when {
                                bar.isOverBudget -> Modifier.border(
                                    tokens.dimens.barHighlightStroke,
                                    tokens.colors.alertBarStroke,
                                )
                                bar.isToday -> Modifier.border(
                                    tokens.dimens.barHighlightStroke,
                                    tokens.colors.voltStroke,
                                )
                                else -> Modifier
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(bar.heightFraction.coerceIn(0.04f, 1f))
                                    .background(fill)
                                    .then(strokeModifier),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "一",
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                        )
                        Text(
                            text = state.todayDayLabel,
                            style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                            color = if (state.isOverBudget) tokens.colors.alertInk else tokens.colors.inkPrimary,
                        )
                        Text(
                            text = "日",
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                        )
                    }
                }

                DailyRhythmPopover(
                    expanded = rhythmMenuExpanded,
                    weekCode = state.weekCode,
                    dailyBars = state.dailyBars,
                    onDismissRequest = { rhythmMenuExpanded = false },
                    onBarClick = { bar ->
                        rhythmMenuExpanded = false
                        onDailyBarClick(bar)
                    },
                    onOpenWeeklyReport = {
                        rhythmMenuExpanded = false
                        onOpenWeeklyReport()
                    },
                )
            }
        }
        HorizontalDivider(
            thickness = tokens.dimens.borderStructural,
            color = tokens.colors.inkPrimary,
        )
    }
}

@Composable
private fun BudgetPacingRuler(
    pacing: OverviewPacingUi,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    val trackColor = tokens.colors.chartTrack
    val fillColor = if (pacing.status == BudgetPaceStatus.OVER) {
        tokens.colors.alertBlockFill
    } else {
        tokens.colors.inkPrimary
    }
    val tickBaseColor = tokens.colors.inkPrimary
    val tickOverlapColor = if (pacing.status == BudgetPaceStatus.OVER) {
        tokens.colors.spineText
    } else {
        tokens.colors.paperPure
    }

    val leftColor = when (pacing.status) {
        BudgetPaceStatus.FAST, BudgetPaceStatus.OVER -> tokens.colors.alertInk
        BudgetPaceStatus.NORMAL, BudgetPaceStatus.NO_QUOTA, BudgetPaceStatus.UNSET -> tokens.colors.inkSecondary
    }
    val leftStyle = when (pacing.status) {
        BudgetPaceStatus.FAST, BudgetPaceStatus.OVER -> tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold)
        BudgetPaceStatus.NORMAL, BudgetPaceStatus.NO_QUOTA, BudgetPaceStatus.UNSET -> tokens.typography.metaMono
    }
    val rightColor = when (pacing.status) {
        BudgetPaceStatus.OVER -> tokens.colors.alertInk
        BudgetPaceStatus.NO_QUOTA -> tokens.colors.inkSecondary
        BudgetPaceStatus.NORMAL, BudgetPaceStatus.FAST, BudgetPaceStatus.UNSET -> tokens.colors.inkPrimary
    }
    val rightStyle = tokens.typography.metaMono

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = pacing.contentDescription
            },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
        ) {
            val trackHeightPx = 6.dp.toPx().coerceAtMost(size.height)
            val trackTop = (size.height - trackHeightPx) / 2f
            drawRect(
                color = trackColor,
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackHeightPx),
            )

            val fillWidthPx = size.width * pacing.spendFillFraction.coerceIn(0f, 1f)
            if (fillWidthPx > 0f) {
                drawRect(
                    color = fillColor,
                    topLeft = Offset(0f, trackTop),
                    size = Size(fillWidthPx, trackHeightPx),
                )
            }

            val tickWidthPx = 2.dp.roundToPx().coerceAtLeast(1).toFloat().coerceAtMost(size.width)
            val tickLeft = ((size.width - tickWidthPx) * pacing.timeTickFraction.coerceIn(0f, 1f))
                .roundToInt()
                .toFloat()
            drawRect(
                color = tickBaseColor,
                topLeft = Offset(tickLeft, 0f),
                size = Size(tickWidthPx, size.height),
            )

            if (fillWidthPx > 0f) {
                val overlapLeft = maxOf(tickLeft, 0f)
                val overlapRight = minOf(tickLeft + tickWidthPx, fillWidthPx)
                if (overlapRight > overlapLeft) {
                    drawRect(
                        color = tickOverlapColor,
                        topLeft = Offset(overlapLeft, trackTop),
                        size = Size(overlapRight - overlapLeft, trackHeightPx),
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Layout(
            modifier = Modifier.fillMaxWidth(),
            content = {
                Text(
                    text = pacing.leftText,
                    style = leftStyle,
                    color = leftColor,
                    maxLines = 2,
                )
                Text(
                    text = pacing.rightText,
                    style = rightStyle,
                    color = rightColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                )
            },
            measurePolicy = PacingTextMeasurePolicy,
        )
    }
}

private val PacingGap = 8.dp
private val PacingStackGap = 2.dp

private fun fitsPacingSingleRow(
    leftWidth: Int,
    rightWidth: Int,
    gapPx: Int,
    availableWidth: Int,
): Boolean {
    if (availableWidth == Constraints.Infinity) return true
    return leftWidth.toLong() + gapPx.toLong() + rightWidth.toLong() <= availableWidth.toLong()
}

private object PacingTextMeasurePolicy : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val gapPx = PacingGap.roundToPx()
        val stackGapPx = PacingStackGap.roundToPx()
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val singleLineConstraints = looseConstraints.copy(maxWidth = Constraints.Infinity)

        return when (measurables.size) {
            0 -> {
                val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
                val height = constraints.minHeight
                layout(width, height) {}
            }
            1 -> {
                val child = measurables[0].measure(looseConstraints)
                val width = if (constraints.hasBoundedWidth) {
                    constraints.maxWidth
                } else {
                    constraints.constrainWidth(child.width)
                }
                val height = constraints.constrainHeight(child.height)
                layout(width, height) {
                    child.placeRelative(0, 0)
                }
            }
            else -> {
                val leftMeasurable = measurables[0]
                val rightMeasurable = measurables[1]
                val leftNaturalWidth = leftMeasurable.maxIntrinsicWidth(Constraints.Infinity)
                val rightNaturalWidth = rightMeasurable.maxIntrinsicWidth(Constraints.Infinity)
                val singleRow = fitsPacingSingleRow(
                    leftWidth = leftNaturalWidth,
                    rightWidth = rightNaturalWidth,
                    gapPx = gapPx,
                    availableWidth = constraints.maxWidth,
                )

                if (singleRow) {
                    val left = leftMeasurable.measure(singleLineConstraints)
                    val right = rightMeasurable.measure(singleLineConstraints)
                    val contentWidth = (left.width.toLong() + gapPx.toLong() + right.width.toLong())
                        .coerceAtMost(Int.MAX_VALUE.toLong())
                        .toInt()
                    val width = if (constraints.hasBoundedWidth) {
                        constraints.maxWidth
                    } else {
                        constraints.constrainWidth(contentWidth)
                    }
                    val height = constraints.constrainHeight(maxOf(left.height, right.height))
                    layout(width, height) {
                        val leftY = (height - left.height) / 2
                        val rightY = (height - right.height) / 2
                        left.placeRelative(0, leftY)
                        right.placeRelative(width - right.width, rightY)
                    }
                } else {
                    val left = leftMeasurable.measure(looseConstraints)
                    val right = rightMeasurable.measure(looseConstraints)
                    val contentWidth = maxOf(left.width, right.width)
                    val width = if (constraints.hasBoundedWidth) {
                        constraints.maxWidth
                    } else {
                        constraints.constrainWidth(contentWidth)
                    }
                    val height = constraints.constrainHeight(left.height + stackGapPx + right.height)
                    layout(width, height) {
                        left.placeRelative(0, 0)
                        right.placeRelative(0, left.height + stackGapPx)
                    }
                }
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ): Int = when (measurables.size) {
        0 -> 0
        1 -> measurables[0].minIntrinsicWidth(height)
        else -> maxOf(
            measurables[0].minIntrinsicWidth(height),
            measurables[1].minIntrinsicWidth(height),
        )
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ): Int = when (measurables.size) {
        0 -> 0
        1 -> measurables[0].maxIntrinsicWidth(height)
        else -> {
            val gapPx = PacingGap.roundToPx()
            (
                measurables[0].maxIntrinsicWidth(height).toLong() +
                    gapPx.toLong() +
                    measurables[1].maxIntrinsicWidth(height).toLong()
                ).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ): Int = measureIntrinsicHeight(measurables = measurables, width = width, useMin = true)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ): Int = measureIntrinsicHeight(measurables = measurables, width = width, useMin = false)

    private fun IntrinsicMeasureScope.measureIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
        useMin: Boolean,
    ): Int {
        val gapPx = PacingGap.roundToPx()
        val stackGapPx = PacingStackGap.roundToPx()
        fun IntrinsicMeasurable.heightFor(w: Int): Int =
            if (useMin) minIntrinsicHeight(w) else maxIntrinsicHeight(w)

        return when (measurables.size) {
            0 -> 0
            1 -> measurables[0].heightFor(width)
            else -> {
                val left = measurables[0]
                val right = measurables[1]
                val leftNaturalWidth = left.maxIntrinsicWidth(Constraints.Infinity)
                val rightNaturalWidth = right.maxIntrinsicWidth(Constraints.Infinity)
                if (fitsPacingSingleRow(leftNaturalWidth, rightNaturalWidth, gapPx, width)) {
                    maxOf(
                        left.heightFor(Constraints.Infinity),
                        right.heightFor(Constraints.Infinity),
                    )
                } else {
                    left.heightFor(width) +
                        stackGapPx +
                        right.heightFor(Constraints.Infinity)
                }
            }
        }
    }
}

@Composable
private fun DailyRhythmPopover(
    expanded: Boolean,
    weekCode: String,
    dailyBars: List<DailyRhythmBar>,
    onDismissRequest: () -> Unit,
    onBarClick: (DailyRhythmBar) -> Unit,
    onOpenWeeklyReport: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = tokens.shapes.sharp,
        containerColor = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.inkPrimary),
        shadowElevation = 4.dp,
        tonalElevation = 0.dp,
        modifier = Modifier.widthIn(min = 224.dp, max = 268.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "本周每日支出 · $weekCode",
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperWarm)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
            HorizontalDivider(color = tokens.colors.dividerSoft)

            dailyBars.forEachIndexed { index, bar ->
                if (index > 0) {
                    HorizontalDivider(color = tokens.colors.dividerSoft)
                }
                val canDrill = bar.expenseCount > 0 && bar.endMs > bar.startMs
                val dayTextColor = when {
                    bar.isOverBudget -> tokens.colors.alertInk
                    bar.isToday || canDrill -> tokens.colors.inkPrimary
                    else -> tokens.colors.inkMuted
                }
                val amountColor = when {
                    bar.isOverBudget -> tokens.colors.alertInk
                    canDrill -> tokens.colors.inkPrimary
                    else -> tokens.colors.inkMuted
                }
                val fill = when {
                    bar.isOverBudget -> tokens.colors.alertBarFill
                    bar.isToday -> tokens.colors.volt
                    else -> tokens.colors.inkPrimary
                }
                val barBorder = if (bar.isToday) {
                    Modifier.border(1.dp, tokens.colors.voltStroke)
                } else {
                    Modifier
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (bar.isToday) tokens.colors.paperWarm else Color.Transparent)
                        .let { m ->
                            if (canDrill) m.clickable { onBarClick(bar) } else m
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.widthIn(min = 66.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = bar.dayLabel,
                            style = tokens.typography.metaStrong.copy(
                                fontWeight = if (bar.isToday || canDrill) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = dayTextColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = bar.dateLabel,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(5.dp)
                            .background(tokens.colors.chartTrack),
                    ) {
                        if (bar.expenseCount > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(bar.heightFraction.coerceIn(0.08f, 1f))
                                    .fillMaxHeight()
                                    .background(fill)
                                    .then(barBorder),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = bar.amountText,
                            style = tokens.typography.metaMono.copy(
                                fontWeight = if (canDrill) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = amountColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (canDrill) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "›",
                                style = tokens.typography.metaMono,
                                color = tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = tokens.dimens.borderStructural,
                color = tokens.colors.inkPrimary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperHeader)
                    .clickable(onClick = onOpenWeeklyReport)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "本周统计",
                    style = tokens.typography.metaStrong,
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = "→",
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
private fun MondrianMosaic(
    blocks: List<ExpenseWeightBlock>,
    plan: MondrianPlan,
    isOverBudget: Boolean,
    onBlockClick: (ExpenseWeightBlock) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (plan.mode == MondrianMode.Empty || blocks.isEmpty()) return
    val tokens = YunayuTheme.tokens
    val lineColor = tokens.colors.inkPrimary
    val lineWidth = tokens.dimens.borderStructural

    Box(
        modifier = modifier
            .fillMaxWidth()
            .border(lineWidth, lineColor, RectangleShape)
            .padding(lineWidth),
    ) {
        when (plan.mode) {
            MondrianMode.Empty -> Unit
            MondrianMode.Single -> {
                val innerH = (plan.canvasHeightDp - 2f).coerceAtLeast(MOSAIC_MIN_CELL_HEIGHT_DP)
                val block = blocks[0]
                MosaicCell(
                    block = block,
                    rank = 0,
                    density = MosaicDensity.Hero,
                    cellWidthDp = plan.leftWidthDp,
                    minHeightDp = innerH,
                    isOverBudget = isOverBudget,
                    horizontalPadStartDp = 16f,
                    horizontalPadEndDp = 14f,
                    verticalPadDp = 14f,
                    onClick = { onBlockClick(block) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            MondrianMode.Pair -> {
                val innerH = (plan.canvasHeightDp - 2f).coerceAtLeast(MOSAIC_MIN_CELL_HEIGHT_DP)
                val leftBlock = blocks[0]
                val rightBlock = blocks[1]
                val rightDensity = mosaicDensity(
                    rank = 1,
                    contentWidthDp = plan.rightWidthDp - 8f,
                    cellHeightDp = innerH,
                )
                MosaicSplitRow(
                    rightWidthDp = plan.rightWidthDp,
                    minRowHeightDp = innerH,
                    lineColor = lineColor,
                    leftContent = {
                        MosaicCell(
                            block = leftBlock,
                            rank = 0,
                            density = MosaicDensity.Hero,
                            cellWidthDp = plan.leftWidthDp,
                            minHeightDp = innerH,
                            isOverBudget = isOverBudget,
                            horizontalPadStartDp = 16f,
                            horizontalPadEndDp = 14f,
                            verticalPadDp = 14f,
                            onClick = { onBlockClick(leftBlock) },
                        )
                    },
                    rightContent = {
                        MosaicCell(
                            block = rightBlock,
                            rank = 1,
                            density = rightDensity,
                            cellWidthDp = plan.rightWidthDp,
                            minHeightDp = innerH,
                            isOverBudget = isOverBudget,
                            horizontalPadStartDp = 4f,
                            horizontalPadEndDp = 4f,
                            verticalPadDp = 6f,
                            onClick = { onBlockClick(rightBlock) },
                        )
                    },
                )
            }
            MondrianMode.Triple, MondrianMode.Column, MondrianMode.FiveColumn -> {
                val innerH = (plan.canvasHeightDp - 2f).coerceAtLeast(MOSAIC_MIN_CELL_HEIGHT_DP)
                val leftBlock = blocks[0]
                val rightBlocks = blocks.drop(1).take(plan.rightStackHeightsDp.size)
                val lastRank = rightBlocks.size
                val bottomTileBg = when (lastRank) {
                    1 -> tokens.colors.spineBackground
                    2 -> tokens.colors.paperPure
                    3 -> tokens.colors.surfaceMuted
                    else -> tokens.colors.transferSurface
                }
                MosaicSplitRow(
                    rightWidthDp = plan.rightWidthDp,
                    minRowHeightDp = innerH,
                    lineColor = lineColor,
                    leftContent = {
                        MosaicCell(
                            block = leftBlock,
                            rank = 0,
                            density = MosaicDensity.Hero,
                            cellWidthDp = plan.leftWidthDp,
                            minHeightDp = innerH,
                            isOverBudget = isOverBudget,
                            horizontalPadStartDp = 16f,
                            horizontalPadEndDp = 14f,
                            verticalPadDp = 14f,
                            onClick = { onBlockClick(leftBlock) },
                        )
                    },
                    rightContent = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bottomTileBg),
                        ) {
                            rightBlocks.forEachIndexed { idx, block ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        thickness = lineWidth,
                                        color = lineColor,
                                    )
                                }
                                val cellH = plan.rightStackHeightsDp[idx]
                                val rank = idx + 1
                                val density = mosaicDensity(
                                    rank = rank,
                                    contentWidthDp = plan.rightWidthDp - 8f,
                                    cellHeightDp = cellH,
                                )
                                MosaicCell(
                                    block = block,
                                    rank = rank,
                                    density = density,
                                    cellWidthDp = plan.rightWidthDp,
                                    minHeightDp = cellH,
                                    isOverBudget = isOverBudget,
                                    horizontalPadStartDp = 4f,
                                    horizontalPadEndDp = 4f,
                                    verticalPadDp = 6f,
                                    onClick = { onBlockClick(block) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    },
                )
            }
            MondrianMode.Stagger -> {
                val b0 = blocks[0]
                val b1 = blocks[1]
                val b2 = blocks[2]
                val b3 = blocks[3]
                val topLeftDensity = mosaicDensity(
                    rank = 0,
                    contentWidthDp = plan.leftWidthDp - 24f,
                    cellHeightDp = plan.topRowHeightDp,
                )
                val topRightDensity = mosaicDensity(
                    rank = 1,
                    contentWidthDp = plan.rightWidthDp - 8f,
                    cellHeightDp = plan.topRowHeightDp,
                )
                val bottomLeftDensity = mosaicDensity(
                    rank = 3,
                    contentWidthDp = plan.bottomLeftWidthDp - 8f,
                    cellHeightDp = plan.bottomRowHeightDp,
                )
                val bottomRightDensity = mosaicDensity(
                    rank = 2,
                    contentWidthDp = plan.bottomRightWidthDp - 24f,
                    cellHeightDp = plan.bottomRowHeightDp,
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    MosaicSplitRow(
                        rightWidthDp = plan.rightWidthDp,
                        minRowHeightDp = plan.topRowHeightDp,
                        lineColor = lineColor,
                        leftContent = {
                            MosaicCell(
                                block = b0,
                                rank = 0,
                                density = topLeftDensity,
                                cellWidthDp = plan.leftWidthDp,
                                minHeightDp = plan.topRowHeightDp,
                                isOverBudget = isOverBudget,
                                horizontalPadStartDp = 12f,
                                horizontalPadEndDp = 12f,
                                verticalPadDp = 6f,
                                onClick = { onBlockClick(b0) },
                            )
                        },
                        rightContent = {
                            MosaicCell(
                                block = b1,
                                rank = 1,
                                density = topRightDensity,
                                cellWidthDp = plan.rightWidthDp,
                                minHeightDp = plan.topRowHeightDp,
                                isOverBudget = isOverBudget,
                                horizontalPadStartDp = 4f,
                                horizontalPadEndDp = 4f,
                                verticalPadDp = 6f,
                                onClick = { onBlockClick(b1) },
                            )
                        },
                    )
                    HorizontalDivider(
                        thickness = lineWidth,
                        color = lineColor,
                    )
                    MosaicSplitRow(
                        rightWidthDp = plan.bottomRightWidthDp,
                        minRowHeightDp = plan.bottomRowHeightDp,
                        lineColor = lineColor,
                        leftContent = {
                            MosaicCell(
                                block = b3,
                                rank = 3,
                                density = bottomLeftDensity,
                                cellWidthDp = plan.bottomLeftWidthDp,
                                minHeightDp = plan.bottomRowHeightDp,
                                isOverBudget = isOverBudget,
                                horizontalPadStartDp = 4f,
                                horizontalPadEndDp = 4f,
                                verticalPadDp = 6f,
                                onClick = { onBlockClick(b3) },
                            )
                        },
                        rightContent = {
                            MosaicCell(
                                block = b2,
                                rank = 2,
                                density = bottomRightDensity,
                                cellWidthDp = plan.bottomRightWidthDp,
                                minHeightDp = plan.bottomRowHeightDp,
                                isOverBudget = isOverBudget,
                                horizontalPadStartDp = 12f,
                                horizontalPadEndDp = 12f,
                                verticalPadDp = 6f,
                                onClick = { onBlockClick(b2) },
                            )
                        },
                    )
                }
            }
            MondrianMode.FiveSplit -> {
                val innerH = (plan.canvasHeightDp - 2f).coerceAtLeast(MOSAIC_MIN_CELL_HEIGHT_DP)
                val leftBlocks = blocks.take(2)
                val rightBlocks = blocks.drop(2).take(3)
                MosaicSplitRow(
                    rightWidthDp = plan.rightWidthDp,
                    minRowHeightDp = innerH,
                    lineColor = lineColor,
                    leftContent = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tokens.colors.spineBackground),
                        ) {
                            leftBlocks.forEachIndexed { idx, block ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        thickness = lineWidth,
                                        color = lineColor,
                                    )
                                }
                                val cellH = plan.leftStackHeightsDp.getOrElse(idx) {
                                    innerH / leftBlocks.size.coerceAtLeast(1)
                                }
                                val density = if (idx == 0) {
                                    MosaicDensity.Hero
                                } else {
                                    mosaicDensity(
                                        rank = idx,
                                        contentWidthDp = plan.leftWidthDp - 24f,
                                        cellHeightDp = cellH,
                                    )
                                }
                                MosaicCell(
                                    block = block,
                                    rank = idx,
                                    density = density,
                                    cellWidthDp = plan.leftWidthDp,
                                    minHeightDp = cellH,
                                    isOverBudget = isOverBudget,
                                    horizontalPadStartDp = 12f,
                                    horizontalPadEndDp = 12f,
                                    verticalPadDp = 6f,
                                    onClick = { onBlockClick(block) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    },
                    rightContent = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tokens.colors.transferSurface),
                        ) {
                            rightBlocks.forEachIndexed { idx, block ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        thickness = lineWidth,
                                        color = lineColor,
                                    )
                                }
                                val cellH = plan.rightStackHeightsDp.getOrElse(idx) {
                                    innerH / rightBlocks.size.coerceAtLeast(1)
                                }
                                val rank = idx + 2
                                val density = mosaicDensity(
                                    rank = rank,
                                    contentWidthDp = plan.rightWidthDp - 8f,
                                    cellHeightDp = cellH,
                                )
                                MosaicCell(
                                    block = block,
                                    rank = rank,
                                    density = density,
                                    cellWidthDp = plan.rightWidthDp,
                                    minHeightDp = cellH,
                                    isOverBudget = isOverBudget,
                                    horizontalPadStartDp = 4f,
                                    horizontalPadEndDp = 4f,
                                    verticalPadDp = 6f,
                                    onClick = { onBlockClick(block) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

/**
 * 蒙德里安两列切分容器：精确按像素分配左宽 + 1dp 竖线 + 右宽，无 1px 缝隙；
 * 先按各自固定宽度测量左右两侧内容高度，取 maxOf(minH, leftHeight, rightHeight) 后
 * 以统一高度布局两侧与竖线，确保任一侧内容更高时都不被压缩或溢出。
 */
@Composable
private fun MosaicSplitRow(
    rightWidthDp: Float,
    minRowHeightDp: Float,
    lineColor: Color,
    leftContent: @Composable () -> Unit,
    rightContent: @Composable () -> Unit,
) {
    SubcomposeLayout(modifier = Modifier.fillMaxWidth()) { constraints ->
        val totalW = constraints.maxWidth
        val dividerPx = 1.dp.roundToPx().coerceAtMost(totalW)
        val rightPx = rightWidthDp.dp.roundToPx().coerceIn(0, (totalW - dividerPx).coerceAtLeast(0))
        val leftPx = (totalW - dividerPx - rightPx).coerceAtLeast(0)
        val minH = minRowHeightDp.dp.roundToPx().coerceAtLeast(0)

        val leftMeasured = subcompose("left_measure", leftContent).map {
            it.measure(
                Constraints(
                    minWidth = leftPx,
                    maxWidth = leftPx,
                    minHeight = minH,
                    maxHeight = Constraints.Infinity,
                ),
            )
        }
        val rightMeasured = subcompose("right_measure", rightContent).map {
            it.measure(
                Constraints(
                    minWidth = rightPx,
                    maxWidth = rightPx,
                    minHeight = minH,
                    maxHeight = Constraints.Infinity,
                ),
            )
        }
        val leftHeight = leftMeasured.maxOfOrNull { it.height } ?: 0
        val rightHeight = rightMeasured.maxOfOrNull { it.height } ?: 0
        val rowH = maxOf(minH, leftHeight, rightHeight)

        val leftPlaceables = if (leftHeight == rowH) {
            leftMeasured
        } else {
            subcompose("left_final", leftContent).map {
                it.measure(Constraints.fixed(leftPx, rowH))
            }
        }
        val rightPlaceables = if (rightHeight == rowH) {
            rightMeasured
        } else {
            subcompose("right_final", rightContent).map {
                it.measure(Constraints.fixed(rightPx, rowH))
            }
        }
        val dividerPlaceables = subcompose("divider") {
            Box(modifier = Modifier.background(lineColor))
        }.map {
            it.measure(Constraints.fixed(dividerPx, rowH))
        }

        layout(totalW, rowH) {
            leftPlaceables.forEach { it.placeRelative(0, 0) }
            dividerPlaceables.forEach { it.placeRelative(leftPx, 0) }
            rightPlaceables.forEach { it.placeRelative(leftPx + dividerPx, 0) }
        }
    }
}

@Composable
private fun MosaicCell(
    block: ExpenseWeightBlock,
    rank: Int,
    density: MosaicDensity,
    cellWidthDp: Float,
    minHeightDp: Float,
    isOverBudget: Boolean,
    horizontalPadStartDp: Float,
    horizontalPadEndDp: Float,
    verticalPadDp: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    val bgColor = when (rank) {
        0 -> if (isOverBudget) tokens.colors.alertBlockFill else tokens.colors.volt
        1 -> tokens.colors.spineBackground
        2 -> tokens.colors.paperPure
        3 -> tokens.colors.surfaceMuted
        else -> tokens.colors.transferSurface
    }
    val primaryTextColor = when (rank) {
        0 -> if (isOverBudget) tokens.colors.spineText else tokens.colors.voltStroke
        1 -> tokens.colors.spineText
        else -> tokens.colors.inkPrimary
    }
    val secondaryTextColor = when (rank) {
        0 -> if (isOverBudget) tokens.colors.spineText else tokens.colors.voltStroke
        1 -> tokens.colors.spineMuted
        else -> tokens.colors.inkSecondary
    }
    val anchorModifier = if (rank == 0) {
        val anchorColor = if (isOverBudget) tokens.colors.alertBarStroke else tokens.colors.voltStroke
        Modifier.drawLeftAnchor(anchorColor, tokens.dimens.borderAnchor)
    } else {
        Modifier
    }

    val contentWidthDp = (cellWidthDp - horizontalPadStartDp - horizontalPadEndDp).coerceAtLeast(1f)
    val localDensity = LocalDensity.current
    val contentWidthPx = with(localDensity) { contentWidthDp.dp.roundToPx() }
    val rankLabel = "0${rank + 1}"
    val accessibilityDesc = if (block.isRemainder) {
        "${block.title}，占本周支出 ${block.percentText}，${block.amountText}，查看本周流水"
    } else {
        "第${rank + 1}笔，${block.title}，占本周支出 ${block.percentText}，${block.amountText}"
    }

    Column(
        modifier = modifier
            .heightIn(min = minHeightDp.dp)
            .then(anchorModifier)
            .background(bgColor)
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilityDesc
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                start = horizontalPadStartDp.dp,
                top = verticalPadDp.dp,
                end = horizontalPadEndDp.dp,
                bottom = verticalPadDp.dp,
            ),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        when (density) {
            MosaicDensity.Hero -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "最大支出",
                        style = tokens.typography.metaStrong,
                        color = secondaryTextColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = block.percentText,
                        style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                        color = primaryTextColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                Spacer(Modifier.height(12.dp))

                val textMeasurer = rememberTextMeasurer()
                val minTitleReservePx = with(localDensity) { 96.dp.roundToPx() }
                val gapPx = with(localDensity) { 8.dp.roundToPx() }
                val heroAmountWidthPx = remember(block.amountText, localDensity, tokens.typography.tileAmount) {
                    textMeasurer.measure(
                        text = block.amountText,
                        style = tokens.typography.tileAmount,
                        softWrap = false,
                        maxLines = 1,
                    ).size.width
                }
                val placeSideBySide = contentWidthDp >= 210f &&
                    contentWidthPx - heroAmountWidthPx - gapPx >= minTitleReservePx

                if (placeSideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = block.title,
                            style = tokens.typography.tileTitle,
                            color = primaryTextColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .alignByBaseline(),
                        )
                        Spacer(Modifier.width(8.dp))
                        MosaicAmount(
                            amountText = block.amountText,
                            density = MosaicDensity.Hero,
                            availableWidthPx = (contentWidthPx - minTitleReservePx - gapPx).coerceAtLeast(1),
                            color = primaryTextColor,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = block.title,
                            style = tokens.typography.tileTitle,
                            color = primaryTextColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        MosaicAmount(
                            amountText = block.amountText,
                            density = MosaicDensity.Hero,
                            availableWidthPx = contentWidthPx,
                            color = primaryTextColor,
                        )
                    }
                }
            }
            MosaicDensity.Standard, MosaicDensity.Compact -> {
                val fontScale = localDensity.fontScale.coerceAtLeast(1f)
                val titleMaxLines = if (minHeightDp >= 90f * fontScale) 2 else 1

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (block.isRemainder) "其余" else rankLabel,
                        style = tokens.typography.metaMono,
                        color = secondaryTextColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (block.isRemainder) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = block.percentText,
                                style = tokens.typography.metaMono,
                                color = secondaryTextColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = "›",
                                style = tokens.typography.metaMono,
                                color = secondaryTextColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    } else {
                        Text(
                            text = block.percentText,
                            style = tokens.typography.metaMono,
                            color = secondaryTextColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = block.title,
                    style = tokens.typography.bodyStrong,
                    color = primaryTextColor,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(4.dp))

                MosaicAmount(
                    amountText = block.amountText,
                    density = MosaicDensity.Standard,
                    availableWidthPx = contentWidthPx,
                    color = primaryTextColor,
                )
            }
        }
    }
}

/** 实测降档并支持整数/小数拆行的金额文本：永不使用省略号，永不裁切。 */
@Composable
private fun MosaicAmount(
    amountText: String,
    density: MosaicDensity,
    availableWidthPx: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    val textMeasurer = rememberTextMeasurer()
    val localDensity = LocalDensity.current
    val candidates = remember(density, tokens.typography) {
        when (density) {
            MosaicDensity.Hero -> listOf(
                tokens.typography.tileAmount,
                tokens.typography.amountInline,
                tokens.typography.metaMono,
            )
            MosaicDensity.Standard -> listOf(
                tokens.typography.amountInline,
                tokens.typography.metaMono,
            )
            MosaicDensity.Compact -> listOf(
                tokens.typography.metaMono,
            )
        }
    }

    val fittedStyle = remember(amountText, candidates, availableWidthPx, localDensity) {
        candidates.firstOrNull { style ->
            textMeasurer.measure(
                text = amountText,
                style = style,
                softWrap = false,
                maxLines = 1,
            ).size.width <= availableWidthPx
        }
    }

    if (fittedStyle != null) {
        Text(
            text = amountText,
            style = fittedStyle,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            modifier = modifier,
        )
    } else {
        val dotIndex = amountText.lastIndexOf('.')
        if (dotIndex > 0) {
            val intPart = amountText.substring(0, dotIndex)
            val decPart = amountText.substring(dotIndex)
            val intStyle = remember(intPart, candidates, availableWidthPx, localDensity) {
                candidates.firstOrNull { style ->
                    textMeasurer.measure(
                        text = intPart,
                        style = style,
                        softWrap = false,
                        maxLines = 1,
                    ).size.width <= availableWidthPx
                } ?: tokens.typography.metaMono
            }
            Column(modifier = modifier) {
                Text(
                    text = intPart,
                    style = intStyle,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                )
                Text(
                    text = decPart,
                    style = tokens.typography.metaMono,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                )
            }
        } else {
            Text(
                text = amountText,
                style = tokens.typography.metaMono,
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun IncomeSummaryStrip(
    label: String,
    amount: String,
    onClick: () -> Unit = {},
) {
    val tokens = YunayuTheme.tokens
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .drawLeftAnchor(tokens.colors.inkPrimary, 3.dp),
        shape = tokens.shapes.sharp,
        color = tokens.colors.surfaceMuted,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 13.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = label,
                style = tokens.typography.metaStrong,
                color = tokens.colors.inkSecondary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.alignByBaseline(),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = amount,
                    style = tokens.typography.amountInline,
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    text = "›",
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
    }
}

@Composable
private fun HeldFundsFooter(
    totalText: String,
    accounts: List<HeldAccountLine>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.colors.paperWarm),
    ) {
        HorizontalDivider(
            thickness = tokens.dimens.borderStructural,
            color = tokens.colors.inkPrimary,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(
                    start = 14.dp,
                    top = 10.dp,
                    end = 14.dp,
                    bottom = smartNavBarBottomPadding(realExtra = 4.dp, fallback = 14.dp),
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "持有资金",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = "$totalText ${if (expanded) "▴" else "▾"}",
                    style = tokens.typography.bodyStrong.copy(fontFeatureSettings = "tnum"),
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HorizontalDivider(color = tokens.colors.dividerSoft)
                    accounts.forEach { account ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = account.name,
                                style = tokens.typography.metaMono,
                                color = tokens.colors.inkSecondary,
                            )
                            Text(
                                text = account.amountText,
                                style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                                color = tokens.colors.inkPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 在组件内容之上绘制左侧锚边，避免被 Surface 不透明底色遮挡。 */
private fun Modifier.drawLeftAnchor(
    color: Color,
    width: Dp,
): Modifier = drawWithContent {
    drawContent()
    val px = width.toPx()
    drawLine(
        color = color,
        start = Offset(px / 2f, 0f),
        end = Offset(px / 2f, size.height),
        strokeWidth = px,
    )
}
