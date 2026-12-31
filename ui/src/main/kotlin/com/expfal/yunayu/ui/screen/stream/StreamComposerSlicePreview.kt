package com.expfal.yunayu.ui.screen.stream

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.expfal.yunayu.ui.component.BubbleKind
import com.expfal.yunayu.ui.screen.quickadd.QuickComposerContent
import com.expfal.yunayu.ui.screen.quickadd.QuickComposerUiState
import com.expfal.yunayu.ui.theme.YunayuTheme

private val DefaultCategories = listOf("餐食", "饮品", "通勤", "学习", "日用")

internal fun sampleStreamState(): LedgerStreamUiState = LedgerStreamUiState(
    weekCode = "W52",
    activeFilter = StreamFilter.ALL,
    dayGroups = listOf(
        StreamDayGroup(
            headerText = "12.30 周三 · 支 ¥128.00 · 收 ¥120.00",
            items = listOf(
                StreamBubbleItem(
                    id = 1L,
                    kind = BubbleKind.INCOME,
                    note = "兼职海报设计",
                    amountText = "+¥120.00",
                    metaText = "18:00 · 银行卡",
                    expandedDetail = "分类：兼职 · 收入",
                ),
                StreamBubbleItem(
                    id = 2L,
                    kind = BubbleKind.EXPENSE,
                    note = "聚餐火锅",
                    amountText = "-¥128.00",
                    metaText = "19:20 · 支付宝",
                    expandedDetail = "分类：餐食 · 支出",
                ),
            ),
        ),
        StreamDayGroup(
            headerText = "12.31 周四 · 支 ¥52.50",
            items = listOf(
                StreamBubbleItem(
                    id = 3L,
                    kind = BubbleKind.EXPENSE,
                    note = "地铁早高峰通勤",
                    amountText = "-¥4.00",
                    metaText = "08:42 · 支付宝",
                    expandedDetail = "分类：通勤 · 支出",
                ),
                StreamBubbleItem(
                    id = 4L,
                    kind = BubbleKind.EXPENSE,
                    note = "食堂二楼黄焖鸡",
                    amountText = "-¥18.50",
                    metaText = "12:18 · 微信零钱",
                    expandedDetail = "分类：餐食 · 支出",
                ),
                StreamBubbleItem(
                    id = 5L,
                    kind = BubbleKind.EXPENSE,
                    note = "下午冰美式续命",
                    amountText = "-¥30.00",
                    metaText = "15:10 · 微信零钱",
                    expandedDetail = "分类：饮品 · 支出",
                ),
            ),
        ),
    ),
)

internal fun sampleComposerExpenseState(): QuickComposerUiState = QuickComposerUiState(
    weekCode = "W52",
    kind = BubbleKind.EXPENSE,
    accountLabel = "微信零钱",
    amountText = "24.50",
    selectedCategory = "餐食",
    categories = DefaultCategories,
    note = "",
    remainingAfterText = "¥395.00",
    timeLabel = "此刻",
    isCustomTime = false,
)

internal fun sampleComposerTransferState(): QuickComposerUiState = QuickComposerUiState(
    weekCode = "W52",
    kind = BubbleKind.TRANSFER,
    accountLabel = "微信零钱",
    amountText = "24.50",
    selectedCategory = "餐食",
    categories = DefaultCategories,
    note = "",
    remainingAfterText = "¥419.50",
    timeLabel = "12.30",
    isCustomTime = true,
    transferToAccountLabel = "银行卡",
)

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun StreamNormalPreview() {
    YunayuTheme(darkTheme = false) {
        LedgerStreamContent(
            state = sampleStreamState(),
            onNavSelect = {},
            onFilterSelect = {},
            onBubbleClick = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun StreamFilterMenuPreview() {
    val filteredState = sampleStreamState().copy(
        activeFilter = StreamFilter.EXPENSE,
        searchQuery = "咖啡",
        filterMenuExpanded = true,
        dayGroups = listOf(
            StreamDayGroup(
                headerText = "12.31 周四 · 支 ¥30.00",
                items = listOf(
                    StreamBubbleItem(
                        id = 5L,
                        kind = BubbleKind.EXPENSE,
                        note = "下午冰美式续命",
                        amountText = "-¥30.00",
                        metaText = "15:10 · 微信零钱",
                        expandedDetail = "分类：饮品 · 支出",
                    ),
                ),
            ),
        ),
    )
    YunayuTheme(darkTheme = false) {
        LedgerStreamContent(
            state = filteredState,
            onNavSelect = {},
            onFilterSelect = {},
            onBubbleClick = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ComposerExpensePreview() {
    YunayuTheme(darkTheme = false) {
        QuickComposerContent(
            state = sampleComposerExpenseState(),
            onNavSelect = {},
            onKindSelect = {},
            onAccountClick = {},
            onBackToStream = {},
            onCategorySelect = {},
            onNoteChange = {},
            onDigit = {},
            onDelete = {},
            onClear = {},
            onTimeClick = {},
            onSave = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ComposerTransferPreview() {
    YunayuTheme(darkTheme = false) {
        QuickComposerContent(
            state = sampleComposerTransferState(),
            onNavSelect = {},
            onKindSelect = {},
            onAccountClick = {},
            onBackToStream = {},
            onCategorySelect = {},
            onNoteChange = {},
            onDigit = {},
            onDelete = {},
            onClear = {},
            onTimeClick = {},
            onSave = {},
        )
    }
}
