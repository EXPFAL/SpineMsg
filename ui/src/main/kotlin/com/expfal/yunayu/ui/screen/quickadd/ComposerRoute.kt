package com.expfal.yunayu.ui.screen.quickadd

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.ui.component.BubbleKind
import com.expfal.yunayu.ui.component.DateTimePickerFlow
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissTagPickerDialog
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetViewModel
import com.expfal.yunayu.ui.screen.home.currentIsoWeekCode
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.formatCents
import com.expfal.yunayu.ui.util.localDateOf
import com.expfal.yunayu.ui.util.resolvedAmountCents
import com.expfal.yunayu.ui.util.tagDisplayName
import com.expfal.yunayu.ui.util.vibrateSuccess

/** 真实 ViewModel 绑定的「记」路由（无算式、无模板，左下自定义时间键）。 */
@Composable
internal fun ComposerRoute(
    budgetViewModel: MonthlyBudgetViewModel,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavSelect: (SwissNavDestination) -> Unit,
    onSaved: (feedbackMessage: String?) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: QuickAddViewModel = viewModel(),
    embeddedInSpine: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val budgetState by budgetViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var showTagPicker by remember { mutableStateOf(false) }
    var showDateTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.resetForOpen()
    }

    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                is QuickAddEvent.Saved -> {
                    context.vibrateSuccess()
                    val msg = event.weekRemainingCents?.let { rem ->
                        "已记下 · 本周还可花 ¥${formatCents(rem)}"
                    }
                    onSaved(msg)
                }
                QuickAddEvent.SaveFailed -> onShowMessage("刚才没记上，再试一次")
            }
        }
    }

    // 进入转账模式时自动预选两个不同账户
    LaunchedEffect(uiState.transferMode, uiState.accounts) {
        if (uiState.transferMode && uiState.accounts.isNotEmpty()) {
            if (uiState.fromAccountId == null) {
                viewModel.onSelectFromAccount(uiState.accounts.first().id)
            }
            if (uiState.toAccountId == null && uiState.accounts.size >= 2) {
                val fallbackTo = uiState.accounts.firstOrNull { it.id != uiState.fromAccountId }
                if (fallbackTo != null) viewModel.onSelectToAccount(fallbackTo.id)
            }
        }
    }

    val kind = when {
        uiState.transferMode -> BubbleKind.TRANSFER
        uiState.transactionType == TransactionType.INCOME -> BubbleKind.INCOME
        else -> BubbleKind.EXPENSE
    }
    val topTags = uiState.suggestedTags.take(4)
    val categories = topTags.map { tagDisplayName(it, uiState.rootNameById) } + "更多 ›"
    val selectedTag = uiState.suggestedTags.firstOrNull { it.id == uiState.selectedTagId }
        ?: uiState.allTagsByRoot.values.flatten().firstOrNull { it.id == uiState.selectedTagId }
    val selectedCategoryLabel = selectedTag?.let { tagDisplayName(it, uiState.rootNameById) }
        ?: categories.firstOrNull()
        ?: "未分类"

    val fromAccountName = if (uiState.transferMode) {
        uiState.accounts.firstOrNull { it.id == uiState.fromAccountId }?.name ?: "转出"
    } else {
        uiState.accounts.firstOrNull { it.id == uiState.selectedAccountId }?.name ?: "未指定"
    }
    val toAccountName = uiState.accounts.firstOrNull { it.id == uiState.toAccountId }?.name ?: "转入"

    val resolvedCents = resolvedAmountCents(uiState.amountText) ?: 0L
    val currentWeekRemaining = budgetState.snapshot?.weeklyRemainingCents ?: 0L
    val afterWeekRemaining = when (kind) {
        BubbleKind.EXPENSE -> (currentWeekRemaining - resolvedCents).coerceAtLeast(0L)
        BubbleKind.INCOME -> currentWeekRemaining + resolvedCents
        BubbleKind.TRANSFER -> currentWeekRemaining
    }

    val timeLabel = uiState.occurredAt?.let { millis ->
        val d = localDateOf(millis)
        "${d.monthValue.toString().padStart(2, '0')}.${d.dayOfMonth.toString().padStart(2, '0')}"
    } ?: "此刻"

    val canSave = !uiState.saving &&
        resolvedAmountCents(uiState.amountText) != null &&
        (!uiState.transferMode || (uiState.fromAccountId != null && uiState.toAccountId != null))

    val composerState = QuickComposerUiState(
        weekCode = currentIsoWeekCode(),
        kind = kind,
        accountLabel = fromAccountName,
        amountText = uiState.amountText.ifEmpty { "0" },
        selectedCategory = selectedCategoryLabel,
        categories = categories,
        note = if (uiState.transferMode) uiState.transferNote else uiState.manualNote,
        remainingAfterText = "¥${formatCents(afterWeekRemaining)}",
        timeLabel = timeLabel,
        isCustomTime = uiState.occurredAt != null,
        transferToAccountLabel = toAccountName,
        showBackToStream = false,
    )

    QuickComposerContent(
        state = composerState,
        onNavSelect = onNavSelect,
        onKindSelect = { target ->
            when (target) {
                BubbleKind.EXPENSE -> viewModel.setType(TransactionType.EXPENSE)
                BubbleKind.INCOME -> viewModel.setType(TransactionType.INCOME)
                BubbleKind.TRANSFER -> viewModel.setTransferMode()
            }
        },
        onAccountClick = {},
        onTransferToAccountClick = {},
        onSwapTransferAccounts = {
            val f = uiState.fromAccountId
            val t = uiState.toAccountId
            if (f != null && t != null) {
                viewModel.onSelectFromAccount(t)
                viewModel.onSelectToAccount(f)
            }
        },
        onBackToStream = { onNavSelect(SwissNavDestination.STREAM) },
        onCategorySelect = { label ->
            if (label.startsWith("更多")) {
                viewModel.loadAllTags()
                showTagPicker = true
            } else {
                val match = topTags.firstOrNull { tagDisplayName(it, uiState.rootNameById) == label }
                viewModel.onSelectTag(if (match?.id == uiState.selectedTagId) null else match?.id)
            }
        },
        onNoteChange = { text ->
            if (uiState.transferMode) viewModel.onTransferNoteChange(text) else viewModel.onManualNoteChange(text)
        },
        onDigit = { ch -> ch.firstOrNull()?.let(viewModel::onDigit) },
        onDelete = viewModel::onDelete,
        onClear = viewModel::onClear,
        onTimeClick = { showDateTimePicker = true },
        onSave = viewModel::onSave,
        saveEnabled = canSave,
        saving = uiState.saving,
        transferError = uiState.transferError,
        onDismissIme = {
            keyboardController?.hide()
            focusManager.clearFocus()
        },
        isDarkTheme = isDarkTheme,
        onToggleTheme = onToggleTheme,
        accounts = uiState.accounts,
        selectedAccountId = uiState.selectedAccountId,
        transferFromAccountId = uiState.fromAccountId,
        transferToAccountId = uiState.toAccountId,
        onSelectAccount = viewModel::onSelectAccount,
        onSelectTransferFrom = viewModel::onSelectFromAccount,
        onSelectTransferTo = viewModel::onSelectToAccount,
        embeddedInSpine = embeddedInSpine,
    )

    val tokens = YunayuTheme.tokens

    if (uiState.confirmRequested) {
        val cents = resolvedAmountCents(uiState.amountText) ?: 0L
        AlertDialog(
            onDismissRequest = viewModel::onDismissConfirm,
            containerColor = tokens.colors.paperPure,
            shape = tokens.shapes.sharp,
            title = { Text("确认这笔大额记录", style = tokens.typography.tileTitle, color = tokens.colors.inkPrimary) },
            text = {
                Text(
                    text = "金额 ¥${formatCents(cents)}，确认要记下来吗？",
                    style = tokens.typography.body,
                    color = tokens.colors.inkSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::onConfirmNecessary) {
                    Text("确认记下", style = tokens.typography.bodyStrong, color = tokens.colors.inkPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDismissConfirm) {
                    Text("再想想", style = tokens.typography.body, color = tokens.colors.inkSecondary)
                }
            },
        )
    }

    if (showTagPicker) {
        SwissTagPickerDialog(
            title = "选择分类",
            allTagsByRoot = uiState.allTagsByRoot,
            selectedIds = setOfNotNull(uiState.selectedTagId),
            onToggleSelect = { id ->
                viewModel.onSelectTag(id)
                showTagPicker = false
            },
            onDismiss = { showTagPicker = false },
        )
    }

    if (showDateTimePicker) {
        DateTimePickerFlow(
            initialMillis = uiState.occurredAt ?: System.currentTimeMillis(),
            onConfirm = { millis ->
                viewModel.onOccurredAtChange(millis)
                showDateTimePicker = false
            },
            onDismiss = { showDateTimePicker = false },
        )
    }
}
