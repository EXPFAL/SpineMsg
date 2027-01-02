package com.expfal.yunayu.ui.screen.subscription

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.Account
import com.expfal.yunayu.domain.model.Subscription
import com.expfal.yunayu.domain.model.SubscriptionBillingCycle
import com.expfal.yunayu.domain.model.Tag
import com.expfal.yunayu.domain.model.displayLabel
import com.expfal.yunayu.domain.model.initialBillingStartAt
import com.expfal.yunayu.domain.model.monthlyAmortizedCents
import com.expfal.yunayu.domain.util.TagTreeLoader
import com.expfal.yunayu.ui.component.AccountChipsRow
import com.expfal.yunayu.ui.component.SwissDialogDangerRow
import com.expfal.yunayu.ui.component.SwissFormDialogShell
import com.expfal.yunayu.ui.component.SwissTagPickerDialog
import com.expfal.yunayu.ui.component.YunayuDateSheet
import com.expfal.yunayu.ui.component.swissOutlinedTextFieldColors
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.centsToInitialBalanceText
import com.expfal.yunayu.ui.util.filterBudgetInput
import com.expfal.yunayu.ui.util.formatCents
import com.expfal.yunayu.ui.util.formatDate
import com.expfal.yunayu.ui.util.localDateOf
import com.expfal.yunayu.ui.util.parseInitialBalanceToCents
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun SubscriptionFormDialog(
    title: String,
    confirmLabel: String,
    busy: Boolean,
    errorMessage: String?,
    onConfirm: (String, Long, SubscriptionBillingCycle, String?, Boolean, Long, Long?, Long?, Long?) -> Unit,
    onDismiss: () -> Unit,
    accounts: List<Account>,
    allTagsByRoot: Map<Tag, List<Tag>>,
    initial: Subscription? = null,
    onDelete: (() -> Unit)? = null,
) {
    val tokens = YunayuTheme.tokens
    val stateKey = initial?.id ?: -1L
    var name by rememberSaveable(stateKey) { mutableStateOf(initial?.name.orEmpty()) }
    var amountText by rememberSaveable(stateKey) {
        mutableStateOf(initial?.let { centsToInitialBalanceText(it.amountCents) }.orEmpty())
    }
    var cycleName by rememberSaveable(stateKey) {
        mutableStateOf((initial?.billingCycle ?: SubscriptionBillingCycle.YEARLY).name)
    }
    val cycle = SubscriptionBillingCycle.valueOf(cycleName)
    var note by rememberSaveable(stateKey) { mutableStateOf(initial?.note.orEmpty()) }
    var isActive by rememberSaveable(stateKey) { mutableStateOf(initial?.isActive ?: true) }
    var billingStartAt by rememberSaveable(stateKey) {
        mutableStateOf(initial?.billingStartAt ?: initialBillingStartAt())
    }
    var lastPostedDueAt by rememberSaveable(stateKey) { mutableStateOf(initial?.lastPostedDueAt) }
    var tagId by rememberSaveable(stateKey) { mutableStateOf(initial?.tagId) }
    var defaultAccountId by rememberSaveable(stateKey) { mutableStateOf(initial?.defaultAccountId) }
    var showTagPicker by rememberSaveable(stateKey) { mutableStateOf(false) }
    var showStartDatePicker by rememberSaveable(stateKey) { mutableStateOf(false) }
    var showLastPostedDatePicker by rememberSaveable(stateKey) { mutableStateOf(false) }

    val amountCents = parseInitialBalanceToCents(amountText)
    val lastPostedBeforeStart = lastPostedDueAt != null && lastPostedDueAt!! < billingStartAt
    val confirmEnabled = name.isNotBlank() && amountCents != null && amountCents > 0 && !lastPostedBeforeStart
    val fieldColors = swissOutlinedTextFieldColors()

    SwissFormDialogShell(
        title = title,
        confirmLabel = confirmLabel,
        confirmEnabled = confirmEnabled,
        busy = busy,
        onConfirm = {
            if (amountCents != null && !lastPostedBeforeStart) {
                onConfirm(
                    name, amountCents, cycle, note, isActive, billingStartAt, lastPostedDueAt,
                    tagId, defaultAccountId,
                )
            }
        },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            enabled = !busy,
            label = { Text("名称") },
            singleLine = true,
            shape = tokens.shapes.sharp,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = filterBudgetInput(it) },
            enabled = !busy,
            label = { Text("单次扣费（元）") },
            singleLine = true,
            shape = tokens.shapes.sharp,
            colors = fieldColors,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "计费周期",
            style = tokens.typography.metaStrong,
            color = tokens.colors.inkSecondary,
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SubscriptionBillingCycle.entries.forEach { option ->
                FormPill(
                    label = option.displayLabel(),
                    selected = cycle == option,
                    enabled = !busy,
                    onClick = { cycleName = option.name },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            enabled = !busy,
            label = { Text("备注（可选）") },
            singleLine = true,
            shape = tokens.shapes.sharp,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "记账标签（可选）",
            style = tokens.typography.metaStrong,
            color = tokens.colors.inkSecondary,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (tagId != null) {
                FormPill(
                    label = resolveSubscriptionTagName(allTagsByRoot, tagId) ?: "已选标签",
                    selected = true,
                    enabled = !busy,
                    onClick = { tagId = null },
                )
            }
            FormPill(
                label = if (tagId == null) "选择标签 ›" else "更换 ›",
                selected = false,
                enabled = !busy,
                onClick = { showTagPicker = true },
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "未选时记一笔仍挂「学习 · 软件订阅」",
            style = tokens.typography.metaMono,
            color = tokens.colors.inkMuted,
        )
        if (accounts.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "默认账户（可选）",
                style = tokens.typography.metaStrong,
                color = tokens.colors.inkSecondary,
            )
            Spacer(Modifier.height(6.dp))
            AccountChipsRow(
                accounts = accounts,
                selectedAccountId = defaultAccountId,
                onSelect = { if (!busy) defaultAccountId = it },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "未选时记一笔使用页面上当场选择的账户",
                style = tokens.typography.metaMono,
                color = tokens.colors.inkMuted,
            )
        }
        Spacer(Modifier.height(10.dp))
        DatePickerFieldCard(
            label = "起始日",
            valueText = formatDate(billingStartAt),
            placeholder = "点击选择起始日",
            isError = false,
            enabled = !busy,
            onClick = { showStartDatePicker = true },
        )
        Spacer(Modifier.height(8.dp))
        DatePickerFieldCard(
            label = "已记至（可选）",
            valueText = lastPostedDueAt?.let { formatDate(it) },
            placeholder = "未设置（点击选择）",
            isError = lastPostedBeforeStart,
            enabled = !busy,
            onClick = { showLastPostedDatePicker = true },
            onClear = if (lastPostedDueAt != null) {
                { lastPostedDueAt = null }
            } else {
                null
            },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (lastPostedBeforeStart) {
                "▲ 不能早于起始日"
            } else {
                "已在收支里记过的填这里，避免重复记一笔"
            },
            style = if (lastPostedBeforeStart) tokens.typography.metaStrong else tokens.typography.metaMono,
            color = if (lastPostedBeforeStart) tokens.colors.alertInk else tokens.colors.inkMuted,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("计入总览", style = tokens.typography.bodyStrong, color = tokens.colors.inkPrimary)
            Switch(
                checked = isActive,
                enabled = !busy,
                onCheckedChange = { isActive = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = tokens.colors.inkOnDark,
                    checkedTrackColor = tokens.colors.inkPrimary,
                    checkedBorderColor = tokens.colors.inkPrimary,
                    uncheckedThumbColor = tokens.colors.inkSecondary,
                    uncheckedTrackColor = tokens.colors.surfaceMuted,
                    uncheckedBorderColor = tokens.colors.cardBorder,
                ),
            )
        }
        if (amountCents != null && amountCents > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "月均摊约 ¥${formatCents(cycle.monthlyAmortizedCents(amountCents))}",
                style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                color = tokens.colors.inkPrimary,
            )
        }
        if (errorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "▲ $errorMessage",
                color = tokens.colors.alertInk,
                style = tokens.typography.metaStrong,
            )
        }
        if (initial != null && onDelete != null) {
            Spacer(Modifier.height(14.dp))
            SwissDialogDangerRow(
                label = "删除订阅",
                busy = busy,
                onClick = onDelete,
            )
        }
    }

    if (showTagPicker && !busy) {
        SwissTagPickerDialog(
            title = "选择标签",
            allTagsByRoot = allTagsByRoot,
            selectedIds = setOfNotNull(tagId),
            onToggleSelect = { selected ->
                tagId = selected
                showTagPicker = false
            },
            onDismiss = { showTagPicker = false },
        )
    }

    if (showStartDatePicker && !busy) {
        YunayuDateSheet(
            title = "选择起始日",
            initialDate = localDateOf(billingStartAt),
            allowClear = false,
            onConfirm = { date ->
                billingStartAt = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                showStartDatePicker = false
            },
            onDismiss = { showStartDatePicker = false },
        )
    }

    if (showLastPostedDatePicker && !busy) {
        YunayuDateSheet(
            title = "选择已记至日期",
            initialDate = lastPostedDueAt?.let(::localDateOf) ?: LocalDate.now(),
            allowClear = true,
            onConfirm = { date ->
                lastPostedDueAt = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                showLastPostedDatePicker = false
            },
            onClear = {
                lastPostedDueAt = null
                showLastPostedDatePicker = false
            },
            onDismiss = { showLastPostedDatePicker = false },
        )
    }
}

@Composable
private fun DatePickerFieldCard(
    label: String,
    valueText: String?,
    placeholder: String,
    isError: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = tokens.shapes.sharp,
        color = if (enabled) tokens.colors.paperPure else tokens.colors.surfaceMuted,
        border = BorderStroke(
            width = tokens.dimens.borderCard,
            color = if (isError) tokens.colors.alertInk else tokens.colors.cardBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.DateRange,
                contentDescription = null,
                tint = if (isError) tokens.colors.alertInk else tokens.colors.inkSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = tokens.typography.metaMono,
                    color = if (isError) tokens.colors.alertInk else tokens.colors.inkMuted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = valueText ?: placeholder,
                    style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                    color = if (valueText != null) tokens.colors.inkPrimary else tokens.colors.inkMuted,
                )
            }
            if (onClear != null) {
                IconButton(
                    onClick = onClear,
                    enabled = enabled,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "清除日期",
                        tint = tokens.colors.inkSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Text(
                    text = "›",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkSecondary,
                )
            }
        }
    }
}

@Composable
private fun FormPill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = tokens.shapes.sharp,
        color = when {
            !enabled -> tokens.colors.surfaceMuted
            selected -> tokens.colors.inkPrimary
            else -> tokens.colors.paperPure
        },
        border = BorderStroke(
            width = if (selected && enabled) tokens.dimens.borderStructural else tokens.dimens.borderCard,
            color = if (selected && enabled) tokens.colors.inkPrimary else tokens.colors.cardBorder,
        ),
        modifier = Modifier.heightIn(min = 36.dp),
    ) {
        Text(
            text = label,
            style = tokens.typography.metaStrong.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = when {
                !enabled -> tokens.colors.inkMuted
                selected -> tokens.colors.inkOnDark
                else -> tokens.colors.inkPrimary
            },
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

private fun resolveSubscriptionTagName(allTagsByRoot: Map<Tag, List<Tag>>, tagId: Long?): String? {
    if (tagId == null) return null
    allTagsByRoot.forEach { (root, children) ->
        if (root.id == tagId) return root.name
        children.firstOrNull { it.id == tagId }?.let { child ->
            return TagTreeLoader.displayName(child, mapOf(root.id to root.name))
        }
    }
    return null
}
