package com.expfal.yunayu.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.ui.theme.YunayuTheme

/** 气泡类型契约：支出左白、收入右黑黄字、转账居中灰/虚线。 */
enum class BubbleKind {
    EXPENSE,
    INCOME,
    TRANSFER,
}

/** 「流」页面内的账目气泡卡。 */
@Composable
fun StreamBubbleCard(
    kind: BubbleKind,
    title: String,
    amountText: String,
    metaText: String,
    expanded: Boolean,
    expandedDetail: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    selected: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    when (kind) {
        BubbleKind.EXPENSE -> {
            Surface(
                modifier = modifier
                    .widthIn(max = 268.dp)
                    .clickable(onClick = onClick),
                shape = tokens.shapes.bubbleExpense,
                color = tokens.colors.paperPure,
                border = BorderStroke(
                    if (selected) tokens.dimens.borderFocus else tokens.dimens.borderCard,
                    if (selected) tokens.colors.inkPrimary else tokens.colors.cardBorder,
                ),
                shadowElevation = tokens.dimens.bubbleElevation,
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = title,
                            style = tokens.typography.bodyStrong,
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .alignByBaseline(),
                        )
                        Text(
                            text = amountText,
                            style = tokens.typography.amountInline,
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = metaText,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (expanded) {
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider(color = tokens.colors.canvasStone)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = expandedDetail,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                        )
                        if (onEdit != null || onDelete != null) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                if (onEdit != null) {
                                    Text(
                                        text = "编辑",
                                        style = tokens.typography.metaStrong,
                                        color = tokens.colors.inkPrimary,
                                        modifier = Modifier.clickable(onClick = onEdit),
                                    )
                                }
                                if (onDelete != null) {
                                    Text(
                                        text = "删除",
                                        style = tokens.typography.metaStrong,
                                        color = tokens.colors.alertInk,
                                        modifier = Modifier.clickable(onClick = onDelete),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        BubbleKind.INCOME -> {
            Surface(
                modifier = modifier
                    .widthIn(max = 268.dp)
                    .clickable(onClick = onClick),
                shape = tokens.shapes.bubbleIncome,
                color = tokens.colors.inkPrimary,
                shadowElevation = tokens.dimens.bubbleElevation,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = title,
                            style = tokens.typography.bodyStrong.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.colors.inkOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .alignByBaseline(),
                        )
                        Text(
                            text = amountText,
                            style = tokens.typography.amountInline,
                            color = tokens.colors.volt,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = metaText,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkOnDarkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (expanded) {
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider(color = tokens.colors.darkDivider)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = expandedDetail,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.volt,
                        )
                        if (onEdit != null || onDelete != null) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                if (onEdit != null) {
                                    Text(
                                        text = "编辑",
                                        style = tokens.typography.metaStrong,
                                        color = tokens.colors.inkOnDark,
                                        modifier = Modifier.clickable(onClick = onEdit),
                                    )
                                }
                                if (onDelete != null) {
                                    Text(
                                        text = "删除",
                                        style = tokens.typography.metaStrong,
                                        color = tokens.colors.volt,
                                        modifier = Modifier.clickable(onClick = onDelete),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        BubbleKind.TRANSFER -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth(0.92f)
                    .clickable(onClick = onClick),
                shape = tokens.shapes.bubbleTransfer,
                color = tokens.colors.transferSurface,
                border = BorderStroke(tokens.dimens.borderCard, tokens.colors.transferBorder),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = title,
                            style = tokens.typography.bodyStrong.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .alignByBaseline(),
                        )
                        Text(
                            text = amountText,
                            style = tokens.typography.bodyStrong.copy(
                                fontWeight = FontWeight.Black,
                                fontFeatureSettings = "tnum",
                            ),
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = metaText,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (expanded) {
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider(color = tokens.colors.transferBorder)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = expandedDetail,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                            textAlign = TextAlign.Center,
                        )
                        if (onEdit != null || onDelete != null) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                if (onEdit != null) {
                                    Text(
                                        text = "编辑",
                                        style = tokens.typography.metaStrong,
                                        color = tokens.colors.inkPrimary,
                                        modifier = Modifier.clickable(onClick = onEdit),
                                    )
                                }
                                if (onDelete != null) {
                                    Text(
                                        text = "删除",
                                        style = tokens.typography.metaStrong,
                                        color = tokens.colors.alertInk,
                                        modifier = Modifier.clickable(onClick = onDelete),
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

/** 「记」页面的实时气泡预览卡（严格去冗余标签 R05）。 */
@Composable
fun LivePreviewBubble(
    kind: BubbleKind,
    title: String,
    amountSign: String,
    amountText: String,
    footerText: String,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    val previewAmountStyle = tokens.typography.previewAmount
    when (kind) {
        BubbleKind.EXPENSE -> {
            Surface(
                modifier = modifier.fillMaxWidth(0.88f),
                shape = tokens.shapes.previewExpense,
                color = tokens.colors.paperPure,
                border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                shadowElevation = tokens.dimens.bubbleElevation,
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(
                        text = title,
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = amountSign,
                            style = tokens.typography.tileTitle.copy(
                                fontFamily = tokens.typography.previewAmount.fontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = tokens.colors.inkPrimary,
                            modifier = Modifier.alignByBaseline(),
                        )
                        Text(
                            text = amountText,
                            style = previewAmountStyle,
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = footerText,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        BubbleKind.INCOME -> {
            Surface(
                modifier = modifier.fillMaxWidth(0.88f),
                shape = tokens.shapes.previewIncome,
                color = tokens.colors.inkPrimary,
                shadowElevation = tokens.dimens.bubbleElevation,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = title,
                        style = tokens.typography.metaStrong,
                        color = tokens.colors.volt,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = amountSign,
                            style = tokens.typography.tileTitle.copy(
                                fontFamily = tokens.typography.previewAmount.fontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = tokens.colors.volt,
                            modifier = Modifier.alignByBaseline(),
                        )
                        Text(
                            text = amountText,
                            style = previewAmountStyle,
                            color = tokens.colors.volt,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = footerText,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkOnDarkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        BubbleKind.TRANSFER -> {
            val dashedColor = tokens.colors.inkSecondary
            val strokeDp = tokens.dimens.borderFocus
            Surface(
                modifier = modifier
                    .fillMaxWidth(0.90f)
                    .drawBehind {
                        val strokePx = strokeDp.toPx()
                        val radiusPx = 12.dp.toPx()
                        drawRoundRect(
                            color = dashedColor,
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                            style = Stroke(
                                width = strokePx,
                                pathEffect = PathEffect.dashPathEffect(
                                    intervals = floatArrayOf(10f, 7f),
                                    phase = 0f,
                                ),
                            ),
                        )
                    },
                shape = tokens.shapes.previewTransfer,
                color = tokens.colors.paperPure,
                shadowElevation = tokens.dimens.bubbleElevation,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = title,
                        style = tokens.typography.metaStrong,
                        color = tokens.colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = amountSign,
                            style = tokens.typography.tileTitle.copy(
                                fontFamily = tokens.typography.previewAmount.fontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = tokens.colors.inkPrimary,
                            modifier = Modifier.alignByBaseline(),
                        )
                        Text(
                            text = amountText,
                            style = previewAmountStyle,
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = footerText,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
