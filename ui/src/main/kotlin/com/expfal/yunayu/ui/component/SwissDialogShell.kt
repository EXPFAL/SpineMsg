package com.expfal.yunayu.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.formatCents
import kotlin.math.abs

internal const val SWISS_FEEDBACK_AUTO_DISMISS_MS = 6_000L

/** 反馈条状态快照：[seq] 用于相同文案重复触发时重新计时。 */
internal data class SwissFeedbackMessage(
    val text: String,
    val isError: Boolean,
    val seq: Int,
)

/** 在内容之上绘制左侧 4dp 建筑锚边，避免被 Surface 底色遮盖。 */
internal fun Modifier.drawSwissLeftAnchor(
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

/** 顶部建筑反馈条：白底 + 4dp 左锚边 + 可手动关闭；成功 6 秒自动消失，错误常驻。 */
@Composable
internal fun SwissFeedbackStrip(
    feedback: SwissFeedbackMessage?,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val lastFeedback = remember { arrayOfNulls<SwissFeedbackMessage>(1) }
    if (feedback != null) {
        lastFeedback[0] = feedback
    }
    val displayedFeedback = feedback ?: lastFeedback[0]
    val isError = displayedFeedback?.isError == true
    val anchorColor = if (isError) tokens.colors.alertBlockFill else tokens.colors.inkPrimary
    val dividerColor = if (isError) tokens.colors.alertInk else tokens.colors.inkPrimary
    val textColor = if (isError) tokens.colors.alertInk else tokens.colors.inkPrimary

    AnimatedVisibility(
        visible = feedback != null,
        enter = expandVertically(animationSpec = tween(durationMillis = 160)) +
            fadeIn(animationSpec = tween(durationMillis = 160)),
        exit = shrinkVertically(animationSpec = tween(durationMillis = 120)) +
            fadeOut(animationSpec = tween(durationMillis = 120)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .background(tokens.colors.paperPure)
                    .drawSwissLeftAnchor(anchorColor, tokens.dimens.borderAnchor)
                    .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = displayedFeedback?.text.orEmpty(),
                    style = tokens.typography.bodyStrong.copy(fontFeatureSettings = "tnum"),
                    color = textColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(tokens.shapes.sharp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "关闭提示"
                        }
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "×",
                        style = tokens.typography.tileTitle,
                        color = tokens.colors.inkSecondary,
                    )
                }
            }
            HorizontalDivider(
                thickness = tokens.dimens.borderStructural,
                color = dividerColor,
            )
        }
    }
}

/** 瑞士表单弹窗壳：锐角 1.5dp 描边、独立标题栏与固定底部操作区，支持保存中防误关。 */
@Composable
internal fun SwissFormDialogShell(
    title: String,
    confirmLabel: String,
    confirmEnabled: Boolean,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelLabel: String = "取消",
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp.dp - 48.dp).coerceAtLeast(240.dp)
    val canConfirm = confirmEnabled && !busy

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !busy,
            dismissOnClickOutside = !busy,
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
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .background(tokens.colors.paperHeader)
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = tokens.typography.tileTitle,
                        color = tokens.colors.inkPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(tokens.shapes.sharp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "关闭"
                            }
                            .clickable(enabled = !busy, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "×",
                            style = tokens.typography.tileTitle,
                            color = if (!busy) tokens.colors.inkSecondary else tokens.colors.inkMuted,
                        )
                    }
                }
                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.inkPrimary,
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    content = content,
                )

                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.inkPrimary,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onDismiss,
                        enabled = !busy,
                        shape = tokens.shapes.sharp,
                        color = if (!busy) tokens.colors.paperPure else tokens.colors.surfaceMuted,
                        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = cancelLabel,
                                style = tokens.typography.body,
                                color = if (!busy) tokens.colors.inkSecondary else tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Surface(
                        onClick = onConfirm,
                        enabled = canConfirm,
                        shape = tokens.shapes.sharp,
                        color = if (canConfirm) tokens.colors.inkPrimary else tokens.colors.surfaceMuted,
                        border = if (canConfirm) {
                            null
                        } else {
                            BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (busy) "保存中…" else confirmLabel,
                                style = tokens.typography.bodyStrong,
                                color = if (canConfirm) tokens.colors.inkOnDark else tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 危险二次确认瑞士弹窗：红底标题栏，上方实底安全按钮「再想想」，下方描边危险按钮「删除」。 */
@Composable
internal fun SwissDangerConfirmDialog(
    title: String,
    bodyText: String,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    safeLabel: String = "再想想",
    dangerLabel: String = "删除",
) {
    val tokens = YunayuTheme.tokens
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp.dp - 48.dp).coerceAtLeast(200.dp)

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !busy,
            dismissOnClickOutside = !busy,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .heightIn(max = maxDialogHeight),
            shape = tokens.shapes.sharp,
            color = tokens.colors.paperPure,
            border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.inkPrimary),
            shadowElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .background(tokens.colors.alertBlockFill)
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 注：当前运行态锁定浅色；若未来启用深色模式，alertBlockFill(#991B1B) 上需改用 alertBadgeFg 保证对比度。
                    Text(
                        text = title,
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkOnDark,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(tokens.shapes.sharp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "关闭"
                            }
                            .clickable(enabled = !busy, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "×",
                            style = tokens.typography.tileTitle,
                            color = tokens.colors.inkOnDark,
                        )
                    }
                }
                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.alertInk,
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    Text(
                        text = bodyText,
                        style = tokens.typography.body,
                        color = tokens.colors.inkSecondary,
                    )
                }

                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.inkPrimary,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onDismiss,
                        enabled = !busy,
                        shape = tokens.shapes.sharp,
                        color = if (!busy) tokens.colors.inkPrimary else tokens.colors.surfaceMuted,
                        border = if (busy) {
                            BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = safeLabel,
                                style = tokens.typography.bodyStrong,
                                color = if (!busy) tokens.colors.inkOnDark else tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Surface(
                        onClick = onConfirm,
                        enabled = !busy,
                        shape = tokens.shapes.sharp,
                        color = if (!busy) tokens.colors.paperPure else tokens.colors.surfaceMuted,
                        border = if (!busy) {
                            BorderStroke(tokens.dimens.borderStructural, tokens.colors.alertInk)
                        } else {
                            BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = dangerLabel,
                                style = tokens.typography.bodyStrong,
                                color = if (!busy) tokens.colors.alertInk else tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 编辑弹窗底部的危险操作行：1dp dividerSoft 分隔 + 4dp 红色左锚边 + ≥48dp 热区。 */
@Composable
internal fun SwissDialogDangerRow(
    label: String,
    busy: Boolean,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = tokens.dimens.borderCard,
            color = tokens.colors.dividerSoft,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .background(tokens.colors.paperPure)
                .drawSwissLeftAnchor(
                    color = if (!busy) tokens.colors.alertBlockFill else tokens.colors.cardBorder,
                    width = tokens.dimens.borderAnchor,
                )
                .semantics { role = Role.Button }
                .clickable(enabled = !busy, onClick = onClick)
                .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = tokens.typography.bodyStrong,
                color = if (!busy) tokens.colors.alertInk else tokens.colors.inkMuted,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "›",
                style = tokens.typography.bodyStrong,
                color = if (!busy) tokens.colors.alertInk else tokens.colors.inkMuted,
            )
        }
    }
}

/** 瑞士输入框统一配色。 */
@Composable
internal fun swissOutlinedTextFieldColors(): TextFieldColors {
    val tokens = YunayuTheme.tokens
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = tokens.colors.paperPure,
        unfocusedContainerColor = tokens.colors.paperPure,
        disabledContainerColor = tokens.colors.surfaceMuted,
        unfocusedBorderColor = tokens.colors.cardBorder,
        focusedBorderColor = tokens.colors.inkPrimary,
        disabledBorderColor = tokens.colors.cardBorder,
        cursorColor = tokens.colors.inkPrimary,
        focusedTextColor = tokens.colors.inkPrimary,
        unfocusedTextColor = tokens.colors.inkPrimary,
        disabledTextColor = tokens.colors.inkMuted,
        focusedLabelColor = tokens.colors.inkPrimary,
        unfocusedLabelColor = tokens.colors.inkSecondary,
        disabledLabelColor = tokens.colors.inkMuted,
    )
}

/** 格式化带符号元金额：负数 `-¥X`，零或正数 `¥X`（¥ 后不加空格，与「览」页口径一致）。 */
internal fun formatSignedYuan(cents: Long): String {
    val prefix = if (cents < 0L) "-¥" else "¥"
    return "$prefix${formatCents(abs(cents))}"
}

/** 按列表中最宽金额字符串测量右侧对齐列宽，避免多行金额参差不齐。 */
@Composable
internal fun rememberSwissAmountColumnWidth(texts: List<String>): Dp {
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

/**
 * 「资」页通用 7:5 报刊汇总头栏（`paperWarm` 底 + `1dp dividerWarm` 中缝）。
 * 大字号（`fontScale > 1.3f`）或主数字在 `tileAmount` 仍超出左栏宽度时自动切换上下堆叠。
 */
@Composable
internal fun SwissAssetMasthead(
    eyebrow: String,
    heroText: String,
    subText: String,
    rightEyebrow: String,
    rightPrimary: String,
    rightSecondary: String,
    rightSecondaryAlert: Boolean = false,
    bottomDividerColor: Color = YunayuTheme.tokens.colors.inkPrimary,
) {
    val tokens = YunayuTheme.tokens
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val displayStyle = tokens.typography.displayStat
    val fallbackStyle = tokens.typography.tileAmount
    val isLargeFont = density.fontScale > 1.3f

    val displayHeroPx = remember(heroText, density, displayStyle) {
        textMeasurer.measure(text = heroText, style = displayStyle).size.width
    }
    val fallbackHeroPx = remember(heroText, density, fallbackStyle) {
        textMeasurer.measure(text = heroText, style = fallbackStyle).size.width
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.colors.paperWarm),
        ) {
            val leftInnerPx = with(density) { (maxWidth * (7f / 12f) - 26.dp).coerceAtLeast(0.dp).toPx() }
            val fullInnerPx = with(density) { (maxWidth - 28.dp).coerceAtLeast(0.dp).toPx() }

            val useStacked = isLargeFont || fallbackHeroPx > leftInnerPx
            if (!useStacked) {
                val heroStyle = if (displayHeroPx <= leftInnerPx) displayStyle else fallbackStyle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(7f)
                            .fillMaxHeight()
                            .heightIn(min = 96.dp)
                            .padding(start = 16.dp, top = 12.dp, end = 10.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = eyebrow,
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkSecondary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = heroText,
                            style = heroStyle,
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subText,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(tokens.dimens.borderStructural)
                            .fillMaxHeight()
                            .background(tokens.colors.dividerWarm),
                    )

                    Column(
                        modifier = Modifier
                            .weight(5f)
                            .fillMaxHeight()
                            .heightIn(min = 96.dp)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = rightEyebrow,
                                style = tokens.typography.metaStrong,
                                color = tokens.colors.inkSecondary,
                            )
                            Text(
                                text = rightPrimary,
                                style = tokens.typography.bodyStrong.copy(fontFeatureSettings = "tnum"),
                                color = tokens.colors.inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Text(
                            text = rightSecondary,
                            style = if (rightSecondaryAlert) {
                                tokens.typography.metaStrong.copy(fontFeatureSettings = "tnum")
                            } else {
                                tokens.typography.metaMono
                            },
                            color = if (rightSecondaryAlert) tokens.colors.alertInk else tokens.colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                val heroStyle = if (displayHeroPx <= fullInnerPx) displayStyle else fallbackStyle
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = eyebrow,
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkSecondary,
                        )
                        Text(
                            text = heroText,
                            style = heroStyle,
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = subText,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HorizontalDivider(
                        thickness = tokens.dimens.borderStructural,
                        color = tokens.colors.dividerWarm,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = rightEyebrow,
                                style = tokens.typography.metaStrong,
                                color = tokens.colors.inkSecondary,
                            )
                            Text(
                                text = rightPrimary,
                                style = tokens.typography.bodyStrong.copy(fontFeatureSettings = "tnum"),
                                color = tokens.colors.inkPrimary,
                            )
                        }
                        Text(
                            text = rightSecondary,
                            style = if (rightSecondaryAlert) {
                                tokens.typography.metaStrong.copy(fontFeatureSettings = "tnum")
                            } else {
                                tokens.typography.metaMono
                            },
                            color = if (rightSecondaryAlert) tokens.colors.alertInk else tokens.colors.inkSecondary,
                        )
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = tokens.dimens.borderStructural,
            color = bottomDividerColor,
        )
    }
}

/** 编目列表表头：`paperHeader` 底，左标题（可选前置序号），右副列标签，底部 `1dp dividerSoft`。 */
@Composable
internal fun SwissCatalogSectionHeader(
    indexLabel: String? = null,
    title: String,
    rightLabel: String,
) {
    val tokens = YunayuTheme.tokens
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 32.dp)
                .background(tokens.colors.paperHeader)
                .padding(start = 14.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (indexLabel != null && indexLabel.isNotBlank()) {
                Text(
                    text = indexLabel,
                    style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                    color = tokens.colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(24.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = title,
                style = tokens.typography.metaStrong,
                color = tokens.colors.inkPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = rightLabel,
                style = tokens.typography.metaMono,
                color = tokens.colors.inkMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
        HorizontalDivider(
            thickness = tokens.dimens.borderCard,
            color = tokens.colors.dividerSoft,
        )
    }
}
