package com.expfal.yunayu.ui.screen.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissSpineScaffold
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding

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
)

/** 自适应次级支出权重行布局结果。 */
internal sealed interface ExpenseWeightRow {
    data class Pair(
        val left: ExpenseWeightBlock,
        val right: ExpenseWeightBlock,
        val leftWeight: Float,
        val rightWeight: Float,
    ) : ExpenseWeightRow

    data class Full(
        val block: ExpenseWeightBlock,
        val emphasized: Boolean,
    ) : ExpenseWeightRow
}

/** 估算并列小卡完整展示标题、百分比与金额所需的最小宽度（dp）。 */
internal fun estimateWeightTileMinWidthDp(
    block: ExpenseWeightBlock,
    fontScale: Float = 1f,
): Float {
    val scale = fontScale.coerceAtLeast(1f)
    val titleUnits = block.title.sumOf { ch ->
        if (ch.code >= 0x2E80) 14.5 else 8.0
    }.toFloat()
    val titleWidth = titleUnits * scale
    val topRowWidth = 24f + titleWidth + 6f + block.percentText.length * 8.0f * scale + 8f
    val bottomRowWidth = 24f + block.amountText.length * 9.5f * scale + 8f
    return maxOf(topRowWidth, bottomRowWidth, 108f)
}

/** 按权重均衡度、可用宽度、标题长度与字体缩放自适应规划次级支出行。 */
internal fun planSecondaryWeightRows(
    blocks: List<ExpenseWeightBlock>,
    availableWidthDp: Float,
    fontScale: Float = 1f,
    gapDp: Float = 8f,
): List<ExpenseWeightRow> {
    if (blocks.isEmpty()) return emptyList()
    val rows = mutableListOf<ExpenseWeightRow>()
    val usable = (availableWidthDp - gapDp).coerceAtLeast(1f)
    var i = 0
    while (i < blocks.size) {
        val current = blocks[i]
        val next = blocks.getOrNull(i + 1)
        if (next != null) {
            val aRatio = current.barFraction.coerceAtLeast(0.01f)
            val bRatio = next.barFraction.coerceAtLeast(0.01f)
            val ratio = maxOf(aRatio, bRatio) / minOf(aRatio, bRatio)
            val minA = estimateWeightTileMinWidthDp(current, fontScale)
            val minB = estimateWeightTileMinWidthDp(next, fontScale)
            if (ratio <= 1.8f && minA + minB <= usable) {
                val rawLeft = aRatio / (aRatio + bRatio)
                val minLeft = (minA / usable).coerceAtLeast(0.42f)
                val maxLeft = (1f - minB / usable).coerceAtMost(0.62f)
                if (minLeft <= maxLeft) {
                    val leftWeight = rawLeft.coerceIn(minLeft, maxLeft)
                    rows += ExpenseWeightRow.Pair(
                        left = current,
                        right = next,
                        leftWeight = leftWeight,
                        rightWeight = 1f - leftWeight,
                    )
                    i += 2
                    continue
                }
            }
        }
        rows += ExpenseWeightRow.Full(
            block = current,
            emphasized = i == 0 || current.barFraction >= 0.22f,
        )
        i += 1
    }
    return rows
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
    val dominantBlock: ExpenseWeightBlock?,
    val secondaryLeftBlock: ExpenseWeightBlock?,
    val secondaryRightBlock: ExpenseWeightBlock?,
    val slimRowBlock: ExpenseWeightBlock?,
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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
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

                    val dominant = state.dominantBlock
                    if (dominant == null) {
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
                        val isSparse = state.secondaryRightBlock == null && state.slimRowBlock == null
                        DominantWeightTile(
                            block = dominant,
                            isOverBudget = state.isOverBudget,
                            onClick = { onBlockClick(dominant) },
                            tileHeight = if (isSparse) 144.dp else 118.dp,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        val secondaryBlocks = listOfNotNull(
                            state.secondaryLeftBlock,
                            state.secondaryRightBlock,
                            state.slimRowBlock,
                        )
                        if (secondaryBlocks.isNotEmpty()) {
                            val fontScale = LocalDensity.current.fontScale
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val rows = planSecondaryWeightRows(
                                    blocks = secondaryBlocks,
                                    availableWidthDp = maxWidth.value,
                                    fontScale = fontScale,
                                )
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    rows.forEach { row ->
                                        Spacer(Modifier.height(8.dp))
                                        when (row) {
                                            is ExpenseWeightRow.Pair -> {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(IntrinsicSize.Min),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    MediumWeightTile(
                                                        block = row.left,
                                                        onClick = { onBlockClick(row.left) },
                                                        matchRowHeight = true,
                                                        modifier = Modifier
                                                            .weight(row.leftWeight)
                                                            .fillMaxHeight(),
                                                    )
                                                    MediumWeightTile(
                                                        block = row.right,
                                                        onClick = { onBlockClick(row.right) },
                                                        matchRowHeight = true,
                                                        modifier = Modifier
                                                            .weight(row.rightWeight)
                                                            .fillMaxHeight(),
                                                    )
                                                }
                                            }
                                            is ExpenseWeightRow.Full -> {
                                                if (row.emphasized) {
                                                    MediumWeightTile(
                                                        block = row.block,
                                                        onClick = { onBlockClick(row.block) },
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                } else {
                                                    SlimWeightRow(
                                                        block = row.block,
                                                        onClick = { onBlockClick(row.block) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    IncomeSummaryStrip(
                        label = state.weeklyIncomeLabel,
                        amount = state.weeklyIncomeAmount,
                        onClick = onIncomeClick,
                    )
                }

                // 固定锚定在画布底端（紧贴持有资金栏上方），消除支出较少时的大片空白
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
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
private fun DominantWeightTile(
    block: ExpenseWeightBlock,
    isOverBudget: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tileHeight: Dp = 118.dp,
) {
    val tokens = YunayuTheme.tokens
    val anchorWidth = tokens.dimens.borderAnchor
    // 正常态保留定稿黄底 + 黑框 + 4dp 墨黑左锚边；超支态升级为高对比深瑞士信号红实心块 + 白字 + 深红锚边
    val bgColor = if (isOverBudget) tokens.colors.alertBlockFill else tokens.colors.volt
    val borderWidth = if (isOverBudget) tokens.dimens.borderFocus else tokens.dimens.borderStructural
    val borderColor = if (isOverBudget) tokens.colors.alertBarStroke else tokens.colors.voltStroke
    val anchorColor = if (isOverBudget) tokens.colors.alertBarStroke else tokens.colors.voltStroke
    val primaryTextColor = if (isOverBudget) Color(0xFFFAFAFA) else tokens.colors.voltStroke
    val subColor = if (isOverBudget) Color(0xFFFAFAFA) else tokens.colors.voltStroke

    Surface(
        modifier = modifier
            .heightIn(min = tileHeight)
            .clickable(onClick = onClick)
            .drawLeftAnchor(anchorColor, anchorWidth),
        shape = tokens.shapes.sharp,
        color = bgColor,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = tileHeight)
                .padding(start = 16.dp, top = 14.dp, end = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "最大支出",
                    style = tokens.typography.metaStrong,
                    color = subColor,
                )
                Text(
                    text = block.percentText,
                    style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                    color = primaryTextColor,
                )
            }

            Spacer(Modifier.height(12.dp))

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
                Text(
                    text = block.amountText,
                    style = tokens.typography.tileAmount,
                    color = primaryTextColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
    }
}

@Composable
private fun WeightFractionBar(
    fraction: Float,
    height: Dp,
) {
    val tokens = YunayuTheme.tokens
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(tokens.colors.chartTrack),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0.04f, 1f))
                .fillMaxHeight()
                .background(tokens.colors.inkPrimary),
        )
    }
}

@Composable
private fun MediumWeightTile(
    block: ExpenseWeightBlock,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    matchRowHeight: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (matchRowHeight) Modifier.fillMaxHeight() else Modifier),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = block.title,
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = block.percentText,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = block.amountText,
                    style = tokens.typography.amountInline,
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            WeightFractionBar(fraction = block.barFraction, height = 3.dp)
        }
    }
}

@Composable
private fun SlimWeightRow(
    block: ExpenseWeightBlock,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = block.title,
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .alignByBaseline(),
                    )
                    Text(
                        text = block.percentText,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = block.amountText,
                    style = tokens.typography.bodyStrong.copy(fontFeatureSettings = "tnum"),
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            WeightFractionBar(fraction = block.barFraction, height = 2.dp)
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
