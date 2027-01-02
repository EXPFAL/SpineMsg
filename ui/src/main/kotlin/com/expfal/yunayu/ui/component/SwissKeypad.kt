package com.expfal.yunayu.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.expfal.yunayu.ui.theme.YunayuTheme

/**
 * 浅色瑞士建筑网格键盘。
 *
 * - 默认（`onOperator == null`）维持 4×4 架构，供编辑页等既有调用方零改动复用。
 * - 传入 `onOperator` 时在右侧扩展第 5 列运算符（`÷ × − +`），总高度保持 4 行不变。
 * - 右下跨两行为唯一荧光黄主键：`evaluateMode` 下显示 `=`（仅求值不保存），否则显示 `↑ 发出`（或 `saveLabel`）。
 */
@Composable
fun SwissKeypad(
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    timeLabel: String = "此刻",
    isCustomTime: Boolean = false,
    onTimeClick: () -> Unit = {},
    saveEnabled: Boolean = true,
    saving: Boolean = false,
    saveLabel: String = "发出",
    onOperator: ((Char) -> Unit)? = null,
    evaluateMode: Boolean = false,
    onEvaluate: () -> Unit = {},
    evaluateEnabled: Boolean = true,
) {
    val tokens = YunayuTheme.tokens
    val gap = tokens.dimens.keyGridGap
    val cellHeight = tokens.dimens.keyCellHeight
    val saveHeight = cellHeight * 2 + gap
    val focusStroke = tokens.dimens.borderFocus

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.colors.gridLine)
            .border(width = gap, color = tokens.colors.gridLine)
            .padding(gap),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            KeypadCell(
                label = "7",
                backgroundColor = tokens.colors.paperPure,
                contentColor = tokens.colors.inkPrimary,
                onClick = { onDigit("7") },
                modifier = Modifier.weight(1f),
            )
            KeypadCell(
                label = "8",
                backgroundColor = tokens.colors.paperPure,
                contentColor = tokens.colors.inkPrimary,
                onClick = { onDigit("8") },
                modifier = Modifier.weight(1f),
            )
            KeypadCell(
                label = "9",
                backgroundColor = tokens.colors.paperPure,
                contentColor = tokens.colors.inkPrimary,
                onClick = { onDigit("9") },
                modifier = Modifier.weight(1f),
            )
            KeypadCell(
                label = "⌫",
                backgroundColor = tokens.colors.surfaceMuted,
                contentColor = tokens.colors.inkPrimary,
                onClick = onDelete,
                modifier = Modifier.weight(1f),
                isUtility = true,
                accessibilityLabel = "退格",
            )
            if (onOperator != null) {
                KeypadCell(
                    label = "÷",
                    backgroundColor = tokens.colors.surfaceMuted,
                    contentColor = tokens.colors.inkPrimary,
                    onClick = { onOperator('÷') },
                    modifier = Modifier.weight(1f),
                    accessibilityLabel = "除以",
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            KeypadCell(
                label = "4",
                backgroundColor = tokens.colors.paperPure,
                contentColor = tokens.colors.inkPrimary,
                onClick = { onDigit("4") },
                modifier = Modifier.weight(1f),
            )
            KeypadCell(
                label = "5",
                backgroundColor = tokens.colors.paperPure,
                contentColor = tokens.colors.inkPrimary,
                onClick = { onDigit("5") },
                modifier = Modifier.weight(1f),
            )
            KeypadCell(
                label = "6",
                backgroundColor = tokens.colors.paperPure,
                contentColor = tokens.colors.inkPrimary,
                onClick = { onDigit("6") },
                modifier = Modifier.weight(1f),
            )
            KeypadCell(
                label = "AC",
                backgroundColor = tokens.colors.surfaceMuted,
                contentColor = tokens.colors.inkPrimary,
                onClick = onClear,
                modifier = Modifier.weight(1f),
                isUtility = true,
                accessibilityLabel = "清零",
            )
            if (onOperator != null) {
                KeypadCell(
                    label = "×",
                    backgroundColor = tokens.colors.surfaceMuted,
                    contentColor = tokens.colors.inkPrimary,
                    onClick = { onOperator('×') },
                    modifier = Modifier.weight(1f),
                    accessibilityLabel = "乘以",
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            Column(
                modifier = Modifier.weight(3f),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    KeypadCell(
                        label = "1",
                        backgroundColor = tokens.colors.paperPure,
                        contentColor = tokens.colors.inkPrimary,
                        onClick = { onDigit("1") },
                        modifier = Modifier.weight(1f),
                    )
                    KeypadCell(
                        label = "2",
                        backgroundColor = tokens.colors.paperPure,
                        contentColor = tokens.colors.inkPrimary,
                        onClick = { onDigit("2") },
                        modifier = Modifier.weight(1f),
                    )
                    KeypadCell(
                        label = "3",
                        backgroundColor = tokens.colors.paperPure,
                        contentColor = tokens.colors.inkPrimary,
                        onClick = { onDigit("3") },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    KeypadCell(
                        label = timeLabel,
                        backgroundColor = if (isCustomTime) tokens.colors.inkPrimary else tokens.colors.surfaceMuted,
                        contentColor = if (isCustomTime) tokens.colors.inkOnDark else tokens.colors.inkPrimary,
                        onClick = onTimeClick,
                        modifier = Modifier.weight(1f),
                        isUtility = true,
                        accessibilityLabel = if (isCustomTime) "自定义时间 $timeLabel" else "选择时间，当前此刻",
                    )
                    KeypadCell(
                        label = "0",
                        backgroundColor = tokens.colors.paperPure,
                        contentColor = tokens.colors.inkPrimary,
                        onClick = { onDigit("0") },
                        modifier = Modifier.weight(1f),
                    )
                    KeypadCell(
                        label = ".",
                        backgroundColor = tokens.colors.paperPure,
                        contentColor = tokens.colors.inkPrimary,
                        onClick = { onDigit(".") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val isEvaluate = !saving && evaluateMode
            val primaryEnabled = if (isEvaluate) evaluateEnabled else saveEnabled
            val primaryBg = if (primaryEnabled) tokens.colors.volt else tokens.colors.surfaceMuted
            val primaryBorder = if (primaryEnabled) tokens.colors.voltStroke else tokens.colors.cardBorder
            val primaryFg = if (primaryEnabled) tokens.colors.voltStroke else tokens.colors.inkMuted
            val primaryDescription = if (isEvaluate) "求值" else "${saveLabel}记录"
            val primaryClick = if (isEvaluate) onEvaluate else onSave
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(saveHeight)
                    .background(primaryBg)
                    .border(width = focusStroke, color = primaryBorder)
                    .semantics { contentDescription = primaryDescription }
                    .clickable(enabled = primaryEnabled, role = Role.Button, onClick = primaryClick),
                contentAlignment = Alignment.Center,
            ) {
                if (isEvaluate) {
                    Text(
                        text = "=",
                        style = tokens.typography.displayStat.copy(fontWeight = FontWeight.Black),
                        color = primaryFg,
                        maxLines = 1,
                        softWrap = false,
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (saving) "…" else "↑",
                            style = tokens.typography.bodyStrong.copy(fontSize = 16.sp, fontWeight = FontWeight.Black),
                            color = primaryFg,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = if (saving) "保存中" else saveLabel,
                            style = tokens.typography.bodyStrong.copy(fontSize = 14.sp, fontWeight = FontWeight.Black),
                            color = primaryFg,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            if (onOperator != null) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    KeypadCell(
                        label = "−",
                        backgroundColor = tokens.colors.surfaceMuted,
                        contentColor = tokens.colors.inkPrimary,
                        onClick = { onOperator('-') },
                        modifier = Modifier.fillMaxWidth(),
                        accessibilityLabel = "减",
                    )
                    KeypadCell(
                        label = "+",
                        backgroundColor = tokens.colors.surfaceMuted,
                        contentColor = tokens.colors.inkPrimary,
                        onClick = { onOperator('+') },
                        modifier = Modifier.fillMaxWidth(),
                        accessibilityLabel = "加",
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadCell(
    label: String,
    backgroundColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isUtility: Boolean = false,
    accessibilityLabel: String = label,
) {
    val tokens = YunayuTheme.tokens
    val textStyle = if (isUtility) {
        tokens.typography.keypadUtility
    } else {
        tokens.typography.keypadDigit
    }
    Box(
        modifier = modifier
            .height(tokens.dimens.keyCellHeight)
            .background(backgroundColor)
            .semantics { contentDescription = accessibilityLabel }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = textStyle,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}
