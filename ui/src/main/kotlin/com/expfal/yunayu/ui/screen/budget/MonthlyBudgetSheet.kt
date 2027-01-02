package com.expfal.yunayu.ui.screen.budget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.centsToBudgetText
import com.expfal.yunayu.ui.util.filterBudgetInput
import com.expfal.yunayu.ui.util.formatCents
import com.expfal.yunayu.ui.util.parseBudgetToCents
import com.expfal.yunayu.ui.util.vibrateSuccess

/**
 * 月度预算设置弹窗：瑞士白黑锐角弹窗 + 4dp 墨黑锚边金额输入卡 +
 * 近两月实际支出智能推荐档位 + 单荧光黄保存主键。
 */
@Composable
fun MonthlyBudgetSheet(
    viewModel: MonthlyBudgetViewModel,
    onDismissRequest: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var budgetText by rememberSaveable { mutableStateOf(centsToBudgetText(uiState.budgetCents)) }
    var saveFailed by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val saving = uiState.saving
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp.dp - 48.dp).coerceAtLeast(240.dp)

    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                MonthlyBudgetEvent.Saved -> {
                    context.vibrateSuccess()
                    onDismissRequest()
                }
                MonthlyBudgetEvent.SaveFailed -> saveFailed = true
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!saving) onDismissRequest() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !saving,
            dismissOnClickOutside = !saving,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .imePadding()
                .heightIn(max = maxDialogHeight),
            shape = tokens.shapes.sharp,
            color = tokens.colors.paperPure,
            border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.inkPrimary),
            shadowElevation = 6.dp,
        ) {
            MonthlyBudgetSheetBody(
                uiState = uiState,
                budgetText = budgetText,
                saveFailed = saveFailed,
                onBudgetTextChange = { budgetText = filterBudgetInput(it) },
                onSelectRecommendation = { budgetText = it },
                onSave = {
                    val cents = parseBudgetToCents(budgetText)
                    if (cents != null) {
                        saveFailed = false
                        viewModel.saveMonthlyBudget(cents)
                    }
                },
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(top = 16.dp, bottom = 20.dp),
            )
        }
    }
}

@Composable
internal fun MonthlyBudgetSheetBody(
    uiState: MonthlyBudgetUiState,
    budgetText: String,
    saveFailed: Boolean,
    onBudgetTextChange: (String) -> Unit,
    onSelectRecommendation: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    val anchorWidth = tokens.dimens.borderAnchor
    val anchorColor = tokens.colors.inkPrimary
    val budgetCents = parseBudgetToCents(budgetText)
    val saveEnabled = !uiState.saving && budgetCents != null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = "设置每月预算",
            style = tokens.typography.tileTitle,
            color = tokens.colors.inkPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "用于「览」页本周还可花与「统」页预算进度",
            style = tokens.typography.metaMono,
            color = tokens.colors.inkSecondary,
        )
        Spacer(Modifier.height(16.dp))

        // 金额输入主卡：白底锐角 + 4dp 墨黑左锚边
        Surface(
            shape = tokens.shapes.sharp,
            color = tokens.colors.paperPure,
            border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val px = anchorWidth.toPx()
                    drawLine(
                        color = anchorColor,
                        start = Offset(px / 2f, 0f),
                        end = Offset(px / 2f, size.height),
                        strokeWidth = px,
                    )
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "¥",
                    style = tokens.typography.tileAmount,
                    color = tokens.colors.inkSecondary,
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (budgetText.isEmpty()) {
                        Text(
                            text = "0",
                            style = tokens.typography.displayStat,
                            color = tokens.colors.inkMuted,
                        )
                    }
                    BasicTextField(
                        value = budgetText,
                        onValueChange = onBudgetTextChange,
                        singleLine = true,
                        textStyle = tokens.typography.displayStat.copy(
                            color = tokens.colors.inkPrimary,
                        ),
                        cursorBrush = SolidColor(tokens.colors.inkPrimary),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (budgetText.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { onBudgetTextChange("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "清空",
                            tint = tokens.colors.inkSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        if (uiState.monthlySubscriptionCents > 0L) {
            Spacer(Modifier.height(12.dp))
            val stripStroke = 3.dp
            Surface(
                shape = tokens.shapes.sharp,
                color = tokens.colors.surfaceMuted,
                border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        drawContent()
                        val px = stripStroke.toPx()
                        drawLine(
                            color = anchorColor,
                            start = Offset(px / 2f, 0f),
                            end = Offset(px / 2f, size.height),
                            strokeWidth = px,
                        )
                    },
            ) {
                Text(
                    text = "含 ${uiState.activeSubscriptionCount} 项生效订阅，月均固定开支 ¥${formatCents(uiState.monthlySubscriptionCents)}",
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkPrimary,
                    modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                )
            }
        }

        if (uiState.recommendations.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            val recent = uiState.recentExpenses
            val caption = if (recent.size >= 2) {
                val avg = recent.sumOf { it.expenseCents } / recent.size
                val m0 = recent[0]
                val m1 = recent[1]
                "近两月均花 ¥${formatCents(avg)}（${m0.month}月 ¥${formatCents(m0.expenseCents)} · ${m1.month}月 ¥${formatCents(m1.expenseCents)}）"
            } else {
                val m0 = recent.first()
                "${m0.month}月实际支出 ¥${formatCents(m0.expenseCents)}，为你推荐"
            }
            Text(
                text = caption,
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                uiState.recommendations.forEach { rec ->
                    val selected = budgetText == rec.yuanText
                    Surface(
                        onClick = { onSelectRecommendation(rec.yuanText) },
                        shape = tokens.shapes.sharp,
                        color = if (selected) tokens.colors.inkPrimary else tokens.colors.paperPure,
                        border = BorderStroke(
                            width = if (selected) tokens.dimens.borderStructural else tokens.dimens.borderCard,
                            color = if (selected) tokens.colors.inkPrimary else tokens.colors.cardBorder,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = rec.label,
                                style = tokens.typography.metaStrong,
                                color = if (selected) tokens.colors.inkOnDarkMuted else tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "¥${rec.yuanText}",
                                style = tokens.typography.amountInline,
                                color = if (selected) tokens.colors.inkOnDark else tokens.colors.inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        if (saveFailed) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "刚才没保存上，再试一次",
                style = tokens.typography.bodyStrong,
                color = tokens.colors.alertInk,
            )
        }

        Spacer(Modifier.height(20.dp))
        Surface(
            onClick = onSave,
            enabled = saveEnabled,
            shape = tokens.shapes.sharp,
            color = if (saveEnabled) tokens.colors.volt else tokens.colors.surfaceMuted,
            border = BorderStroke(
                width = if (saveEnabled) tokens.dimens.borderFocus else tokens.dimens.borderCard,
                color = if (saveEnabled) tokens.colors.voltStroke else tokens.colors.cardBorder,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (uiState.saving) "保存中…" else "保存",
                    style = tokens.typography.bodyStrong.copy(fontWeight = FontWeight.Black),
                    color = if (saveEnabled) tokens.colors.voltStroke else tokens.colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
