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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
    var activeTab by remember { mutableStateOf(initialTab) }
    var accountAddTrigger by remember { mutableIntStateOf(0) }
    var subAddTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(initialTab) {
        activeTab = initialTab
    }

    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(tokens.colors.canvasStone)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperHeader)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .background(tokens.colors.canvasStone, tokens.shapes.sharp)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AssetsTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Box(
                            modifier = Modifier
                                .clip(tokens.shapes.sharp)
                                .background(if (selected) tokens.colors.inkPrimary else Color.Transparent)
                                .clickable { activeTab = tab }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = tab.label,
                                style = tokens.typography.metaStrong.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) tokens.colors.inkOnDark else tokens.colors.inkSecondary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                Surface(
                    onClick = {
                        when (activeTab) {
                            AssetsTab.ACCOUNTS -> accountAddTrigger += 1
                            AssetsTab.SUBSCRIPTIONS -> subAddTrigger += 1
                        }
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
                    )
                    AssetsTab.SUBSCRIPTIONS -> SubscriptionManageScreen(
                        onBack = { onNavSelect(SwissNavDestination.OVERVIEW) },
                        embedded = true,
                        addTrigger = subAddTrigger,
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
