package com.expfal.yunayu.ui.screen.stream

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.QuickAddTemplate
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.ui.component.BubbleKind
import com.expfal.yunayu.ui.component.StreamBubbleCard
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissSpineScaffold
import com.expfal.yunayu.ui.screen.quickadd.QuickComposerContent
import com.expfal.yunayu.ui.screen.quickadd.QuickComposerFeedback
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

private val SampleTemplates = listOf(
    QuickAddTemplate(
        id = 1L,
        name = "早餐豆浆油条",
        amountCents = 700L,
        type = TransactionType.EXPENSE,
        tagId = 1L,
        accountId = 1L,
        note = "早餐",
    ),
    QuickAddTemplate(
        id = 2L,
        name = "地铁通勤",
        amountCents = 400L,
        type = TransactionType.EXPENSE,
        tagId = 2L,
        accountId = 1L,
        note = "地铁",
    ),
    QuickAddTemplate(
        id = 3L,
        name = "周末兼职补贴长标题名称",
        amountCents = 1_234_500L,
        type = TransactionType.INCOME,
        tagId = 3L,
        accountId = 2L,
        note = "兼职",
    ),
    QuickAddTemplate(
        id = 4L,
        name = "午饭",
        amountCents = 1_850L,
        type = TransactionType.EXPENSE,
        tagId = 1L,
        accountId = 1L,
        note = "午饭",
    ),
)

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

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ComposerExpressionPendingPreview() {
    YunayuTheme(darkTheme = false) {
        QuickComposerContent(
            state = sampleComposerExpenseState().copy(amountText = "12+8"),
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
            expressionEnabled = true,
            templatesVisible = true,
            templates = SampleTemplates,
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ComposerTrailingOperatorPreview() {
    YunayuTheme(darkTheme = false) {
        QuickComposerContent(
            state = sampleComposerExpenseState().copy(amountText = "12+"),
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
            saveEnabled = false,
            expressionEnabled = true,
            templatesVisible = true,
            templates = SampleTemplates,
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ComposerInvalidExpressionPreview() {
    YunayuTheme(darkTheme = false) {
        QuickComposerContent(
            state = sampleComposerExpenseState().copy(amountText = "10÷0"),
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
            saveEnabled = false,
            expressionEnabled = true,
            templatesVisible = true,
            templates = SampleTemplates,
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ComposerTemplatesPreview() {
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
            expressionEnabled = true,
            templates = SampleTemplates,
            appliedTemplateId = 1L,
            templatesVisible = true,
            canSaveTemplate = true,
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ComposerTemplateEmptyPreview() {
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
            expressionEnabled = true,
            templates = emptyList(),
            templatesVisible = true,
            canSaveTemplate = true,
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ComposerTemplateErrorPreview() {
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
            expressionEnabled = true,
            templates = SampleTemplates,
            templatesVisible = true,
            canSaveTemplate = true,
            feedback = QuickComposerFeedback(
                text = "模板没存上，请重试",
                isError = true,
                seq = 1,
            ),
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, showBackground = true)
@Composable
fun ComposerCompactPreview() {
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
            expressionEnabled = true,
            templates = SampleTemplates,
            templatesVisible = true,
            canSaveTemplate = true,
        )
    }
}

@Preview(widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun ComposerTallPreview() {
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
            expressionEnabled = true,
            templates = SampleTemplates,
            templatesVisible = true,
            canSaveTemplate = true,
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, fontScale = 1.35f, showBackground = true)
@Composable
fun ComposerLargeFontPreview() {
    YunayuTheme(darkTheme = false) {
        QuickComposerContent(
            state = sampleComposerExpenseState().copy(amountText = "12+8"),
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
            expressionEnabled = true,
            templates = SampleTemplates,
            templatesVisible = true,
            canSaveTemplate = true,
        )
    }
}

@Composable
private fun StreamSwipePreviewFrame(
    content: @Composable () -> Unit,
) {
    YunayuTheme(darkTheme = false) {
        SwissSpineScaffold(
            active = SwissNavDestination.STREAM,
            weekCode = "W52",
            onSelect = {},
            containerColor = YunayuTheme.tokens.colors.canvasStone,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SampleSwipeBubbleCard(
    item: StreamBubbleItem,
    previewOffsetDp: Float,
) {
    val alignment = when (item.kind) {
        BubbleKind.EXPENSE -> Alignment.CenterStart
        BubbleKind.INCOME -> Alignment.CenterEnd
        BubbleKind.TRANSFER -> Alignment.Center
    }
    StreamSwipeBubble(
        enabled = true,
        bubbleAlignment = alignment,
        onRepeat = {},
        onDelete = {},
        previewOffsetDp = previewOffsetDp,
    ) {
        StreamBubbleCard(
            kind = item.kind,
            title = item.note,
            amountText = item.amountText,
            metaText = item.metaText,
            expanded = false,
            expandedDetail = item.expandedDetail,
            onClick = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun StreamSwipeRestPreview() {
    YunayuTheme(darkTheme = false) {
        LedgerStreamContent(
            state = sampleStreamState(),
            onNavSelect = {},
            onFilterSelect = {},
            onBubbleClick = {},
            onRepeatBubble = {},
            onDeleteBubble = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 240, showBackground = true)
@Composable
fun StreamSwipeRightPreThresholdPreview() {
    StreamSwipePreviewFrame {
        SampleSwipeBubbleCard(
            item = sampleStreamState().dayGroups.last().items.first(),
            previewOffsetDp = 48f,
        )
    }
}

@Preview(widthDp = 372, heightDp = 240, showBackground = true)
@Composable
fun StreamSwipeRightPostThresholdPreview() {
    StreamSwipePreviewFrame {
        SampleSwipeBubbleCard(
            item = sampleStreamState().dayGroups.last().items.first(),
            previewOffsetDp = 80f,
        )
    }
}

@Preview(widthDp = 372, heightDp = 240, showBackground = true)
@Composable
fun StreamSwipeLeftPreThresholdPreview() {
    StreamSwipePreviewFrame {
        SampleSwipeBubbleCard(
            item = sampleStreamState().dayGroups.first().items.first(),
            previewOffsetDp = -48f,
        )
    }
}

@Preview(widthDp = 372, heightDp = 240, showBackground = true)
@Composable
fun StreamSwipeLeftPostThresholdPreview() {
    StreamSwipePreviewFrame {
        SampleSwipeBubbleCard(
            item = sampleStreamState().dayGroups.first().items.first(),
            previewOffsetDp = -80f,
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun StreamSwipeSelectionDisabledPreview() {
    YunayuTheme(darkTheme = false) {
        LedgerStreamContent(
            state = sampleStreamState().copy(
                selectionMode = true,
                selectedIds = setOf(3L, 4L),
            ),
            onNavSelect = {},
            onFilterSelect = {},
            onBubbleClick = {},
            onRepeatBubble = {},
            onDeleteBubble = {},
            swipeEnabled = false,
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, fontScale = 1.35f, showBackground = true)
@Composable
fun StreamSwipeCompactLargeFontPreview() {
    StreamSwipePreviewFrame {
        SampleSwipeBubbleCard(
            item = sampleStreamState().dayGroups.last().items.first(),
            previewOffsetDp = 80f,
        )
        SampleSwipeBubbleCard(
            item = sampleStreamState().dayGroups.first().items.first(),
            previewOffsetDp = -80f,
        )
    }
}

@Preview(widthDp = 372, heightDp = 320, showBackground = true)
@Composable
fun StreamTransferSwipePreview() {
    val transferItem = StreamBubbleItem(
        id = 99L,
        kind = BubbleKind.TRANSFER,
        note = "微信零钱 → 银行卡",
        amountText = "⇄ ¥500.00",
        metaText = "14:30 · 不计收支",
        expandedDetail = "微信零钱 → 银行卡 · 不影响本周预算",
        isTransfer = true,
    )
    StreamSwipePreviewFrame {
        SampleSwipeBubbleCard(item = transferItem, previewOffsetDp = 80f)
        SampleSwipeBubbleCard(item = transferItem, previewOffsetDp = -80f)
    }
}
