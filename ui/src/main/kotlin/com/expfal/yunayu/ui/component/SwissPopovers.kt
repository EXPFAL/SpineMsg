package com.expfal.yunayu.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.Account
import com.expfal.yunayu.ui.theme.YunayuTheme

/** 锚定瑞士浮卡下拉菜单项。 */
data class SwissPopoverOption<T>(
    val value: T,
    val label: String,
    val selected: Boolean = false,
)

/**
 * 瑞士白黑锚定浮卡菜单：直接绑定在触发按钮的 `Box` 内，自动依据屏幕空间向上或向下展开。
 */
@Composable
fun <T> SwissAnchoredPopoverMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    options: List<SwissPopoverOption<T>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    headerTitle: String? = null,
) {
    val tokens = YunayuTheme.tokens
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = tokens.shapes.sharp,
        containerColor = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.inkPrimary),
        shadowElevation = 4.dp,
        tonalElevation = 0.dp,
        modifier = modifier.widthIn(min = 144.dp, max = 210.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (headerTitle != null) {
                Text(
                    text = headerTitle,
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.paperWarm)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
                HorizontalDivider(color = tokens.colors.dividerSoft)
            }
            options.forEachIndexed { index, option ->
                if (index > 0) {
                    HorizontalDivider(color = tokens.colors.dividerSoft)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (option.selected) tokens.colors.inkPrimary else Color.Transparent)
                        .clickable { onSelect(option.value) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = option.label,
                        style = tokens.typography.metaStrong.copy(
                            fontWeight = if (option.selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (option.selected) tokens.colors.inkOnDark else tokens.colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (option.selected) {
                        Text(
                            text = "✓",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkOnDark,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 锚定账户切换浮卡（支持可选「未指定账户」项）。 */
@Composable
fun SwissAccountPopoverMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    accounts: List<Account>,
    selectedAccountId: Long?,
    onSelect: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    headerTitle: String? = null,
    allowUnspecified: Boolean = false,
    unspecifiedLabel: String = "未指定账户",
) {
    val options = buildList<SwissPopoverOption<Long?>> {
        accounts.forEach { acc ->
            add(
                SwissPopoverOption(
                    value = acc.id,
                    label = acc.name,
                    selected = selectedAccountId == acc.id,
                ),
            )
        }
        if (allowUnspecified) {
            add(
                SwissPopoverOption(
                    value = null,
                    label = unspecifiedLabel,
                    selected = selectedAccountId == null,
                ),
            )
        }
    }
    SwissAnchoredPopoverMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        options = options,
        onSelect = onSelect,
        headerTitle = headerTitle,
        modifier = modifier,
    )
}
