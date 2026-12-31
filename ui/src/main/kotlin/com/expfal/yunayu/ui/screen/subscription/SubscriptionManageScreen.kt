package com.expfal.yunayu.ui.screen.subscription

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.domain.model.Subscription
import com.expfal.yunayu.ui.component.AccountChipsRow
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding

/**
 * 「订阅开支」：瑞士白黑建筑风格，顶部 4dp 左锚边月均摊总览卡 + 单黄一键记入按钮 + 锐角订阅卡片。
 */
@Composable
fun SubscriptionManageScreen(
    onBack: () -> Unit,
    viewModel: SubscriptionManageViewModel = viewModel(),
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
                SubscriptionManageEvent.Saved -> snackbarHostState.showSnackbar("已保存")
                SubscriptionManageEvent.Deleted -> snackbarHostState.showSnackbar("已删除")
                is SubscriptionManageEvent.Posted -> snackbarHostState.showSnackbar("「${event.name}」已记入最近记录")
                is SubscriptionManageEvent.PostedAll -> snackbarHostState.showSnackbar("已记 ${event.count} 笔订阅")
                is SubscriptionManageEvent.Failed -> snackbarHostState.showSnackbar(event.message)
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
                        text = "订阅开支",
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

            when {
                uiState.loading -> LoadingState(Modifier.fillMaxSize())
                else -> SubscriptionContent(
                    uiState = uiState,
                    modifier = Modifier.fillMaxSize(),
                    onEdit = viewModel::requestEdit,
                    onDelete = viewModel::requestDelete,
                    onPostCharge = viewModel::postCharge,
                    onPostAllDue = viewModel::postAllDue,
                    onSelectAccount = viewModel::onSelectAccount,
                )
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
        SubscriptionFormDialog(
            title = "添加订阅",
            confirmLabel = "添加",
            errorMessage = uiState.errorMessage,
            accounts = uiState.accounts,
            allTagsByRoot = uiState.allTagsByRoot,
            onConfirm = { name, cents, cycle, note, active, billingStartAt, lastPostedDueAt, tagId, defaultAccountId ->
                addSubmitted = true
                viewModel.addSubscription(
                    name, cents, cycle, note, active, billingStartAt, lastPostedDueAt, tagId, defaultAccountId,
                )
            },
            onDismiss = {
                showAddDialog = false
                viewModel.clearError()
            },
        )
    }

    uiState.editingSubscription?.let { subscription ->
        SubscriptionFormDialog(
            title = "编辑订阅",
            confirmLabel = "保存",
            initial = subscription,
            accounts = uiState.accounts,
            allTagsByRoot = uiState.allTagsByRoot,
            errorMessage = uiState.errorMessage,
            onConfirm = { name, cents, cycle, note, active, billingStartAt, lastPostedDueAt, tagId, defaultAccountId ->
                viewModel.updateSubscription(
                    id = subscription.id,
                    name = name,
                    amountCents = cents,
                    billingCycle = cycle,
                    note = note,
                    isActive = active,
                    billingStartAt = billingStartAt,
                    lastPostedDueAt = lastPostedDueAt,
                    lastPostedAt = subscription.lastPostedAt,
                    createdAt = subscription.createdAt,
                    tagId = tagId,
                    defaultAccountId = defaultAccountId,
                )
            },
            onDismiss = { viewModel.dismissEdit() },
        )
    }

    uiState.pendingDelete?.let { subscription ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelDelete() },
            containerColor = tokens.colors.paperPure,
            shape = tokens.shapes.sharp,
            title = { Text("删除订阅", style = tokens.typography.tileTitle, color = tokens.colors.inkPrimary) },
            text = {
                Text(
                    text = "删除「${subscription.name}」？此操作不可恢复",
                    style = tokens.typography.body,
                    color = tokens.colors.inkSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmDelete() }) {
                    Text("删除", style = tokens.typography.bodyStrong, color = tokens.colors.alertInk)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDelete() }) {
                    Text("取消", style = tokens.typography.body, color = tokens.colors.inkSecondary)
                }
            },
        )
    }
}

@Composable
internal fun SubscriptionContent(
    uiState: SubscriptionManageUiState,
    modifier: Modifier = Modifier,
    onEdit: (Subscription) -> Unit,
    onDelete: (Subscription) -> Unit,
    onPostCharge: (Long) -> Unit,
    onPostAllDue: () -> Unit,
    onSelectAccount: (Long?) -> Unit,
) {
    val tokens = YunayuTheme.tokens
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
            SubscriptionSummaryCard(
                totalMonthlyCents = uiState.totalMonthlyCents,
                activeCount = uiState.activeCount,
                dueCount = uiState.dueCount,
                onPostAllDue = onPostAllDue,
                busy = uiState.busy,
            )
        }
        if (uiState.accounts.isNotEmpty()) {
            item(key = "account") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "记一笔默认账户",
                        style = tokens.typography.metaStrong,
                        color = tokens.colors.inkSecondary,
                    )
                    AccountChipsRow(
                        accounts = uiState.accounts,
                        selectedAccountId = uiState.selectedAccountId,
                        onSelect = onSelectAccount,
                    )
                }
            }
        }
        if (uiState.subscriptions.isEmpty()) {
            item(key = "empty") {
                Surface(
                    shape = tokens.shapes.sharp,
                    color = tokens.colors.paperPure,
                    border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "暂无订阅项，点右上角「+ 新增」创建",
                        style = tokens.typography.body,
                        color = tokens.colors.inkSecondary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 28.dp),
                    )
                }
            }
        } else {
            items(uiState.subscriptions, key = { it.id }) { subscription ->
                SubscriptionRow(
                    subscription = subscription,
                    tagName = resolveSubscriptionLeafTagName(uiState.allTagsByRoot, subscription.tagId),
                    onEdit = { onEdit(subscription) },
                    onDelete = { onDelete(subscription) },
                    onPostCharge = { onPostCharge(subscription.id) },
                    busy = uiState.busy,
                )
            }
        }
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    val tokens = YunayuTheme.tokens
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("加载中…", style = tokens.typography.metaMono, color = tokens.colors.inkMuted)
    }
}
