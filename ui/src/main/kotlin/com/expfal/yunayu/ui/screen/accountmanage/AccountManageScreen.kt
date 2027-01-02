package com.expfal.yunayu.ui.screen.accountmanage

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.domain.model.Account
import com.expfal.yunayu.domain.model.AccountBalance
import com.expfal.yunayu.domain.model.AccountWithTransactionCount
import com.expfal.yunayu.ui.component.SWISS_FEEDBACK_AUTO_DISMISS_MS
import com.expfal.yunayu.ui.component.SwissAssetMasthead
import com.expfal.yunayu.ui.component.SwissCatalogSectionHeader
import com.expfal.yunayu.ui.component.SwissDangerConfirmDialog
import com.expfal.yunayu.ui.component.SwissDialogDangerRow
import com.expfal.yunayu.ui.component.SwissFeedbackMessage
import com.expfal.yunayu.ui.component.SwissFeedbackStrip
import com.expfal.yunayu.ui.component.SwissFormDialogShell
import com.expfal.yunayu.ui.component.drawSwissLeftAnchor
import com.expfal.yunayu.ui.component.formatSignedYuan
import com.expfal.yunayu.ui.component.rememberSwissAmountColumnWidth
import com.expfal.yunayu.ui.component.swissOutlinedTextFieldColors
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding
import com.expfal.yunayu.ui.util.centsToInitialBalanceText
import com.expfal.yunayu.ui.util.filterBudgetInput
import com.expfal.yunayu.ui.util.parseInitialBalanceToCents
import kotlinx.coroutines.delay

/**
 * 「账户管理」：瑞士报刊全宽编目，顶部反馈条 + 7:5 实时余额头栏 + 全宽账户行。
 */
@Composable
fun AccountManageScreen(
    onBack: () -> Unit,
    viewModel: AccountManageViewModel = viewModel(),
    embedded: Boolean = false,
    addTrigger: Int = 0,
    onPrimaryActionIsVolt: (Boolean) -> Unit = {},
) {
    val tokens = YunayuTheme.tokens
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var addSubmitted by rememberSaveable { mutableStateOf(false) }
    var handledAddTrigger by rememberSaveable { mutableIntStateOf(addTrigger) }
    var feedbackSeq by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<SwissFeedbackMessage?>(null) }

    LaunchedEffect(Unit) {
        onPrimaryActionIsVolt(true)
    }

    LaunchedEffect(addTrigger) {
        if (addTrigger > handledAddTrigger) {
            handledAddTrigger = addTrigger
            showAddDialog = true
            addSubmitted = false
            viewModel.clearError()
        }
    }

    val handleBack = {
        if (!uiState.busy) {
            viewModel.cancelDelete()
            viewModel.dismissEdit()
            viewModel.clearError()
            onBack()
        }
    }
    if (!embedded) {
        BackHandler(onBack = handleBack)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            feedbackSeq += 1
            feedback = when (event) {
                AccountManageEvent.Added -> SwissFeedbackMessage("已添加", isError = false, seq = feedbackSeq)
                AccountManageEvent.Updated -> SwissFeedbackMessage("已保存", isError = false, seq = feedbackSeq)
                AccountManageEvent.Deleted -> SwissFeedbackMessage("已删除", isError = false, seq = feedbackSeq)
                is AccountManageEvent.Failed -> SwissFeedbackMessage(event.message, isError = true, seq = feedbackSeq)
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

    LaunchedEffect(uiState.busy, uiState.errorMessage) {
        if (addSubmitted && !uiState.busy) {
            if (uiState.errorMessage == null) showAddDialog = false
            addSubmitted = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.colors.canvasStone),
    ) {
        if (!embedded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(tokens.colors.spineBackground),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperHeader)
                    .padding(start = 8.dp, top = 2.dp, end = 14.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(tokens.shapes.sharp)
                        .clickable(enabled = !uiState.busy, onClick = handleBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = tokens.colors.inkPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "账户管理",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(tokens.shapes.sharp)
                        .clickable {
                            showAddDialog = true
                            addSubmitted = false
                            viewModel.clearError()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = tokens.shapes.sharp,
                        color = tokens.colors.volt,
                        border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.voltStroke),
                        modifier = Modifier.heightIn(min = 36.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+ 新增",
                                style = tokens.typography.metaStrong.copy(fontWeight = FontWeight.Black),
                                color = tokens.colors.voltStroke,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = tokens.dimens.borderStructural, color = tokens.colors.inkPrimary)
        }

        SwissFeedbackStrip(
            feedback = feedback,
            onDismiss = { feedback = null },
        )

        if (uiState.loadFailed || uiState.balancesFailed) {
            val failureText = when {
                uiState.loadFailed && uiState.accounts.isEmpty() -> "账户加载失败"
                uiState.loadFailed -> "账户刷新失败，当前显示上次数据"
                else -> "余额加载失败"
            }
            AccountLoadFailureStrip(
                message = failureText,
                onRetry = viewModel::retry,
            )
        }

        when {
            uiState.loading -> LoadingState(Modifier.fillMaxSize())
            uiState.accounts.isNotEmpty() -> AccountListContent(
                rows = uiState.accounts,
                balances = uiState.balances,
                balancesReady = uiState.balancesReady,
                balancesFailed = uiState.balancesFailed,
                modifier = Modifier.fillMaxSize(),
                onEdit = viewModel::requestEdit,
            )
            !uiState.loadFailed -> AccountEmptyState(Modifier.fillMaxSize())
        }
    }

    if (showAddDialog) {
        AddAccountDialog(
            busy = uiState.busy,
            errorMessage = uiState.errorMessage,
            onConfirm = { name, cents ->
                addSubmitted = true
                viewModel.addAccount(name, cents)
            },
            onDismiss = {
                showAddDialog = false
                viewModel.clearError()
            },
        )
    }

    uiState.editingAccount?.let { account ->
        val currentBalanceCents = uiState.balances.firstOrNull { it.accountId == account.id }?.balanceCents
        EditAccountDialog(
            account = account,
            currentBalanceCents = currentBalanceCents,
            balancesReady = uiState.balancesReady,
            balancesFailed = uiState.balancesFailed,
            busy = uiState.busy,
            errorMessage = uiState.errorMessage,
            onConfirm = { name, cents -> viewModel.updateAccount(account.id, name, cents) },
            onRequestDelete = {
                viewModel.dismissEdit()
                viewModel.requestDelete(account)
            },
            onDismiss = { viewModel.dismissEdit() },
        )
    }

    uiState.pendingDelete?.let { target ->
        DeleteAccountDialog(
            target = target,
            busy = uiState.busy,
            onConfirm = { viewModel.confirmDelete() },
            onDismiss = { viewModel.cancelDelete() },
        )
    }
}

@Composable
private fun AccountLoadFailureStrip(
    message: String,
    onRetry: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .background(tokens.colors.paperPure)
                .drawSwissLeftAnchor(tokens.colors.alertBlockFill, tokens.dimens.borderAnchor)
                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                style = tokens.typography.metaStrong,
                color = tokens.colors.alertInk,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(tokens.shapes.sharp)
                    .semantics { role = Role.Button }
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "重试",
                    style = tokens.typography.metaStrong,
                    color = tokens.colors.inkPrimary,
                )
            }
        }
        HorizontalDivider(
            thickness = tokens.dimens.borderStructural,
            color = tokens.colors.alertInk,
        )
    }
}

/** 账户列表内容：无状态可预览。 */
@Composable
internal fun AccountListContent(
    rows: List<AccountWithTransactionCount>,
    balances: List<AccountBalance>,
    balancesReady: Boolean,
    balancesFailed: Boolean,
    modifier: Modifier = Modifier,
    onEdit: (Account) -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val totalInitialCents = remember(rows) { rows.sumOf { it.account.initialBalanceCents } }
    val totalTransactions = remember(rows) { rows.sumOf { it.transactionCount } }
    val totalCurrentCents = remember(balances) { balances.sumOf { it.balanceCents } }

    val balanceByAccountId = remember(balances) {
        balances.mapNotNull { balance -> balance.accountId?.let { it to balance.balanceCents } }.toMap()
    }
    val unspecifiedBalance = remember(balances) {
        balances.firstOrNull { it.accountId == null && it.balanceCents != 0L }
    }

    val heroText = if (!balancesReady || balancesFailed) "—" else formatSignedYuan(totalCurrentCents)
    val subText = if (balancesFailed) {
        "余额暂不可用 · 期初合计 ${formatSignedYuan(totalInitialCents)}"
    } else {
        "期初合计 ${formatSignedYuan(totalInitialCents)}"
    }

    val balanceTexts = remember(rows, balanceByAccountId, unspecifiedBalance, balancesReady, balancesFailed) {
        buildList {
            rows.forEach { row ->
                val text = if (!balancesReady || balancesFailed) {
                    "—"
                } else {
                    balanceByAccountId[row.account.id]?.let(::formatSignedYuan) ?: "—"
                }
                add(text)
            }
            if (unspecifiedBalance != null) {
                val text = if (!balancesReady || balancesFailed) {
                    "—"
                } else {
                    formatSignedYuan(unspecifiedBalance.balanceCents)
                }
                add(text)
            }
        }
    }
    val amountColumnWidth = rememberSwissAmountColumnWidth(balanceTexts)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            bottom = smartNavBarBottomPadding(realExtra = 14.dp, fallback = 24.dp),
        ),
    ) {
        item(key = "summary") {
            SwissAssetMasthead(
                eyebrow = "当前余额合计",
                heroText = heroText,
                subText = subText,
                rightEyebrow = "账户",
                rightPrimary = "${rows.size} 个",
                rightSecondary = "累计 $totalTransactions 笔",
                rightSecondaryAlert = false,
                bottomDividerColor = tokens.colors.inkPrimary,
            )
        }
        item(key = "header") {
            SwissCatalogSectionHeader(
                indexLabel = "01",
                title = "账户编目",
                rightLabel = "当前余额",
            )
        }
        itemsIndexed(rows, key = { _, row -> row.account.id }) { index, row ->
            val balanceText = if (!balancesReady || balancesFailed) {
                "—"
            } else {
                balanceByAccountId[row.account.id]?.let(::formatSignedYuan) ?: "—"
            }
            AccountCatalogRow(
                indexLabel = (index + 1).toString().padStart(2, '0'),
                row = row,
                balanceText = balanceText,
                amountColumnWidth = amountColumnWidth,
                onClick = { onEdit(row.account) },
            )
            HorizontalDivider(
                thickness = tokens.dimens.borderCard,
                color = tokens.colors.dividerSoft,
            )
        }
        if (unspecifiedBalance != null) {
            item(key = "unspecified") {
                val balanceText = if (!balancesReady || balancesFailed) {
                    "—"
                } else {
                    formatSignedYuan(unspecifiedBalance.balanceCents)
                }
                UnspecifiedAccountRow(
                    balanceText = balanceText,
                    amountColumnWidth = amountColumnWidth,
                )
                HorizontalDivider(
                    thickness = tokens.dimens.borderCard,
                    color = tokens.colors.dividerSoft,
                )
            }
        }
    }
}

@Composable
private fun AccountCatalogRow(
    indexLabel: String,
    row: AccountWithTransactionCount,
    balanceText: String,
    amountColumnWidth: Dp,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val density = LocalDensity.current
    val isLargeFont = density.fontScale > 1.3f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val rowBg = if (isPressed) tokens.colors.surfaceMuted else tokens.colors.paperPure
    val initialSummary = "期初 ${formatSignedYuan(row.account.initialBalanceCents)} · ${row.transactionCount} 笔"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isLargeFont) 80.dp else 64.dp)
            .background(rowBg)
            .semantics {
                role = Role.Button
                contentDescription = "编辑账户 ${row.account.name}"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.Center,
    ) {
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
                    text = row.account.name,
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = balanceText,
                    style = tokens.typography.amountInline,
                    color = tokens.colors.inkPrimary,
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
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.width(32.dp))
                Text(
                    text = initialSummary,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            val textMeasurer = rememberTextMeasurer()
            val metaStyle = tokens.typography.metaMono
            val amountStyle = tokens.typography.amountInline
            val initialPx = remember(initialSummary, density, metaStyle) {
                textMeasurer.measure(text = initialSummary, style = metaStyle).size.width
            }
            val balancePx = remember(balanceText, density, amountStyle) {
                textMeasurer.measure(text = balanceText, style = amountStyle).size.width
            }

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
                    text = row.account.name,
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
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
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp),
            ) {
                val gapPx = with(density) { 8.dp.toPx() }
                val availablePx = with(density) { maxWidth.toPx() }
                if (initialPx + gapPx + balancePx <= availablePx) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = initialSummary,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = balanceText,
                            style = tokens.typography.amountInline,
                            color = tokens.colors.inkPrimary,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = initialSummary,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = balanceText,
                            style = tokens.typography.amountInline,
                            color = tokens.colors.inkPrimary,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnspecifiedAccountRow(
    balanceText: String,
    amountColumnWidth: Dp,
) {
    val tokens = YunayuTheme.tokens
    val density = LocalDensity.current
    val isLargeFont = density.fontScale > 1.3f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isLargeFont) 80.dp else 64.dp)
            .background(tokens.colors.paperHeader)
            .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        if (!isLargeFont) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "—",
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "未指定",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = balanceText,
                    style = tokens.typography.amountInline,
                    color = tokens.colors.inkPrimary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.widthIn(min = amountColumnWidth),
                )
                Spacer(Modifier.width(20.dp))
            }
            Spacer(Modifier.height(3.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.width(32.dp))
                Text(
                    text = "未归属账户的流水",
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "—",
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "未指定",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "未归属账户的流水",
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = balanceText,
                    style = tokens.typography.amountInline,
                    color = tokens.colors.inkPrimary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AddAccountDialog(
    busy: Boolean,
    errorMessage: String?,
    onConfirm: (String, Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    var name by rememberSaveable { mutableStateOf("") }
    var initialBalanceText by rememberSaveable { mutableStateOf("") }
    val initialBalanceCents = parseInitialBalanceToCents(initialBalanceText)
    val fieldColors = swissOutlinedTextFieldColors()

    SwissFormDialogShell(
        title = "添加账户",
        confirmLabel = "添加",
        confirmEnabled = name.isNotBlank() && initialBalanceCents != null,
        busy = busy,
        onConfirm = { onConfirm(name, initialBalanceCents ?: 0L) },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            enabled = !busy,
            label = { Text("账户名") },
            singleLine = true,
            shape = tokens.shapes.sharp,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = initialBalanceText,
            onValueChange = { initialBalanceText = filterBudgetInput(it) },
            enabled = !busy,
            label = { Text("期初余额（元，可留空）") },
            singleLine = true,
            shape = tokens.shapes.sharp,
            colors = fieldColors,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        if (errorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "▲ $errorMessage",
                color = tokens.colors.alertInk,
                style = tokens.typography.metaStrong,
            )
        }
    }
}

@Composable
private fun EditAccountDialog(
    account: Account,
    currentBalanceCents: Long?,
    balancesReady: Boolean,
    balancesFailed: Boolean,
    busy: Boolean,
    errorMessage: String?,
    onConfirm: (String, Long) -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    var name by rememberSaveable(account.id) { mutableStateOf(account.name) }
    var initialBalanceText by rememberSaveable(account.id) {
        mutableStateOf(centsToInitialBalanceText(account.initialBalanceCents))
    }
    val initialBalanceCents = parseInitialBalanceToCents(initialBalanceText)
    val fieldColors = swissOutlinedTextFieldColors()
    val balanceLabel = if (!balancesReady || balancesFailed || currentBalanceCents == null) {
        "—"
    } else {
        formatSignedYuan(currentBalanceCents)
    }

    SwissFormDialogShell(
        title = "编辑账户",
        confirmLabel = "保存",
        confirmEnabled = name.isNotBlank() && initialBalanceCents != null,
        busy = busy,
        onConfirm = { onConfirm(name, initialBalanceCents ?: 0L) },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            enabled = !busy,
            label = { Text("账户名") },
            singleLine = true,
            shape = tokens.shapes.sharp,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = initialBalanceText,
            onValueChange = { initialBalanceText = filterBudgetInput(it) },
            enabled = !busy,
            label = { Text("期初余额（元）") },
            singleLine = true,
            shape = tokens.shapes.sharp,
            colors = fieldColors,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "当前余额 $balanceLabel · 此处修改的是期初余额",
            style = tokens.typography.metaMono,
            color = tokens.colors.inkSecondary,
        )
        if (errorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "▲ $errorMessage",
                color = tokens.colors.alertInk,
                style = tokens.typography.metaStrong,
            )
        }
        Spacer(Modifier.height(14.dp))
        SwissDialogDangerRow(
            label = "删除账户",
            busy = busy,
            onClick = onRequestDelete,
        )
    }
}

@Composable
private fun DeleteAccountDialog(
    target: AccountDeleteTarget,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val transferPart = if (target.affectedTransferCount > 0) {
        "，${target.affectedTransferCount} 笔转账将被删除"
    } else {
        ""
    }
    SwissDangerConfirmDialog(
        title = "危险操作 · 删除账户",
        bodyText = "删除「${target.account.name}」后，${target.affectedTransactionCount} 条记录将变为未指定$transferPart，确定吗？",
        busy = busy,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    val tokens = YunayuTheme.tokens
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text("加载中…", style = tokens.typography.metaMono, color = tokens.colors.inkMuted)
    }
}

@Composable
internal fun AccountEmptyState(modifier: Modifier = Modifier) {
    val tokens = YunayuTheme.tokens
    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.colors.paperPure)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "还没有账户",
                style = tokens.typography.bodyStrong,
                color = tokens.colors.inkPrimary,
            )
            Text(
                text = "点右上角「+ 新增」创建第一个账户",
                style = tokens.typography.body,
                color = tokens.colors.inkSecondary,
            )
        }
        HorizontalDivider(
            thickness = tokens.dimens.borderCard,
            color = tokens.colors.dividerSoft,
        )
    }
}
