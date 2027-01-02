package com.expfal.yunayu.ui.screen.quickadd

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.QuickAddTemplate
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.ui.component.SwissDangerConfirmDialog
import com.expfal.yunayu.ui.component.SwissFormDialogShell
import com.expfal.yunayu.ui.component.swissOutlinedTextFieldColors
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.formatCents

internal const val MAX_TEMPLATE_NAME_LENGTH = 12

/**
 * 「记」页模板速记条：位于影响条下方、分类行上方。
 *
 * - 单击回填模板并置为高亮态；长按或无障碍自定义操作触发删除确认。
 * - 行尾固定「+ 存为模板」，永不使用 volt 焦色。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ComposerTemplateStrip(
    templates: List<QuickAddTemplate>,
    appliedTemplateId: Long?,
    canSaveTemplate: Boolean,
    onApplyTemplate: (QuickAddTemplate) -> Unit,
    onDeleteRequest: (QuickAddTemplate) -> Unit,
    onSaveTemplateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(templates, key = { it.id }) { template ->
            val isApplied = template.id == appliedTemplateId
            val chipBg = if (isApplied) tokens.colors.inkPrimary else tokens.colors.paperPure
            val chipBorder = if (isApplied) {
                null
            } else {
                BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder)
            }
            val nameColor = if (isApplied) tokens.colors.inkOnDark else tokens.colors.inkPrimary
            val amountColor = if (isApplied) tokens.colors.inkOnDark else tokens.colors.inkSecondary
            val prefixColor = if (isApplied) tokens.colors.inkOnDarkMuted else tokens.colors.inkSecondary

            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(tokens.shapes.sharp)
                    .combinedClickable(
                        onClick = { onApplyTemplate(template) },
                        onLongClick = { onDeleteRequest(template) },
                        onLongClickLabel = "删除模板",
                    )
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(label = "删除模板") {
                                onDeleteRequest(template)
                                true
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = tokens.shapes.sharp,
                    color = chipBg,
                    border = chipBorder,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (template.type == TransactionType.INCOME) {
                            Text(
                                text = "收 · ",
                                style = tokens.typography.metaMono,
                                color = prefixColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Text(
                            text = template.name,
                            style = tokens.typography.metaStrong,
                            color = nameColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 96.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "¥${formatCents(template.amountCents)}",
                            style = tokens.typography.metaMono,
                            color = amountColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        item(key = "save_template_action") {
            val actionBg = if (canSaveTemplate) tokens.colors.paperPure else tokens.colors.surfaceMuted
            val actionFg = if (canSaveTemplate) tokens.colors.inkPrimary else tokens.colors.inkMuted
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(tokens.shapes.sharp)
                    .clickable(
                        enabled = canSaveTemplate,
                        role = Role.Button,
                        onClick = onSaveTemplateClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = tokens.shapes.sharp,
                    color = actionBg,
                    border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                ) {
                    Text(
                        text = "+ 存为模板",
                        style = tokens.typography.metaStrong,
                        color = actionFg,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

/** 存为模板弹窗：支持编辑名称（≤12 字）与展示只读摘要。 */
@Composable
internal fun SaveTemplateDialog(
    name: String,
    onNameChange: (String) -> Unit,
    summaryText: String,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    SwissFormDialogShell(
        title = "存为模板",
        confirmLabel = "保存模板",
        confirmEnabled = name.trim().isNotEmpty(),
        busy = busy,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { input ->
                if (input.length <= MAX_TEMPLATE_NAME_LENGTH) {
                    onNameChange(input)
                } else if (name.length < MAX_TEMPLATE_NAME_LENGTH) {
                    onNameChange(input.take(MAX_TEMPLATE_NAME_LENGTH))
                }
            },
            enabled = !busy,
            label = { Text("模板名称") },
            singleLine = true,
            shape = tokens.shapes.sharp,
            colors = swissOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        if (summaryText.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = summaryText,
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 长按删除模板的瑞士危险确认弹窗。 */
@Composable
internal fun DeleteTemplateDialog(
    templateName: String,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    SwissDangerConfirmDialog(
        title = "删除模板",
        bodyText = "删除「$templateName」？已记下的账目不受影响。",
        busy = busy,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}
