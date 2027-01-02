package com.expfal.yunayu.ui.screen.tagmanage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.ExpenseSeedTags
import com.expfal.yunayu.domain.model.IncomeTags
import com.expfal.yunayu.domain.model.Tag
import com.expfal.yunayu.domain.model.TagDeleteImpact
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissSpineScaffold
import com.expfal.yunayu.ui.theme.YunayuTheme

private val sampleRoots5 = listOf(
    Tag(id = 1L, name = ExpenseSeedTags.STUDY_ROOT_NAME, sortOrder = 0),
    Tag(id = 2L, name = ExpenseSeedTags.SOCIAL_ROOT_NAME, sortOrder = 1),
    Tag(id = 3L, name = ExpenseSeedTags.LIFE_ROOT_NAME, sortOrder = 2),
    Tag(id = 4L, name = ExpenseSeedTags.FUN_ROOT_NAME, sortOrder = 3),
    Tag(id = 5L, name = IncomeTags.INCOME_ROOT_NAME, sortOrder = 4),
)

private val sampleChildren5 = mapOf(
    1L to listOf(
        Tag(id = 11L, name = "学习资料", parentId = 1L, sortOrder = 0),
        Tag(id = 12L, name = ExpenseSeedTags.TAG_SUBSCRIPTION, parentId = 1L, sortOrder = 1),
        Tag(id = 13L, name = "考试认证", parentId = 1L, sortOrder = 2),
        Tag(id = 14L, name = "学费住宿", parentId = 1L, sortOrder = 3),
    ),
    2L to listOf(
        Tag(id = 21L, name = ExpenseSeedTags.TAG_GATHERING, parentId = 2L, sortOrder = 0),
        Tag(id = 22L, name = "借还支出", parentId = 2L, sortOrder = 1),
    ),
    3L to listOf(
        Tag(id = 31L, name = ExpenseSeedTags.TAG_DINING_OUT, parentId = 3L, sortOrder = 0),
        Tag(id = 32L, name = ExpenseSeedTags.TAG_STOCKPILE, parentId = 3L, sortOrder = 1),
        Tag(id = 33L, name = "饮品零食", parentId = 3L, sortOrder = 2),
        Tag(id = 34L, name = "日用个护", parentId = 3L, sortOrder = 3),
        Tag(id = 35L, name = "交通出行", parentId = 3L, sortOrder = 4),
        Tag(id = 36L, name = ExpenseSeedTags.TAG_BUSINESS_STOCK, parentId = 3L, sortOrder = 5),
    ),
    4L to listOf(
        Tag(id = 41L, name = "骑行工具", parentId = 4L, sortOrder = 0),
        Tag(id = 42L, name = "游戏影音", parentId = 4L, sortOrder = 1),
        Tag(id = 43L, name = "钓鱼户外", parentId = 4L, sortOrder = 2),
    ),
    5L to listOf(
        Tag(id = 51L, name = IncomeTags.LIVING_ALLOWANCE_TAG, parentId = 5L, sortOrder = 0),
        Tag(id = 52L, name = "兼职经营", parentId = 5L, sortOrder = 1),
        Tag(id = 53L, name = "AA收款", parentId = 5L, sortOrder = 2),
        Tag(id = 54L, name = "他人还款", parentId = 5L, sortOrder = 3),
        Tag(id = 55L, name = "理财收益", parentId = 5L, sortOrder = 4),
        Tag(id = 56L, name = "红包其他", parentId = 5L, sortOrder = 5),
    ),
)

private val longTagNameChildren = mapOf(
    1L to listOf(
        Tag(id = 11L, name = "学习资料", parentId = 1L, sortOrder = 0),
    ),
    2L to listOf(
        Tag(id = 21L, name = ExpenseSeedTags.TAG_GATHERING, parentId = 2L, sortOrder = 0),
    ),
    3L to listOf(
        Tag(id = 31L, name = "周末和同学去吃的那家校园旁火锅店", parentId = 3L, sortOrder = 0),
        Tag(id = 32L, name = ExpenseSeedTags.TAG_DINING_OUT, parentId = 3L, sortOrder = 1),
        Tag(id = 33L, name = "超市日用百货囤货与宿舍常备生活用品", parentId = 3L, sortOrder = 2),
    ),
    4L to listOf(
        Tag(id = 41L, name = "游戏影音", parentId = 4L, sortOrder = 0),
    ),
    5L to listOf(
        Tag(id = 51L, name = IncomeTags.LIVING_ALLOWANCE_TAG, parentId = 5L, sortOrder = 0),
    ),
)

@Composable
private fun TagPreviewShell(
    uiState: TagManageUiState,
    sortMode: Boolean = false,
    expandedRootIds: Set<Long> = emptySet(),
    darkTheme: Boolean = false,
) {
    YunayuTheme(darkTheme = darkTheme) {
        val tokens = YunayuTheme.tokens
        SwissSpineScaffold(
            active = SwissNavDestination.TAGS,
            weekCode = "W52",
            onSelect = {},
            containerColor = tokens.colors.canvasStone,
            isDarkTheme = darkTheme,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.colors.canvasStone),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.paperHeader),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "标签管理",
                            style = tokens.typography.bodyStrong,
                            color = tokens.colors.inkPrimary,
                        )
                    }
                    HorizontalDivider(
                        thickness = tokens.dimens.borderStructural,
                        color = tokens.colors.inkPrimary,
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    TagManageContent(
                        uiState = uiState,
                        sortMode = sortMode,
                        expandedRootIds = expandedRootIds,
                        feedback = null,
                        onDismissFeedback = {},
                        onEnterSortMode = {},
                        onExitSortMode = {},
                        onToggleRoot = {},
                        onToggleExpandAll = {},
                        onOpenAddRootPicker = {},
                        onOpenAddForRoot = {},
                        onEditTag = {},
                        onMoveUp = { _, _, _ -> },
                        onMoveDown = { _, _, _ -> },
                        onReorderCommit = { _, _ -> },
                        onRetryLoad = {},
                    )
                }
            }
        }
    }
}

@Preview(name = "签·浏览态默认全折叠 5组", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun TagCatalogCollapsed5RootsPreview() {
    TagPreviewShell(
        uiState = TagManageUiState(
            loading = false,
            roots = sampleRoots5,
            childrenByRoot = sampleChildren5,
        ),
    )
}

@Preview(name = "签·生活组展开", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun TagCatalogLifeExpandedPreview() {
    TagPreviewShell(
        uiState = TagManageUiState(
            loading = false,
            roots = sampleRoots5,
            childrenByRoot = sampleChildren5,
        ),
        expandedRootIds = setOf(3L),
    )
}

@Preview(name = "签·412x915 高屏", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun TagCatalog412Preview() {
    TagPreviewShell(
        uiState = TagManageUiState(
            loading = false,
            roots = sampleRoots5,
            childrenByRoot = sampleChildren5,
        ),
        expandedRootIds = setOf(3L),
    )
}

@Preview(
    name = "签·长标签名 fontScale 1.3",
    widthDp = 360,
    heightDp = 640,
    fontScale = 1.3f,
    showBackground = true,
)
@Composable
private fun TagCatalogLongNameLargeFont13Preview() {
    TagPreviewShell(
        uiState = TagManageUiState(
            loading = false,
            roots = sampleRoots5,
            childrenByRoot = longTagNameChildren,
        ),
        expandedRootIds = setOf(3L),
    )
}

@Preview(
    name = "签·长标签名 fontScale 2.0",
    widthDp = 360,
    heightDp = 640,
    fontScale = 2.0f,
    showBackground = true,
)
@Composable
private fun TagCatalogLongNameLargeFont20Preview() {
    TagPreviewShell(
        uiState = TagManageUiState(
            loading = false,
            roots = sampleRoots5,
            childrenByRoot = longTagNameChildren,
        ),
        expandedRootIds = setOf(3L),
    )
}

@Preview(name = "签·排序态", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun TagSortModePreview() {
    TagPreviewShell(
        uiState = TagManageUiState(
            loading = false,
            roots = sampleRoots5,
            childrenByRoot = sampleChildren5,
        ),
        sortMode = true,
        expandedRootIds = setOf(1L, 3L),
    )
}

@Preview(
    name = "签·排序态 fontScale 1.3",
    widthDp = 360,
    heightDp = 640,
    fontScale = 1.3f,
    showBackground = true,
)
@Composable
private fun TagSortModeLargeFont13Preview() {
    TagPreviewShell(
        uiState = TagManageUiState(
            loading = false,
            roots = sampleRoots5,
            childrenByRoot = longTagNameChildren,
        ),
        sortMode = true,
        expandedRootIds = setOf(3L),
    )
}

@Preview(name = "签·空分组展开", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun TagEmptyGroupExpandedPreview() {
    TagPreviewShell(
        uiState = TagManageUiState(
            loading = false,
            roots = sampleRoots5,
            childrenByRoot = sampleChildren5 + (2L to emptyList()),
        ),
        expandedRootIds = setOf(2L),
    )
}

@Preview(name = "签·仅 4 个根", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun TagFourRootsOnlyPreview() {
    val fourRoots = sampleRoots5.take(4)
    val fourChildren = sampleChildren5.filterKeys { it != 5L }
    TagPreviewShell(
        uiState = TagManageUiState(
            loading = false,
            roots = fourRoots,
            childrenByRoot = fourChildren,
        ),
    )
}

@Preview(name = "签·加载失败", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun TagLoadFailedPreview() {
    TagPreviewShell(
        uiState = TagManageUiState(
            loading = false,
            loadFailed = true,
        ),
    )
}

@Preview(name = "签·编辑弹窗 种子标签", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun TagEditSeedDialogPreview() {
    YunayuTheme(darkTheme = false) {
        TagEditDialog(
            tag = Tag(id = 31L, name = ExpenseSeedTags.TAG_DINING_OUT, parentId = 3L),
            rootName = ExpenseSeedTags.LIFE_ROOT_NAME,
            busy = false,
            errorMessage = null,
            onConfirm = {},
            onRequestDelete = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "签·删除确认 种子+有记账", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun TagDeleteSeedWithTxDialogPreview() {
    YunayuTheme(darkTheme = false) {
        TagDeleteConfirmDialog(
            tag = Tag(id = 31L, name = ExpenseSeedTags.TAG_DINING_OUT, parentId = 3L),
            rootName = ExpenseSeedTags.LIFE_ROOT_NAME,
            impact = TagDeleteImpact(
                subtreeNodeCount = 1,
                affectedTransactionCount = 18,
                subtreeNames = listOf(ExpenseSeedTags.TAG_DINING_OUT),
            ),
            busy = false,
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "签·删除确认 非种子+0笔记账", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun TagDeletePlainZeroTxDialogPreview() {
    YunayuTheme(darkTheme = false) {
        TagDeleteConfirmDialog(
            tag = Tag(id = 99L, name = "临时标签", parentId = 3L),
            rootName = ExpenseSeedTags.LIFE_ROOT_NAME,
            impact = TagDeleteImpact(
                subtreeNodeCount = 1,
                affectedTransactionCount = 0,
                subtreeNames = listOf("临时标签"),
            ),
            busy = false,
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "签·深色 Token 抽查", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun TagDarkTokensPreview() {
    TagPreviewShell(
        uiState = TagManageUiState(
            loading = false,
            roots = sampleRoots5,
            childrenByRoot = sampleChildren5,
        ),
        expandedRootIds = setOf(3L),
        darkTheme = true,
    )
}
