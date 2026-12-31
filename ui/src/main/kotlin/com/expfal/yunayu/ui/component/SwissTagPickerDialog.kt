package com.expfal.yunayu.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.expfal.yunayu.domain.model.IncomeTags
import com.expfal.yunayu.domain.model.Tag
import com.expfal.yunayu.ui.theme.YunayuTheme

/**
 * 瑞士紧凑双栏索引标签选择器：内容贴合无多余留白，左栏激活项采用阴影浮起卡（避免与黑竖脊视觉融合），
 * 右侧 2 列网格直接带重绘单色线性图标点选。
 */
@Composable
fun SwissTagPickerDialog(
    title: String,
    allTagsByRoot: Map<Tag, List<Tag>>,
    selectedIds: Set<Long>,
    onToggleSelect: (Long) -> Unit,
    onDismiss: () -> Unit,
    selectableRoots: Boolean = false,
    multiSelect: Boolean = false,
    headerActionLabel: String? = null,
    onHeaderAction: (() -> Unit)? = null,
    onClearSelection: (() -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        SwissTagPickerCard(
            title = title,
            allTagsByRoot = allTagsByRoot,
            selectedIds = selectedIds,
            onToggleSelect = onToggleSelect,
            onDismiss = onDismiss,
            selectableRoots = selectableRoots,
            multiSelect = multiSelect,
            headerActionLabel = headerActionLabel,
            onHeaderAction = onHeaderAction,
            onClearSelection = onClearSelection,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        )
    }
}

@Composable
internal fun SwissTagPickerCard(
    title: String,
    allTagsByRoot: Map<Tag, List<Tag>>,
    selectedIds: Set<Long>,
    onToggleSelect: (Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    selectableRoots: Boolean = false,
    multiSelect: Boolean = false,
    headerActionLabel: String? = null,
    onHeaderAction: (() -> Unit)? = null,
    onClearSelection: (() -> Unit)? = null,
) {
    val tokens = YunayuTheme.tokens
    val roots = remember(allTagsByRoot) { allTagsByRoot.keys.toList() }
    val initialRootId = remember(roots, allTagsByRoot, selectedIds) {
        allTagsByRoot.entries.firstOrNull { (root, children) ->
            root.id in selectedIds || children.any { it.id in selectedIds }
        }?.key?.id ?: roots.firstOrNull()?.id
    }
    var activeRootId by remember(roots) { mutableStateOf(initialRootId) }
    val activeRoot = roots.firstOrNull { it.id == activeRootId } ?: roots.firstOrNull()

    Surface(
        modifier = modifier,
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.inkPrimary),
        shadowElevation = 6.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 紧凑顶栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperHeader)
                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (headerActionLabel != null && onHeaderAction != null) {
                    Surface(
                        onClick = onHeaderAction,
                        shape = tokens.shapes.sharp,
                        color = tokens.colors.paperPure,
                        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                        modifier = Modifier.padding(end = 6.dp),
                    ) {
                        Text(
                            text = headerActionLabel,
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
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
            HorizontalDivider(thickness = tokens.dimens.borderStructural, color = tokens.colors.inkPrimary)

            if (activeRoot == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "暂无可用标签",
                        style = tokens.typography.body,
                        color = tokens.colors.inkMuted,
                    )
                }
            } else {
                val leftNatural = (roots.size * 40 + 16).dp
                val maxChildRows = allTagsByRoot.values.maxOfOrNull { list ->
                    val count = if (list.isEmpty()) 1 else list.size + if (selectableRoots) 1 else 0
                    (count + 1) / 2
                } ?: 2
                val rightNatural = (maxChildRows * 48 + (maxChildRows - 1).coerceAtLeast(0) * 8 + 22).dp
                val bodyHeight = maxOf(leftNatural, rightNatural).coerceIn(176.dp, 260.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(bodyHeight)
                        .background(tokens.colors.paperPure),
                ) {
                    // 左窄列大类索引轨：选中态以阴影浮卡呈现，不加黑边避免与左侧竖脊融合
                    Column(
                        modifier = Modifier
                            .width(80.dp)
                            .fillMaxHeight()
                            .background(tokens.colors.paperWarm)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                    ) {
                        roots.forEach { root ->
                            val isActive = root.id == activeRoot.id
                            val children = allTagsByRoot[root].orEmpty()
                            val hasSelected = root.id in selectedIds || children.any { it.id in selectedIds }
                            if (isActive) {
                                Surface(
                                    onClick = { activeRootId = root.id },
                                    shape = tokens.shapes.sharp,
                                    color = tokens.colors.paperPure,
                                    shadowElevation = 4.dp,
                                    border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = root.name,
                                            style = tokens.typography.metaStrong.copy(fontWeight = FontWeight.Bold),
                                            color = tokens.colors.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (hasSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(start = 3.dp)
                                                    .size(5.dp)
                                                    .background(tokens.colors.volt)
                                                    .border(1.dp, tokens.colors.voltStroke),
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Transparent)
                                        .clickable { activeRootId = root.id }
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = root.name,
                                        style = tokens.typography.metaStrong.copy(fontWeight = FontWeight.Medium),
                                        color = tokens.colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (hasSelected) {
                                        Box(
                                            modifier = Modifier
                                                .padding(start = 3.dp)
                                                .size(5.dp)
                                                .background(tokens.colors.volt)
                                                .border(1.dp, tokens.colors.voltStroke),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(tokens.colors.dividerSoft),
                    )

                    // 右侧 2 列紧凑子类网格：固定统一高度避免切换大类时弹窗跳动
                    val isIncome = activeRoot.name == IncomeTags.INCOME_ROOT_NAME
                    val children = allTagsByRoot[activeRoot].orEmpty()
                    val displayTags = when {
                        children.isEmpty() -> listOf(activeRoot to activeRoot.name)
                        selectableRoots -> listOf(activeRoot to "全部${activeRoot.name}") + children.map { it to it.name }
                        else -> children.map { it to it.name }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(tokens.colors.paperPure)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        displayTags.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { (tag, label) ->
                                    val selected = tag.id in selectedIds
                                    Surface(
                                        onClick = { onToggleSelect(tag.id) },
                                        shape = tokens.shapes.sharp,
                                        color = if (selected) tokens.colors.inkPrimary else tokens.colors.surfaceMuted,
                                        border = BorderStroke(
                                            width = tokens.dimens.borderCard,
                                            color = if (selected) tokens.colors.inkPrimary else tokens.colors.cardBorder,
                                        ),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            SwissCategoryGlyph(
                                                tagName = tag.name,
                                                isIncome = isIncome,
                                                tint = if (selected) tokens.colors.inkOnDark else tokens.colors.inkPrimary,
                                                size = 15.dp,
                                            )
                                            Text(
                                                text = label,
                                                style = tokens.typography.metaStrong.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (selected) tokens.colors.inkOnDark else tokens.colors.inkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            if (multiSelect) {
                HorizontalDivider(color = tokens.colors.dividerSoft)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.paperHeader)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "已选 ${selectedIds.size} 项",
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (onClearSelection != null && selectedIds.isNotEmpty()) {
                            Text(
                                text = "清空",
                                style = tokens.typography.metaStrong,
                                color = tokens.colors.inkSecondary,
                                modifier = Modifier
                                    .clickable(onClick = onClearSelection)
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                        Surface(
                            onClick = onDismiss,
                            shape = tokens.shapes.sharp,
                            color = tokens.colors.volt,
                            border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.voltStroke),
                        ) {
                            Text(
                                text = "完成",
                                style = tokens.typography.metaStrong.copy(fontWeight = FontWeight.Black),
                                color = tokens.colors.voltStroke,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
