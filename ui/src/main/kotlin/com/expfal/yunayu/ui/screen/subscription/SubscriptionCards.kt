package com.expfal.yunayu.ui.screen.subscription

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.SUBSCRIPTION_DUE_WINDOW_DAYS
import com.expfal.yunayu.domain.model.Subscription
import com.expfal.yunayu.domain.model.Tag
import com.expfal.yunayu.domain.model.displayLabel
import com.expfal.yunayu.domain.model.monthlyAmortizedCents
import com.expfal.yunayu.ui.component.CategoryBadge
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.formatCents
import com.expfal.yunayu.ui.util.formatDate

@Composable
internal fun SubscriptionSummaryCard(
    totalMonthlyCents: Long,
    activeCount: Int,
    dueCount: Int,
    onPostAllDue: () -> Unit,
    busy: Boolean,
) {
    val tokens = YunayuTheme.tokens
    val anchorWidth = tokens.dimens.borderAnchor
    val anchorColor = if (dueCount > 0) tokens.colors.alertBlockFill else tokens.colors.inkPrimary
    val yearlyCents = totalMonthlyCents * 12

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
        Column(modifier = Modifier.padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "月均摊",
                    style = tokens.typography.metaStrong,
                    color = tokens.colors.inkSecondary,
                )
                Surface(
                    shape = tokens.shapes.sharp,
                    color = if (dueCount > 0) tokens.colors.alertBlockFill else tokens.colors.surfaceMuted,
                    border = if (dueCount > 0) {
                        null
                    } else {
                        BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder)
                    },
                ) {
                    Text(
                        text = when {
                            dueCount > 0 -> "$dueCount 项待记"
                            activeCount > 0 -> "$activeCount 项生效"
                            else -> "暂无生效"
                        },
                        style = tokens.typography.metaStrong,
                        color = if (dueCount > 0) Color.White else tokens.colors.inkSecondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "¥ ${formatCents(totalMonthlyCents)}",
                style = tokens.typography.displayStat,
                color = tokens.colors.inkPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "折合年费 ¥ ${formatCents(yearlyCents)}",
                style = tokens.typography.metaMono,
                color = tokens.colors.inkMuted,
            )
            if (dueCount > 0) {
                Spacer(Modifier.height(14.dp))
                val ctaEnabled = !busy
                Surface(
                    onClick = onPostAllDue,
                    enabled = ctaEnabled,
                    shape = tokens.shapes.sharp,
                    color = if (ctaEnabled) tokens.colors.volt else tokens.colors.surfaceMuted,
                    border = BorderStroke(
                        width = if (ctaEnabled) tokens.dimens.borderFocus else tokens.dimens.borderCard,
                        color = if (ctaEnabled) tokens.colors.voltStroke else tokens.colors.cardBorder,
                    ),
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "一键记入到期订阅（$dueCount）",
                            style = tokens.typography.bodyStrong.copy(fontWeight = FontWeight.Black),
                            color = if (ctaEnabled) tokens.colors.voltStroke else tokens.colors.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SubscriptionRow(
    subscription: Subscription,
    tagName: String?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPostCharge: () -> Unit,
    busy: Boolean,
) {
    val tokens = YunayuTheme.tokens
    val anchorWidth = tokens.dimens.borderAnchor
    val alertColor = tokens.colors.alertBlockFill
    val dueWithinWindow = subscription.isActive && subscription.isDueWithin(SUBSCRIPTION_DUE_WINDOW_DAYS)
    val overdue = subscription.isActive && subscription.isOverdue()
    val dueLabel = when {
        !subscription.isActive -> null
        overdue -> "已到期"
        subscription.daysUntilDue() == 0L -> "今天扣费"
        subscription.daysUntilDue() > 0L -> "${subscription.daysUntilDue()} 天后"
        else -> null
    }
    val cardBg = if (subscription.isActive) tokens.colors.paperPure else tokens.colors.surfaceMuted
    val titleColor = if (subscription.isActive) tokens.colors.inkPrimary else tokens.colors.inkSecondary

    Surface(
        shape = tokens.shapes.sharp,
        color = cardBg,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                if (overdue) {
                    val px = anchorWidth.toPx()
                    drawLine(
                        color = alertColor,
                        start = Offset(px / 2f, 0f),
                        end = Offset(px / 2f, size.height),
                        strokeWidth = px,
                    )
                }
            },
    ) {
        Column {
            Column(modifier = Modifier.padding(start = if (overdue) 18.dp else 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CategoryBadge(
                        tagName = tagName ?: "软件订阅",
                        isIncome = false,
                        size = 34.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = subscription.name,
                                style = tokens.typography.bodyStrong,
                                color = titleColor,
                            )
                            if (!subscription.isActive) {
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
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "¥${formatCents(subscription.amountCents)} / ${subscription.billingCycle.displayLabel()} · ${tagName ?: "软件订阅"}",
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "月均",
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkMuted,
                        )
                        Text(
                            text = "¥${formatCents(subscription.monthlyAmortizedCents)}",
                            style = tokens.typography.amountInline,
                            color = titleColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "下期扣费 ${formatDate(subscription.nextChargeDueAt())}",
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                    )
                    if (dueLabel != null) {
                        val badgeBg = when {
                            overdue -> tokens.colors.alertBlockFill
                            dueWithinWindow -> tokens.colors.volt
                            else -> tokens.colors.surfaceMuted
                        }
                        val badgeFg = when {
                            overdue -> Color.White
                            dueWithinWindow -> tokens.colors.voltStroke
                            else -> tokens.colors.inkSecondary
                        }
                        val badgeBorder = when {
                            overdue -> null
                            dueWithinWindow -> BorderStroke(tokens.dimens.borderStructural, tokens.colors.voltStroke)
                            else -> BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder)
                        }
                        Surface(
                            shape = tokens.shapes.sharp,
                            color = badgeBg,
                            border = badgeBorder,
                        ) {
                            Text(
                                text = dueLabel,
                                style = tokens.typography.metaStrong,
                                color = badgeFg,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                subscription.note?.let { note ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = note,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkMuted,
                    )
                }
            }
            HorizontalDivider(color = tokens.colors.dividerSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (overdue) 18.dp else 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "起始 ${formatDate(subscription.billingStartAt)}",
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkMuted,
                    modifier = Modifier.weight(1f),
                )
                if (dueWithinWindow) {
                    Surface(
                        onClick = onPostCharge,
                        enabled = !busy,
                        shape = tokens.shapes.sharp,
                        color = tokens.colors.inkPrimary,
                        modifier = Modifier.padding(end = 4.dp),
                    ) {
                        Text(
                            text = "记一笔",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkOnDark,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "编辑",
                        tint = tokens.colors.inkSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "删除",
                        tint = tokens.colors.alertInk,
                        modifier = Modifier.size(18.dp),
                    )
                }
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
