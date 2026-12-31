package com.expfal.yunayu.ui.screen.transactionmanage

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.ui.component.BubbleKind
import com.expfal.yunayu.ui.component.DateTimePickerFlow
import com.expfal.yunayu.ui.component.SwissAccountPopoverMenu
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.resolvedAmountCents
import com.expfal.yunayu.ui.util.vibrateSuccess

/** 「转账编辑」全屏：与「记」转账模式完全统一的瑞士白黑 + 荧光黄 Plan B 静态编辑体验。 */
@Composable
fun EditTransferScreen(
    transferId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: EditTransferViewModel = viewModel(),
) {
    val tokens = YunayuTheme.tokens
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var showDateTimePicker by remember { mutableStateOf(false) }
    var accountPickerMode by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(transferId) {
        viewModel.open(transferId)
    }

    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                EditTransferEvent.Saved -> {
                    context.vibrateSuccess()
                    onSaved()
                }
                EditTransferEvent.SaveFailed -> Unit
            }
        }
    }

    BackHandler {
        if (!uiState.saving) onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.colors.canvasStone),
    ) {
        EditSwissTopBar(
            onBack = onBack,
            backEnabled = !uiState.saving,
            titleContent = {
                Text(
                    text = "编辑转账",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                )
            },
        )

        when {
            uiState.loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("加载中…", style = tokens.typography.metaMono, color = tokens.colors.inkMuted)
                }
            }
            uiState.loadFailed -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("加载失败，请重试", style = tokens.typography.body, color = tokens.colors.alertInk)
                }
            }
            else -> {
                val fromName = uiState.accounts.firstOrNull { it.id == uiState.fromAccountId }?.name ?: "转出"
                val toName = uiState.accounts.firstOrNull { it.id == uiState.toAccountId }?.name ?: "转入"
                val saveEnabled = !uiState.saving &&
                    resolvedAmountCents(uiState.amountText) != null &&
                    uiState.fromAccountId != null &&
                    uiState.toAccountId != null
                val errorMessage = uiState.validationError
                    ?: if (uiState.saveFailed) "刚才没保存上，再试一次" else null

                EditEntrySwissLayout(
                    kind = BubbleKind.TRANSFER,
                    previewTitle = "$fromName → $toName",
                    amountText = uiState.amountText,
                    occurredAt = uiState.occurredAt,
                    note = uiState.note,
                    notePlaceholder = "写一句备注（可选，如：还款、提现）",
                    onNoteChange = viewModel::onNoteChange,
                    onDismissIme = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    },
                    saving = uiState.saving,
                    saveEnabled = saveEnabled,
                    errorMessage = errorMessage,
                    onDigit = viewModel::onDigit,
                    onDelete = viewModel::onDelete,
                    onClear = viewModel::onClear,
                    onOpenDateTimePicker = { showDateTimePicker = true },
                    onSave = viewModel::onSave,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditTransferAccountChip(
                                roleLabel = "转出",
                                accountLabel = fromName,
                                onClick = { accountPickerMode = "FROM" },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            SwissAccountPopoverMenu(
                                expanded = accountPickerMode == "FROM",
                                onDismissRequest = { accountPickerMode = null },
                                accounts = uiState.accounts,
                                selectedAccountId = uiState.fromAccountId,
                                onSelect = { accountId ->
                                    if (accountId != null) viewModel.onSelectFrom(accountId)
                                    accountPickerMode = null
                                },
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(tokens.shapes.sharp)
                                .background(tokens.colors.canvasStone)
                                .clickable(enabled = !uiState.saving) {
                                    val f = uiState.fromAccountId
                                    val t = uiState.toAccountId
                                    if (f != null && t != null) {
                                        viewModel.onSelectFrom(t)
                                        viewModel.onSelectTo(f)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "⇄",
                                style = tokens.typography.bodyStrong,
                                color = tokens.colors.inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditTransferAccountChip(
                                roleLabel = "转入",
                                accountLabel = toName,
                                onClick = { accountPickerMode = "TO" },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            SwissAccountPopoverMenu(
                                expanded = accountPickerMode == "TO",
                                onDismissRequest = { accountPickerMode = null },
                                accounts = uiState.accounts,
                                selectedAccountId = uiState.toAccountId,
                                onSelect = { accountId ->
                                    if (accountId != null) viewModel.onSelectTo(accountId)
                                    accountPickerMode = null
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDateTimePicker) {
        DateTimePickerFlow(
            initialMillis = uiState.occurredAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
            onConfirm = {
                viewModel.onOccurredAtChange(it)
                showDateTimePicker = false
            },
            onDismiss = { showDateTimePicker = false },
        )
    }
}

@Composable
private fun EditTransferAccountChip(
    roleLabel: String,
    accountLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    Row(
        modifier = modifier
            .clip(tokens.shapes.sharp)
            .background(tokens.colors.surfaceMuted)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = roleLabel,
            style = tokens.typography.metaMono,
            color = tokens.colors.inkMuted,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = "$accountLabel ▾",
            style = tokens.typography.metaStrong,
            color = tokens.colors.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
