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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.domain.model.Subscription
import com.expfal.yunayu.domain.model.monthlyAmortizedCents
import com.expfal.yunayu.ui.component.AccountChipsRow
import com.expfal.yunayu.ui.component.SWISS_FEEDBACK_AUTO_DISMISS_MS
import com.expfal.yunayu.ui.component.SwissCatalogSectionHeader
import com.expfal.yunayu.ui.component.SwissDangerConfirmDialog
import com.expfal.yunayu.ui.component.SwissFeedbackMessage
import com.expfal.yunayu.ui.component.SwissFeedbackStrip
import com.expfal.yunayu.ui.component.rememberSwissAmountColumnWidth
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding
import com.expfal.yunayu.ui.util.formatCents
import kotlinx.coroutines.delay

/**
 * 「订阅开支」：瑞士报刊全宽编目，顶部反馈条 + 7:5 月均摊头栏 + 单 `volt` 到期动作带 + 全宽订阅行。
 */
@Composable
fun SubscriptionManageScreen(
    onBack: () -> Unit,
    viewModel: SubscriptionManageViewModel = viewModel(),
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

    LaunchedEffect(uiState.dueCount) {
        onPrimaryActionIsVolt(uiState.dueCount == 0)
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
                SubscriptionManageEvent.Saved -> SwissFeedbackMessage("已保存", isError = false, seq = feedbackSeq)
                SubscriptionManageEvent.Deleted -> SwissFeedbackMessage("已删除", isError = false, seq = feedbackSeq)
                is SubscriptionManageEvent.Posted -> SwissFeedbackMessage(
                    "「${event.name}」已记入最近记录",
                    isError = false,
                    seq = feedbackSeq,
                )
                is SubscriptionManageEvent.PostedAll -> SwissFeedbackMessage(
                    "已记 ${event.count} 笔订阅",
                    isError = false,
                    seq = feedbackSeq,
                )
                is SubscriptionManageEvent.Failed -> SwissFeedbackMessage(
                    event.message,
                    isError = true,
                    seq = feedbackSeq,
                )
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
            val addIsVolt = uiState.dueCount == 0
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
                    text = "订阅开支",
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
                        color = if (addIsVolt) tokens.colors.volt else tokens.colors.paperPure,
                        border = if (addIsVolt) {
                            BorderStroke(tokens.dimens.borderFocus, tokens.colors.voltStroke)
                        } else {
                            BorderStroke(tokens.dimens.borderStructural, tokens.colors.inkPrimary)
                        },
                        modifier = Modifier.heightIn(min = 36.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+ 新增",
                                style = tokens.typography.metaStrong.copy(fontWeight = FontWeight.Black),
                                color = if (addIsVolt) tokens.colors.voltStroke else tokens.colors.inkPrimary,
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

        when {
            uiState.loading -> LoadingState(Modifier.fillMaxSize())
            else -> SubscriptionContent(
                uiState = uiState,
                modifier = Modifier.fillMaxSize(),
                onEdit = viewModel::requestEdit,
                onPostCharge = viewModel::postCharge,
                onPostAllDue = viewModel::postAllDue,
                onSelectAccount = viewModel::onSelectAccount,
            )
        }
    }

    if (showAddDialog) {
        SubscriptionFormDialog(
            title = "添加订阅",
            confirmLabel = "添加",
            busy = uiState.busy,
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
            busy = uiState.busy,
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
            onDelete = {
                viewModel.dismissEdit()
                viewModel.requestDelete(subscription)
            },
            onDismiss = { viewModel.dismissEdit() },
        )
    }

    uiState.pendingDelete?.let { subscription ->
        SwissDangerConfirmDialog(
            title = "危险操作 · 删除订阅",
            bodyText = "删除「${subscription.name}」？此操作不可恢复。已记入的历史记录不受影响。",
            busy = uiState.busy,
            onConfirm = { viewModel.confirmDelete() },
            onDismiss = { viewModel.cancelDelete() },
        )
    }
}

@Composable
internal fun SubscriptionContent(
    uiState: SubscriptionManageUiState,
    modifier: Modifier = Modifier,
    onEdit: (Subscription) -> Unit,
    onPostCharge: (Long) -> Unit,
    onPostAllDue: () -> Unit,
    onSelectAccount: (Long?) -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val hasAccounts = uiState.accounts.isNotEmpty()
    val hasDue = uiState.dueCount > 0
    val amountTexts = remember(uiState.subscriptions) {
        uiState.subscriptions.map { "¥${formatCents(it.monthlyAmortizedCents)}" }
    }
    val amountColumnWidth = rememberSwissAmountColumnWidth(amountTexts)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            bottom = smartNavBarBottomPadding(realExtra = 14.dp, fallback = 24.dp),
        ),
    ) {
        item(key = "summary") {
            SubscriptionSummaryCard(
                totalMonthlyCents = uiState.totalMonthlyCents,
                activeCount = uiState.activeCount,
                dueCount = uiState.dueCount,
                bottomDividerColor = if (hasDue || hasAccounts) {
                    tokens.colors.dividerSoft
                } else {
                    tokens.colors.inkPrimary
                },
            )
        }
        if (hasDue) {
            item(key = "due_band") {
                SubscriptionDueActionBand(
                    dueCount = uiState.dueCount,
                    busy = uiState.busy,
                    onPostAllDue = onPostAllDue,
                    bottomDividerColor = if (hasAccounts) {
                        tokens.colors.dividerSoft
                    } else {
                        tokens.colors.inkPrimary
                    },
                )
            }
        }
        if (hasAccounts) {
            item(key = "account") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.paperPure),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "记一笔默认账户",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkSecondary,
                        )
                        Spacer(Modifier.height(6.dp))
                        AccountChipsRow(
                            accounts = uiState.accounts,
                            selectedAccountId = uiState.selectedAccountId,
                            onSelect = onSelectAccount,
                        )
                    }
                    HorizontalDivider(
                        thickness = tokens.dimens.borderStructural,
                        color = tokens.colors.inkPrimary,
                    )
                }
            }
        }
        if (uiState.subscriptions.isEmpty()) {
            item(key = "empty") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.colors.paperPure)
                            .padding(horizontal = 16.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "还没有订阅",
                            style = tokens.typography.bodyStrong,
                            color = tokens.colors.inkPrimary,
                        )
                        Text(
                            text = "点右上角「+ 新增」记录第一项订阅",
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
        } else {
            item(key = "header") {
                SwissCatalogSectionHeader(
                    indexLabel = "01",
                    title = "订阅编目",
                    rightLabel = "月均",
                )
            }
            itemsIndexed(uiState.subscriptions, key = { _, sub -> sub.id }) { index, subscription ->
                SubscriptionRow(
                    index = index,
                    subscription = subscription,
                    tagName = resolveSubscriptionLeafTagName(uiState.allTagsByRoot, subscription.tagId),
                    amountColumnWidth = amountColumnWidth,
                    onEdit = { onEdit(subscription) },
                    onPostCharge = { onPostCharge(subscription.id) },
                    busy = uiState.busy,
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
