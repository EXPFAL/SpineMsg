package com.expfal.yunayu.ui.screen.accountmanage

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.domain.model.Account
import com.expfal.yunayu.domain.model.AccountWithTransactionCount
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding
import com.expfal.yunayu.ui.util.centsToInitialBalanceText
import com.expfal.yunayu.ui.util.filterBudgetInput
import com.expfal.yunayu.ui.util.formatCents
import com.expfal.yunayu.ui.util.parseInitialBalanceToCents

/**
 * 「账户管理」：瑞士白黑建筑风格，顶部 4dp 左锚边期初汇总卡 + 锐角账户列表。
 */
@Composable
fun AccountManageScreen(
    onBack: () -> Unit,
    viewModel: AccountManageViewModel = viewModel(),
    embedded: Boolean = false,
    addTrigger: Int = 0,
) {
    val tokens = YunayuTheme.tokens
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddDialog by remember { mutableStateOf(false) }
    var addSubmitted by remember { mutableStateOf(false) }

    LaunchedEffect(addTrigger) {
        if (addTrigger > 0) {
            showAddDialog = true
            addSubmitted = false
            viewModel.clearError()
        }
    }

    val handleBack = {
        viewModel.cancelDelete()
        viewModel.dismissEdit()
        viewModel.clearError()
        onBack()
    }
    if (!embedded) {
        BackHandler(onBack = handleBack)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                AccountManageEvent.Added -> snackbarHostState.showSnackbar("已添加")
                AccountManageEvent.Updated -> snackbarHostState.showSnackbar("已保存")
                AccountManageEvent.Deleted -> snackbarHostState.showSnackbar("已删除")
                is AccountManageEvent.Failed -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    LaunchedEffect(uiState.busy, uiState.errorMessage) {
        if (addSubmitted && !uiState.busy) {
            if (uiState.errorMessage == null) showAddDialog = false
            addSubmitted = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.colors.canvasStone),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                        .padding(start = 8.dp, top = 8.dp, end = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(tokens.shapes.sharp)
                            .clickable(onClick = handleBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = tokens.colors.inkPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "账户管理",
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = {
                            showAddDialog = true
                            addSubmitted = false
                            viewModel.clearError()
                        },
                        shape = tokens.shapes.sharp,
                        color = tokens.colors.volt,
                        border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.voltStroke),
                    ) {
                        Text(
                            text = "+ 新增",
                            style = tokens.typography.metaStrong.copy(fontWeight = FontWeight.Black),
                            color = tokens.colors.voltStroke,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                HorizontalDivider(thickness = tokens.dimens.borderStructural, color = tokens.colors.inkPrimary)
            }

            if (uiState.loadFailed) {
                val alertWidth = tokens.dimens.borderAnchor
                val alertColor = tokens.colors.alertBlockFill
                Surface(
                    shape = tokens.shapes.sharp,
                    color = tokens.colors.paperPure,
                    border = BorderStroke(tokens.dimens.borderCard, tokens.colors.alertInk),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .drawWithContent {
                            drawContent()
                            val px = alertWidth.toPx()
                            drawLine(
                                color = alertColor,
                                start = Offset(px / 2f, 0f),
                                end = Offset(px / 2f, size.height),
                                strokeWidth = px,
                            )
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (uiState.accounts.isEmpty()) "账户加载失败" else "账户刷新失败，当前显示上次数据",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.alertInk,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = viewModel::retry) {
                            Text("重试", style = tokens.typography.metaStrong, color = tokens.colors.inkPrimary)
                        }
                    }
                }
            }

            when {
                uiState.loading -> LoadingState(Modifier.fillMaxSize())
                uiState.accounts.isNotEmpty() -> AccountListContent(
                    rows = uiState.accounts,
                    modifier = Modifier.fillMaxSize(),
                    onEdit = viewModel::requestEdit,
                    onDelete = viewModel::requestDelete,
                )
                !uiState.loadFailed -> EmptyState(Modifier.fillMaxSize())
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = smartNavBarBottomPadding(realExtra = 8.dp, fallback = 16.dp)),
        )
    }

    if (showAddDialog) {
        AddAccountDialog(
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
        EditAccountDialog(
            account = account,
            errorMessage = uiState.errorMessage,
            onConfirm = { name, cents -> viewModel.updateAccount(account.id, name, cents) },
            onDismiss = { viewModel.dismissEdit() },
        )
    }

    uiState.pendingDelete?.let { target ->
        DeleteAccountDialog(
            target = target,
            onConfirm = { viewModel.confirmDelete() },
            onDismiss = { viewModel.cancelDelete() },
        )
    }
}

/** 账户列表内容：无状态可预览。 */
@Composable
internal fun AccountListContent(
    rows: List<AccountWithTransactionCount>,
    modifier: Modifier = Modifier,
    onEdit: (Account) -> Unit,
    onDelete: (Account) -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val anchorWidth = tokens.dimens.borderAnchor
    val anchorColor = tokens.colors.inkPrimary
    val totalInitialCents = remember(rows) { rows.sumOf { it.account.initialBalanceCents } }
    val totalTransactions = remember(rows) { rows.sumOf { it.transactionCount } }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 14.dp,
            bottom = smartNavBarBottomPadding(realExtra = 14.dp, fallback = 24.dp),
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "summary") {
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
                            text = "期初余额合计",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkSecondary,
                        )
                        Surface(
                            shape = tokens.shapes.sharp,
                            color = tokens.colors.surfaceMuted,
                            border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                        ) {
                            Text(
                                text = "共 ${rows.size} 个账户",
                                style = tokens.typography.metaMono,
                                color = tokens.colors.inkSecondary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "¥ ${formatCents(totalInitialCents)}",
                        style = tokens.typography.displayStat,
                        color = tokens.colors.inkPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "累计关联 $totalTransactions 条记账记录",
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkMuted,
                    )
                }
            }
        }
        item(key = "list") {
            Surface(
                shape = tokens.shapes.sharp,
                color = tokens.colors.paperPure,
                border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    rows.forEachIndexed { index, row ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                color = tokens.colors.dividerSubtle,
                            )
                        }
                        AccountListRow(
                            row = row,
                            onEdit = { onEdit(row.account) },
                            onDelete = { onDelete(row.account) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountListRow(
    row: AccountWithTransactionCount,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val monogram = row.account.name.trim().firstOrNull()?.toString() ?: "户"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = tokens.shapes.sharp,
            color = tokens.colors.surfaceMuted,
            border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
            modifier = Modifier.size(34.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = monogram,
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = row.account.name,
                style = tokens.typography.bodyStrong,
                color = tokens.colors.inkPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "期初 ¥${formatCents(row.account.initialBalanceCents)} · ${row.transactionCount} 笔",
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
                maxLines = 1,
            )
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "编辑",
                tint = tokens.colors.inkSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "删除",
                tint = tokens.colors.alertInk,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun AddAccountDialog(
    errorMessage: String?,
    onConfirm: (String, Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    var name by remember { mutableStateOf("") }
    var initialBalanceText by remember { mutableStateOf("") }
    val initialBalanceCents = parseInitialBalanceToCents(initialBalanceText)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = tokens.colors.paperPure,
        unfocusedContainerColor = tokens.colors.paperPure,
        unfocusedBorderColor = tokens.colors.cardBorder,
        focusedBorderColor = tokens.colors.inkPrimary,
        cursorColor = tokens.colors.inkPrimary,
        focusedTextColor = tokens.colors.inkPrimary,
        unfocusedTextColor = tokens.colors.inkPrimary,
        focusedLabelColor = tokens.colors.inkPrimary,
        unfocusedLabelColor = tokens.colors.inkSecondary,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.colors.paperPure,
        shape = tokens.shapes.sharp,
        title = { Text("添加账户", style = tokens.typography.tileTitle, color = tokens.colors.inkPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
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
                        text = errorMessage,
                        color = tokens.colors.alertInk,
                        style = tokens.typography.metaStrong,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, initialBalanceCents ?: 0L) },
                enabled = name.isNotBlank() && initialBalanceCents != null,
            ) {
                Text(
                    text = "添加",
                    style = tokens.typography.bodyStrong,
                    color = if (name.isNotBlank() && initialBalanceCents != null) {
                        tokens.colors.inkPrimary
                    } else {
                        tokens.colors.inkMuted
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", style = tokens.typography.body, color = tokens.colors.inkSecondary)
            }
        },
    )
}

@Composable
private fun EditAccountDialog(
    account: Account,
    errorMessage: String?,
    onConfirm: (String, Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    var name by remember { mutableStateOf(account.name) }
    var initialBalanceText by remember { mutableStateOf(centsToInitialBalanceText(account.initialBalanceCents)) }
    val initialBalanceCents = parseInitialBalanceToCents(initialBalanceText)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = tokens.colors.paperPure,
        unfocusedContainerColor = tokens.colors.paperPure,
        unfocusedBorderColor = tokens.colors.cardBorder,
        focusedBorderColor = tokens.colors.inkPrimary,
        cursorColor = tokens.colors.inkPrimary,
        focusedTextColor = tokens.colors.inkPrimary,
        unfocusedTextColor = tokens.colors.inkPrimary,
        focusedLabelColor = tokens.colors.inkPrimary,
        unfocusedLabelColor = tokens.colors.inkSecondary,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.colors.paperPure,
        shape = tokens.shapes.sharp,
        title = { Text("编辑账户", style = tokens.typography.tileTitle, color = tokens.colors.inkPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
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
                    label = { Text("期初余额（元）") },
                    singleLine = true,
                    shape = tokens.shapes.sharp,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        color = tokens.colors.alertInk,
                        style = tokens.typography.metaStrong,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, initialBalanceCents ?: 0L) },
                enabled = name.isNotBlank() && initialBalanceCents != null,
            ) {
                Text(
                    text = "保存",
                    style = tokens.typography.bodyStrong,
                    color = if (name.isNotBlank() && initialBalanceCents != null) {
                        tokens.colors.inkPrimary
                    } else {
                        tokens.colors.inkMuted
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", style = tokens.typography.body, color = tokens.colors.inkSecondary)
            }
        },
    )
}

@Composable
private fun DeleteAccountDialog(
    target: AccountDeleteTarget,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val transferPart = if (target.affectedTransferCount > 0) {
        "，${target.affectedTransferCount} 笔转账将被删除"
    } else {
        ""
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.colors.paperPure,
        shape = tokens.shapes.sharp,
        title = { Text("删除账户", style = tokens.typography.tileTitle, color = tokens.colors.inkPrimary) },
        text = {
            Text(
                text = "删除「${target.account.name}」后，${target.affectedTransactionCount} 条记录将变为未指定$transferPart，确定吗？",
                style = tokens.typography.body,
                color = tokens.colors.inkSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("删除", style = tokens.typography.bodyStrong, color = tokens.colors.alertInk)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("再想想", style = tokens.typography.body, color = tokens.colors.inkSecondary)
            }
        },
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
private fun EmptyState(modifier: Modifier = Modifier) {
    val tokens = YunayuTheme.tokens
    Box(
        modifier = modifier.padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            shape = tokens.shapes.sharp,
            color = tokens.colors.paperPure,
            border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
        ) {
            Text(
                text = "暂无账户，点右上角「+ 新增」创建",
                style = tokens.typography.body,
                color = tokens.colors.inkSecondary,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 28.dp),
            )
        }
    }
}
