package com.expfal.yunayu.ui.screen.backup

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.domain.model.AutoBackupConfig
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding
import com.expfal.yunayu.ui.util.formatDate
import com.expfal.yunayu.ui.util.vibrateSuccess
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val DAY_MILLIS = 86_400_000L
private const val SUCCESS_FEEDBACK_AUTO_DISMISS_MS = 6_000L
private val DIALOG_ALERT_HEADER_INK = Color(0xFFFAFAFA)

/** 「备份与恢复」：瑞士白黑建筑风格，SAF 导出 JSON / CSV 或导入整库替换。 */
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    viewModel: BackupViewModel = viewModel(),
    embedded: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resolver = context.applicationContext.contentResolver
    var pendingImport by rememberSaveable { mutableStateOf<Uri?>(null) }
    var directorySelectionSeq by rememberSaveable { mutableIntStateOf(0) }

    if (!embedded) {
        BackHandler { if (!uiState.busy) onBack() }
    }

    val createDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onExport { resolver.openOutputStream(uri, "wt") ?: error("无法打开输出文件") }
        }
    }

    val createCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onExportCsv { resolver.openOutputStream(uri, "wt") ?: error("无法打开输出文件") }
        }
    }

    val openDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        pendingImport = uri
    }

    val openTree = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri: Uri? ->
        if (uri != null) {
            directorySelectionSeq += 1
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { resolver.takePersistableUriPermission(uri, flags) }
            val folderLabel = runCatching {
                DocumentsContract.getTreeDocumentId(uri).substringAfter(':', uri.lastPathSegment ?: "已选文件夹")
            }.getOrDefault(uri.lastPathSegment ?: "已选文件夹")
            viewModel.onAutoBackupDirectorySelected(uri.toString(), folderLabel.ifBlank { "已选文件夹" })
        }
    }

    pendingImport?.let { uri ->
        RestoreConfirmDialog(
            fileUri = uri,
            busy = uiState.busy,
            onDismiss = { pendingImport = null },
            onConfirm = {
                pendingImport = null
                context.vibrateSuccess()
                viewModel.onImport { resolver.openInputStream(uri) ?: error("无法打开备份文件") }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.colors.canvasStone),
    ) {
        if (!embedded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(tokens.colors.spineBackground),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.paperHeader)
                    .padding(start = 8.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(tokens.shapes.sharp)
                        .clickable(enabled = !uiState.busy, onClick = onBack),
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
                Text(
                    text = "备份与恢复",
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                )
            }
            HorizontalDivider(thickness = tokens.dimens.borderStructural, color = tokens.colors.inkPrimary)
        }

        BackupContent(
            uiState = uiState,
            onPickFolder = { openTree.launch(null) },
            onToggleAutoBackup = viewModel::onToggleAutoBackup,
            onRunAutoBackupNow = viewModel::onRunAutoBackupNow,
            onClearAutoBackupDirectory = viewModel::onClearAutoBackupDirectory,
            onExportJson = {
                val date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                createDoc.launch("spinemsg-backup-$date.json")
            },
            onExportCsv = {
                val date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                createCsv.launch("spinemsg-ledger-$date.csv")
            },
            onImport = { openDoc.launch(arrayOf("application/json", "text/*", "*/*")) },
            modifier = Modifier.weight(1f),
            directorySelectionSeq = directorySelectionSeq,
        )
    }
}

@Composable
internal fun BackupContent(
    uiState: BackupUiState,
    onPickFolder: () -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onRunAutoBackupNow: () -> Unit,
    onClearAutoBackupDirectory: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
    directorySelectionSeq: Int = 0,
) {
    val tokens = YunayuTheme.tokens
    var dismissedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val feedbackKey = uiState.error?.let { "E:$directorySelectionSeq:$it" }
        ?: uiState.message?.let { "M:$directorySelectionSeq:$it" }
    val isErrorFeedback = uiState.error != null
    val feedbackText = uiState.error ?: uiState.message
    val showFeedback = uiState.busy || (feedbackKey != null && feedbackKey != dismissedKey)

    LaunchedEffect(uiState.busy, feedbackKey) {
        if (uiState.busy || feedbackKey == null || (dismissedKey != null && dismissedKey != feedbackKey)) {
            dismissedKey = null
        }
    }

    LaunchedEffect(feedbackKey, uiState.busy, isErrorFeedback) {
        if (!uiState.busy && feedbackKey != null && !isErrorFeedback && feedbackKey != dismissedKey) {
            delay(SUCCESS_FEEDBACK_AUTO_DISMISS_MS)
            dismissedKey = feedbackKey
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.colors.canvasStone),
    ) {
        BackupFeedbackStrip(
            visible = showFeedback,
            busy = uiState.busy,
            text = feedbackText,
            isError = isErrorFeedback,
            onDismiss = {
                if (feedbackKey != null) {
                    dismissedKey = feedbackKey
                }
            },
        )
        BackupStatusMasthead(
            lastSuccessfulBackupAt = uiState.lastSuccessfulBackupAt,
            backupOverdue = uiState.backupOverdue,
            autoBackup = uiState.autoBackup,
        )
        HorizontalDivider(
            thickness = tokens.dimens.borderStructural,
            color = tokens.colors.inkPrimary,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = smartNavBarBottomPadding(realExtra = 14.dp, fallback = 24.dp)),
        ) {
            ExportSection(
                busy = uiState.busy,
                onExportJson = onExportJson,
                onExportCsv = onExportCsv,
            )
            HorizontalDivider(
                thickness = tokens.dimens.borderStructural,
                color = tokens.colors.dividerSubtle,
            )
            AutoBackupSection(
                config = uiState.autoBackup,
                busy = uiState.busy,
                onPickFolder = onPickFolder,
                onToggleEnabled = onToggleAutoBackup,
                onRunNow = onRunAutoBackupNow,
                onClearFolder = onClearAutoBackupDirectory,
            )
            Spacer(Modifier.height(20.dp))
            RestoreDangerSection(
                busy = uiState.busy,
                onImport = onImport,
            )
        }
    }
}

@Composable
private fun BackupFeedbackStrip(
    visible: Boolean,
    busy: Boolean,
    text: String?,
    isError: Boolean,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val showErrorStyle = !busy && isError
    val anchorColor = if (showErrorStyle) tokens.colors.alertBlockFill else tokens.colors.inkPrimary
    val dividerColor = if (showErrorStyle) tokens.colors.alertInk else tokens.colors.inkPrimary
    val textColor = if (showErrorStyle) tokens.colors.alertInk else tokens.colors.inkPrimary

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = tween(durationMillis = 160)) +
            fadeIn(animationSpec = tween(durationMillis = 160)),
        exit = shrinkVertically(animationSpec = tween(durationMillis = 120)) +
            fadeOut(animationSpec = tween(durationMillis = 120)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .background(tokens.colors.paperPure)
                    .drawLeftAnchor(anchorColor, tokens.dimens.borderAnchor)
                    .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = tokens.colors.inkPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "处理中…",
                        style = tokens.typography.bodyStrong.copy(fontFeatureSettings = "tnum"),
                        color = tokens.colors.inkPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    )
                } else {
                    Text(
                        text = text.orEmpty(),
                        style = tokens.typography.bodyStrong.copy(fontFeatureSettings = "tnum"),
                        color = textColor,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(tokens.shapes.sharp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "关闭提示"
                            }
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
            }
            HorizontalDivider(
                thickness = tokens.dimens.borderStructural,
                color = dividerColor,
            )
        }
    }
}

@Composable
private fun BackupStatusMasthead(
    lastSuccessfulBackupAt: Long?,
    backupOverdue: Boolean,
    autoBackup: AutoBackupConfig,
) {
    val tokens = YunayuTheme.tokens
    val neverBackedUp = lastSuccessfulBackupAt == null
    val alertState = neverBackedUp || backupOverdue
    val eyebrowText = when {
        neverBackedUp -> "备份状态"
        backupOverdue -> "距上次成功备份 · 已超过 14 天"
        else -> "距上次成功备份"
    }
    val eyebrowColor = if (alertState) tokens.colors.alertInk else tokens.colors.inkSecondary
    val heroColor = if (alertState) tokens.colors.alertInk else tokens.colors.inkPrimary
    val daysSinceBackup = lastSuccessfulBackupAt?.let { last ->
        ((System.currentTimeMillis() - last) / DAY_MILLIS).coerceAtLeast(0L)
    }
    val autoStatusText = autoBackupStatusLabel(autoBackup)
    val autoStatusColor = if (autoBackup.hasDirectory && autoBackup.enabled) {
        tokens.colors.inkPrimary
    } else {
        tokens.colors.inkSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.colors.paperWarm)
            .height(IntrinsicSize.Min),
    ) {
        Column(
            modifier = Modifier
                .weight(7f)
                .fillMaxHeight()
                .heightIn(min = 104.dp)
                .padding(start = 16.dp, top = 12.dp, end = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = eyebrowText,
                style = tokens.typography.metaStrong.copy(fontFeatureSettings = "tnum"),
                color = eyebrowColor,
            )
            Spacer(Modifier.height(6.dp))
            if (daysSinceBackup == null) {
                Text(
                    text = "从未备份",
                    style = tokens.typography.displayStat,
                    color = heroColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = daysSinceBackup.toString(),
                        style = tokens.typography.heroInt,
                        color = heroColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "天",
                        style = tokens.typography.heroAffix,
                        color = heroColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (lastSuccessfulBackupAt != null) {
                    "上次成功备份 ${formatDate(lastSuccessfulBackupAt)}"
                } else {
                    "建议先导出一份 JSON 完整备份"
                },
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
            )
        }

        Box(
            modifier = Modifier
                .width(tokens.dimens.borderStructural)
                .fillMaxHeight()
                .background(tokens.colors.dividerWarm),
        )

        Column(
            modifier = Modifier
                .weight(5f)
                .fillMaxHeight()
                .heightIn(min = 104.dp)
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "每周自动备份",
                    style = tokens.typography.metaStrong,
                    color = tokens.colors.inkSecondary,
                )
                Text(
                    text = autoStatusText,
                    style = tokens.typography.bodyStrong,
                    color = autoStatusColor,
                )
            }
            Text(
                text = "保留最近 ${autoBackup.maxKeepCount} 份",
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
            )
        }
    }
}

@Composable
private fun SectionHeader(
    number: String,
    title: String,
    trailingText: String? = null,
    numberColor: Color = YunayuTheme.tokens.colors.inkMuted,
    titleColor: Color = YunayuTheme.tokens.colors.inkPrimary,
    verticalAlignment: Alignment.Vertical = Alignment.Bottom,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val tokens = YunayuTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = verticalAlignment,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = number,
                style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                color = numberColor,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = tokens.typography.bodyStrong,
                color = titleColor,
            )
        }
        when {
            trailingContent != null -> trailingContent()
            trailingText != null -> Text(
                text = trailingText,
                style = tokens.typography.metaMono,
                color = tokens.colors.inkMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun ExportSection(
    busy: Boolean,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        SectionHeader(
            number = "01",
            title = "导出",
            trailingText = "JSON · CSV",
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExportTile(
                badge = "JSON",
                title = "完整备份",
                subtitle = "含模板与主题 · 可整库恢复",
                contentDescription = "导出 JSON 完整备份",
                primary = true,
                busy = busy,
                onClick = onExportJson,
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight(),
            )
            ExportTile(
                badge = "CSV",
                title = "流水表格",
                subtitle = "仅供查看 · 不可用于恢复",
                contentDescription = "导出 CSV 流水表格",
                primary = false,
                busy = busy,
                onClick = onExportCsv,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun ExportTile(
    badge: String,
    title: String,
    subtitle: String,
    contentDescription: String,
    primary: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    val bgColor = when {
        busy -> tokens.colors.surfaceMuted
        primary -> tokens.colors.volt
        else -> tokens.colors.paperPure
    }
    val border = when {
        busy -> BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder)
        primary -> BorderStroke(tokens.dimens.borderStructural, tokens.colors.voltStroke)
        else -> BorderStroke(tokens.dimens.borderStructural, tokens.colors.inkPrimary)
    }
    val badgeColor = when {
        busy -> tokens.colors.inkMuted
        primary -> tokens.colors.voltStroke
        else -> tokens.colors.inkSecondary
    }
    val titleColor = when {
        busy -> tokens.colors.inkMuted
        primary -> tokens.colors.voltStroke
        else -> tokens.colors.inkPrimary
    }
    val subtitleColor = when {
        busy -> tokens.colors.inkMuted
        primary -> tokens.colors.voltStroke
        else -> tokens.colors.inkSecondary
    }
    val anchorModifier = if (primary) {
        val anchorColor = if (!busy) tokens.colors.voltStroke else tokens.colors.cardBorder
        Modifier.drawLeftAnchor(anchorColor, tokens.dimens.borderAnchor)
    } else {
        Modifier
    }

    Surface(
        onClick = onClick,
        enabled = !busy,
        shape = tokens.shapes.sharp,
        color = bgColor,
        border = border,
        modifier = modifier
            .heightIn(min = 96.dp)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            }
            .then(anchorModifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (primary) 16.dp else 12.dp,
                    top = 12.dp,
                    end = 12.dp,
                    bottom = 12.dp,
                ),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = badge,
                style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                color = badgeColor,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = if (primary) tokens.typography.tileTitle else tokens.typography.bodyStrong,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = tokens.typography.metaMono,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AutoBackupSection(
    config: AutoBackupConfig,
    busy: Boolean,
    onPickFolder: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onRunNow: () -> Unit,
    onClearFolder: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val statusText = autoBackupStatusLabel(config)
    val statusColor = if (config.hasDirectory && config.enabled) {
        tokens.colors.inkPrimary
    } else {
        tokens.colors.inkSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        SectionHeader(
            number = "02",
            title = "每周自动备份",
            verticalAlignment = Alignment.CenterVertically,
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = statusText,
                        style = tokens.typography.metaMono,
                        color = statusColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = config.enabled && config.hasDirectory,
                        onCheckedChange = { checked ->
                            if (checked && !config.hasDirectory) {
                                onPickFolder()
                            } else {
                                onToggleEnabled(checked)
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.semantics { contentDescription = "每周自动本地备份" },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = tokens.colors.inkOnDark,
                            checkedTrackColor = tokens.colors.inkPrimary,
                            checkedBorderColor = tokens.colors.inkPrimary,
                            uncheckedThumbColor = tokens.colors.inkSecondary,
                            uncheckedTrackColor = tokens.colors.surfaceMuted,
                            uncheckedBorderColor = tokens.colors.cardBorder,
                        ),
                    )
                }
            },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "离线写入选定文件夹，保留最近 ${config.maxKeepCount} 份",
            style = tokens.typography.metaMono,
            color = tokens.colors.inkSecondary,
        )
        Spacer(Modifier.height(10.dp))

        Surface(
            shape = tokens.shapes.sharp,
            color = tokens.colors.paperPure,
            border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (config.hasDirectory) {
                    val folderLabel = config.folderLabel ?: "已选文件夹"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "更换文件夹，当前目录：$folderLabel"
                            }
                            .clickable(enabled = !busy, onClick = onPickFolder)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "目录",
                                style = tokens.typography.metaMono,
                                color = tokens.colors.inkMuted,
                            )
                            Text(
                                text = folderLabel,
                                style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                                color = if (!busy) tokens.colors.inkPrimary else tokens.colors.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            config.lastRunAt?.let { lastRun ->
                                Text(
                                    text = "上次自动备份 ${formatDate(lastRun)}",
                                    style = tokens.typography.metaMono,
                                    color = if (!busy) tokens.colors.inkSecondary else tokens.colors.inkMuted,
                                )
                            }
                        }
                        Text(
                            text = "更换文件夹 ›",
                            style = tokens.typography.metaStrong,
                            color = if (!busy) tokens.colors.inkPrimary else tokens.colors.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                config.lastError?.let { err ->
                    if (config.hasDirectory) {
                        HorizontalDivider(
                            thickness = tokens.dimens.borderCard,
                            color = tokens.colors.dividerSoft,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawLeftAnchor(tokens.colors.alertBlockFill, tokens.dimens.borderAnchor)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = err,
                            style = tokens.typography.metaStrong.copy(fontFeatureSettings = "tnum"),
                            color = tokens.colors.alertInk,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (config.hasDirectory || config.lastError != null) {
                    HorizontalDivider(
                        thickness = tokens.dimens.borderCard,
                        color = tokens.colors.dividerSoft,
                    )
                }

                if (config.hasDirectory) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "立即备份一次"
                                }
                                .clickable(enabled = !busy, onClick = onRunNow)
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "立即备份一次",
                                style = tokens.typography.bodyStrong,
                                color = if (!busy) tokens.colors.inkPrimary else tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(tokens.dimens.borderStructural)
                                .fillMaxHeight()
                                .background(tokens.colors.cardBorder),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "解除绑定"
                                }
                                .clickable(enabled = !busy, onClick = onClearFolder)
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "解除绑定",
                                style = tokens.typography.bodyStrong,
                                color = if (!busy) tokens.colors.inkSecondary else tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "选择备份文件夹"
                            }
                            .clickable(enabled = !busy, onClick = onPickFolder)
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "选择备份文件夹",
                            style = tokens.typography.bodyStrong,
                            color = if (!busy) tokens.colors.inkPrimary else tokens.colors.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RestoreDangerSection(
    busy: Boolean,
    onImport: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val borderColor = if (!busy) tokens.colors.alertInk else tokens.colors.cardBorder
    val anchorColor = if (!busy) tokens.colors.alertBlockFill else tokens.colors.cardBorder
    val titleColor = if (!busy) tokens.colors.alertInk else tokens.colors.inkMuted
    val subtitleColor = if (!busy) tokens.colors.inkSecondary else tokens.colors.inkMuted

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = tokens.dimens.barHighlightStroke,
            color = tokens.colors.alertInk,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
        ) {
            SectionHeader(
                number = "03",
                title = "恢复 · 危险操作",
                numberColor = tokens.colors.alertInk,
                titleColor = tokens.colors.alertInk,
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                onClick = onImport,
                enabled = !busy,
                shape = tokens.shapes.sharp,
                color = tokens.colors.paperPure,
                border = BorderStroke(tokens.dimens.borderStructural, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = "从 JSON 文件恢复"
                    }
                    .drawLeftAnchor(anchorColor, tokens.dimens.borderAnchor),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "从 JSON 文件恢复",
                            style = tokens.typography.bodyStrong,
                            color = titleColor,
                        )
                        Text(
                            text = "整库替换本机账本，恢复前会再次确认",
                            style = tokens.typography.metaMono,
                            color = subtitleColor,
                        )
                    }
                    Text(
                        text = "›",
                        style = tokens.typography.metaMono,
                        color = titleColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun RestoreConfirmDialog(
    fileUri: Uri,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    var acknowledged by rememberSaveable(fileUri) { mutableStateOf(false) }
    val fileName = fileUri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "已选文件"
    val confirmEnabled = acknowledged && !busy

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = tokens.shapes.sharp,
            color = tokens.colors.paperPure,
            border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.inkPrimary),
            shadowElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .background(tokens.colors.alertBlockFill)
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "危险操作 · 整库替换",
                        style = tokens.typography.bodyStrong,
                        color = DIALOG_ALERT_HEADER_INK,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(tokens.shapes.sharp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "关闭"
                            }
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "×",
                            style = tokens.typography.tileTitle,
                            color = DIALOG_ALERT_HEADER_INK,
                        )
                    }
                }
                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.alertInk,
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "将用以下文件替换本机全部数据",
                        style = tokens.typography.body,
                        color = tokens.colors.inkSecondary,
                    )
                    Surface(
                        shape = tokens.shapes.sharp,
                        color = tokens.colors.surfaceMuted,
                        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = fileName,
                            style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                            color = tokens.colors.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "替换后会被覆盖",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkPrimary,
                        )
                        Text(
                            text = "· 账户、标签、收支、转账、订阅、预算",
                            style = tokens.typography.body,
                            color = tokens.colors.inkSecondary,
                        )
                        Text(
                            text = "· 常用模板与主题偏好",
                            style = tokens.typography.body,
                            color = tokens.colors.inkSecondary,
                        )
                    }
                    Text(
                        text = "此操作无法撤销。建议先导出一份 JSON 备份。",
                        style = tokens.typography.metaStrong,
                        color = tokens.colors.alertInk,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(tokens.shapes.sharp)
                            .toggleable(
                                value = acknowledged,
                                enabled = !busy,
                                role = Role.Checkbox,
                                onValueChange = { acknowledged = it },
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = acknowledged,
                            onCheckedChange = null,
                            enabled = !busy,
                            colors = CheckboxDefaults.colors(
                                checkedColor = tokens.colors.alertInk,
                                uncheckedColor = tokens.colors.inkSecondary,
                                checkmarkColor = tokens.colors.paperPure,
                                disabledCheckedColor = tokens.colors.inkMuted,
                                disabledUncheckedColor = tokens.colors.cardBorder,
                                disabledIndeterminateColor = tokens.colors.inkMuted,
                            ),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "我已了解：本机现有数据将被替换",
                            style = tokens.typography.bodyStrong,
                            color = tokens.colors.inkPrimary,
                        )
                    }
                }

                HorizontalDivider(
                    thickness = tokens.dimens.borderStructural,
                    color = tokens.colors.inkPrimary,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onDismiss,
                        enabled = !busy,
                        shape = tokens.shapes.sharp,
                        color = if (!busy) tokens.colors.inkPrimary else tokens.colors.surfaceMuted,
                        border = if (busy) BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "取消",
                                style = tokens.typography.bodyStrong,
                                color = if (!busy) tokens.colors.inkOnDark else tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Surface(
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        shape = tokens.shapes.sharp,
                        color = if (confirmEnabled) tokens.colors.paperPure else tokens.colors.surfaceMuted,
                        border = if (confirmEnabled) {
                            BorderStroke(tokens.dimens.borderStructural, tokens.colors.alertInk)
                        } else {
                            BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "替换并恢复",
                                style = tokens.typography.bodyStrong,
                                color = if (confirmEnabled) tokens.colors.alertInk else tokens.colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun autoBackupStatusLabel(config: AutoBackupConfig): String = when {
    !config.hasDirectory -> "未设置"
    config.enabled -> "已开启"
    else -> "已暂停"
}

private fun Modifier.drawLeftAnchor(
    color: Color,
    width: Dp,
): Modifier = drawWithContent {
    drawContent()
    val px = width.toPx()
    drawLine(
        color = color,
        start = Offset(px / 2f, 0f),
        end = Offset(px / 2f, size.height),
        strokeWidth = px,
    )
}
