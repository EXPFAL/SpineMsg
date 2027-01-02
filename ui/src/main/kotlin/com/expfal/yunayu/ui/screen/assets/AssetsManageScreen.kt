package com.expfal.yunayu.ui.screen.assets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissSpineScaffold
import com.expfal.yunayu.ui.screen.accountmanage.AccountManageScreen
import com.expfal.yunayu.ui.screen.backup.BackupScreen
import com.expfal.yunayu.ui.screen.home.currentIsoWeekCode
import com.expfal.yunayu.ui.screen.subscription.SubscriptionManageScreen
import com.expfal.yunayu.ui.screen.tagmanage.TagManageScreen
import com.expfal.yunayu.ui.theme.YunayuTheme

/** 「资」合并页内部标签。 */
enum class AssetsTab(val label: String) {
    ACCOUNTS("账户"),
    SUBSCRIPTIONS("订阅"),
}

/**
 * 「资」页：左 48dp 黑竖脊下合并「账户管理」与「订阅开支」，
 * 顶部分段切换，右侧单黄 `+ 新增` 触发当前子页新增弹窗。
 */
@Composable
internal fun AssetsManageScreen(
    initialTab: AssetsTab,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavSelect: (SwissNavDestination) -> Unit,
    embeddedInSpine: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    var activeTab by rememberSaveable { mutableStateOf(initialTab) }
    var lastInitialTab by rememberSaveable { mutableStateOf(initialTab) }
    var accountAddTrigger by rememberSaveable { mutableIntStateOf(0) }
    var subAddTrigger by rememberSaveable { mutableIntStateOf(0) }
    var addIsVolt by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(initialTab) {
        if (initialTab != lastInitialTab) {
            activeTab = initialTab
            lastInitialTab = initialTab
        }
    }

    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(tokens.colors.canvasStone)) {
            AssetsTopBar(
                activeTab = activeTab,
                addIsVolt = addIsVolt,
                onSelectTab = { activeTab = it },
                onAddClick = {
                    when (activeTab) {
                        AssetsTab.ACCOUNTS -> accountAddTrigger += 1
                        AssetsTab.SUBSCRIPTIONS -> subAddTrigger += 1
                    }
                },
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (activeTab) {
                    AssetsTab.ACCOUNTS -> AccountManageScreen(
                        onBack = { onNavSelect(SwissNavDestination.OVERVIEW) },
                        embedded = true,
                        addTrigger = accountAddTrigger,
                        onPrimaryActionIsVolt = { addIsVolt = it },
                    )
                    AssetsTab.SUBSCRIPTIONS -> SubscriptionManageScreen(
                        onBack = { onNavSelect(SwissNavDestination.OVERVIEW) },
                        embedded = true,
                        addTrigger = subAddTrigger,
                        onPrimaryActionIsVolt = { addIsVolt = it },
                    )
                }
            }
        }
    }

    if (embeddedInSpine) {
        body()
    } else {
        SwissSpineScaffold(
            active = SwissNavDestination.ASSETS,
            weekCode = currentIsoWeekCode(),
            onSelect = onNavSelect,
            containerColor = tokens.colors.canvasStone,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            content = body,
        )
    }
}

/** 「资」页顶栏：左分段切换（1dp inkPrimary 描边），右 `+ 新增` 按单 volt 调度切换主焦点/次级。 */
@Composable
internal fun AssetsTopBar(
    activeTab: AssetsTab,
    addIsVolt: Boolean,
    onSelectTab: (AssetsTab) -> Unit,
    onAddClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.colors.paperHeader)
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row {
                val borderColor = tokens.colors.inkPrimary
                val borderWidth = tokens.dimens.borderStructural
                AssetsTab.entries.forEachIndexed { index, tab ->
                    val isSelected = activeTab == tab
                    val isFirst = index == 0
                    val isLast = index == AssetsTab.entries.lastIndex
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(tokens.shapes.sharp)
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                            .clickable { onSelectTab(tab) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .drawBehind {
                                    val stroke = borderWidth.toPx()
                                    val half = stroke / 2f
                                    drawLine(
                                        color = borderColor,
                                        start = Offset(0f, half),
                                        end = Offset(size.width, half),
                                        strokeWidth = stroke,
                                    )
                                    drawLine(
                                        color = borderColor,
                                        start = Offset(0f, size.height - half),
                                        end = Offset(size.width, size.height - half),
                                        strokeWidth = stroke,
                                    )
                                    if (isFirst) {
                                        drawLine(
                                            color = borderColor,
                                            start = Offset(half, 0f),
                                            end = Offset(half, size.height),
                                            strokeWidth = stroke,
                                        )
                                    }
                                    if (isLast) {
                                        drawLine(
                                            color = borderColor,
                                            start = Offset(size.width - half, 0f),
                                            end = Offset(size.width - half, size.height),
                                            strokeWidth = stroke,
                                        )
                                    }
                                }
                                .padding(
                                    start = if (isFirst) 2.dp else 1.dp,
                                    end = if (isLast) 2.dp else 1.dp,
                                    top = 2.dp,
                                    bottom = 2.dp,
                                )
                                .heightIn(min = 36.dp)
                                .clip(tokens.shapes.sharp)
                                .background(if (isSelected) tokens.colors.inkPrimary else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tab.label,
                                style = tokens.typography.metaStrong.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isSelected) tokens.colors.inkOnDark else tokens.colors.inkSecondary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            // 视觉高度 ≥ 36dp，外层热区扩展到 ≥ 48dp
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(tokens.shapes.sharp)
                    .semantics {
                        role = Role.Button
                        contentDescription = "新增"
                    }
                    .clickable(onClick = onAddClick),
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
}

/** 「签」页：左 48dp 黑竖脊下的平级标签管理页。 */
@Composable
internal fun TagSpineScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavSelect: (SwissNavDestination) -> Unit,
    embeddedInSpine: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(tokens.colors.canvasStone)) {
            SwissConfigTopBar(title = "标签管理")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                TagManageScreen(
                    onBack = { onNavSelect(SwissNavDestination.OVERVIEW) },
                    embedded = true,
                )
            }
        }
    }
    if (embeddedInSpine) {
        body()
    } else {
        SwissSpineScaffold(
            active = SwissNavDestination.TAGS,
            weekCode = currentIsoWeekCode(),
            onSelect = onNavSelect,
            containerColor = tokens.colors.canvasStone,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            content = body,
        )
    }
}

/** 「备」页：左 48dp 黑竖脊下的平级备份与导入页。 */
@Composable
internal fun BackupSpineScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavSelect: (SwissNavDestination) -> Unit,
    embeddedInSpine: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(tokens.colors.canvasStone)) {
            SwissConfigTopBar(title = "备份与恢复")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                BackupScreen(
                    onBack = { onNavSelect(SwissNavDestination.OVERVIEW) },
                    embedded = true,
                )
            }
        }
    }
    if (embeddedInSpine) {
        body()
    } else {
        SwissSpineScaffold(
            active = SwissNavDestination.BACKUP,
            weekCode = currentIsoWeekCode(),
            onSelect = onNavSelect,
            containerColor = tokens.colors.canvasStone,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            content = body,
        )
    }
}

@Composable
private fun SwissConfigTopBar(title: String) {
    val tokens = YunayuTheme.tokens
    Column(modifier = Modifier.fillMaxWidth().background(tokens.colors.paperHeader)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = tokens.typography.bodyStrong,
                color = tokens.colors.inkPrimary,
            )
        }
        HorizontalDivider(thickness = tokens.dimens.borderStructural, color = tokens.colors.inkPrimary)
    }
}
