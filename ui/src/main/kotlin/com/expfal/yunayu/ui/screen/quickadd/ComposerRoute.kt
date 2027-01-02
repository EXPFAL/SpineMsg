package com.expfal.yunayu.ui.screen.quickadd

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.ui.component.BubbleKind
import com.expfal.yunayu.ui.component.DateTimePickerFlow
import com.expfal.yunayu.ui.component.SWISS_FEEDBACK_AUTO_DISMISS_MS
import com.expfal.yunayu.ui.component.SwissFormDialogShell
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissTagPickerDialog
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetViewModel
import com.expfal.yunayu.ui.screen.home.currentIsoWeekCode
import com.expfal.yunayu.ui.screen.stream.ComposerPrefillRequest
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.SwissHapticTier
import com.expfal.yunayu.ui.util.formatCents
import com.expfal.yunayu.ui.util.localDateOf
import com.expfal.yunayu.ui.util.performSwissHaptic
import com.expfal.yunayu.ui.util.resolvedAmountCents
import com.expfal.yunayu.ui.util.tagDisplayName
import kotlinx.coroutines.delay

/** 真实 ViewModel 绑定的「记」路由（5 列内联算式键盘 + 模板速记条 + 瑞士弹窗）。 */
@Composable
internal fun ComposerRoute(
    budgetViewModel: MonthlyBudgetViewModel,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavSelect: (SwissNavDestination) -> Unit,
    onSaved: (feedbackMessage: String?) -> Unit,
    onShowMessage: (String) -> Unit,
    prefillRequest: ComposerPrefillRequest? = null,
    onPrefillConsumed: () -> Unit = {},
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
    var appliedTemplateId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showSaveTemplateDialog by rememberSaveable { mutableStateOf(false) }
    var saveTemplateName by rememberSaveable { mutableStateOf("") }
    var pendingDeleteTemplateId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingDeleteTemplateName by rememberSaveable { mutableStateOf("") }
    var pendingDeleteSeen by remember { mutableStateOf(false) }
    var deletingTemplateId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingTemplateName by rememberSaveable { mutableStateOf("") }
    var feedbackSeq by remember { mutableStateOf(0) }
    var feedback by remember { mutableStateOf<QuickComposerFeedback?>(null) }

    LaunchedEffect(Unit) {
        appliedTemplateId = null
        val req = prefillRequest
        viewModel.resetForOpen(req)
        if (req != null) onPrefillConsumed()
    }

    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                is QuickAddEvent.Saved -> {
                    appliedTemplateId = null
                    context.performSwissHaptic(SwissHapticTier.SAVE_CONFIRM)
                    val msg = event.weekRemainingCents?.let { rem ->
                        "已记下 · 本周还可花 ¥${formatCents(rem)}"
                    }
                    onSaved(msg)
                }
                QuickAddEvent.SaveFailed -> onShowMessage("刚才没记上，再试一次")
                is QuickAddEvent.TemplateSaved -> {
                    showSaveTemplateDialog = false
                    feedbackSeq += 1
                    feedback = QuickComposerFeedback(
                        text = "已存为模板「${event.name}」",
                        isError = false,
                        seq = feedbackSeq,
                    )
                }
                QuickAddEvent.TemplateSaveFailed -> {
                    feedbackSeq += 1
                    feedback = QuickComposerFeedback(
                        text = "模板没存上，请重试",
                        isError = true,
                        seq = feedbackSeq,
                    )
                }
                QuickAddEvent.TemplateDeleted -> {
                    val deletedId = deletingTemplateId ?: pendingDeleteTemplateId
                    val deletedName = if (deletingTemplateId != null) {
                        deletingTemplateName
                    } else {
                        pendingDeleteTemplateName
                    }
                    deletingTemplateId = null
                    deletingTemplateName = ""
                    pendingDeleteTemplateId = null
                    pendingDeleteTemplateName = ""
                    pendingDeleteSeen = false
                    if (deletedId != null && appliedTemplateId == deletedId) {
                        appliedTemplateId = null
                    }
                    feedbackSeq += 1
                    feedback = QuickComposerFeedback(
                        text = if (deletedName.isNotEmpty()) "已删除模板「$deletedName」" else "已删除模板",
                        isError = false,
                        seq = feedbackSeq,
                    )
                }
                QuickAddEvent.TemplateDeleteFailed -> {
                    deletingTemplateId = null
                    deletingTemplateName = ""
                    pendingDeleteTemplateId = null
                    pendingDeleteTemplateName = ""
                    pendingDeleteSeen = false
                    feedbackSeq += 1
                    feedback = QuickComposerFeedback(
                        text = "模板没删掉，请重试",
                        isError = true,
                        seq = feedbackSeq,
                    )
                }
                is QuickAddEvent.TemplateApplied -> {
                    appliedTemplateId = event.id
                    context.performSwissHaptic(SwissHapticTier.DETENT)
                }
                else -> Unit
            }
        }
    }

    LaunchedEffect(feedback?.seq) {
        val current = feedback ?: return@LaunchedEffect
        if (!current.isError) {
            delay(SWISS_FEEDBACK_AUTO_DISMISS_MS)
            if (feedback?.seq == current.seq) {
                feedback = null
            }
        }
    }

    // 进程重建后待删模板已不存在时自动关闭弹窗
    val pendingDeleteTemplate = pendingDeleteTemplateId?.let { id ->
        uiState.templates.firstOrNull { it.id == id }
    }
    LaunchedEffect(pendingDeleteTemplateId, uiState.templates, uiState.templateBusy) {
        if (uiState.templateBusy) return@LaunchedEffect
        val id = pendingDeleteTemplateId
        if (id == null) {
            pendingDeleteSeen = false
        } else if (pendingDeleteTemplate != null) {
            pendingDeleteSeen = true
        } else if (pendingDeleteSeen || uiState.templates.isNotEmpty()) {
            pendingDeleteTemplateId = null
            pendingDeleteTemplateName = ""
            pendingDeleteSeen = false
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
    val selectedTag = uiState.selectedTagId?.let { id ->
        uiState.suggestedTags.firstOrNull { it.id == id }
            ?: uiState.allTagsByRoot.keys.firstOrNull { it.id == id }
            ?: uiState.allTagsByRoot.values.flatten().firstOrNull { it.id == id }
    }
    val selectedCategoryLabel = selectedTag?.let { tagDisplayName(it, uiState.rootNameById) }
        ?: "未分类"

    val selectedAccount = uiState.accounts.firstOrNull { it.id == uiState.selectedAccountId }
    val fromAccountName = if (uiState.transferMode) {
        uiState.accounts.firstOrNull { it.id == uiState.fromAccountId }?.name ?: "转出"
    } else {
        selectedAccount?.name ?: "未指定"
    }
    val toAccountName = uiState.accounts.firstOrNull { it.id == uiState.toAccountId }?.name ?: "转入"

    val expressionUi = remember(uiState.amountText) { deriveComposerExpressionUi(uiState.amountText) }
    val isPlainAmount = expressionUi.phase == ComposerExpressionPhase.PLAIN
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

    val validAmountCents = resolvedAmountCents(uiState.amountText)
    LaunchedEffect(showSaveTemplateDialog, uiState.templateBusy, validAmountCents) {
        if (showSaveTemplateDialog && !uiState.templateBusy && validAmountCents == null) {
            showSaveTemplateDialog = false
        }
    }
    val canSave = !uiState.saving &&
        isPlainAmount &&
        validAmountCents != null &&
        (!uiState.transferMode || (uiState.fromAccountId != null && uiState.toAccountId != null))
    val canSaveTemplate = !uiState.saving &&
        !uiState.transferMode &&
        !uiState.templateBusy &&
        isPlainAmount &&
        validAmountCents != null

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
            appliedTemplateId = null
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
                appliedTemplateId = null
                val match = topTags.firstOrNull { tagDisplayName(it, uiState.rootNameById) == label }
                viewModel.onSelectTag(if (match?.id == uiState.selectedTagId) null else match?.id)
            }
        },
        onNoteChange = { text ->
            appliedTemplateId = null
            if (uiState.transferMode) viewModel.onTransferNoteChange(text) else viewModel.onManualNoteChange(text)
        },
        onDigit = { ch ->
            appliedTemplateId = null
            ch.firstOrNull()?.let(viewModel::onDigit)
        },
        onDelete = {
            appliedTemplateId = null
            viewModel.onDelete()
        },
        onClear = {
            appliedTemplateId = null
            viewModel.onClear()
        },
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
        onSelectAccount = { id ->
            appliedTemplateId = null
            viewModel.onSelectAccount(id)
        },
        onSelectTransferFrom = viewModel::onSelectFromAccount,
        onSelectTransferTo = viewModel::onSelectToAccount,
        embeddedInSpine = embeddedInSpine,
        onOperator = { op ->
            appliedTemplateId = null
            viewModel.onOperator(op)
        },
        onEvaluate = {
            appliedTemplateId = null
            viewModel.onEvaluate()
        },
        expressionEnabled = true,
        templates = uiState.templates,
        appliedTemplateId = appliedTemplateId,
        templatesVisible = !uiState.transferMode,
        canSaveTemplate = canSaveTemplate,
        onApplyTemplate = { template ->
            if (!uiState.confirmRequested) {
                viewModel.applyTemplate(template)
            }
        },
        onDeleteTemplateRequest = { template ->
            if (!uiState.confirmRequested) {
                context.performSwissHaptic(SwissHapticTier.DETENT)
                pendingDeleteTemplateId = template.id
                pendingDeleteTemplateName = template.name
            }
        },
        onSaveTemplateClick = {
            if (!uiState.confirmRequested && canSaveTemplate) {
                context.performSwissHaptic(SwissHapticTier.KEY_TAP)
                saveTemplateName = uiState.manualNote.trim().ifEmpty {
                    selectedTag?.name ?: "常用"
                }.take(MAX_TEMPLATE_NAME_LENGTH)
                showSaveTemplateDialog = true
            }
        },
        feedback = feedback,
        onDismissFeedback = { feedback = null },
    )

    val tokens = YunayuTheme.tokens

    when {
        uiState.confirmRequested -> {
            val cents = resolvedAmountCents(uiState.amountText) ?: 0L
            SwissFormDialogShell(
                title = "确认这笔大额记录",
                confirmLabel = "确认记下",
                confirmEnabled = !uiState.saving,
                busy = uiState.saving,
                onConfirm = viewModel::onConfirmNecessary,
                onDismiss = viewModel::onDismissConfirm,
                cancelLabel = "再想想",
            ) {
                Text(
                    text = "金额 ¥${formatCents(cents)}，确认要记下来吗？",
                    style = tokens.typography.body.copy(fontFeatureSettings = "tnum"),
                    color = tokens.colors.inkSecondary,
                )
            }
        }
        pendingDeleteTemplate != null -> {
            DeleteTemplateDialog(
                templateName = pendingDeleteTemplate.name,
                busy = uiState.templateBusy,
                onConfirm = {
                    deletingTemplateId = pendingDeleteTemplate.id
                    deletingTemplateName = pendingDeleteTemplate.name
                    context.performSwissHaptic(SwissHapticTier.WARNING)
                    viewModel.deleteTemplate(pendingDeleteTemplate.id)
                },
                onDismiss = {
                    pendingDeleteTemplateId = null
                    pendingDeleteTemplateName = ""
                    pendingDeleteSeen = false
                },
            )
        }
        showSaveTemplateDialog && (uiState.templateBusy || validAmountCents != null) -> {
            val summaryText = buildList {
                add(if (uiState.transactionType == TransactionType.INCOME) "收入" else "支出")
                validAmountCents?.let { add("¥${formatCents(it)}") }
                selectedTag?.let { add(tagDisplayName(it, uiState.rootNameById)) }
                selectedAccount?.let { add(it.name) }
            }.joinToString(" · ")
            SaveTemplateDialog(
                name = saveTemplateName,
                onNameChange = { saveTemplateName = it },
                summaryText = summaryText,
                busy = uiState.templateBusy,
                onConfirm = { viewModel.saveCurrentAsTemplate(saveTemplateName) },
                onDismiss = { showSaveTemplateDialog = false },
            )
        }
    }

    if (showTagPicker) {
        SwissTagPickerDialog(
            title = "选择分类",
            allTagsByRoot = uiState.allTagsByRoot,
            selectedIds = setOfNotNull(uiState.selectedTagId),
            onToggleSelect = { id ->
                appliedTemplateId = null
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
