package com.expfal.yunayu.ui.screen.subscription

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.SUBSCRIPTION_DUE_WINDOW_DAYS
import com.expfal.yunayu.domain.model.Subscription
import com.expfal.yunayu.domain.model.Tag
import com.expfal.yunayu.domain.model.displayLabel
import com.expfal.yunayu.domain.model.monthlyAmortizedCents
import com.expfal.yunayu.ui.component.SwissAssetMasthead
import com.expfal.yunayu.ui.component.drawSwissLeftAnchor
import com.expfal.yunayu.ui.component.formatSignedYuan
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.formatCents
import com.expfal.yunayu.ui.util.formatDate

@Composable
internal fun SubscriptionSummaryCard(
    totalMonthlyCents: Long,
    activeCount: Int,
    dueCount: Int,
    bottomDividerColor: Color,
) {
    val yearlyCents = totalMonthlyCents * 12
    val statusText = when {
        dueCount > 0 -> "$dueCount 项待记"
        activeCount > 0 -> "无待记"
        else -> "暂无生效"
    }

    SwissAssetMasthead(
        eyebrow = "月均摊",
        heroText = formatSignedYuan(totalMonthlyCents),
        subText = "折合年费 ${formatSignedYuan(yearlyCents)}",
        rightEyebrow = "生效",
        rightPrimary = "$activeCount 项",
        rightSecondary = statusText,
        rightSecondaryAlert = dueCount > 0,
        bottomDividerColor = bottomDividerColor,
    )
}

/** 到期动作带（仅 `dueCount > 0` 渲染）：全屏唯一 `volt` 主按钮「一键记入 N 项」。 */
@Composable
internal fun SubscriptionDueActionBand(
    dueCount: Int,
    busy: Boolean,
    onPostAllDue: () -> Unit,
    bottomDividerColor: Color,
) {
    val tokens = YunayuTheme.tokens
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val isLargeFont = density.fontScale > 1.3f

    val labelText = "$dueCount 项待记扣费"
    val buttonText = "一键记入 $dueCount 项"
    val labelStyle = tokens.typography.bodyStrong.copy(fontFeatureSettings = "tnum")
    val buttonStyle = tokens.typography.bodyStrong.copy(
        fontWeight = FontWeight.Black,
        fontFeatureSettings = "tnum",
    )

    val labelPx = remember(labelText, density, labelStyle) {
        textMeasurer.measure(text = labelText, style = labelStyle).size.width
    }
    val buttonTextPx = remember(buttonText, density, buttonStyle) {
        textMeasurer.measure(text = buttonText, style = buttonStyle).size.width
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .background(tokens.colors.paperPure)
                .drawSwissLeftAnchor(tokens.colors.inkPrimary, tokens.dimens.borderAnchor)
                .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val horizontalAllowancePx = with(density) { (maxWidth - 40.dp).coerceAtLeast(0.dp).toPx() }
            val stackVertically = isLargeFont || (labelPx + buttonTextPx > horizontalAllowancePx)

            if (!stackVertically) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = labelText,
                        style = labelStyle,
                        color = tokens.colors.inkPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    PostAllDueVoltButton(
                        text = buttonText,
                        busy = busy,
                        onClick = onPostAllDue,
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = labelText,
                        style = labelStyle,
                        color = tokens.colors.inkPrimary,
                    )
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        PostAllDueVoltButton(
                            text = buttonText,
                            busy = busy,
                            onClick = onPostAllDue,
                        )
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = tokens.dimens.borderCard,
            color = bottomDividerColor,
        )
    }
}

@Composable
private fun PostAllDueVoltButton(
    text: String,
    busy: Boolean,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val enabled = !busy
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = tokens.shapes.sharp,
        color = if (enabled) tokens.colors.volt else tokens.colors.surfaceMuted,
        border = BorderStroke(
            width = if (enabled) tokens.dimens.borderFocus else tokens.dimens.borderCard,
            color = if (enabled) tokens.colors.voltStroke else tokens.colors.cardBorder,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { role = Role.Button },
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = tokens.typography.bodyStrong.copy(
                    fontWeight = FontWeight.Black,
                    fontFeatureSettings = "tnum",
                ),
                color = if (enabled) tokens.colors.voltStroke else tokens.colors.inkMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SubscriptionRow(
    index: Int,
    subscription: Subscription,
    tagName: String?,
    amountColumnWidth: Dp,
    onEdit: () -> Unit,
    onPostCharge: () -> Unit,
    busy: Boolean,
) {
    val tokens = YunayuTheme.tokens
    val density = LocalDensity.current
    val isLargeFont = density.fontScale > 1.3f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val dueWithinWindow = subscription.isActive && subscription.isDueWithin(SUBSCRIPTION_DUE_WINDOW_DAYS)
    val overdue = subscription.isActive && subscription.isOverdue()
    val daysUntil = subscription.daysUntilDue()
    val dueLabel = when {
        !subscription.isActive -> null
        overdue -> "已到期"
        !dueWithinWindow -> null
        daysUntil == 0L -> "今天扣费"
        daysUntil > 0L -> "$daysUntil 天后"
        else -> null
    }

    val anchorColor = when {
        overdue -> tokens.colors.alertBlockFill
        dueWithinWindow -> tokens.colors.inkPrimary
        else -> null
    }
    val rowBg = when {
        !subscription.isActive -> tokens.colors.surfaceMuted
        isPressed -> tokens.colors.surfaceMuted
        else -> tokens.colors.paperPure
    }
    val titleColor = if (subscription.isActive) tokens.colors.inkPrimary else tokens.colors.inkSecondary
    val indexLabel = (index + 1).toString().padStart(2, '0')
    val monthlyAmountText = "¥${formatCents(subscription.monthlyAmortizedCents)}"
    val cycleAndTagText =
        "¥${formatCents(subscription.amountCents)} / ${subscription.billingCycle.displayLabel()} · ${tagName ?: "软件订阅"}"

    val baseModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 72.dp)
        .background(rowBg)
        .let { mod ->
            if (anchorColor != null) {
                mod.drawSwissLeftAnchor(anchorColor, tokens.dimens.borderAnchor)
            } else {
                mod
            }
        }
        .semantics {
            role = Role.Button
            contentDescription = "编辑订阅 ${subscription.name}"
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onEdit,
        )
        .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)

    Column(modifier = baseModifier) {
        if (!isLargeFont) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = indexLabel,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = subscription.name,
                    style = tokens.typography.bodyStrong,
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = monthlyAmountText,
                    style = tokens.typography.amountInline,
                    color = titleColor,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.widthIn(min = amountColumnWidth),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "›",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkMuted,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(16.dp),
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = cycleAndTagText,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!subscription.isActive) {
                    PausedStatusBadge()
                }
            }
            if (subscription.isActive) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 36.dp)
                        .padding(start = 32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "下期 ${formatDate(subscription.nextChargeDueAt())}",
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (dueLabel != null) {
                            SubscriptionDueBadge(
                                label = dueLabel,
                                overdue = overdue,
                            )
                        }
                    }
                    if (dueWithinWindow) {
                        Spacer(Modifier.width(8.dp))
                        PostSingleChargeButton(
                            busy = busy,
                            onClick = onPostCharge,
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = indexLabel,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = subscription.name,
                    style = tokens.typography.bodyStrong,
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "›",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkMuted,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(16.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = cycleAndTagText,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subscription.isActive) {
                        PausedStatusBadge()
                    }
                }
                Text(
                    text = monthlyAmountText,
                    style = tokens.typography.amountInline,
                    color = titleColor,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (subscription.isActive) {
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "下期 ${formatDate(subscription.nextChargeDueAt())}",
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (dueLabel != null) {
                        SubscriptionDueBadge(
                            label = dueLabel,
                            overdue = overdue,
                        )
                    }
                }
                if (dueWithinWindow) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 32.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        PostSingleChargeButton(
                            busy = busy,
                            onClick = onPostCharge,
                        )
                    }
                }
            }
        }

        subscription.note?.takeIf { it.isNotBlank() }?.let { note ->
            Spacer(Modifier.height(4.dp))
            Text(
                text = note,
                style = tokens.typography.metaMono,
                color = tokens.colors.inkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 32.dp),
            )
        }
    }
}

@Composable
private fun PausedStatusBadge() {
    val tokens = YunayuTheme.tokens
    Surface(
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
    ) {
        Text(
            text = "已暂停",
            style = tokens.typography.metaMono,
            color = tokens.colors.inkMuted,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SubscriptionDueBadge(
    label: String,
    overdue: Boolean,
) {
    val tokens = YunayuTheme.tokens
    val badgeBg = if (overdue) tokens.colors.alertBadgeBg else tokens.colors.surfaceMuted
    val badgeFg = if (overdue) tokens.colors.alertBadgeFg else tokens.colors.inkPrimary
    val badgeBorder = if (overdue) null else BorderStroke(tokens.dimens.borderStructural, tokens.colors.inkPrimary)

    Surface(
        shape = tokens.shapes.sharp,
        color = badgeBg,
        border = badgeBorder,
    ) {
        Text(
            text = label,
            style = tokens.typography.metaStrong.copy(fontFeatureSettings = "tnum"),
            color = badgeFg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun PostSingleChargeButton(
    busy: Boolean,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val enabled = !busy
    // 视觉高度 ≥ 36dp，外层热区扩展到 ≥ 48dp 并独立消费点击事件
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(tokens.shapes.sharp)
            .semantics { role = Role.Button }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = tokens.shapes.sharp,
            color = if (enabled) tokens.colors.paperPure else tokens.colors.surfaceMuted,
            border = BorderStroke(
                width = tokens.dimens.borderStructural,
                color = if (enabled) tokens.colors.inkPrimary else tokens.colors.cardBorder,
            ),
            modifier = Modifier.heightIn(min = 36.dp),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "记一笔",
                    style = tokens.typography.metaStrong,
                    color = if (enabled) tokens.colors.inkPrimary else tokens.colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

internal fun resolveSubscriptionLeafTagName(allTagsByRoot: Map<Tag, List<Tag>>, tagId: Long?): String? {
    if (tagId == null) return null
    allTagsByRoot.forEach { (root, children) ->
        if (root.id == tagId) return root.name
        children.firstOrNull { it.id == tagId }?.let { child ->
            return child.name
        }
    }
    return null
}
