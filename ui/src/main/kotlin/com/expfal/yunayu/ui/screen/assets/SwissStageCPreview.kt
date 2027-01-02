package com.expfal.yunayu.ui.screen.assets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.Account
import com.expfal.yunayu.domain.model.AccountBalance
import com.expfal.yunayu.domain.model.AccountWithTransactionCount
import com.expfal.yunayu.domain.model.AutoBackupConfig
import com.expfal.yunayu.domain.model.Subscription
import com.expfal.yunayu.domain.model.SubscriptionBillingCycle
import com.expfal.yunayu.domain.model.Tag
import com.expfal.yunayu.domain.usecase.RecentMonthExpense
import com.expfal.yunayu.ui.component.CategoryBadge
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissSpineScaffold
import com.expfal.yunayu.ui.component.SwissTagPickerCard
import com.expfal.yunayu.ui.screen.accountmanage.AccountEmptyState
import com.expfal.yunayu.ui.screen.accountmanage.AccountListContent
import com.expfal.yunayu.ui.screen.backup.BackupContent
import com.expfal.yunayu.ui.screen.backup.BackupUiState
import com.expfal.yunayu.ui.screen.budget.BudgetRecommendation
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetSheetBody
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetUiState
import com.expfal.yunayu.ui.screen.subscription.SubscriptionContent
import com.expfal.yunayu.ui.screen.subscription.SubscriptionManageUiState
import com.expfal.yunayu.ui.theme.YunayuTheme

private val sampleAccounts = listOf(
    Account(id = 1L, name = "微信零钱", initialBalanceCents = 128000L),
    Account(id = 2L, name = "招商银行卡", initialBalanceCents = 2460050L),
    Account(id = 3L, name = "现金钱包", initialBalanceCents = 35000L),
)

private val sampleAccountRows = listOf(
    AccountWithTransactionCount(sampleAccounts[0], 48),
    AccountWithTransactionCount(sampleAccounts[1], 19),
    AccountWithTransactionCount(sampleAccounts[2], 6),
)

private val sampleAccountBalances = listOf(
    AccountBalance(accountId = 1L, accountName = "微信零钱", balanceCents = 118000L),
    AccountBalance(accountId = 2L, accountName = "招商银行卡", balanceCents = 2640050L),
    AccountBalance(accountId = 3L, accountName = "现金钱包", balanceCents = -3500L),
)

@Preview(name = "StageC - 资·账户", widthDp = 390, heightDp = 760, showBackground = true)
@Composable
private fun StageCAccountsPreview() {
    YunayuTheme(darkTheme = false) {
        SwissSpineScaffold(
            active = SwissNavDestination.ASSETS,
            weekCode = "W52",
            onSelect = {},
            containerColor = YunayuTheme.tokens.colors.canvasStone,
        ) {
            Column {
                AssetsTopBar(
                    activeTab = AssetsTab.ACCOUNTS,
                    addIsVolt = true,
                    onSelectTab = {},
                    onAddClick = {},
                )
                AccountListContent(
                    rows = sampleAccountRows,
                    balances = sampleAccountBalances,
                    balancesReady = true,
                    balancesFailed = false,
                    onEdit = {},
                )
            }
        }
    }
}

@Preview(name = "资·账户 · 360 小屏", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun AccountsCompact360Preview() {
    val longAccounts = listOf(
        AccountWithTransactionCount(
            Account(id = 1L, name = "中国农业银行日常校园联名储蓄卡", initialBalanceCents = 500000L),
            128,
        ),
        AccountWithTransactionCount(sampleAccounts[0], 48),
    )
    val longBalances = listOf(
        AccountBalance(accountId = 1L, accountName = "中国农业银行日常校园联名储蓄卡", balanceCents = -12345678L),
        AccountBalance(accountId = 2L, accountName = "微信零钱", balanceCents = 118000L),
    )
    val fixedRows = listOf(
        longAccounts[0],
        AccountWithTransactionCount(sampleAccounts[0].copy(id = 2L), 48),
    )
    YunayuTheme(darkTheme = false) {
        SwissSpineScaffold(
            active = SwissNavDestination.ASSETS,
            weekCode = "W52",
            onSelect = {},
            containerColor = YunayuTheme.tokens.colors.canvasStone,
        ) {
            Column {
                AssetsTopBar(
                    activeTab = AssetsTab.ACCOUNTS,
                    addIsVolt = true,
                    onSelectTab = {},
                    onAddClick = {},
                )
                AccountListContent(
                    rows = fixedRows,
                    balances = longBalances,
                    balancesReady = true,
                    balancesFailed = false,
                    onEdit = {},
                )
            }
        }
    }
}

@Preview(name = "资·账户 · 大字号", widthDp = 360, heightDp = 760, fontScale = 1.35f, showBackground = true)
@Composable
private fun AccountsLargeFontPreview() {
    AccountsCompact360Preview()
}

@Preview(name = "资·账户 · 含未指定", widthDp = 390, heightDp = 760, showBackground = true)
@Composable
private fun AccountsWithUnspecifiedPreview() {
    YunayuTheme(darkTheme = false) {
        SwissSpineScaffold(
            active = SwissNavDestination.ASSETS,
            weekCode = "W52",
            onSelect = {},
            containerColor = YunayuTheme.tokens.colors.canvasStone,
        ) {
            Column {
                AssetsTopBar(
                    activeTab = AssetsTab.ACCOUNTS,
                    addIsVolt = true,
                    onSelectTab = {},
                    onAddClick = {},
                )
                AccountListContent(
                    rows = sampleAccountRows,
                    balances = sampleAccountBalances + AccountBalance(
                        accountId = null,
                        accountName = null,
                        balanceCents = -3500L,
                    ),
                    balancesReady = true,
                    balancesFailed = false,
                    onEdit = {},
                )
            }
        }
    }
}

@Preview(name = "资·账户 · 余额失败", widthDp = 390, heightDp = 760, showBackground = true)
@Composable
private fun AccountsBalancesFailedPreview() {
    YunayuTheme(darkTheme = false) {
        SwissSpineScaffold(
            active = SwissNavDestination.ASSETS,
            weekCode = "W52",
            onSelect = {},
            containerColor = YunayuTheme.tokens.colors.canvasStone,
        ) {
            Column {
                AssetsTopBar(
                    activeTab = AssetsTab.ACCOUNTS,
                    addIsVolt = true,
                    onSelectTab = {},
                    onAddClick = {},
                )
                AccountListContent(
                    rows = sampleAccountRows,
                    balances = emptyList(),
                    balancesReady = true,
                    balancesFailed = true,
                    onEdit = {},
                )
            }
        }
    }
}

@Preview(name = "资·账户 · 空态", widthDp = 390, heightDp = 760, showBackground = true)
@Composable
private fun AccountsEmptyPreview() {
    YunayuTheme(darkTheme = false) {
        SwissSpineScaffold(
            active = SwissNavDestination.ASSETS,
            weekCode = "W52",
            onSelect = {},
            containerColor = YunayuTheme.tokens.colors.canvasStone,
        ) {
            Column {
                AssetsTopBar(
                    activeTab = AssetsTab.ACCOUNTS,
                    addIsVolt = true,
                    onSelectTab = {},
                    onAddClick = {},
                )
                AccountEmptyState(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Preview(name = "StageC - 资·订阅", widthDp = 390, heightDp = 760, showBackground = true)
@Composable
private fun StageCSubscriptionsPreview() {
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L
    val subs = listOf(
        Subscription(
            id = 1L,
            name = "iCloud+ 200GB",
            amountCents = 2100L,
            billingCycle = SubscriptionBillingCycle.MONTHLY,
            note = "自动续费",
            isActive = true,
            billingStartAt = now - 35L * dayMs,
        ),
        Subscription(
            id = 2L,
            name = "Apple Music 学生版",
            amountCents = 600L,
            billingCycle = SubscriptionBillingCycle.MONTHLY,
            note = null,
            isActive = true,
            billingStartAt = now + 2L * dayMs,
        ),
        Subscription(
            id = 3L,
            name = "JetBrains All Products",
            amountCents = 118800L,
            billingCycle = SubscriptionBillingCycle.YEARLY,
            note = "年付折算月均",
            isActive = true,
            billingStartAt = now - 20L * dayMs,
        ),
        Subscription(
            id = 4L,
            name = "视频会员",
            amountCents = 1980L,
            billingCycle = SubscriptionBillingCycle.MONTHLY,
            note = null,
            isActive = false,
            billingStartAt = now - 60L * dayMs,
        ),
    )
    YunayuTheme(darkTheme = false) {
        SwissSpineScaffold(
            active = SwissNavDestination.ASSETS,
            weekCode = "W52",
            onSelect = {},
            containerColor = YunayuTheme.tokens.colors.canvasStone,
        ) {
            Column {
                AssetsTopBar(
                    activeTab = AssetsTab.SUBSCRIPTIONS,
                    addIsVolt = false,
                    onSelectTab = {},
                    onAddClick = {},
                )
                SubscriptionContent(
                    uiState = SubscriptionManageUiState(
                        loading = false,
                        subscriptions = subs,
                        accounts = sampleAccounts,
                        selectedAccountId = 1L,
                        totalMonthlyCents = 12600L,
                        activeCount = 3,
                        dueCount = 2,
                    ),
                    onEdit = {},
                    onPostCharge = {},
                    onPostAllDue = {},
                    onSelectAccount = {},
                )
            }
        }
    }
}

@Preview(name = "资·订阅 · 无到期", widthDp = 390, heightDp = 760, showBackground = true)
@Composable
private fun SubscriptionsNoDuePreview() {
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L
    val subs = listOf(
        Subscription(
            id = 1L,
            name = "JetBrains All Products",
            amountCents = 118800L,
            billingCycle = SubscriptionBillingCycle.YEARLY,
            note = "年付折算月均",
            isActive = true,
            billingStartAt = now - 20L * dayMs,
        ),
        Subscription(
            id = 2L,
            name = "视频会员",
            amountCents = 1980L,
            billingCycle = SubscriptionBillingCycle.MONTHLY,
            note = null,
            isActive = false,
            billingStartAt = now - 60L * dayMs,
        ),
    )
    YunayuTheme(darkTheme = false) {
        SwissSpineScaffold(
            active = SwissNavDestination.ASSETS,
            weekCode = "W52",
            onSelect = {},
            containerColor = YunayuTheme.tokens.colors.canvasStone,
        ) {
            Column {
                AssetsTopBar(
                    activeTab = AssetsTab.SUBSCRIPTIONS,
                    addIsVolt = true,
                    onSelectTab = {},
                    onAddClick = {},
                )
                SubscriptionContent(
                    uiState = SubscriptionManageUiState(
                        loading = false,
                        subscriptions = subs,
                        accounts = sampleAccounts,
                        selectedAccountId = 1L,
                        totalMonthlyCents = 9900L,
                        activeCount = 1,
                        dueCount = 0,
                    ),
                    onEdit = {},
                    onPostCharge = {},
                    onPostAllDue = {},
                    onSelectAccount = {},
                )
            }
        }
    }
}

@Preview(name = "资·订阅 · 大字号", widthDp = 360, heightDp = 760, fontScale = 1.35f, showBackground = true)
@Composable
private fun SubscriptionsLargeFontPreview() {
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L
    val subs = listOf(
        Subscription(
            id = 1L,
            name = "JetBrains All Products 个人全套专业版年度订阅",
            amountCents = 1188000L,
            billingCycle = SubscriptionBillingCycle.YEARLY,
            note = "大字号与超长名称压力测试",
            isActive = true,
            billingStartAt = now - 35L * dayMs,
        ),
    )
    YunayuTheme(darkTheme = false) {
        SwissSpineScaffold(
            active = SwissNavDestination.ASSETS,
            weekCode = "W52",
            onSelect = {},
            containerColor = YunayuTheme.tokens.colors.canvasStone,
        ) {
            Column {
                AssetsTopBar(
                    activeTab = AssetsTab.SUBSCRIPTIONS,
                    addIsVolt = false,
                    onSelectTab = {},
                    onAddClick = {},
                )
                SubscriptionContent(
                    uiState = SubscriptionManageUiState(
                        loading = false,
                        subscriptions = subs,
                        accounts = sampleAccounts,
                        selectedAccountId = 1L,
                        totalMonthlyCents = 99000L,
                        activeCount = 1,
                        dueCount = 1,
                    ),
                    onEdit = {},
                    onPostCharge = {},
                    onPostAllDue = {},
                    onSelectAccount = {},
                )
            }
        }
    }
}

@Preview(name = "资·订阅 · 空态", widthDp = 390, heightDp = 760, showBackground = true)
@Composable
private fun SubscriptionsEmptyPreview() {
    YunayuTheme(darkTheme = false) {
        SwissSpineScaffold(
            active = SwissNavDestination.ASSETS,
            weekCode = "W52",
            onSelect = {},
            containerColor = YunayuTheme.tokens.colors.canvasStone,
        ) {
            Column {
                AssetsTopBar(
                    activeTab = AssetsTab.SUBSCRIPTIONS,
                    addIsVolt = true,
                    onSelectTab = {},
                    onAddClick = {},
                )
                SubscriptionContent(
                    uiState = SubscriptionManageUiState(
                        loading = false,
                        subscriptions = emptyList(),
                        accounts = sampleAccounts,
                        selectedAccountId = 1L,
                        totalMonthlyCents = 0L,
                        activeCount = 0,
                        dueCount = 0,
                    ),
                    onEdit = {},
                    onPostCharge = {},
                    onPostAllDue = {},
                    onSelectAccount = {},
                )
            }
        }
    }
}

@Preview(name = "资 · 顶栏两态", widthDp = 360, heightDp = 120, showBackground = true)
@Composable
private fun AssetsTopBarStatesPreview() {
    YunayuTheme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AssetsTopBar(
                activeTab = AssetsTab.ACCOUNTS,
                addIsVolt = true,
                onSelectTab = {},
                onAddClick = {},
            )
            AssetsTopBar(
                activeTab = AssetsTab.SUBSCRIPTIONS,
                addIsVolt = false,
                onSelectTab = {},
                onAddClick = {},
            )
        }
    }
}

@Preview(name = "StageC - 备", widthDp = 390, heightDp = 760, showBackground = true)
@Composable
private fun StageCBackupPreview() {
    YunayuTheme(darkTheme = false) {
        SwissSpineScaffold(
            active = SwissNavDestination.BACKUP,
            weekCode = "W52",
            onSelect = {},
            containerColor = YunayuTheme.tokens.colors.canvasStone,
        ) {
            BackupContent(
                uiState = BackupUiState(
                    lastSuccessfulBackupAt = System.currentTimeMillis() - 18L * 86_400_000L,
                    backupOverdue = true,
                    autoBackup = AutoBackupConfig(
                        enabled = true,
                        treeUri = "content://mock",
                        folderLabel = "Documents/Yunayu",
                        maxKeepCount = 4,
                        lastRunAt = System.currentTimeMillis() - 5L * 86_400_000L,
                    ),
                ),
                onPickFolder = {},
                onToggleAutoBackup = {},
                onRunAutoBackupNow = {},
                onClearAutoBackupDirectory = {},
                onExportJson = {},
                onExportCsv = {},
                onImport = {},
            )
        }
    }
}

@Preview(name = "StageC - 月度预算", widthDp = 390, heightDp = 420, showBackground = true)
@Composable
private fun StageCBudgetSheetPreview() {
    YunayuTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(YunayuTheme.tokens.colors.paperWarm)
                .padding(vertical = 20.dp),
        ) {
            MonthlyBudgetSheetBody(
                uiState = MonthlyBudgetUiState(
                    budgetCents = 300000L,
                    monthlySubscriptionCents = 12000L,
                    activeSubscriptionCount = 2,
                    recentExpenses = listOf(
                        RecentMonthExpense(month = 11, expenseCents = 284000L),
                        RecentMonthExpense(month = 12, expenseCents = 312000L),
                    ),
                    recommendations = listOf(
                        BudgetRecommendation(label = "紧缩", cents = 270000L, yuanText = "2700"),
                        BudgetRecommendation(label = "稳妥", cents = 300000L, yuanText = "3000"),
                        BudgetRecommendation(label = "宽松", cents = 340000L, yuanText = "3400"),
                    ),
                ),
                budgetText = "3000",
                saveFailed = false,
                onBudgetTextChange = {},
                onSelectRecommendation = {},
                onSave = {},
            )
        }
    }
}

@Preview(name = "StageC - 双栏标签选择器", widthDp = 390, heightDp = 340, showBackground = true)
@Composable
private fun StageCTagPickerPreview() {
    val rootDaily = Tag(id = 1L, name = "日常", parentId = null, sortOrder = 0)
    val rootStudy = Tag(id = 2L, name = "学习", parentId = null, sortOrder = 1)
    val rootFun = Tag(id = 3L, name = "娱乐", parentId = null, sortOrder = 2)
    val rootIncome = Tag(id = 4L, name = "收入", parentId = null, sortOrder = 3)
    val tree = linkedMapOf(
        rootDaily to listOf(
            Tag(id = 11L, name = "外出就餐", parentId = 1L, sortOrder = 0),
            Tag(id = 12L, name = "囤货食材", parentId = 1L, sortOrder = 1),
            Tag(id = 13L, name = "饮品零食", parentId = 1L, sortOrder = 2),
            Tag(id = 14L, name = "日用个护", parentId = 1L, sortOrder = 3),
            Tag(id = 15L, name = "交通出行", parentId = 1L, sortOrder = 4),
            Tag(id = 16L, name = "生活缴费", parentId = 1L, sortOrder = 5),
            Tag(id = 17L, name = "医疗健康", parentId = 1L, sortOrder = 6),
            Tag(id = 18L, name = "数码外设", parentId = 1L, sortOrder = 7),
        ),
        rootStudy to listOf(
            Tag(id = 21L, name = "学习资料", parentId = 2L, sortOrder = 0),
            Tag(id = 22L, name = "软件订阅", parentId = 2L, sortOrder = 1),
            Tag(id = 23L, name = "考试认证", parentId = 2L, sortOrder = 2),
            Tag(id = 24L, name = "学费住宿", parentId = 2L, sortOrder = 3),
        ),
        rootFun to listOf(
            Tag(id = 31L, name = "游戏影音", parentId = 3L, sortOrder = 0),
            Tag(id = 32L, name = "聚餐社交", parentId = 3L, sortOrder = 1),
            Tag(id = 33L, name = "骑行工具", parentId = 3L, sortOrder = 2),
            Tag(id = 34L, name = "钓鱼户外", parentId = 3L, sortOrder = 3),
        ),
        rootIncome to listOf(
            Tag(id = 41L, name = "生活费", parentId = 4L, sortOrder = 0),
            Tag(id = 42L, name = "兼职经营", parentId = 4L, sortOrder = 1),
            Tag(id = 43L, name = "AA收款", parentId = 4L, sortOrder = 2),
            Tag(id = 44L, name = "理财收益", parentId = 4L, sortOrder = 3),
        ),
    )
    YunayuTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(YunayuTheme.tokens.colors.canvasStone)
                .padding(16.dp),
        ) {
            SwissTagPickerCard(
                title = "选择分类",
                allTagsByRoot = tree,
                selectedIds = setOf(11L),
                onToggleSelect = {},
                onDismiss = {},
            )
        }
    }
}

@Preview(name = "StageC - SpineMsg 图标", widthDp = 240, heightDp = 240, showBackground = true)
@Composable
private fun StageCSpineMsgIconPreview() {
    Box(
        modifier = Modifier
            .size(240.dp)
            .background(Color(0xFFE8E8E1)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(168.dp)
                .clip(RoundedCornerShape(36.dp)),
        ) {
            val u = size.minDimension / 72f
            // 纸白底 + 左侧墨黑竖脊（对应 adaptive 108dp 中央 18..90 视口）
            drawRect(Color(0xFFF5F5F0))
            drawRect(Color(0xFF0D0D0D), size = Size(17f * u, size.height))
            // 左上荧光黄支出气泡（微上移）
            val r = 5.5f * u
            val vL = 22f * u
            val vT = 13f * u
            val vR = 60f * u
            val vB = 35f * u
            val voltBubble = Path().apply {
                moveTo(vL + r, vT)
                lineTo(vR - r, vT)
                quadraticTo(vR, vT, vR, vT + r)
                lineTo(vR, vB - r)
                quadraticTo(vR, vB, vR - r, vB)
                lineTo(vL, vB)
                lineTo(vL, vT + r)
                quadraticTo(vL, vT, vL + r, vT)
                close()
            }
            drawPath(voltBubble, Color(0xFFD9FF00))
            drawPath(voltBubble, Color(0xFF0D0D0D), style = Stroke(width = 2.6f * u, join = StrokeJoin.Miter))
            // 右下墨黑收入气泡
            val bL = 35f * u
            val bT = 40f * u
            val bR = 60f * u
            val bB = 56f * u
            val inkBubble = Path().apply {
                moveTo(bL + r, bT)
                lineTo(bR - r, bT)
                quadraticTo(bR, bT, bR, bT + r)
                lineTo(bR, bB)
                lineTo(bL + r, bB)
                quadraticTo(bL, bB, bL, bB - r)
                lineTo(bL, bT + r)
                quadraticTo(bL, bT, bL + r, bT)
                close()
            }
            drawPath(inkBubble, Color(0xFF0D0D0D))
        }
    }
}

@Preview(name = "StageC - 瑞士线性图标集", widthDp = 390, heightDp = 320, showBackground = true)
@Composable
private fun StageCIconsShowcasePreview() {
    val samples = listOf(
        "外出就餐" to false,
        "囤货食材" to false,
        "饮品零食" to false,
        "日用个护" to false,
        "服饰鞋包" to false,
        "数码外设" to false,
        "交通出行" to false,
        "生活缴费" to false,
        "医疗健康" to false,
        "学习资料" to false,
        "软件订阅" to false,
        "游戏影音" to false,
        "钓鱼户外" to false,
        "聚餐社交" to false,
        "生活费" to true,
        "理财收益" to true,
    )
    val tokens = YunayuTheme.tokens
    YunayuTheme(darkTheme = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.colors.paperPure)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            samples.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    row.forEach { (name, isIncome) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            CategoryBadge(tagName = name, isIncome = isIncome, size = 34.dp)
                            Text(
                                text = name.take(4),
                                style = tokens.typography.metaMono,
                                color = tokens.colors.inkSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}
