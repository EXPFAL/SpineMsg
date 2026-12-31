package com.expfal.yunayu.ui.screen.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
    onOpenBackup: () -> Unit = {},
    onDismissBackup: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    embeddedInSpine: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(tokens.colors.paperWarm)) {
            OverviewHeroRow(state = state, onHeroClick = onHeroClick)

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

                        val left = state.secondaryLeftBlock
                        val right = state.secondaryRightBlock
                        if (left != null || right != null) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (left != null) {
                                    MediumWeightTile(
                                        block = left,
                                        onClick = { onBlockClick(left) },
                                        modifier = Modifier.weight(
                                            if (right != null) left.weightRatio.coerceAtLeast(1f) else 1f,
                                        ),
                                    )
                                }
                                if (right != null) {
                                    MediumWeightTile(
                                        block = right,
                                        onClick = { onBlockClick(right) },
                                        modifier = Modifier.weight(right.weightRatio.coerceAtLeast(1f)),
                                    )
                                }
                            }
                        }

                        state.slimRowBlock?.let { slim ->
                            Spacer(Modifier.height(8.dp))
                            SlimWeightRow(
                                block = slim,
                                onClick = { onBlockClick(slim) },
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    IncomeSummaryStrip(
                        label = state.weeklyIncomeLabel,
                        amount = state.weeklyIncomeAmount,
                    )
                }

                // 固定锚定在画布底端（紧贴持有资金栏上方），消除支出较少时的大片空白
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                ) {
                    HorizontalDivider(color = tokens.colors.dividerSubtle)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                        Text(
                            text = state.footerRightNetText,
                            style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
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
) {
    val tokens = YunayuTheme.tokens
    val accentInk = if (state.isOverBudget) tokens.colors.alertInk else tokens.colors.inkPrimary
    val labelInk = if (state.isOverBudget) tokens.colors.alertInk else tokens.colors.inkSecondary
    val affixInk = if (state.isOverBudget) tokens.colors.alertInk else tokens.colors.inkSecondary
    val heroIntStyle = tokens.typography.heroInt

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

            // 右 5 份：诚实 7 天日节奏
            Column(
                modifier = Modifier
                    .weight(5f)
                    .fillMaxHeight()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "日节奏",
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
        }
        HorizontalDivider(
            thickness = tokens.dimens.borderStructural,
            color = tokens.colors.inkPrimary,
        )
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
            .height(tileHeight)
            .clickable(onClick = onClick)
            .drawLeftAnchor(anchorColor, anchorWidth),
        shape = tokens.shapes.sharp,
        color = bgColor,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = block.title,
                    style = tokens.typography.tileTitle,
                    color = primaryTextColor,
                    maxLines = 1,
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
private fun MediumWeightTile(
    block: ExpenseWeightBlock,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = block.title,
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = block.percentText,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = block.amountText,
                style = tokens.typography.amountInline,
                color = tokens.colors.inkPrimary,
                maxLines = 1,
                softWrap = false,
            )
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
    }
}

@Composable
private fun IncomeSummaryStrip(
    label: String,
    amount: String,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        modifier = Modifier
            .fillMaxWidth()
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
            Text(
                text = amount,
                style = tokens.typography.amountInline,
                color = tokens.colors.inkPrimary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.alignByBaseline(),
            )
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
