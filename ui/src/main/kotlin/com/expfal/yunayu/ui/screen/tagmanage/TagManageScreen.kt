package com.expfal.yunayu.ui.screen.tagmanage

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.domain.model.ExpenseSeedTags
import com.expfal.yunayu.domain.model.IncomeTags
import com.expfal.yunayu.domain.model.Tag
import com.expfal.yunayu.domain.model.TagDeleteImpact
import com.expfal.yunayu.ui.component.CategoryBadge
import com.expfal.yunayu.ui.component.SWISS_FEEDBACK_AUTO_DISMISS_MS
import com.expfal.yunayu.ui.component.SwissDangerConfirmDialog
import com.expfal.yunayu.ui.component.SwissDialogDangerRow
import com.expfal.yunayu.ui.component.SwissFeedbackMessage
import com.expfal.yunayu.ui.component.SwissFeedbackStrip
import com.expfal.yunayu.ui.component.SwissFormDialogShell
import com.expfal.yunayu.ui.component.drawSwissLeftAnchor
import com.expfal.yunayu.ui.component.swissOutlinedTextFieldColors
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding
import com.expfal.yunayu.ui.util.ReorderSlot
import com.expfal.yunayu.ui.util.moveItem
import com.expfal.yunayu.ui.util.reorderTargetBySlots
import kotlinx.coroutines.delay

/** 判定某标签是否会在每次冷启动时被自动补齐重建（仅以父根名 + 标签名为准）。 */
internal fun respawnsOnColdStart(rootName: String, tagName: String): Boolean =
    (rootName == IncomeTags.INCOME_ROOT_NAME && tagName in IncomeTags.INCOME_SEED_SUB_TAGS) ||
        (rootName == ExpenseSeedTags.LIFE_ROOT_NAME && tagName in ExpenseSeedTags.ENSURE_LIFE_CHILDREN)

private val LongSetSaver = Saver<Set<Long>, LongArray>(
    save = { it.toLongArray() },
    restore = { it.toSet() },
)

/** 扁平列表项：分组头、编目行、排序行、空分组占位、组尾添加行与组间距。 */
private sealed interface TagListItem {
    val key: Any
    val contentType: String

    data class Header(
        val root: Tag,
        val groupIndex: Int,
        val childCount: Int,
        val expanded: Boolean,
    ) : TagListItem {
        override val key: Any get() = "header-${root.id}"
        override val contentType: String get() = "header"
    }

    data class EmptyGroup(
        val rootId: Long,
        val hasBottomBorder: Boolean,
    ) : TagListItem {
        override val key: Any get() = "empty-$rootId"
        override val contentType: String get() = "empty"
    }

    data class Child(
        val tag: Tag,
        val parentId: Long,
        val index: Int,
        val totalCount: Int,
        val isFirst: Boolean,
        val isLast: Boolean,
        val isIncome: Boolean,
    ) : TagListItem {
        override val key: Any get() = tag.id
        override val contentType: String get() = "child"
    }

    data class GroupAdd(
        val root: Tag,
    ) : TagListItem {
        override val key: Any get() = "add-${root.id}"
        override val contentType: String get() = "group-add"
    }

    data class GroupSpacer(
        val rootId: Long,
    ) : TagListItem {
        override val key: Any get() = "spacer-$rootId"
        override val contentType: String get() = "spacer"
    }
}

private fun flattenCatalogItems(
    roots: List<Tag>,
    childrenByRoot: Map<Long, List<Tag>>,
    expandedRootIds: Set<Long>,
    sortMode: Boolean,
    draggingParentId: Long?,
    draggingList: List<Tag>,
): List<TagListItem> = buildList {
    roots.forEachIndexed { groupIndex, root ->
        val children = if (draggingParentId == root.id) {
            draggingList
        } else {
            childrenByRoot[root.id].orEmpty()
        }
        val expanded = root.id in expandedRootIds
        val isIncome = root.name == IncomeTags.INCOME_ROOT_NAME
        add(
            TagListItem.Header(
                root = root,
                groupIndex = groupIndex,
                childCount = children.size,
                expanded = expanded,
            ),
        )
        if (expanded) {
            if (children.isEmpty()) {
                add(TagListItem.EmptyGroup(rootId = root.id, hasBottomBorder = sortMode))
            } else {
                children.forEachIndexed { index, tag ->
                    add(
                        TagListItem.Child(
                            tag = tag,
                            parentId = root.id,
                            index = index,
                            totalCount = children.size,
                            isFirst = index == 0,
                            isLast = index == children.lastIndex,
                            isIncome = isIncome,
                        ),
                    )
                }
            }
            if (!sortMode) {
                add(TagListItem.GroupAdd(root = root))
            }
        }
        if (groupIndex < roots.lastIndex) {
            add(TagListItem.GroupSpacer(rootId = root.id))
        }
    }
}

/**
 * 「标签管理」：瑞士白黑建筑编目风格，折叠分组 + 动态行高 + 排序模式 + 复用共享瑞士弹窗壳。
 */
@Composable
fun TagManageScreen(
    onBack: () -> Unit,
    viewModel: TagManageViewModel = viewModel(),
    embedded: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var sortMode by rememberSaveable { mutableStateOf(false) }
    var expandedRootIds by rememberSaveable(stateSaver = LongSetSaver) { mutableStateOf(emptySet()) }
    var showRootPicker by rememberSaveable { mutableStateOf(false) }
    var addRootId by rememberSaveable { mutableStateOf<Long?>(null) }
    var addSubmitted by rememberSaveable { mutableStateOf(false) }
    var pendingExpandRootId by rememberSaveable { mutableStateOf<Long?>(null) }
    var feedbackSeq by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<SwissFeedbackMessage?>(null) }

    val addRoot = addRootId?.let { id -> uiState.roots.firstOrNull { it.id == id } }
    LaunchedEffect(addRootId, uiState.roots, uiState.loading) {
        if (!uiState.loading && addRootId != null && addRoot == null) {
            addRootId = null
        }
    }

    val handleBack = remember(viewModel, onBack) {
        {
            viewModel.cancelDelete()
            viewModel.dismissRename()
            viewModel.clearError()
            onBack()
        }
    }
    if (!embedded) {
        BackHandler(enabled = !sortMode) {
            if (!uiState.busy) handleBack()
        }
    }
    BackHandler(enabled = sortMode) {
        if (!uiState.busy) sortMode = false
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            feedbackSeq += 1
            feedback = when (event) {
                TagManageEvent.Renamed -> SwissFeedbackMessage("已保存", isError = false, seq = feedbackSeq)
                TagManageEvent.Deleted -> SwissFeedbackMessage("已删除", isError = false, seq = feedbackSeq)
                TagManageEvent.Failed -> SwissFeedbackMessage(
                    viewModel.uiState.value.errorMessage ?: "操作失败，请重试",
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

    LaunchedEffect(addSubmitted, uiState.busy, uiState.errorMessage) {
        if (addSubmitted && !uiState.busy) {
            if (uiState.errorMessage == null) {
                pendingExpandRootId?.let { id -> expandedRootIds = expandedRootIds + id }
                addRootId = null
            }
            pendingExpandRootId = null
            addSubmitted = false
        }
    }

    val totalChildCount = uiState.childrenByRoot.values.sumOf { it.size }
    LaunchedEffect(uiState.loading, totalChildCount) {
        if (!uiState.loading && sortMode && totalChildCount < 2) {
            sortMode = false
        }
    }

    val effectiveFeedback = if (sortMode && uiState.busy) {
        SwissFeedbackMessage("保存中…", isError = false, seq = -1)
    } else {
        feedback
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
                    .padding(start = 8.dp, top = 2.dp, end = 16.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(tokens.shapes.sharp)
                        .clickable(enabled = !uiState.busy) {
                            if (sortMode) sortMode = false else handleBack()
                        },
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
                    text = "标签管理",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                )
            }
            HorizontalDivider(thickness = tokens.dimens.borderStructural, color = tokens.colors.inkPrimary)
        }

        TagManageContent(
            uiState = uiState,
            sortMode = sortMode,
            expandedRootIds = expandedRootIds,
            feedback = effectiveFeedback,
            onDismissFeedback = {
                if (!(sortMode && uiState.busy)) {
                    feedback = null
                }
            },
            onEnterSortMode = {
                sortMode = true
                expandedRootIds = uiState.roots.map { it.id }.toSet()
            },
            onExitSortMode = {
                if (!uiState.busy) {
                    sortMode = false
                }
            },
            onToggleRoot = { rootId ->
                expandedRootIds = if (rootId in expandedRootIds) {
                    expandedRootIds - rootId
                } else {
                    expandedRootIds + rootId
                }
            },
            onToggleExpandAll = {
                val allIds = uiState.roots.map { it.id }.toSet()
                val allExpanded = uiState.roots.isNotEmpty() && uiState.roots.all { it.id in expandedRootIds }
                expandedRootIds = if (allExpanded) emptySet() else allIds
            },
            onOpenAddRootPicker = {
                if (uiState.roots.isNotEmpty()) {
                    showRootPicker = true
                    viewModel.clearError()
                }
            },
            onOpenAddForRoot = { root ->
                addRootId = root.id
                addSubmitted = false
                viewModel.clearError()
            },
            onEditTag = { tag -> viewModel.requestRename(tag) },
            onMoveUp = { rootId, children, index ->
                if (!uiState.busy && index > 0) {
                    viewModel.onReorder(rootId, moveItem(children, index, index - 1))
                }
            },
            onMoveDown = { rootId, children, index ->
                if (!uiState.busy && index < children.lastIndex) {
                    viewModel.onReorder(rootId, moveItem(children, index, index + 1))
                }
            },
            onReorderCommit = viewModel::onReorder,
            onRetryLoad = viewModel::retryLoad,
            modifier = Modifier.weight(1f),
        )
    }

    if (showRootPicker) {
        TagRootPickerDialog(
            roots = uiState.roots,
            childrenByRoot = uiState.childrenByRoot,
            onSelectRoot = { root ->
                showRootPicker = false
                addRootId = root.id
                addSubmitted = false
                viewModel.clearError()
            },
            onDismiss = { showRootPicker = false },
        )
    }

    addRoot?.let { root ->
        TagAddDialog(
            root = root,
            busy = uiState.busy,
            errorMessage = uiState.errorMessage,
            onConfirm = { name ->
                addSubmitted = true
                pendingExpandRootId = root.id
                viewModel.addSubTag(root.id, name)
            },
            onDismiss = {
                addRootId = null
                addSubmitted = false
                pendingExpandRootId = null
                viewModel.clearError()
            },
        )
    }

    uiState.renamingTag?.let { tag ->
        val rootName = uiState.roots.firstOrNull { it.id == tag.parentId }?.name.orEmpty()
        TagEditDialog(
            tag = tag,
            rootName = rootName,
            busy = uiState.busy,
            errorMessage = uiState.errorMessage,
            onConfirm = { newName -> viewModel.rename(tag.id, newName) },
            onRequestDelete = {
                viewModel.dismissRename()
                viewModel.requestDelete(tag)
            },
            onDismiss = { viewModel.dismissRename() },
        )
    }

    uiState.pendingDelete?.let { (tag, impact) ->
        val rootName = uiState.roots.firstOrNull { it.id == tag.parentId }?.name.orEmpty()
        TagDeleteConfirmDialog(
            tag = tag,
            rootName = rootName,
            impact = impact,
            busy = uiState.busy,
            onConfirm = { viewModel.confirmDelete() },
            onDismiss = { viewModel.cancelDelete() },
        )
    }
}

/** 标签管理页无状态主体，供真实页面与 Preview 共用。 */
@Composable
internal fun TagManageContent(
    uiState: TagManageUiState,
    sortMode: Boolean,
    expandedRootIds: Set<Long>,
    feedback: SwissFeedbackMessage?,
    onDismissFeedback: () -> Unit,
    onEnterSortMode: () -> Unit,
    onExitSortMode: () -> Unit,
    onToggleRoot: (Long) -> Unit,
    onToggleExpandAll: () -> Unit,
    onOpenAddRootPicker: () -> Unit,
    onOpenAddForRoot: (Tag) -> Unit,
    onEditTag: (Tag) -> Unit,
    onMoveUp: (Long, List<Tag>, Int) -> Unit,
    onMoveDown: (Long, List<Tag>, Int) -> Unit,
    onReorderCommit: (Long, List<Tag>) -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    val lazyListState = rememberLazyListState()
    val latestChildren = rememberUpdatedState(uiState.childrenByRoot)
    val latestReorderCommit = rememberUpdatedState(onReorderCommit)
    val dragState = remember(lazyListState) {
        TagDragState(
            lazyListState = lazyListState,
            currentChildren = { latestChildren.value },
            onReorder = { parentId, tags -> latestReorderCommit.value(parentId, tags) },
        )
    }
    var sortAnnouncement by remember { mutableStateOf("") }

    LaunchedEffect(sortMode, expandedRootIds, uiState.childrenByRoot, uiState.busy) {
        if (dragState.itemId != null) {
            dragState.cancel()
        }
    }

    val totalChildCount = remember(uiState.childrenByRoot) {
        uiState.childrenByRoot.values.sumOf { it.size }
    }
    val incomeRoot = remember(uiState.roots) {
        uiState.roots.firstOrNull { it.name == IncomeTags.INCOME_ROOT_NAME }
    }
    val incomeCount = incomeRoot?.let { uiState.childrenByRoot[it.id]?.size ?: 0 } ?: 0
    val expenseCount = totalChildCount - incomeCount
    val allExpanded = uiState.roots.isNotEmpty() && uiState.roots.all { it.id in expandedRootIds }

    Column(modifier = modifier.fillMaxSize()) {
        SwissFeedbackStrip(
            feedback = feedback,
            onDismiss = onDismissFeedback,
        )

        if (sortAnnouncement.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(0.dp)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = sortAnnouncement
                    },
            )
        }

        TagMasthead(
            sortMode = sortMode,
            rootCount = uiState.roots.size,
            totalChildCount = totalChildCount,
            expenseCount = expenseCount,
            hasIncomeRoot = incomeRoot != null,
            incomeCount = incomeCount,
            allExpanded = allExpanded,
            busy = uiState.busy,
            onEnterSortMode = onEnterSortMode,
            onExitSortMode = onExitSortMode,
            onOpenAddRootPicker = onOpenAddRootPicker,
            onToggleExpandAll = onToggleExpandAll,
        )

        when {
            uiState.loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text("加载中…", style = tokens.typography.metaMono, color = tokens.colors.inkMuted)
            }

            uiState.loadFailed -> TagLoadErrorBlock(
                onRetry = onRetryLoad,
                modifier = Modifier.fillMaxSize(),
            )

            uiState.roots.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text("暂无标签分组", style = tokens.typography.metaMono, color = tokens.colors.inkMuted)
            }

            else -> {
                val listItems = remember(
                    uiState.roots,
                    uiState.childrenByRoot,
                    expandedRootIds,
                    sortMode,
                    dragState.parentId,
                    dragState.list,
                ) {
                    flattenCatalogItems(
                        roots = uiState.roots,
                        childrenByRoot = uiState.childrenByRoot,
                        expandedRootIds = expandedRootIds,
                        sortMode = sortMode,
                        draggingParentId = dragState.parentId,
                        draggingList = dragState.list,
                    )
                }
                val draggingItemId = dragState.itemId

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = draggingItemId == null,
                    contentPadding = PaddingValues(
                        top = 10.dp,
                        bottom = smartNavBarBottomPadding(realExtra = 16.dp, fallback = 24.dp),
                    ),
                ) {
                    items(
                        items = listItems,
                        key = { it.key },
                        contentType = { it.contentType },
                    ) { item ->
                        when (item) {
                            is TagListItem.Header -> TagGroupHeader(
                                indexLabel = (item.groupIndex + 1).toString().padStart(2, '0'),
                                name = item.root.name,
                                childCount = item.childCount,
                                expanded = item.expanded,
                                onToggle = { onToggleRoot(item.root.id) },
                            )

                            is TagListItem.EmptyGroup -> TagEmptyGroupRow(
                                hasBottomBorder = item.hasBottomBorder,
                            )

                            is TagListItem.GroupAdd -> TagGroupAddRow(
                                rootName = item.root.name,
                                onClick = { onOpenAddForRoot(item.root) },
                            )

                            is TagListItem.GroupSpacer -> Spacer(Modifier.height(10.dp))

                            is TagListItem.Child -> if (sortMode) {
                                val children = if (dragState.parentId == item.parentId) {
                                    dragState.list
                                } else {
                                    uiState.childrenByRoot[item.parentId].orEmpty()
                                }
                                TagSortRow(
                                    tagId = item.tag.id,
                                    index = item.index,
                                    name = item.tag.name,
                                    parentId = item.parentId,
                                    isFirst = item.isFirst,
                                    isLast = item.isLast,
                                    canDrag = !uiState.busy && item.totalCount >= 2,
                                    canMoveUp = !uiState.busy && !item.isFirst,
                                    canMoveDown = !uiState.busy && !item.isLast,
                                    isDragging = draggingItemId == item.tag.id,
                                    dragState = dragState,
                                    onMoveUp = {
                                        sortAnnouncement = "已移到第 ${item.index} 位"
                                        onMoveUp(item.parentId, children, item.index)
                                    },
                                    onMoveDown = {
                                        sortAnnouncement = "已移到第 ${item.index + 2} 位"
                                        onMoveDown(item.parentId, children, item.index)
                                    },
                                    onSwapped = { newIndex ->
                                        sortAnnouncement = "已移到第 ${newIndex + 1} 位"
                                    },
                                )
                            } else {
                                TagCatalogRow(
                                    index = item.index,
                                    name = item.tag.name,
                                    isFirst = item.isFirst,
                                    isIncome = item.isIncome,
                                    onClick = { onEditTag(item.tag) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagMasthead(
    sortMode: Boolean,
    rootCount: Int,
    totalChildCount: Int,
    expenseCount: Int,
    hasIncomeRoot: Boolean,
    incomeCount: Int,
    allExpanded: Boolean,
    busy: Boolean,
    onEnterSortMode: () -> Unit,
    onExitSortMode: () -> Unit,
    onOpenAddRootPicker: () -> Unit,
    onToggleExpandAll: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val isLargeFont = LocalDensity.current.fontScale > 1.3f
    val showSortButton = totalChildCount >= 2
    val canAdd = rootCount > 0
    val summaryLine = remember(rootCount, expenseCount, hasIncomeRoot, incomeCount) {
        buildString {
            append("$rootCount 个分组 · 支出 $expenseCount")
            if (hasIncomeRoot) {
                append(" · 收入 $incomeCount")
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.colors.paperWarm)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (!sortMode) {
                if (!isLargeFont) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "TAG CATALOG · 标签编目",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        if (showSortButton) {
                            Spacer(Modifier.width(8.dp))
                            MastheadSortButton(onClick = onEnterSortMode)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                text = totalChildCount.toString(),
                                style = tokens.typography.displayStat,
                                color = tokens.colors.inkPrimary,
                                modifier = Modifier.alignByBaseline(),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "个子标签",
                                style = tokens.typography.heroAffix,
                                color = tokens.colors.inkSecondary,
                                modifier = Modifier.alignByBaseline(),
                            )
                        }
                        if (canAdd) {
                            Spacer(Modifier.width(8.dp))
                            MastheadVoltButton(
                                label = "＋ 新增标签",
                                enabled = true,
                                onClick = onOpenAddRootPicker,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = summaryLine,
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        if (rootCount > 0) {
                            Spacer(Modifier.width(8.dp))
                            MastheadExpandAllButton(
                                allExpanded = allExpanded,
                                onClick = onToggleExpandAll,
                            )
                        }
                    }
                } else {
                    Text(
                        text = "TAG CATALOG · 标签编目",
                        style = tokens.typography.metaStrong,
                        color = tokens.colors.inkSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = totalChildCount.toString(),
                            style = tokens.typography.displayStat,
                            color = tokens.colors.inkPrimary,
                            modifier = Modifier.alignByBaseline(),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "个子标签",
                            style = tokens.typography.heroAffix,
                            color = tokens.colors.inkSecondary,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = summaryLine,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (canAdd) {
                            MastheadVoltButton(
                                label = "＋ 新增标签",
                                enabled = true,
                                onClick = onOpenAddRootPicker,
                            )
                        }
                        if (showSortButton) {
                            MastheadSortButton(onClick = onEnterSortMode)
                        }
                        if (rootCount > 0) {
                            MastheadExpandAllButton(
                                allExpanded = allExpanded,
                                onClick = onToggleExpandAll,
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "SORT · 排序模式",
                    style = tokens.typography.metaStrong,
                    color = tokens.colors.inkSecondary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "用 ↑ ↓ 或按住 ≡ 上下拖动，调整同组顺序",
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    MastheadVoltButton(
                        label = "完成排序",
                        enabled = !busy,
                        onClick = onExitSortMode,
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = tokens.dimens.borderStructural,
            color = tokens.colors.inkPrimary,
        )
    }
}

@Composable
private fun MastheadSortButton(onClick: () -> Unit) {
    val tokens = YunayuTheme.tokens
    Surface(
        onClick = onClick,
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderStructural, tokens.colors.inkPrimary),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { role = Role.Button },
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "排序",
                style = tokens.typography.metaStrong,
                color = tokens.colors.inkPrimary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun MastheadVoltButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = tokens.shapes.sharp,
        color = if (enabled) tokens.colors.volt else tokens.colors.surfaceMuted,
        border = BorderStroke(
            tokens.dimens.borderStructural,
            if (enabled) tokens.colors.voltStroke else tokens.colors.cardBorder,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { role = Role.Button },
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = tokens.typography.metaStrong,
                color = if (enabled) tokens.colors.inkPrimary else tokens.colors.inkMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun MastheadExpandAllButton(
    allExpanded: Boolean,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val label = if (allExpanded) "全部折叠" else "全部展开"
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(tokens.shapes.sharp)
            .semantics { role = Role.Button }
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = tokens.typography.metaStrong,
            color = tokens.colors.inkSecondary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun TagGroupHeader(
    indexLabel: String,
    name: String,
    childCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        onClick = onToggle,
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperWarm,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = 48.dp)
            .semantics {
                role = Role.Button
                stateDescription = if (expanded) "已展开" else "已折叠"
                contentDescription = "$name，$childCount 项"
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = indexLabel,
                style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                color = tokens.colors.inkMuted,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.widthIn(min = 22.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = name,
                style = tokens.typography.bodyStrong,
                color = tokens.colors.inkPrimary,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$childCount 项",
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (expanded) "▾" else "▸",
                style = tokens.typography.bodyStrong,
                color = tokens.colors.inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(16.dp),
            )
        }
    }
}

@Composable
private fun TagCatalogRow(
    index: Int,
    name: String,
    isFirst: Boolean,
    isIncome: Boolean,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val borderColor = tokens.colors.cardBorder
    val borderWidth = tokens.dimens.borderCard
    val dividerColor = tokens.colors.dividerSoft

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = 48.dp)
            .background(if (pressed) tokens.colors.surfaceMuted else tokens.colors.paperPure)
            .drawGroupRowBorders(
                borderColor = borderColor,
                borderWidth = borderWidth,
                dividerColor = dividerColor,
                drawTopDivider = !isFirst,
                drawBottomBorder = false,
            )
            .semantics { role = Role.Button }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = (index + 1).toString().padStart(2, '0'),
                style = tokens.typography.metaMono,
                color = tokens.colors.inkMuted,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.widthIn(min = 22.dp),
            )
            Spacer(Modifier.width(8.dp))
            CategoryBadge(tagName = name, isIncome = isIncome, size = 28.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = name,
                style = tokens.typography.bodyStrong,
                color = tokens.colors.inkPrimary,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "›",
                style = tokens.typography.bodyStrong,
                color = tokens.colors.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(16.dp),
            )
        }
    }
}

@Composable
private fun TagEmptyGroupRow(hasBottomBorder: Boolean) {
    val tokens = YunayuTheme.tokens
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = 48.dp)
            .background(tokens.colors.paperPure)
            .drawGroupRowBorders(
                borderColor = tokens.colors.cardBorder,
                borderWidth = tokens.dimens.borderCard,
                dividerColor = tokens.colors.dividerSoft,
                drawTopDivider = false,
                drawBottomBorder = hasBottomBorder,
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = "暂无子标签",
            style = tokens.typography.metaMono,
            color = tokens.colors.inkMuted,
        )
    }
}

@Composable
private fun TagGroupAddRow(
    rootName: String,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = 48.dp)
            .background(if (pressed) tokens.colors.surfaceMuted else tokens.colors.paperPure)
            .drawGroupRowBorders(
                borderColor = tokens.colors.cardBorder,
                borderWidth = tokens.dimens.borderCard,
                dividerColor = tokens.colors.dividerSoft,
                drawTopDivider = true,
                drawBottomBorder = true,
            )
            .semantics { role = Role.Button }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = "＋ 在「$rootName」下添加",
            style = tokens.typography.metaStrong,
            color = tokens.colors.inkSecondary,
        )
    }
}

@Composable
private fun TagSortRow(
    tagId: Long,
    index: Int,
    name: String,
    parentId: Long,
    isFirst: Boolean,
    isLast: Boolean,
    canDrag: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isDragging: Boolean,
    dragState: TagDragState,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onSwapped: (Int) -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val borderColor = tokens.colors.cardBorder
    val borderWidth = tokens.dimens.borderCard
    val dividerColor = tokens.colors.dividerSoft
    val latestSwapped = rememberUpdatedState(onSwapped)

    val onDragStart = remember(tagId, parentId, dragState) {
        {
                startRootY: Float ->
            dragState.start(
                parentId = parentId,
                itemId = tagId,
                children = dragState.childrenOf(parentId),
                startRootY = startRootY,
            )
        }
    }
    val onDragToRootY = remember(tagId, dragState) {
        {
                rootY: Float ->
            val swapped = dragState.onDragToRootY(rootY, tagId)
            if (swapped) {
                val newIdx = dragState.list.indexOfFirst { it.id == tagId }
                if (newIdx >= 0) latestSwapped.value(newIdx)
            }
            swapped
        }
    }
    val onDragEnd = remember(dragState) { dragState::end }
    val onDragCancel = remember(dragState) { dragState::cancel }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                translationY = dragState.visualTranslationY(tagId)
                scaleX = if (isDragging) 1.015f else 1f
                scaleY = if (isDragging) 1.015f else 1f
            },
    ) {
        val surfaceModifier = if (isDragging) {
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .drawSwissLeftAnchor(tokens.colors.inkPrimary, tokens.dimens.borderAnchor)
        } else {
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .drawGroupRowBorders(
                    borderColor = borderColor,
                    borderWidth = borderWidth,
                    dividerColor = dividerColor,
                    drawTopDivider = !isFirst,
                    drawBottomBorder = isLast,
                )
        }

        Surface(
            modifier = surfaceModifier,
            color = tokens.colors.paperPure,
            border = if (isDragging) BorderStroke(tokens.dimens.borderFocus, tokens.colors.inkPrimary) else null,
            shadowElevation = if (isDragging) 6.dp else 0.dp,
            shape = tokens.shapes.sharp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DragHandle(
                    tagId = tagId,
                    tagName = name,
                    enabled = canDrag,
                    onDragStart = onDragStart,
                    onDragToRootY = onDragToRootY,
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragCancel,
                )
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.widthIn(min = 22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = name,
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                )
                SortArrowButton(
                    symbol = "↑",
                    description = "上移「$name」",
                    enabled = canMoveUp,
                    onClick = onMoveUp,
                )
                SortArrowButton(
                    symbol = "↓",
                    description = "下移「$name」",
                    enabled = canMoveDown,
                    onClick = onMoveDown,
                )
            }
        }
    }
}

@Composable
private fun SortArrowButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(tokens.shapes.sharp)
            .semantics {
                role = Role.Button
                contentDescription = description
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = tokens.typography.bodyStrong,
            color = if (enabled) tokens.colors.inkPrimary else tokens.colors.inkMuted,
        )
    }
}

@Composable
private fun DragHandle(
    tagId: Long,
    tagName: String,
    enabled: Boolean,
    onDragStart: (Float) -> Unit,
    onDragToRootY: (Float) -> Boolean,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragToRootY by rememberUpdatedState(onDragToRootY)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)
    val haptic = LocalHapticFeedback.current
    var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = Modifier
            .width(48.dp)
            .heightIn(min = 48.dp)
            .onGloballyPositioned { handleCoords = it }
            .semantics { contentDescription = "拖动排序「$tagName」" }
            .then(
                if (enabled) {
                    Modifier.pointerInput(tagId, enabled) {
                        detectVerticalDragGestures(
                            onDragStart = { startOffset ->
                                val coords = handleCoords?.takeIf { it.isAttached } ?: run {
                                    currentOnDragCancel()
                                    return@detectVerticalDragGestures
                                }
                                val rootY = coords.localToRoot(startOffset).y
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnDragStart(rootY)
                            },
                            onVerticalDrag = { change, _ ->
                                change.consume()
                                val rootY = handleCoords?.takeIf { it.isAttached }?.localToRoot(change.position)?.y
                                if (rootY != null && currentOnDragToRootY(rootY)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = { currentOnDragEnd() },
                            onDragCancel = { currentOnDragCancel() },
                        )
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = null,
            tint = if (enabled) tokens.colors.inkSecondary else tokens.colors.inkMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun TagLoadErrorBlock(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    Box(
        modifier = modifier.padding(16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .drawSwissLeftAnchor(tokens.colors.alertBlockFill, tokens.dimens.borderAnchor),
            shape = tokens.shapes.sharp,
            color = tokens.colors.paperPure,
            border = BorderStroke(tokens.dimens.borderCard, tokens.colors.alertInk),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "标签加载失败",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.alertInk,
                )
                Text(
                    text = "本地数据读取出错，可以重试。",
                    style = tokens.typography.body,
                    color = tokens.colors.inkSecondary,
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    onClick = onRetry,
                    shape = tokens.shapes.sharp,
                    color = tokens.colors.paperPure,
                    border = BorderStroke(tokens.dimens.borderStructural, tokens.colors.inkPrimary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics { role = Role.Button },
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "重试",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkPrimary,
                        )
                    }
                }
            }
        }
    }
}

/** 选择分组弹窗：供报头「＋ 新增标签」先选根分类再进入新增输入。 */
@Composable
internal fun TagRootPickerDialog(
    roots: List<Tag>,
    childrenByRoot: Map<Long, List<Tag>>,
    onSelectRoot: (Tag) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp.dp - 48.dp).coerceAtLeast(240.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .heightIn(max = maxDialogHeight),
            shape = tokens.shapes.sharp,
            color = tokens.colors.paperPure,
            border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.inkPrimary),
            shadowElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .background(tokens.colors.paperHeader)
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "选择分组",
                        style = tokens.typography.tileTitle,
                        color = tokens.colors.inkPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(tokens.shapes.sharp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "关闭"
                            }
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "×",
                            style = tokens.typography.tileTitle,
                            color = tokens.colors.inkSecondary,
                        )
                    }
                }
                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.inkPrimary,
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    roots.forEachIndexed { index, root ->
                        if (index > 0) {
                            HorizontalDivider(
                                thickness = tokens.dimens.borderCard,
                                color = tokens.colors.dividerSoft,
                            )
                        }
                        val count = childrenByRoot[root.id]?.size ?: 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .semantics { role = Role.Button }
                                .clickable { onSelectRoot(root) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = (index + 1).toString().padStart(2, '0'),
                                style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                                color = tokens.colors.inkMuted,
                                modifier = Modifier.widthIn(min = 22.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = root.name,
                                style = tokens.typography.bodyStrong,
                                color = tokens.colors.inkPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "$count 项",
                                style = tokens.typography.metaMono,
                                color = tokens.colors.inkSecondary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "›",
                                style = tokens.typography.bodyStrong,
                                color = tokens.colors.inkMuted,
                            )
                        }
                    }
                }

                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.inkPrimary,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                ) {
                    Surface(
                        onClick = onDismiss,
                        shape = tokens.shapes.sharp,
                        color = tokens.colors.paperPure,
                        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "取消",
                                style = tokens.typography.body,
                                color = tokens.colors.inkSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 新增子标签弹窗：复用共享瑞士表单壳与输入框配色。 */
@Composable
internal fun TagAddDialog(
    root: Tag,
    busy: Boolean,
    errorMessage: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    var name by rememberSaveable(root.id) { mutableStateOf("") }

    SwissFormDialogShell(
        title = "在「${root.name}」下添加",
        confirmLabel = "添加",
        confirmEnabled = name.isNotBlank(),
        busy = busy,
        onConfirm = { onConfirm(name) },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            enabled = !busy,
            label = { Text("标签名") },
            singleLine = true,
            shape = tokens.shapes.sharp,
            colors = swissOutlinedTextFieldColors(),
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

/** 编辑标签弹窗：改名（含冷启动种子提示）+ 底部危险删除入口。 */
@Composable
internal fun TagEditDialog(
    tag: Tag,
    rootName: String,
    busy: Boolean,
    errorMessage: String?,
    onConfirm: (String) -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    var name by rememberSaveable(tag.id) { mutableStateOf(tag.name) }
    val isRespawnSeed = remember(rootName, tag.name) {
        respawnsOnColdStart(rootName, tag.name)
    }
    val title = if (rootName.isNotEmpty()) "编辑标签 · $rootName" else "编辑标签"
    val confirmEnabled = name.isNotBlank() && name.trim() != tag.name

    SwissFormDialogShell(
        title = title,
        confirmLabel = "保存",
        confirmEnabled = confirmEnabled,
        busy = busy,
        onConfirm = { onConfirm(name) },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            enabled = !busy,
            label = { Text("标签名") },
            singleLine = true,
            shape = tokens.shapes.sharp,
            colors = swissOutlinedTextFieldColors(),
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
        if (isRespawnSeed) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "这是默认标签，改名后下次启动会重新补回「${tag.name}」。",
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
            )
        }
        Spacer(Modifier.height(14.dp))
        SwissDialogDangerRow(
            label = "删除标签",
            busy = busy,
            onClick = onRequestDelete,
        )
    }
}

/** 删除二次确认弹窗：无影响且非重建种子时直接复用 [SwissDangerConfirmDialog]；否则要求勾选确认。 */
@Composable
internal fun TagDeleteConfirmDialog(
    tag: Tag,
    rootName: String,
    impact: TagDeleteImpact,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isRespawnSeed = remember(rootName, tag.name) {
        respawnsOnColdStart(rootName, tag.name)
    }
    val hasChildren = impact.subtreeNodeCount > 1
    val hasTransactions = impact.affectedTransactionCount > 0
    val requiresAck = hasChildren || hasTransactions || isRespawnSeed

    if (!requiresAck) {
        SwissDangerConfirmDialog(
            title = "删除标签",
            bodyText = "删除「${tag.name}」。\n0 笔记账将变为未分类。\n此操作无法撤销。",
            busy = busy,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
        )
        return
    }

    val tokens = YunayuTheme.tokens
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp.dp - 48.dp).coerceAtLeast(240.dp)
    var acknowledged by rememberSaveable(tag.id) { mutableStateOf(false) }
    val childrenCount = (impact.subtreeNodeCount - 1).coerceAtLeast(0)
    val childNames = impact.subtreeNames.drop(1)
    val nameSnippet = when {
        childNames.isEmpty() -> ""
        childNames.size > 3 -> "（${childNames.take(3).joinToString("、")} 等）"
        else -> "（${childNames.joinToString("、")}）"
    }
    val confirmEnabled = acknowledged && !busy

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !busy,
            dismissOnClickOutside = !busy,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .heightIn(max = maxDialogHeight),
            shape = tokens.shapes.sharp,
            color = tokens.colors.paperPure,
            border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.inkPrimary),
            shadowElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .background(tokens.colors.alertBlockFill)
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "删除标签",
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkOnDark,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(tokens.shapes.sharp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "关闭"
                            }
                            .clickable(enabled = !busy, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "×",
                            style = tokens.typography.tileTitle,
                            color = tokens.colors.inkOnDark,
                        )
                    }
                }
                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.alertInk,
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "删除「${tag.name}」。",
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkPrimary,
                    )
                    if (hasChildren) {
                        Text(
                            text = "会同时删除 $childrenCount 个子标签$nameSnippet。",
                            style = tokens.typography.body,
                            color = tokens.colors.inkSecondary,
                        )
                    }
                    Text(
                        text = "${impact.affectedTransactionCount} 笔记账将变为未分类。",
                        style = tokens.typography.body.copy(fontFeatureSettings = "tnum"),
                        color = tokens.colors.inkSecondary,
                    )
                    if (isRespawnSeed) {
                        Text(
                            text = "「${tag.name}」是默认标签，下次启动应用时会自动重新出现（排在该组末尾），原来的记账不会自动挂回。",
                            style = tokens.typography.metaMono,
                            color = tokens.colors.inkSecondary,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(tokens.shapes.sharp)
                            .toggleable(
                                value = acknowledged,
                                enabled = !busy,
                                role = Role.Checkbox,
                                onValueChange = { acknowledged = it },
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = acknowledged,
                            onCheckedChange = null,
                            enabled = !busy,
                            colors = CheckboxDefaults.colors(
                                checkedColor = tokens.colors.alertInk,
                                uncheckedColor = tokens.colors.inkSecondary,
                                checkmarkColor = tokens.colors.paperPure,
                                disabledCheckedColor = tokens.colors.inkMuted,
                                disabledUncheckedColor = tokens.colors.cardBorder,
                                disabledIndeterminateColor = tokens.colors.inkMuted,
                            ),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "我已了解以上影响",
                            style = tokens.typography.bodyStrong,
                            color = tokens.colors.inkPrimary,
                        )
                    }
                    Text(
                        text = "此操作无法撤销。",
                        style = tokens.typography.metaStrong,
                        color = tokens.colors.alertInk,
                    )
                }

                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.inkPrimary,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onDismiss,
                        enabled = !busy,
                        shape = tokens.shapes.sharp,
                        color = if (!busy) tokens.colors.inkPrimary else tokens.colors.surfaceMuted,
                        border = if (busy) {
                            BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "再想想",
                                style = tokens.typography.bodyStrong,
                                color = if (!busy) tokens.colors.inkOnDark else tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Surface(
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        shape = tokens.shapes.sharp,
                        color = if (confirmEnabled) tokens.colors.paperPure else tokens.colors.surfaceMuted,
                        border = if (confirmEnabled) {
                            BorderStroke(tokens.dimens.borderStructural, tokens.colors.alertInk)
                        } else {
                            BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "删除",
                                style = tokens.typography.bodyStrong,
                                color = if (confirmEnabled) tokens.colors.alertInk else tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.drawGroupRowBorders(
    borderColor: Color,
    borderWidth: Dp,
    dividerColor: Color,
    drawTopDivider: Boolean,
    drawBottomBorder: Boolean,
): Modifier = drawWithContent {
    drawContent()
    val stroke = borderWidth.toPx()
    val half = stroke / 2f
    drawLine(borderColor, Offset(half, 0f), Offset(half, size.height), stroke)
    drawLine(borderColor, Offset(size.width - half, 0f), Offset(size.width - half, size.height), stroke)
    if (drawTopDivider) {
        drawLine(dividerColor, Offset(stroke, half), Offset(size.width - stroke, half), stroke)
    }
    if (drawBottomBorder) {
        drawLine(borderColor, Offset(0f, size.height - half), Offset(size.width, size.height - half), stroke)
    }
}

/**
 * 拖拽会话：基于 LazyColumn 实测槽位快照与视口坐标换算目标索引，
 * 并通过实测 top 与起始 top 的差值保持被拖行平滑跟手，支持不等高动态行高。
 */
private class TagDragState(
    private val lazyListState: LazyListState,
    private val currentChildren: () -> Map<Long, List<Tag>>,
    private val onReorder: (Long, List<Tag>) -> Unit,
) {
    var parentId by mutableStateOf<Long?>(null)
        private set
    var itemId by mutableStateOf<Long?>(null)
        private set
    var list by mutableStateOf<List<Tag>>(emptyList())
        private set
    var dragDeltaY by mutableStateOf(0f)
        private set

    private var startRootY = 0f
    private var snapshotSlots: List<ReorderSlot> = emptyList()
    private var snapshotListIndices: List<Int> = emptyList()
    private var startSnapshotIndex = -1
    private var startCenterY = 0f
    private var startSlotTop = 0f
    private var lastMeasuredTop = 0f

    fun childrenOf(parentId: Long): List<Tag> {
        if (this.parentId == parentId && list.isNotEmpty()) return list
        return currentChildren()[parentId].orEmpty()
    }

    fun start(
        parentId: Long,
        itemId: Long,
        children: List<Tag>,
        startRootY: Float,
    ) {
        val visibleByKey = lazyListState.layoutInfo.visibleItemsInfo.associateBy { it.key }
        val slotsWithIndices = children.mapIndexedNotNull { listIndex, tag ->
            visibleByKey[tag.id]?.let { info ->
                listIndex to ReorderSlot(
                    key = tag.id,
                    top = info.offset.toFloat(),
                    height = info.size.toFloat(),
                )
            }
        }
        val slots = slotsWithIndices.map { it.second }
        val slotIndex = slots.indexOfFirst { it.key == itemId }
        if (slots.size < 2 || slotIndex < 0) return

        this.parentId = parentId
        this.itemId = itemId
        this.list = children
        this.startRootY = startRootY
        this.dragDeltaY = 0f
        this.snapshotSlots = slots
        this.snapshotListIndices = slotsWithIndices.map { it.first }
        this.startSnapshotIndex = slotIndex
        this.startCenterY = slots[slotIndex].center
        this.startSlotTop = slots[slotIndex].top
        this.lastMeasuredTop = slots[slotIndex].top
    }

    fun onDragToRootY(rootY: Float, itemId: Long): Boolean {
        val currentList = list
        if (this.itemId != itemId || currentList.isEmpty() || snapshotSlots.size < 2 || startSnapshotIndex !in snapshotSlots.indices) {
            return false
        }
        dragDeltaY = rootY - startRootY
        val draggedCenterY = startCenterY + dragDeltaY
        val targetSnapshotIndex = reorderTargetBySlots(snapshotSlots, startSnapshotIndex, draggedCenterY)
        val targetListIndex = snapshotListIndices.getOrNull(targetSnapshotIndex) ?: return false
        val currentIndex = currentList.indexOfFirst { it.id == itemId }
        if (currentIndex >= 0 && currentIndex != targetListIndex) {
            list = moveItem(currentList, currentIndex, targetListIndex)
            return true
        }
        return false
    }

    fun visualTranslationY(tagId: Long): Float {
        if (itemId != tagId) return 0f
        val currentTop = lazyListState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == tagId }
            ?.offset
            ?.toFloat()
            ?.also { lastMeasuredTop = it }
            ?: lastMeasuredTop
        return dragDeltaY - (currentTop - startSlotTop)
    }

    fun end() {
        val pid = parentId
        val dragged = list
        clear()
        if (pid != null && dragged != currentChildren()[pid].orEmpty()) {
            onReorder(pid, dragged)
        }
    }

    fun cancel() = clear()

    private fun clear() {
        parentId = null
        itemId = null
        list = emptyList()
        startRootY = 0f
        dragDeltaY = 0f
        snapshotSlots = emptyList()
        snapshotListIndices = emptyList()
        startSnapshotIndex = -1
        startCenterY = 0f
        startSlotTop = 0f
        lastMeasuredTop = 0f
    }
}
