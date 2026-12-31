package com.expfal.yunayu.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.IncomeTags
import com.expfal.yunayu.domain.model.Tag
import com.expfal.yunayu.ui.theme.YunayuTheme

/**
 * 标签树折叠列表：按根标签分组展示，子类默认折叠，点击分组头展开/收起。
 *
 * 视觉遵循瑞士白黑建筑风格：锐角分组与单字方印、4dp 选中左锚边、无彩色柔和圆章。
 */
@Composable
fun TagTreeList(
    allTagsByRoot: Map<Tag, List<Tag>>,
    selectedIds: Set<Long>,
    onToggleSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    selectableRoots: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    var expandedRootIds by rememberSaveable { mutableStateOf(listOf<Long>()) }
    val listState = rememberLazyListState()
    var scrollAnchor by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    LazyColumn(state = listState, modifier = modifier.fillMaxWidth().heightIn(max = 420.dp)) {
        allTagsByRoot.entries.forEachIndexed { index, (root, children) ->
            val isIncome = root.name == IncomeTags.INCOME_ROOT_NAME
            if (index > 0) {
                item(key = "divider-${root.id}") {
                    HorizontalDivider(color = tokens.colors.dividerSoft)
                }
            }
            item(key = "header-${root.id}") {
                TagGroupHeader(
                    root = root,
                    hasChildren = children.isNotEmpty(),
                    expanded = root.id in expandedRootIds,
                    onToggle = {
                        scrollAnchor = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                        expandedRootIds = if (root.id in expandedRootIds) {
                            expandedRootIds - root.id
                        } else {
                            expandedRootIds + root.id
                        }
                    },
                )
            }
            if ((selectableRoots && children.isNotEmpty()) || children.isEmpty()) {
                item(key = "self-${root.id}") {
                    TagRow(
                        tag = root,
                        isIncome = isIncome,
                        selected = root.id in selectedIds,
                        onClick = { onToggleSelect(root.id) },
                        style = tokens.typography.bodyStrong,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
            if (root.id in expandedRootIds) {
                items(children, key = { it.id }) { child ->
                    TagRow(
                        tag = child,
                        isIncome = isIncome,
                        selected = child.id in selectedIds,
                        onClick = { onToggleSelect(child.id) },
                        style = tokens.typography.body,
                        modifier = Modifier.padding(start = 28.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                    )
                }
            }
        }
    }

    LaunchedEffect(expandedRootIds) {
        scrollAnchor?.let { (index, offset) ->
            listState.scrollToItem(index, offset)
        }
        scrollAnchor = null
    }
}

@Composable
private fun TagGroupHeader(
    root: Tag,
    hasChildren: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.colors.paperWarm)
            .clickable(enabled = hasChildren, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = root.name,
            modifier = Modifier.weight(1f),
            style = tokens.typography.metaStrong,
            color = tokens.colors.inkSecondary,
        )
        if (hasChildren) {
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (expanded) "收起" else "展开",
                tint = tokens.colors.inkSecondary,
            )
        }
    }
}

@Composable
private fun TagRow(
    tag: Tag,
    isIncome: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    val anchorWidth = tokens.dimens.borderAnchor
    val anchorColor = tokens.colors.inkPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) tokens.colors.surfaceMuted else Color.Transparent)
            .drawWithContent {
                drawContent()
                if (selected) {
                    val px = anchorWidth.toPx()
                    drawLine(
                        color = anchorColor,
                        start = Offset(px / 2f, 0f),
                        end = Offset(px / 2f, size.height),
                        strokeWidth = px,
                    )
                }
            }
            .clickable(onClick = onClick)
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryBadge(
            tagName = tag.name,
            isIncome = isIncome,
            size = 24.dp,
            selected = selected,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = tag.name,
            modifier = Modifier.weight(1f),
            style = style.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = tokens.colors.inkPrimary,
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "已选",
                tint = tokens.colors.inkPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
