package com.expfal.yunayu.ui.screen.stream

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.domain.model.AccountFilter
import com.expfal.yunayu.domain.model.RecentTransaction
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.ui.component.BubbleKind
import com.expfal.yunayu.ui.component.SwissAccountPopoverMenu
import com.expfal.yunayu.ui.component.SwissAnchoredPopoverMenu
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissPopoverOption
import com.expfal.yunayu.ui.component.SwissTagPickerDialog
import com.expfal.yunayu.ui.component.YunayuDateRangeSheet
import com.expfal.yunayu.ui.screen.home.currentIsoWeekCode
import com.expfal.yunayu.ui.screen.transactionmanage.ManageTab
import com.expfal.yunayu.ui.screen.transactionmanage.TimeFilter
import com.expfal.yunayu.ui.screen.transactionmanage.TransactionManageEvent
import com.expfal.yunayu.ui.screen.transactionmanage.TransactionManageViewModel
import com.expfal.yunayu.ui.screen.transactionmanage.TransferRow
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.formatCents
import com.expfal.yunayu.ui.util.formatClock
import com.expfal.yunayu.ui.util.localDateOf
import java.time.LocalDate

/** 跨页下钻到「流」的筛选请求。 */
data class StreamDrillRequest(
    val startMs: Long,
    val endMs: Long,
    val tagIds: Set<Long> = emptySet(),
    val typeFilter: TransactionType? = null,
    val uncategorizedOnly: Boolean = false,
)

private val WEEKDAY_LABELS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

/** 真实 ViewModel 绑定的「流」路由（自上而下气泡流 + 底部搜索栏 + `+` 筛选菜单）。 */
@Composable
internal fun StreamRoute(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavSelect: (SwissNavDestination) -> Unit,
    onEditTransaction: (Long) -> Unit,
    onEditTransfer: (Long) -> Unit,
    onShowMessage: (String) -> Unit,
    drillRequest: StreamDrillRequest? = null,
    onDrillConsumed: () -> Unit = {},
    viewModel: TransactionManageViewModel = viewModel(),
    embeddedInSpine: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var expandedId by remember { mutableStateOf<Long?>(null) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var showTimeSheet by remember { mutableStateOf(false) }
    var showDateRangeSheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showTagSheet by remember { mutableStateOf(false) }
    var showBatchTagSheet by remember { mutableStateOf(false) }
    var showBatchAccountSheet by remember { mutableStateOf(false) }

    LaunchedEffect(drillRequest) {
        val req = drillRequest ?: return@LaunchedEffect
        viewModel.applyWindowFilter(
            startMs = req.startMs,
            endMs = req.endMs,
            tagIds = req.tagIds,
            typeFilter = req.typeFilter,
            uncategorizedOnly = req.uncategorizedOnly,
        )
        onDrillConsumed()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                TransactionManageEvent.Deleted -> onShowMessage("已删除")
                is TransactionManageEvent.BatchUpdated -> onShowMessage(event.message)
                TransactionManageEvent.Failed -> onShowMessage("操作失败，请重试")
            }
        }
    }

    val activeFilter = when {
        uiState.tab == ManageTab.TRANSFERS -> StreamFilter.TRANSFER
        uiState.typeFilter == TransactionType.EXPENSE -> StreamFilter.EXPENSE
        uiState.typeFilter == TransactionType.INCOME -> StreamFilter.INCOME
        else -> StreamFilter.ALL
    }

    val dayGroups = remember(uiState.tab, uiState.transactions, uiState.transfers) {
        if (uiState.tab == ManageTab.TRANSFERS) {
            buildTransferDayGroups(uiState.transfers)
        } else {
            buildTransactionDayGroups(uiState.transactions)
        }
    }

    val extraSummary = buildList {
        if (uiState.timeRange != TimeFilter.ALL && uiState.timeRange != TimeFilter.THIS_MONTH) {
            val window = uiState.customWindow
            if (uiState.timeRange == TimeFilter.CUSTOM && window != null) {
                add(customWindowLabel(window.first, window.second))
            } else {
                add(timeFilterLabel(uiState.timeRange))
            }
        }
        when (val af = uiState.accountFilter) {
            AccountFilter.All -> Unit
            AccountFilter.Unspecified -> add("未指定账户")
            is AccountFilter.Specific -> {
                uiState.accounts.firstOrNull { it.id == af.accountId }?.name?.let { add(it) }
            }
        }
        if (uiState.uncategorizedOnly) add("未分类")
        if (uiState.selectedTagIds.isNotEmpty()) add("标签(${uiState.selectedTagIds.size})")
    }.joinToString(" · ").ifBlank { null }

    val streamState = LedgerStreamUiState(
        weekCode = currentIsoWeekCode(),
        activeFilter = activeFilter,
        dayGroups = dayGroups,
        expandedId = expandedId,
        searchQuery = uiState.keyword,
        filterMenuExpanded = filterMenuExpanded,
        loading = uiState.loading,
        hasMore = uiState.hasMore,
        selectionMode = uiState.selectionMode,
        selectedIds = uiState.selectedTransactionIds,
        activeExtraFilterSummary = extraSummary,
        emptyHint = if (activeFilter == StreamFilter.ALL && uiState.keyword.isBlank()) {
            "还没有记录，点左侧「记」记第一笔"
        } else {
            "当前筛选下暂无记录"
        },
    )

    LedgerStreamContent(
        state = streamState,
        onNavSelect = onNavSelect,
        onFilterSelect = { filter ->
            when (filter) {
                StreamFilter.ALL -> {
                    viewModel.selectTab(ManageTab.TRANSACTIONS)
                    viewModel.selectTypeFilter(null)
                }
                StreamFilter.EXPENSE -> {
                    viewModel.selectTab(ManageTab.TRANSACTIONS)
                    viewModel.selectTypeFilter(TransactionType.EXPENSE)
                }
                StreamFilter.INCOME -> {
                    viewModel.selectTab(ManageTab.TRANSACTIONS)
                    viewModel.selectTypeFilter(TransactionType.INCOME)
                }
                StreamFilter.TRANSFER -> {
                    viewModel.selectTab(ManageTab.TRANSFERS)
                }
            }
            expandedId = null
            filterMenuExpanded = false
        },
        onBubbleClick = { id ->
            if (uiState.selectionMode) {
                viewModel.toggleTransactionSelection(id)
            } else {
                expandedId = if (expandedId == id) null else id
            }
        },
        onToggleFilterMenu = { filterMenuExpanded = !filterMenuExpanded },
        onSearchQueryChange = { q ->
            if (uiState.tab == ManageTab.TRANSFERS) {
                viewModel.selectTab(ManageTab.TRANSACTIONS)
            }
            viewModel.onKeywordChange(q)
        },
        onSearchSubmit = {
            keyboardController?.hide()
            focusManager.clearFocus()
        },
        onClearFilters = {
            viewModel.selectTab(ManageTab.TRANSACTIONS)
            viewModel.selectTypeFilter(null)
            viewModel.selectTimeRange(TimeFilter.THIS_MONTH)
            viewModel.selectAccountFilter(AccountFilter.All)
            viewModel.clearTagSelection()
            if (uiState.uncategorizedOnly) viewModel.toggleUncategorizedOnly()
            viewModel.onKeywordChange("")
            expandedId = null
        },
        onExtraFilterClick = { action ->
            filterMenuExpanded = false
            when (action) {
                "时间" -> showTimeSheet = true
                "账户" -> showAccountSheet = true
                "标签" -> showTagSheet = true
                "批量整理" -> {
                    viewModel.selectTab(ManageTab.TRANSACTIONS)
                    viewModel.enterSelectionMode()
                }
            }
        },
        onEditBubble = { item ->
            if (item.isTransfer) onEditTransfer(item.id) else onEditTransaction(item.id)
        },
        onDeleteBubble = { item ->
            if (item.isTransfer) {
                uiState.transfers.firstOrNull { it.id == item.id }?.let(viewModel::requestDeleteTransfer)
            } else {
                uiState.transactions.firstOrNull { it.id == item.id }?.let(viewModel::requestDelete)
            }
        },
        onLoadMore = viewModel::loadMore,
        onExitSelection = viewModel::exitSelectionMode,
        onToggleSelectAll = viewModel::toggleSelectAllVisible,
        onBatchTag = { showBatchTagSheet = true },
        onBatchAccount = { showBatchAccountSheet = true },
        onBatchDelete = viewModel::requestBatchDelete,
        isDarkTheme = isDarkTheme,
        onToggleTheme = onToggleTheme,
        embeddedInSpine = embeddedInSpine,
        dockPopover = {
            if (showTimeSheet) {
                val timeOptions = listOf(
                    SwissPopoverOption<TimeFilter?>(TimeFilter.ALL, timeFilterLabel(TimeFilter.ALL), uiState.timeRange == TimeFilter.ALL),
                    SwissPopoverOption<TimeFilter?>(TimeFilter.LAST_7_DAYS, timeFilterLabel(TimeFilter.LAST_7_DAYS), uiState.timeRange == TimeFilter.LAST_7_DAYS),
                    SwissPopoverOption<TimeFilter?>(TimeFilter.LAST_30_DAYS, timeFilterLabel(TimeFilter.LAST_30_DAYS), uiState.timeRange == TimeFilter.LAST_30_DAYS),
                    SwissPopoverOption<TimeFilter?>(TimeFilter.THIS_MONTH, timeFilterLabel(TimeFilter.THIS_MONTH), uiState.timeRange == TimeFilter.THIS_MONTH),
                    SwissPopoverOption<TimeFilter?>(null, "自选日期范围…", uiState.timeRange == TimeFilter.CUSTOM),
                )
                SwissAnchoredPopoverMenu(
                    expanded = true,
                    onDismissRequest = { showTimeSheet = false },
                    options = timeOptions,
                    onSelect = { target ->
                        showTimeSheet = false
                        if (target == null) {
                            showDateRangeSheet = true
                        } else {
                            viewModel.selectTimeRange(target)
                        }
                    },
                )
            }
            if (showAccountSheet) {
                val options = buildList<SwissPopoverOption<AccountFilter>> {
                    add(SwissPopoverOption(AccountFilter.All, "全部账户", uiState.accountFilter == AccountFilter.All))
                    uiState.accounts.forEach { acc ->
                        val target = AccountFilter.Specific(acc.id)
                        add(SwissPopoverOption(target, acc.name, uiState.accountFilter == target))
                    }
                    add(SwissPopoverOption(AccountFilter.Unspecified, "未指定", uiState.accountFilter == AccountFilter.Unspecified))
                }
                SwissAnchoredPopoverMenu(
                    expanded = true,
                    onDismissRequest = { showAccountSheet = false },
                    options = options,
                    onSelect = { target ->
                        viewModel.selectAccountFilter(target)
                        showAccountSheet = false
                    },
                )
            }
            if (showBatchAccountSheet) {
                SwissAccountPopoverMenu(
                    expanded = true,
                    onDismissRequest = { showBatchAccountSheet = false },
                    accounts = uiState.accounts,
                    selectedAccountId = null,
                    allowUnspecified = true,
                    unspecifiedLabel = "设为未指定",
                    onSelect = { id ->
                        showBatchAccountSheet = false
                        viewModel.batchAssignAccount(id)
                    },
                )
            }
        },
    )

    val tokens = YunayuTheme.tokens

    // 单笔删除确认
    uiState.pendingDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            containerColor = tokens.colors.paperPure,
            shape = tokens.shapes.sharp,
            title = { Text("确认删除这笔记录", style = tokens.typography.tileTitle, color = tokens.colors.inkPrimary) },
            text = {
                Text(
                    text = "金额 ¥${formatCents(tx.amountCents)}，删除后无法恢复。",
                    style = tokens.typography.body,
                    color = tokens.colors.inkSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text("删除", style = tokens.typography.bodyStrong, color = tokens.colors.alertInk)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) {
                    Text("取消", style = tokens.typography.body, color = tokens.colors.inkSecondary)
                }
            },
        )
    }

    uiState.pendingTransferDelete?.let { tf ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDeleteTransfer,
            containerColor = tokens.colors.paperPure,
            shape = tokens.shapes.sharp,
            title = { Text("确认删除这笔转账", style = tokens.typography.tileTitle, color = tokens.colors.inkPrimary) },
            text = {
                Text(
                    text = "${tf.fromAccountName} → ${tf.toAccountName} ¥${formatCents(tf.amountCents)}",
                    style = tokens.typography.body,
                    color = tokens.colors.inkSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeleteTransfer) {
                    Text("删除", style = tokens.typography.bodyStrong, color = tokens.colors.alertInk)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDeleteTransfer) {
                    Text("取消", style = tokens.typography.body, color = tokens.colors.inkSecondary)
                }
            },
        )
    }

    if (uiState.pendingBatchDelete) {
        AlertDialog(
            onDismissRequest = viewModel::cancelBatchDelete,
            containerColor = tokens.colors.paperPure,
            shape = tokens.shapes.sharp,
            title = { Text("确认批量删除", style = tokens.typography.tileTitle, color = tokens.colors.inkPrimary) },
            text = {
                Text(
                    text = "将删除选中的 ${uiState.selectedTransactionIds.size} 笔记录，删除后无法恢复。",
                    style = tokens.typography.body,
                    color = tokens.colors.inkSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmBatchDelete) {
                    Text("删除", style = tokens.typography.bodyStrong, color = tokens.colors.alertInk)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelBatchDelete) {
                    Text("取消", style = tokens.typography.body, color = tokens.colors.inkSecondary)
                }
            },
        )
    }

    if (showDateRangeSheet) {
        YunayuDateRangeSheet(
            onConfirm = { start, end ->
                viewModel.applyCustomDateRange(start, end)
                showDateRangeSheet = false
            },
            onDismiss = { showDateRangeSheet = false },
        )
    }

    if (showTagSheet) {
        SwissTagPickerDialog(
            title = "筛选标签",
            allTagsByRoot = uiState.allTagsByRoot,
            selectedIds = uiState.selectedTagIds,
            selectableRoots = true,
            multiSelect = true,
            headerActionLabel = if (uiState.uncategorizedOnly) "取消未分类" else "仅未分类",
            onHeaderAction = {
                viewModel.toggleUncategorizedOnly()
                showTagSheet = false
            },
            onClearSelection = viewModel::clearTagSelection,
            onToggleSelect = { id -> viewModel.toggleTagSelection(id) },
            onDismiss = { showTagSheet = false },
        )
    }

    if (showBatchTagSheet) {
        SwissTagPickerDialog(
            title = "批量修改分类",
            allTagsByRoot = uiState.allTagsByRoot,
            selectedIds = emptySet(),
            onToggleSelect = { tagId ->
                showBatchTagSheet = false
                viewModel.batchAssignTag(tagId)
            },
            onDismiss = { showBatchTagSheet = false },
        )
    }
}

private fun buildTransactionDayGroups(transactions: List<RecentTransaction>): List<StreamDayGroup> {
    if (transactions.isEmpty()) return emptyList()
    // 自上而下聊天顺序：日期升序，同日按时间升序
    return transactions
        .sortedBy { it.occurredAt }
        .groupBy { localDateOf(it.occurredAt) }
        .entries
        .sortedBy { it.key }
        .map { (date, list) ->
            val dayExp = list.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
            val dayInc = list.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
            val header = buildList {
                add(formatStreamDate(date))
                if (dayExp > 0L) add("支 ¥${formatCents(dayExp)}")
                if (dayInc > 0L) add("收 ¥${formatCents(dayInc)}")
            }.joinToString(" · ")
            StreamDayGroup(
                headerText = header,
                items = list.map { tx ->
                    val isIncome = tx.type == TransactionType.INCOME
                    val title = tx.note?.takeIf { it.isNotBlank() } ?: tx.tagName ?: "未分类"
                    val sign = if (isIncome) "+¥" else "-¥"
                    val meta = listOfNotNull(
                        formatClock(tx.occurredAt),
                        tx.accountName,
                    ).joinToString(" · ")
                    val cat = tx.tagName ?: "未分类"
                    val kindLabel = if (isIncome) "收入" else "支出"
                    StreamBubbleItem(
                        id = tx.id,
                        kind = if (isIncome) BubbleKind.INCOME else BubbleKind.EXPENSE,
                        note = title,
                        amountText = "$sign${formatCents(tx.amountCents)}",
                        metaText = meta,
                        expandedDetail = "分类：$cat · $kindLabel",
                    )
                },
            )
        }
}

private fun buildTransferDayGroups(transfers: List<TransferRow>): List<StreamDayGroup> {
    if (transfers.isEmpty()) return emptyList()
    return transfers
        .sortedBy { it.occurredAt }
        .groupBy { localDateOf(it.occurredAt) }
        .entries
        .sortedBy { it.key }
        .map { (date, list) ->
            StreamDayGroup(
                headerText = "${formatStreamDate(date)} · 转账 ${list.size} 笔",
                items = list.map { tf ->
                    val title = tf.note?.takeIf { it.isNotBlank() }
                        ?: "${tf.fromAccountName} → ${tf.toAccountName}"
                    StreamBubbleItem(
                        id = tf.id,
                        kind = BubbleKind.TRANSFER,
                        note = title,
                        amountText = "⇄ ¥${formatCents(tf.amountCents)}",
                        metaText = "${formatClock(tf.occurredAt)} · 不计收支",
                        expandedDetail = "${tf.fromAccountName} → ${tf.toAccountName} · 不影响本周预算",
                        isTransfer = true,
                    )
                },
            )
        }
}

private fun formatStreamDate(date: LocalDate): String {
    val mm = date.monthValue.toString().padStart(2, '0')
    val dd = date.dayOfMonth.toString().padStart(2, '0')
    val wk = WEEKDAY_LABELS[date.dayOfWeek.value - 1]
    return "$mm.$dd $wk"
}

private fun customWindowLabel(startMs: Long, endMs: Long): String {
    val start = localDateOf(startMs)
    val endInclusive = localDateOf((endMs - 1L).coerceAtLeast(startMs))
    val fmt: (LocalDate) -> String = { d ->
        val mm = d.monthValue.toString().padStart(2, '0')
        val dd = d.dayOfMonth.toString().padStart(2, '0')
        "$mm.$dd"
    }
    return if (start == endInclusive) fmt(start) else "${fmt(start)}–${fmt(endInclusive)}"
}

private fun timeFilterLabel(filter: TimeFilter): String = when (filter) {
    TimeFilter.ALL -> "全部时间"
    TimeFilter.LAST_7_DAYS -> "近 7 天"
    TimeFilter.LAST_30_DAYS -> "近 30 天"
    TimeFilter.THIS_MONTH -> "本月"
    TimeFilter.CUSTOM -> "自选日期"
}
