package com.expfal.yunayu.ui.screen.quickadd

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.Account
import com.expfal.yunayu.domain.model.QuickAddTemplate
import com.expfal.yunayu.ui.component.BubbleKind
import com.expfal.yunayu.ui.component.LivePreviewBubble
import com.expfal.yunayu.ui.component.SwissAccountPopoverMenu
import com.expfal.yunayu.ui.component.SwissFeedbackMessage
import com.expfal.yunayu.ui.component.SwissFeedbackStrip
import com.expfal.yunayu.ui.component.SwissKeypad
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissSpineScaffold
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding
import com.expfal.yunayu.ui.util.SwissHapticTier
import com.expfal.yunayu.ui.util.performSwissHaptic

/** 切片 2B：「记」顶部反馈条状态快照。 */
data class QuickComposerFeedback(
    val text: String,
    val isError: Boolean = false,
    val seq: Int = 0,
)

/** 切片 2B：「记」无状态 UI 快照。 */
data class QuickComposerUiState(
    val weekCode: String,
    val kind: BubbleKind,
    val accountLabel: String,
    val amountText: String,
    val selectedCategory: String,
    val categories: List<String>,
    val note: String,
    val remainingAfterText: String,
    val timeLabel: String = "此刻",
    val isCustomTime: Boolean = false,
    val transferToAccountLabel: String = "银行卡",
    val showBackToStream: Boolean = false,
)

/**
 * 切片 2B：实时气泡预览 × 浅色建筑网格键盘（Plan B 零抬升零抽搐）。
 *
 * 备注输入框紧贴实时预览气泡正下方（天然高于软键盘），软键盘弹出时仅覆盖下方数字键盘，
 * 不触发任何 `imePadding` 抬升或键盘显隐重排，彻底消除气泡抽搐。
 */
@Composable
fun QuickComposerContent(
    state: QuickComposerUiState,
    onNavSelect: (SwissNavDestination) -> Unit,
    onKindSelect: (BubbleKind) -> Unit,
    onAccountClick: () -> Unit,
    onBackToStream: () -> Unit,
    onCategorySelect: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    onTimeClick: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    onTransferToAccountClick: () -> Unit = {},
    onSwapTransferAccounts: () -> Unit = {},
    saveEnabled: Boolean = true,
    saving: Boolean = false,
    transferError: String? = null,
    onDismissIme: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    accounts: List<Account> = emptyList(),
    selectedAccountId: Long? = null,
    transferFromAccountId: Long? = null,
    transferToAccountId: Long? = null,
    onSelectAccount: ((Long?) -> Unit)? = null,
    onSelectTransferFrom: ((Long) -> Unit)? = null,
    onSelectTransferTo: ((Long) -> Unit)? = null,
    embeddedInSpine: Boolean = false,
    onOperator: (Char) -> Unit = {},
    onEvaluate: () -> Unit = {},
    expressionEnabled: Boolean = false,
    templates: List<QuickAddTemplate> = emptyList(),
    appliedTemplateId: Long? = null,
    templatesVisible: Boolean = false,
    canSaveTemplate: Boolean = false,
    onApplyTemplate: (QuickAddTemplate) -> Unit = {},
    onDeleteTemplateRequest: (QuickAddTemplate) -> Unit = {},
    onSaveTemplateClick: () -> Unit = {},
    feedback: QuickComposerFeedback? = null,
    onDismissFeedback: () -> Unit = {},
) {
    val tokens = YunayuTheme.tokens
    val context = LocalContext.current
    val isTransfer = state.kind == BubbleKind.TRANSFER
    val anchorStroke = tokens.dimens.borderAnchor
    val anchorColor = tokens.colors.inkPrimary
    var showNormalAccountMenu by remember { mutableStateOf(false) }
    var showFromAccountMenu by remember { mutableStateOf(false) }
    var showToAccountMenu by remember { mutableStateOf(false) }

    val expressionUi = remember(state.amountText, expressionEnabled) {
        if (expressionEnabled) deriveComposerExpressionUi(state.amountText) else null
    }
    val bubbleAmountText = expressionUi?.bubbleAmountText ?: state.amountText
    val isEvaluateMode = expressionUi != null && expressionUi.phase != ComposerExpressionPhase.PLAIN
    val evaluateEnabled = expressionUi?.phase == ComposerExpressionPhase.PENDING ||
        expressionUi?.phase == ComposerExpressionPhase.INVALID

    val previewTitle = when {
        isTransfer -> "${state.accountLabel} → ${state.transferToAccountLabel}"
        state.note.trim().isNotEmpty() -> state.note.trim()
        else -> state.selectedCategory
    }
    val previewSign = when (state.kind) {
        BubbleKind.EXPENSE -> "-¥"
        BubbleKind.INCOME -> "+¥"
        BubbleKind.TRANSFER -> "⇄ ¥"
    }
    val previewFooter = if (state.isCustomTime) "${state.timeLabel} · 预览" else "刚刚 · 预览"
    val previewAlignment = when (state.kind) {
        BubbleKind.EXPENSE -> Alignment.CenterStart
        BubbleKind.INCOME -> Alignment.CenterEnd
        BubbleKind.TRANSFER -> Alignment.Center
    }
    val impactLabel = if (isTransfer) "预算不受影响 · 仍余" else "发出后本周还可花"
    val notePlaceholder = if (isTransfer) {
        "写一句备注（可选，如：还款、提现）"
    } else {
        "写一句备注（可选，如：食堂黄焖鸡）"
    }

    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(tokens.colors.canvasStone)) {
            SwissFeedbackStrip(
                feedback = feedback?.let { SwissFeedbackMessage(it.text, it.isError, it.seq) },
                onDismiss = onDismissFeedback,
            )
            // 顶栏类型分段 + 非转账态单账户切换
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperHeader)
                    .padding(
                        start = 14.dp,
                        top = 8.dp,
                        end = 14.dp,
                        bottom = 8.dp,
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .background(tokens.colors.canvasStone, tokens.shapes.sharp)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    listOf(
                        BubbleKind.EXPENSE to "支出",
                        BubbleKind.INCOME to "收入",
                        BubbleKind.TRANSFER to "转账",
                    ).forEach { (kind, label) ->
                        val selected = state.kind == kind
                        Box(
                            modifier = Modifier
                                .clip(tokens.shapes.sharp)
                                .background(if (selected) tokens.colors.inkPrimary else Color.Transparent)
                                .clickable {
                                    if (state.kind != kind) {
                                        context.performSwissHaptic(SwissHapticTier.DETENT)
                                    }
                                    onKindSelect(kind)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = label,
                                style = tokens.typography.metaStrong.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) tokens.colors.inkOnDark else tokens.colors.inkSecondary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                if (!isTransfer) {
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(tokens.shapes.sharp)
                                .background(tokens.colors.canvasStone)
                                .clickable {
                                    if (onSelectAccount != null && accounts.isNotEmpty()) {
                                        showNormalAccountMenu = true
                                    } else {
                                        onAccountClick()
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "${state.accountLabel} ▾",
                                style = tokens.typography.metaStrong.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.colors.inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        if (onSelectAccount != null && accounts.isNotEmpty()) {
                            SwissAccountPopoverMenu(
                                expanded = showNormalAccountMenu,
                                onDismissRequest = { showNormalAccountMenu = false },
                                accounts = accounts,
                                selectedAccountId = selectedAccountId,
                                allowUnspecified = true,
                                onSelect = { id ->
                                    showNormalAccountMenu = false
                                    onSelectAccount(id)
                                },
                            )
                        }
                    }
                } else if (state.showBackToStream) {
                    Text(
                        text = "返回流",
                        style = tokens.typography.metaMono.copy(textDecoration = TextDecoration.Underline),
                        color = tokens.colors.inkSecondary,
                        modifier = Modifier.clickable(onClick = onBackToStream),
                    )
                }
            }
            HorizontalDivider(color = tokens.colors.dividerWarm)

            // 中部实时气泡预览舞台（Plan B：备注框紧随气泡下方，天然高于系统软键盘；紧凑屏可滚动兜底）
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val viewportHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    ) {
                        if (!isTransfer && state.showBackToStream) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                Text(
                                    text = "返回流",
                                    style = tokens.typography.metaMono.copy(textDecoration = TextDecoration.Underline),
                                    color = tokens.colors.inkSecondary,
                                    modifier = Modifier.clickable(onClick = onBackToStream),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = previewAlignment,
                        ) {
                            LivePreviewBubble(
                                kind = state.kind,
                                title = previewTitle,
                                amountSign = previewSign,
                                amountText = bubbleAmountText,
                                footerText = previewFooter,
                            )
                        }

                        if (expressionUi != null) {
                            val exprScrollState = rememberScrollState()
                            LaunchedEffect(expressionUi.lineText, exprScrollState.maxValue) {
                                if (expressionUi.lineText.isNotEmpty()) {
                                    exprScrollState.scrollTo(exprScrollState.maxValue)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 20.dp),
                                contentAlignment = previewAlignment,
                            ) {
                                if (expressionUi.lineText.isNotEmpty()) {
                                    Text(
                                        text = expressionUi.lineText,
                                        style = tokens.typography.metaMono,
                                        color = if (expressionUi.isError) {
                                            tokens.colors.alertInk
                                        } else {
                                            tokens.colors.inkSecondary
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.horizontalScroll(exprScrollState),
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        } else {
                            Spacer(Modifier.height(12.dp))
                        }

                        // 备注输入框置于上半区（呼出软键盘时仅覆盖下方键盘，不触发页面抬升与抽搐）
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = tokens.shapes.sharp,
                            color = tokens.colors.paperPure,
                            border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                if (state.note.isEmpty()) {
                                    Text(
                                        text = notePlaceholder,
                                        style = tokens.typography.body.copy(fontSize = tokens.typography.metaMono.fontSize),
                                        color = tokens.colors.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = state.note,
                                    onValueChange = onNoteChange,
                                    singleLine = true,
                                    textStyle = tokens.typography.body.copy(
                                        color = tokens.colors.inkPrimary,
                                        fontSize = tokens.typography.metaMono.fontSize,
                                    ),
                                    cursorBrush = SolidColor(tokens.colors.inkPrimary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { onDismissIme() }),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        // 扁平白底 + 4dp 墨黑左锚边（drawWithContent 确保不被 Surface 底色覆盖）
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawWithContent {
                                    drawContent()
                                    val px = anchorStroke.toPx()
                                    drawLine(
                                        color = anchorColor,
                                        start = Offset(px / 2f, 0f),
                                        end = Offset(px / 2f, size.height),
                                        strokeWidth = px,
                                    )
                                },
                            shape = tokens.shapes.sharp,
                            color = tokens.colors.paperPure,
                            border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 9.dp, end = 12.dp, bottom = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = impactLabel,
                                    style = tokens.typography.metaStrong.copy(fontWeight = FontWeight.SemiBold),
                                    color = tokens.colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = state.remainingAfterText,
                                    style = tokens.typography.amountInline,
                                    color = tokens.colors.inkPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        if (!transferError.isNullOrBlank()) {
                            Text(
                                text = transferError,
                                style = tokens.typography.metaStrong,
                                color = tokens.colors.alertInk,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        if (!isTransfer && templatesVisible) {
                            Spacer(Modifier.height(8.dp))
                            ComposerTemplateStrip(
                                templates = templates,
                                appliedTemplateId = appliedTemplateId,
                                canSaveTemplate = canSaveTemplate,
                                onApplyTemplate = onApplyTemplate,
                                onDeleteRequest = onDeleteTemplateRequest,
                                onSaveTemplateClick = onSaveTemplateClick,
                            )
                        }
                    }
                }
            }

            // 分类行（收支态，横向滚动不截断）或 双账户切换行（转账态）
            HorizontalDivider(color = tokens.colors.dividerSoft)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperHeader)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                if (isTransfer) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            TransferAccountChip(
                                roleLabel = "转出",
                                accountLabel = state.accountLabel,
                                onClick = {
                                    if (onSelectTransferFrom != null && accounts.isNotEmpty()) {
                                        showFromAccountMenu = true
                                    } else {
                                        onAccountClick()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (onSelectTransferFrom != null && accounts.isNotEmpty()) {
                                SwissAccountPopoverMenu(
                                    expanded = showFromAccountMenu,
                                    onDismissRequest = { showFromAccountMenu = false },
                                    accounts = accounts,
                                    selectedAccountId = transferFromAccountId,
                                    onSelect = { id ->
                                        showFromAccountMenu = false
                                        if (id != null) onSelectTransferFrom(id)
                                    },
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(tokens.shapes.sharp)
                                .background(tokens.colors.canvasStone)
                                .clickable(onClick = onSwapTransferAccounts)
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
                            TransferAccountChip(
                                roleLabel = "转入",
                                accountLabel = state.transferToAccountLabel,
                                onClick = {
                                    if (onSelectTransferTo != null && accounts.isNotEmpty()) {
                                        showToAccountMenu = true
                                    } else {
                                        onTransferToAccountClick()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (onSelectTransferTo != null && accounts.isNotEmpty()) {
                                SwissAccountPopoverMenu(
                                    expanded = showToAccountMenu,
                                    onDismissRequest = { showToAccountMenu = false },
                                    accounts = accounts,
                                    selectedAccountId = transferToAccountId,
                                    onSelect = { id ->
                                        showToAccountMenu = false
                                        if (id != null) onSelectTransferTo(id)
                                    },
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.categories.forEach { category ->
                            val selected = category == state.selectedCategory
                            Box(
                                modifier = Modifier
                                    .clip(tokens.shapes.sharp)
                                    .background(if (selected) tokens.colors.inkPrimary else tokens.colors.surfaceMuted)
                                    .clickable {
                                        context.performSwissHaptic(SwissHapticTier.KEY_TAP)
                                        onCategorySelect(category)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = category,
                                    style = tokens.typography.metaStrong.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) tokens.colors.inkOnDark else tokens.colors.inkPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            // 浅色瑞士建筑网格键盘（常驻挂载，软键盘仅平滑覆盖其上）
            HorizontalDivider(color = tokens.colors.gridLine)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperHeader)
                    .padding(
                        start = 10.dp,
                        top = 8.dp,
                        end = 10.dp,
                        bottom = smartNavBarBottomPadding(realExtra = 4.dp, fallback = 12.dp),
                    ),
            ) {
                SwissKeypad(
                    onDigit = { digit ->
                        if (!saving) {
                            context.performSwissHaptic(SwissHapticTier.KEY_TAP)
                        }
                        onDigit(digit)
                    },
                    onDelete = {
                        if (!saving) {
                            context.performSwissHaptic(SwissHapticTier.KEY_TAP)
                        }
                        onDelete()
                    },
                    onClear = {
                        context.performSwissHaptic(SwissHapticTier.KEY_TAP)
                        onClear()
                    },
                    onSave = {
                        context.performSwissHaptic(SwissHapticTier.KEY_TAP)
                        onSave()
                    },
                    timeLabel = state.timeLabel,
                    isCustomTime = state.isCustomTime,
                    onTimeClick = {
                        context.performSwissHaptic(SwissHapticTier.KEY_TAP)
                        onTimeClick()
                    },
                    saveEnabled = saveEnabled,
                    saving = saving,
                    onOperator = if (expressionEnabled) {
                        { op ->
                            if (!saving) {
                                context.performSwissHaptic(SwissHapticTier.KEY_TAP)
                            }
                            onOperator(op)
                        }
                    } else {
                        null
                    },
                    evaluateMode = isEvaluateMode,
                    onEvaluate = {
                        when (expressionUi?.phase) {
                            ComposerExpressionPhase.PENDING -> context.performSwissHaptic(SwissHapticTier.DETENT)
                            ComposerExpressionPhase.INVALID -> context.performSwissHaptic(SwissHapticTier.WARNING)
                            else -> Unit
                        }
                        onEvaluate()
                    },
                    evaluateEnabled = evaluateEnabled,
                )
            }
        }
    }
    if (embeddedInSpine) {
        body()
    } else {
        SwissSpineScaffold(
            active = SwissNavDestination.COMPOSER,
            weekCode = state.weekCode,
            onSelect = onNavSelect,
            containerColor = tokens.colors.canvasStone,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            modifier = modifier,
            content = body,
        )
    }
}

@Composable
private fun TransferAccountChip(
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
