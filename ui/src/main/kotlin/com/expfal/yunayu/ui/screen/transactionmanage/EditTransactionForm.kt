package com.expfal.yunayu.ui.screen.transactionmanage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.ui.component.BubbleKind
import com.expfal.yunayu.ui.component.LivePreviewBubble
import com.expfal.yunayu.ui.component.SwissKeypad
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding
import com.expfal.yunayu.ui.util.formatTime
import com.expfal.yunayu.ui.util.localDateOf

/** 收/支方向瑞士锐角分段切换控件（浅深色模式均保持高对比）。 */
@Composable
internal fun EditTypeToggle(
    transactionType: TransactionType,
    onTypeChange: (TransactionType) -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Row(
        modifier = Modifier
            .background(tokens.colors.canvasStone, tokens.shapes.sharp)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf(
            TransactionType.EXPENSE to "支出",
            TransactionType.INCOME to "收入",
        ).forEach { (type, label) ->
            val selected = transactionType == type
            Box(
                modifier = Modifier
                    .clip(tokens.shapes.sharp)
                    .background(if (selected) tokens.colors.inkPrimary else Color.Transparent)
                    .clickable { onTypeChange(type) }
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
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
}

/** 交易和转账共用的瑞士静态顶栏（返回箭头 + 中央内容 + 可选右侧操作）。 */
@Composable
internal fun EditSwissTopBar(
    onBack: () -> Unit,
    backEnabled: Boolean,
    titleContent: @Composable () -> Unit,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    val tokens = YunayuTheme.tokens
    Column(modifier = Modifier.fillMaxWidth().background(tokens.colors.paperHeader)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(tokens.colors.spineBackground),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, top = 8.dp, end = 14.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(tokens.shapes.sharp)
                    .clickable(enabled = backEnabled, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = tokens.colors.inkPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                titleContent()
            }
            if (trailingContent != null) {
                Spacer(Modifier.width(8.dp))
                trailingContent()
            }
        }
        HorizontalDivider(thickness = tokens.dimens.borderStructural, color = tokens.colors.inkPrimary)
    }
}

/**
 * 交易与转账共用的瑞士 Plan B 静态编辑布局（无 `imePadding`、无软键盘显隐重排抽搐）。
 */
@Composable
internal fun EditEntrySwissLayout(
    kind: BubbleKind,
    previewTitle: String,
    amountText: String,
    occurredAt: Long,
    note: String,
    notePlaceholder: String,
    onNoteChange: (String) -> Unit,
    onDismissIme: () -> Unit,
    saving: Boolean,
    saveEnabled: Boolean,
    errorMessage: String?,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    onOpenDateTimePicker: () -> Unit,
    onSave: () -> Unit,
    selectorStrip: @Composable () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val previewSign = when (kind) {
        BubbleKind.EXPENSE -> "-¥"
        BubbleKind.INCOME -> "+¥"
        BubbleKind.TRANSFER -> "⇄ ¥"
    }
    val previewAlignment = when (kind) {
        BubbleKind.EXPENSE -> Alignment.CenterStart
        BubbleKind.INCOME -> Alignment.CenterEnd
        BubbleKind.TRANSFER -> Alignment.Center
    }
    val dateText = if (occurredAt > 0L) {
        val d = localDateOf(occurredAt)
        "${d.monthValue.toString().padStart(2, '0')}.${d.dayOfMonth.toString().padStart(2, '0')}"
    } else {
        "此刻"
    }
    val footerText = if (occurredAt > 0L) "${formatTime(occurredAt)} · 编辑" else "编辑中"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.colors.canvasStone),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = previewAlignment,
            ) {
                LivePreviewBubble(
                    kind = kind,
                    title = previewTitle,
                    amountSign = previewSign,
                    amountText = amountText.ifEmpty { "0" },
                    footerText = footerText,
                )
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = tokens.shapes.sharp,
                color = tokens.colors.paperPure,
                border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (note.isEmpty()) {
                        Text(
                            text = notePlaceholder,
                            style = tokens.typography.body.copy(fontSize = tokens.typography.metaMono.fontSize),
                            color = tokens.colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = note,
                        onValueChange = onNoteChange,
                        enabled = !saving,
                        singleLine = true,
                        textStyle = tokens.typography.body.copy(
                            color = tokens.colors.inkPrimary,
                            fontSize = tokens.typography.metaMono.fontSize,
                        ),
                        cursorBrush = SolidColor(tokens.colors.inkPrimary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onDismissIme() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = errorMessage,
                    style = tokens.typography.metaStrong,
                    color = tokens.colors.alertInk,
                )
            }
        }

        HorizontalDivider(color = tokens.colors.dividerSoft)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.colors.paperHeader)
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            selectorStrip()
        }

        HorizontalDivider(color = tokens.colors.gridLine)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.colors.paperHeader)
                .padding(
                    start = 10.dp,
                    top = 8.dp,
                    end = 10.dp,
                    bottom = smartNavBarBottomPadding(realExtra = 4.dp, fallback = 12.dp),
                ),
        ) {
            SwissKeypad(
                onDigit = { s -> s.firstOrNull()?.let(onDigit) },
                onDelete = onDelete,
                onClear = onClear,
                onSave = onSave,
                timeLabel = dateText,
                isCustomTime = occurredAt > 0L,
                onTimeClick = onOpenDateTimePicker,
                saveEnabled = saveEnabled,
                saving = saving,
                saveLabel = "保存",
            )
        }
    }
}

/** 标签选择行：已选标签以墨黑锐角标签展示（点击取消），右侧为「选择分类 › / 更换 ›」。 */
@Composable
internal fun EditTagChipsRow(
    selectedTagId: Long?,
    selectedTagName: String?,
    onSelectTag: (Long) -> Unit,
    onOpenTagPicker: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectedTagId != null) {
            Surface(
                onClick = { onSelectTag(selectedTagId) },
                shape = tokens.shapes.sharp,
                color = tokens.colors.inkPrimary,
                border = BorderStroke(tokens.dimens.borderStructural, tokens.colors.inkPrimary),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = selectedTagName ?: "已选标签",
                        style = tokens.typography.metaStrong,
                        color = tokens.colors.inkOnDark,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = "×",
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkOnDarkMuted,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        Surface(
            onClick = onOpenTagPicker,
            shape = tokens.shapes.sharp,
            color = tokens.colors.surfaceMuted,
            border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
        ) {
            Text(
                text = if (selectedTagId == null) "选择分类 ›" else "更换 ›",
                style = tokens.typography.metaStrong,
                color = tokens.colors.inkPrimary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}
