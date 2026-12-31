package com.expfal.yunayu.ui.screen.transactionmanage

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.ui.component.BubbleKind
import com.expfal.yunayu.ui.component.DateTimePickerFlow
import com.expfal.yunayu.ui.component.SwissAccountPopoverMenu
import com.expfal.yunayu.ui.component.SwissTagPickerDialog
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.resolvedAmountCents
import com.expfal.yunayu.ui.util.vibrateSuccess

/**
 * 「交易编辑」全屏页面：与「记」页完全统一的瑞士白黑 + 荧光黄 Plan B 静态编辑体验。
 */
@Composable
fun EditTransactionScreen(
    transactionId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: EditTransactionViewModel = viewModel(),
) {
    val tokens = YunayuTheme.tokens
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var showTagPicker by remember { mutableStateOf(false) }
    var showAccountPicker by remember { mutableStateOf(false) }
    var showDateTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(transactionId) {
        viewModel.open(transactionId)
    }

    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                EditTransactionEvent.Saved -> {
                    context.vibrateSuccess()
                    onSaved()
                }
                EditTransactionEvent.SaveFailed -> Unit
            }
        }
    }

    BackHandler {
        if (!uiState.saving) onBack()
    }

    val accountName = uiState.accounts.firstOrNull { it.id == uiState.selectedAccountId }?.name ?: "未指定"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.colors.canvasStone),
    ) {
        EditSwissTopBar(
            onBack = onBack,
            backEnabled = !uiState.saving,
            titleContent = {
                EditTypeToggle(
                    transactionType = uiState.transactionType,
                    onTypeChange = viewModel::setType,
                )
            },
            trailingContent = if (!uiState.loading && !uiState.loadFailed && uiState.accounts.isNotEmpty()) {
                {
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(tokens.shapes.sharp)
                                .background(tokens.colors.canvasStone)
                                .clickable(enabled = !uiState.saving) { showAccountPicker = true }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "$accountName ▾",
                                style = tokens.typography.metaStrong.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.colors.inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        SwissAccountPopoverMenu(
                            expanded = showAccountPicker,
                            onDismissRequest = { showAccountPicker = false },
                            accounts = uiState.accounts,
                            selectedAccountId = uiState.selectedAccountId,
                            allowUnspecified = true,
                            onSelect = { accountId ->
                                viewModel.onSelectAccount(accountId)
                                showAccountPicker = false
                            },
                        )
                    }
                }
            } else {
                null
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
                val kind = if (uiState.transactionType == TransactionType.INCOME) {
                    BubbleKind.INCOME
                } else {
                    BubbleKind.EXPENSE
                }
                val previewTitle = uiState.note.trim().ifEmpty {
                    uiState.selectedTagName ?: "未分类"
                }
                val saveEnabled = !uiState.saving && resolvedAmountCents(uiState.amountText) != null
                EditEntrySwissLayout(
                    kind = kind,
                    previewTitle = previewTitle,
                    amountText = uiState.amountText,
                    occurredAt = uiState.occurredAt,
                    note = uiState.note,
                    notePlaceholder = "写一句备注（可选，如：食堂黄焖鸡）",
                    onNoteChange = viewModel::onNoteChange,
                    onDismissIme = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    },
                    saving = uiState.saving,
                    saveEnabled = saveEnabled,
                    errorMessage = if (uiState.saveFailed) "刚才没保存上，再试一次" else null,
                    onDigit = viewModel::onDigit,
                    onDelete = viewModel::onDelete,
                    onClear = viewModel::onClear,
                    onOpenDateTimePicker = { showDateTimePicker = true },
                    onSave = viewModel::onSave,
                ) {
                    EditTagChipsRow(
                        selectedTagId = uiState.selectedTagId,
                        selectedTagName = uiState.selectedTagName,
                        onSelectTag = viewModel::onSelectTag,
                        onOpenTagPicker = { showTagPicker = true },
                    )
                }
            }
        }
    }

    if (showTagPicker) {
        SwissTagPickerDialog(
            title = "选择分类",
            allTagsByRoot = uiState.allTagsByRoot,
            selectedIds = setOfNotNull(uiState.selectedTagId),
            onToggleSelect = { tagId ->
                viewModel.onSelectTag(tagId)
                showTagPicker = false
            },
            onDismiss = { showTagPicker = false },
        )
    }

    if (showDateTimePicker) {
        DateTimePickerFlow(
            initialMillis = uiState.occurredAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
            onConfirm = { millis ->
                viewModel.onOccurredAtChange(millis)
                showDateTimePicker = false
            },
            onDismiss = { showDateTimePicker = false },
        )
    }
}
