package com.expfal.yunayu.ui.screen.stream

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.ui.component.BubbleKind
import com.expfal.yunayu.ui.component.StreamBubbleCard
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissSpineScaffold
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartImeOrNavBottomPadding
import kotlinx.coroutines.launch

/** 「流」筛选类型。 */
enum class StreamFilter(val label: String) {
    ALL("全部"),
    EXPENSE("支出"),
    INCOME("收入"),
    TRANSFER("转账"),
}

/** 单条气泡记录。 */
data class StreamBubbleItem(
    val id: Long,
    val kind: BubbleKind,
    val note: String,
    val amountText: String,
    val metaText: String,
    val expandedDetail: String,
    val isTransfer: Boolean = false,
)

/** 按日期分组的气泡列表。 */
data class StreamDayGroup(
    val headerText: String,
    val items: List<StreamBubbleItem>,
    val dayKey: Long = Long.MIN_VALUE,
)

/** 切片 2A：「流」无状态 UI 快照（聊天底部搜索栏 + `+` 筛选菜单）。 */
data class LedgerStreamUiState(
    val weekCode: String,
    val activeFilter: StreamFilter,
    val dayGroups: List<StreamDayGroup>,
    val expandedId: Long? = null,
    val searchQuery: String = "",
    val filterMenuExpanded: Boolean = false,
    val loading: Boolean = false,
    val hasMore: Boolean = false,
    val selectionMode: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val activeExtraFilterSummary: String? = null,
    val emptyHint: String = "当前筛选下暂无记录",
)

/** 切片 2A：自上而下聊天顺序气泡流 + 底部备注搜索栏与展开筛选菜单。 */
@Composable
fun LedgerStreamContent(
    state: LedgerStreamUiState,
    onNavSelect: (SwissNavDestination) -> Unit,
    onFilterSelect: (StreamFilter) -> Unit,
    onBubbleClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onToggleFilterMenu: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onSearchSubmit: () -> Unit = {},
    onClearFilters: () -> Unit = {},
    onExtraFilterClick: (String) -> Unit = {},
    onEditBubble: ((StreamBubbleItem) -> Unit)? = null,
    onDeleteBubble: ((StreamBubbleItem) -> Unit)? = null,
    onRepeatBubble: ((StreamBubbleItem) -> Unit)? = null,
    swipeEnabled: Boolean = true,
    onLoadMore: (() -> Unit)? = null,
    onExitSelection: () -> Unit = {},
    onToggleSelectAll: () -> Unit = {},
    onBatchTag: () -> Unit = {},
    onBatchAccount: () -> Unit = {},
    onBatchDelete: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    dockPopover: @Composable () -> Unit = {},
    embeddedInSpine: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val hasActiveCondition = state.activeFilter != StreamFilter.ALL ||
        state.searchQuery.isNotBlank() ||
        !state.activeExtraFilterSummary.isNullOrBlank()
    val showTopBar = state.selectionMode || hasActiveCondition
    val totalLazyItems = (if (state.hasMore && onLoadMore != null && !state.selectionMode) 1 else 0) +
        state.dayGroups.sumOf { 1 + it.items.size }
    val lastRecordKey = state.dayGroups.lastOrNull()?.items?.lastOrNull()?.let { "${it.isTransfer}-${it.id}" }
    val recordCount = state.dayGroups.sumOf { it.items.size }

    val isAtBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf true
            lastVisible.index >= info.totalItemsCount - 1
        }
    }
    var previousScrollSnapshot by remember { mutableStateOf<StreamScrollSnapshot?>(null) }
    var lastObservedAtBottom by remember { mutableStateOf(true) }
    val currentScrollSnapshot = StreamScrollSnapshot(
        filter = state.activeFilter,
        query = state.searchQuery,
        extraSummary = state.activeExtraFilterSummary,
        loading = state.loading,
        totalLazyItems = totalLazyItems,
        lastRecordKey = lastRecordKey,
        recordCount = recordCount,
    )

    // 仅在首屏加载、筛选切换或原本处于底部时收到新记录后滚底；删除与加载更早记录保持阅读位置
    LaunchedEffect(currentScrollSnapshot) {
        val decision = streamScrollDecision(
            previous = previousScrollSnapshot,
            current = currentScrollSnapshot,
            wasNearBottom = lastObservedAtBottom,
        )
        previousScrollSnapshot = currentScrollSnapshot
        when (decision) {
            StreamScrollDecision.NONE -> Unit
            StreamScrollDecision.JUMP_TO_BOTTOM -> {
                listState.scrollToItem(currentScrollSnapshot.totalLazyItems - 1)
            }
            StreamScrollDecision.ANIMATE_TO_BOTTOM -> {
                listState.animateScrollToItem(currentScrollSnapshot.totalLazyItems - 1)
            }
        }
    }

    LaunchedEffect(isAtBottom) {
        lastObservedAtBottom = isAtBottom
    }

    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(tokens.colors.canvasStone)) {
            when {
                state.selectionMode -> {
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
                        Text(
                            text = "已选 ${state.selectedIds.size} 笔",
                            style = tokens.typography.bodyStrong,
                            color = tokens.colors.inkPrimary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = "全选",
                                style = tokens.typography.metaStrong,
                                color = tokens.colors.inkPrimary,
                                modifier = Modifier.clickable(onClick = onToggleSelectAll),
                            )
                            Text(
                                text = "取消",
                                style = tokens.typography.metaStrong,
                                color = tokens.colors.inkSecondary,
                                modifier = Modifier.clickable(onClick = onExitSelection),
                            )
                        }
                    }
                    HorizontalDivider(color = tokens.colors.dividerWarm)
                }
                hasActiveCondition -> {
                    ActiveConditionBar(
                        filter = state.activeFilter,
                        query = state.searchQuery,
                        extraSummary = state.activeExtraFilterSummary,
                        onClear = onClearFilters,
                    )
                }
            }

            // 中部气泡区 + 锚定底部的筛选菜单浮层
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    state.loading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "加载中…",
                                style = tokens.typography.body,
                                color = tokens.colors.inkMuted,
                            )
                        }
                    }
                    state.dayGroups.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = state.emptyHint,
                                style = tokens.typography.body,
                                color = tokens.colors.inkMuted,
                            )
                        }
                    }
                    else -> {
                        val listTop = 10.dp
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                top = listTop,
                                end = 14.dp,
                                bottom = 12.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (state.hasMore && onLoadMore != null && !state.selectionMode) {
                                item(key = "load-more-stream") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp)
                                            .streamAnimateItem(this),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "加载更早记录",
                                            style = tokens.typography.metaStrong,
                                            color = tokens.colors.inkSecondary,
                                            modifier = Modifier
                                                .clip(tokens.shapes.sharp)
                                                .background(tokens.colors.paperHeader)
                                                .clickable(onClick = onLoadMore)
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                            state.dayGroups.forEach { group ->
                                item(key = streamHeaderKey(group)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp, bottom = 2.dp)
                                            .streamAnimateItem(this),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(1.dp)
                                                .background(tokens.colors.dividerSubtle),
                                        )
                                        Text(
                                            text = group.headerText,
                                            style = tokens.typography.metaMono,
                                            color = tokens.colors.inkSecondary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(1.dp)
                                                .background(tokens.colors.dividerSubtle),
                                        )
                                    }
                                }
                                items(group.items, key = { "${it.isTransfer}-${it.id}" }) { item ->
                                    val alignment = when (item.kind) {
                                        BubbleKind.EXPENSE -> Alignment.CenterStart
                                        BubbleKind.INCOME -> Alignment.CenterEnd
                                        BubbleKind.TRANSFER -> Alignment.Center
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .streamAnimateItem(this),
                                    ) {
                                        StreamSwipeBubble(
                                            enabled = swipeEnabled,
                                            bubbleAlignment = alignment,
                                            onRepeat = onRepeatBubble?.let { cb -> { cb(item) } },
                                            onDelete = onDeleteBubble?.let { cb -> { cb(item) } },
                                        ) {
                                            StreamBubbleCard(
                                                kind = item.kind,
                                                title = item.note,
                                                amountText = item.amountText,
                                                metaText = item.metaText,
                                                expanded = !state.selectionMode && state.expandedId == item.id,
                                                expandedDetail = item.expandedDetail,
                                                onClick = { onBubbleClick(item.id) },
                                                onEdit = onEditBubble?.let { cb -> { cb(item) } },
                                                onDelete = onDeleteBubble?.let { cb -> { cb(item) } },
                                                selected = state.selectionMode && item.id in state.selectedIds,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!isAtBottom && !state.filterMenuExpanded && !state.selectionMode && totalLazyItems > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 12.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tokens.colors.paperPure)
                            .border(tokens.dimens.borderFocus, tokens.colors.inkPrimary, CircleShape)
                            .semantics { contentDescription = "回到底部最新记录" }
                            .clickable(role = Role.Button) {
                                scope.launch { listState.animateScrollToItem(totalLazyItems - 1) }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.size(16.dp)) {
                            val stroke = 2.dp.toPx()
                            val cx = size.width / 2f
                            val topY = size.height * 0.16f
                            val botY = size.height * 0.84f
                            val headW = size.width * 0.30f
                            val headY = size.height * 0.56f
                            drawLine(tokens.colors.inkPrimary, Offset(cx, topY), Offset(cx, botY), stroke, StrokeCap.Round)
                            val arrowHead = Path().apply {
                                moveTo(cx - headW, headY)
                                lineTo(cx, botY)
                                lineTo(cx + headW, headY)
                            }
                            drawPath(
                                path = arrowHead,
                                color = tokens.colors.inkPrimary,
                                style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                    }
                }

                if (state.filterMenuExpanded && !state.selectionMode) {
                    StreamFilterMenuCard(
                        activeFilter = state.activeFilter,
                        onFilterSelect = onFilterSelect,
                        onExtraFilterClick = onExtraFilterClick,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 4.dp),
                ) {
                    dockPopover()
                }
            }

            // 底部聊天操作栏 或 多选批量操作条
            HorizontalDivider(color = tokens.colors.dividerWarm)
            if (state.selectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.paperHeader)
                        .padding(
                            start = 12.dp,
                            top = 10.dp,
                            end = 12.dp,
                            bottom = smartImeOrNavBottomPadding(imeExtra = 8.dp, navExtra = 4.dp, fallback = 12.dp),
                        ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "改分类" to onBatchTag,
                        "改账户" to onBatchAccount,
                    ).forEach { (label, action) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(tokens.shapes.sharp)
                                .background(tokens.colors.surfaceMuted)
                                .clickable(enabled = state.selectedIds.isNotEmpty(), onClick = action)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = tokens.typography.metaStrong,
                                color = if (state.selectedIds.isNotEmpty()) {
                                    tokens.colors.inkPrimary
                                } else {
                                    tokens.colors.inkMuted
                                },
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(tokens.shapes.sharp)
                            .background(tokens.colors.alertBadgeBg)
                            .clickable(enabled = state.selectedIds.isNotEmpty(), onClick = onBatchDelete)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "删除",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.alertBadgeFg,
                        )
                    }
                }
            } else {
                StreamComposerBar(
                    query = state.searchQuery,
                    menuExpanded = state.filterMenuExpanded,
                    hasFilter = state.activeFilter != StreamFilter.ALL ||
                        !state.activeExtraFilterSummary.isNullOrBlank(),
                    onToggleMenu = onToggleFilterMenu,
                    onQueryChange = onSearchQueryChange,
                    onSubmit = onSearchSubmit,
                )
            }
        }
    }
    if (embeddedInSpine) {
        body()
    } else {
        SwissSpineScaffold(
            active = SwissNavDestination.STREAM,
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
private fun ActiveConditionBar(
    filter: StreamFilter,
    query: String,
    extraSummary: String?,
    onClear: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val summary = buildList {
        if (filter != StreamFilter.ALL) add(filter.label)
        if (!extraSummary.isNullOrBlank()) add(extraSummary)
        if (query.isNotBlank()) add("“${query.trim()}”")
    }.joinToString(" · ")
    Column(modifier = Modifier.fillMaxWidth()) {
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
            Text(
                text = "筛选：$summary",
                style = tokens.typography.metaMono.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "清除 ×",
                style = tokens.typography.metaStrong,
                color = tokens.colors.inkSecondary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.clickable(onClick = onClear),
            )
        }
        HorizontalDivider(color = tokens.colors.dividerWarm)
    }
}

@Composable
private fun StreamFilterMenuCard(
    activeFilter: StreamFilter,
    onFilterSelect: (StreamFilter) -> Unit,
    onExtraFilterClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.inkPrimary),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "条目类型",
                style = tokens.typography.metaStrong,
                color = tokens.colors.inkSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StreamFilter.entries.forEach { filter ->
                    val isSelected = activeFilter == filter
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(tokens.shapes.sharp)
                            .background(if (isSelected) tokens.colors.inkPrimary else tokens.colors.surfaceMuted)
                            .clickable { onFilterSelect(filter) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = filter.label,
                            style = tokens.typography.metaStrong.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isSelected) tokens.colors.inkOnDark else tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            HorizontalDivider(color = tokens.colors.dividerSoft)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("时间", "账户", "标签", "批量整理").forEach { extra ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(tokens.shapes.sharp)
                            .background(tokens.colors.surfaceMuted)
                            .clickable { onExtraFilterClick(extra) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = extra,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamComposerBar(
    query: String,
    menuExpanded: Boolean,
    hasFilter: Boolean,
    onToggleMenu: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val canSubmit = query.isNotBlank()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.colors.paperHeader)
            .padding(
                start = 12.dp,
                top = 8.dp,
                end = 12.dp,
                bottom = smartImeOrNavBottomPadding(imeExtra = 8.dp, navExtra = 4.dp, fallback = 12.dp),
            ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 左侧独立正圆 + 键（展开变 ×）
        val plusBg = when {
            menuExpanded -> tokens.colors.inkPrimary
            hasFilter -> tokens.colors.inkPrimary
            else -> tokens.colors.paperPure
        }
        val plusFg = when {
            menuExpanded || hasFilter -> tokens.colors.inkOnDark
            else -> tokens.colors.inkPrimary
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(plusBg)
                .border(width = tokens.dimens.borderFocus, color = tokens.colors.inkPrimary, shape = CircleShape)
                .semantics { contentDescription = if (menuExpanded) "收起筛选菜单" else "展开筛选菜单" }
                .clickable(role = Role.Button, onClick = onToggleMenu),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(14.dp)) {
                val stroke = 2.dp.toPx()
                val c = Offset(size.width / 2f, size.height / 2f)
                if (menuExpanded) {
                    val d = size.minDimension * 0.36f
                    drawLine(plusFg, Offset(c.x - d, c.y - d), Offset(c.x + d, c.y + d), stroke, StrokeCap.Round)
                    drawLine(plusFg, Offset(c.x + d, c.y - d), Offset(c.x - d, c.y + d), stroke, StrokeCap.Round)
                } else {
                    val r = size.minDimension * 0.44f
                    drawLine(plusFg, Offset(c.x - r, c.y), Offset(c.x + r, c.y), stroke, StrokeCap.Round)
                    drawLine(plusFg, Offset(c.x, c.y - r), Offset(c.x, c.y + r), stroke, StrokeCap.Round)
                }
            }
        }

        // 居中备注搜索输入框
        Box(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.colors.surfaceMuted)
                .border(
                    width = tokens.dimens.borderCard,
                    color = tokens.colors.cardBorder,
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "搜索备注...",
                    style = tokens.typography.body,
                    color = tokens.colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = tokens.typography.body.copy(color = tokens.colors.inkPrimary),
                cursorBrush = SolidColor(tokens.colors.inkPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { if (canSubmit) onSubmit() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // 右侧独立正圆 ↑ 发送键（有输入高亮单黄+黑框；为空淡化不可触发）
        val sendBg = if (canSubmit) tokens.colors.volt else tokens.colors.surfaceMuted
        val sendBorder = if (canSubmit) tokens.colors.voltStroke else tokens.colors.cardBorder
        val sendBorderWidth = if (canSubmit) tokens.dimens.borderFocus else tokens.dimens.borderCard
        val sendFg = if (canSubmit) tokens.colors.voltStroke else tokens.colors.inkMuted
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(sendBg)
                .border(width = sendBorderWidth, color = sendBorder, shape = CircleShape)
                .semantics { contentDescription = "检索备注" }
                .clickable(enabled = canSubmit, role = Role.Button, onClick = onSubmit),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val stroke = 2.dp.toPx()
                val cx = size.width / 2f
                val topY = size.height * 0.16f
                val botY = size.height * 0.84f
                val headW = size.width * 0.30f
                val headY = size.height * 0.44f
                drawLine(sendFg, Offset(cx, botY), Offset(cx, topY), stroke, StrokeCap.Round)
                val arrowHead = Path().apply {
                    moveTo(cx - headW, headY)
                    lineTo(cx, topY)
                    lineTo(cx + headW, headY)
                }
                drawPath(
                    path = arrowHead,
                    color = sendFg,
                    style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}
