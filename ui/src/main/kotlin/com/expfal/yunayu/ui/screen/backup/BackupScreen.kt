package com.expfal.yunayu.ui.screen.backup

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.domain.model.AutoBackupConfig
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding
import com.expfal.yunayu.ui.util.formatDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 「备份与恢复」：瑞士白黑建筑风格，SAF 导出 JSON / CSV 或导入整库替换。 */
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    viewModel: BackupViewModel = viewModel(),
    embedded: Boolean = false,
) {
    val tokens = YunayuTheme.tokens
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val resolver = LocalContext.current.applicationContext.contentResolver
    var pendingImport by rememberSaveable { mutableStateOf<Uri?>(null) }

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
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { resolver.takePersistableUriPermission(uri, flags) }
            val folderLabel = runCatching {
                DocumentsContract.getTreeDocumentId(uri).substringAfter(':', uri.lastPathSegment ?: "已选文件夹")
            }.getOrDefault(uri.lastPathSegment ?: "已选文件夹")
            viewModel.onAutoBackupDirectorySelected(uri.toString(), folderLabel.ifBlank { "已选文件夹" })
        }
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            containerColor = tokens.colors.paperPure,
            shape = tokens.shapes.sharp,
            title = { Text("确认恢复？", style = tokens.typography.tileTitle, color = tokens.colors.inkPrimary) },
            text = {
                Text(
                    text = "将替换本机全部账本数据，请确认已选对备份文件。",
                    style = tokens.typography.body,
                    color = tokens.colors.inkSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImport = null
                        viewModel.onImport { resolver.openInputStream(uri) ?: error("无法打开备份文件") }
                    },
                    enabled = !uiState.busy,
                ) {
                    Text(
                        text = "替换并恢复",
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.alertInk,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingImport = null },
                    enabled = !uiState.busy,
                ) {
                    Text("取消", style = tokens.typography.body, color = tokens.colors.inkSecondary)
                }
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
) {
    val tokens = YunayuTheme.tokens
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = smartNavBarBottomPadding(realExtra = 14.dp, fallback = 24.dp),
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BackupStatusCard(
            lastSuccessfulBackupAt = uiState.lastSuccessfulBackupAt,
            backupOverdue = uiState.backupOverdue,
        )
        AutoBackupCard(
            config = uiState.autoBackup,
            busy = uiState.busy,
            onPickFolder = onPickFolder,
            onToggleEnabled = onToggleAutoBackup,
            onRunNow = onRunAutoBackupNow,
            onClearFolder = onClearAutoBackupDirectory,
        )
        ExportCard(
            busy = uiState.busy,
            onExportJson = onExportJson,
            onExportCsv = onExportCsv,
        )
        RestoreCard(
            busy = uiState.busy,
            onImport = onImport,
        )
        if (uiState.busy) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 4.dp),
                color = tokens.colors.inkPrimary,
                strokeWidth = 2.dp,
            )
        }
        uiState.message?.let { message ->
            BackupBanner(text = message, isError = false)
        }
        uiState.error?.let { error ->
            BackupBanner(text = error, isError = true)
        }
    }
}

@Composable
private fun BackupBanner(text: String, isError: Boolean) {
    val tokens = YunayuTheme.tokens
    val anchorWidth = tokens.dimens.borderAnchor
    val anchorColor = if (isError) tokens.colors.alertBlockFill else tokens.colors.inkPrimary
    Surface(
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(
            width = tokens.dimens.borderCard,
            color = if (isError) tokens.colors.alertInk else tokens.colors.cardBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                val px = anchorWidth.toPx()
                drawLine(
                    color = anchorColor,
                    start = Offset(px / 2f, 0f),
                    end = Offset(px / 2f, size.height),
                    strokeWidth = px,
                )
            },
    ) {
        Text(
            text = text,
            style = tokens.typography.bodyStrong,
            color = if (isError) tokens.colors.alertInk else tokens.colors.inkPrimary,
            modifier = Modifier.padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
        )
    }
}

@Composable
private fun BackupStatusCard(
    lastSuccessfulBackupAt: Long?,
    backupOverdue: Boolean,
) {
    val tokens = YunayuTheme.tokens
    val anchorWidth = tokens.dimens.borderAnchor
    val anchorColor = if (backupOverdue) tokens.colors.alertBlockFill else tokens.colors.inkPrimary

    Surface(
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                val px = anchorWidth.toPx()
                drawLine(
                    color = anchorColor,
                    start = Offset(px / 2f, 0f),
                    end = Offset(px / 2f, size.height),
                    strokeWidth = px,
                )
            },
    ) {
        Column(modifier = Modifier.padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "离线本地备份",
                    style = tokens.typography.tileTitle,
                    color = tokens.colors.inkPrimary,
                )
                Surface(
                    shape = tokens.shapes.sharp,
                    color = if (backupOverdue) tokens.colors.alertBlockFill else tokens.colors.inkPrimary,
                ) {
                    Text(
                        text = if (backupOverdue) "建议备份" else "状态良好",
                        style = tokens.typography.metaStrong,
                        color = if (backupOverdue) Color.White else tokens.colors.inkOnDark,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = when {
                    lastSuccessfulBackupAt != null && backupOverdue ->
                        "上次成功备份：${formatDate(lastSuccessfulBackupAt)}（已超过 14 天）"
                    lastSuccessfulBackupAt != null ->
                        "上次成功备份：${formatDate(lastSuccessfulBackupAt)}"
                    else -> "还没有成功备份过，建议先导出一份 JSON"
                },
                style = tokens.typography.bodyStrong.copy(fontFeatureSettings = "tnum"),
                color = if (backupOverdue) tokens.colors.alertInk else tokens.colors.inkPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "导出 JSON 到本机文件管理器，换机或清数据后可整库恢复（含主题偏好）。",
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
            )
        }
    }
}

@Composable
private fun AutoBackupCard(
    config: AutoBackupConfig,
    busy: Boolean,
    onPickFolder: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onRunNow: () -> Unit,
    onClearFolder: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "每周自动本地备份",
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "离线写入选定文件夹，保留最近 ${config.maxKeepCount} 份",
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkSecondary,
                    )
                }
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
            if (config.hasDirectory) {
                Surface(
                    shape = tokens.shapes.sharp,
                    color = tokens.colors.surfaceMuted,
                    border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "目录：${config.folderLabel ?: "已选文件夹"}",
                            style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                            color = tokens.colors.inkPrimary,
                        )
                        config.lastRunAt?.let { lastRun ->
                            Text(
                                text = "上次自动备份：${formatDate(lastRun)}",
                                style = tokens.typography.metaMono,
                                color = tokens.colors.inkSecondary,
                            )
                        }
                    }
                }
            }
            config.lastError?.let { err ->
                Text(
                    text = err,
                    style = tokens.typography.metaStrong,
                    color = tokens.colors.alertInk,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onPickFolder,
                    enabled = !busy,
                    shape = tokens.shapes.sharp,
                    color = tokens.colors.paperPure,
                    border = BorderStroke(tokens.dimens.borderStructural, tokens.colors.inkPrimary),
                    modifier = Modifier.weight(1f).height(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (config.hasDirectory) "更换文件夹" else "选择备份文件夹",
                            style = tokens.typography.metaStrong,
                            color = tokens.colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                if (config.hasDirectory) {
                    Surface(
                        onClick = onRunNow,
                        enabled = !busy,
                        shape = tokens.shapes.sharp,
                        color = tokens.colors.inkPrimary,
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "立即备份一次",
                                style = tokens.typography.metaStrong,
                                color = tokens.colors.inkOnDark,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
            if (config.hasDirectory) {
                TextButton(
                    onClick = onClearFolder,
                    enabled = !busy,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("解除绑定", style = tokens.typography.metaStrong, color = tokens.colors.inkSecondary)
                }
            }
        }
    }
}

@Composable
private fun ExportCard(
    busy: Boolean,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "导出数据",
                style = tokens.typography.bodyStrong,
                color = tokens.colors.inkPrimary,
            )
            Surface(
                onClick = onExportJson,
                enabled = !busy,
                shape = tokens.shapes.sharp,
                color = if (!busy) tokens.colors.volt else tokens.colors.surfaceMuted,
                border = BorderStroke(
                    width = if (!busy) tokens.dimens.borderFocus else tokens.dimens.borderCard,
                    color = if (!busy) tokens.colors.voltStroke else tokens.colors.cardBorder,
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (busy) "处理中…" else "导出 JSON 完整备份",
                        style = tokens.typography.bodyStrong.copy(fontWeight = FontWeight.Black),
                        color = if (!busy) tokens.colors.voltStroke else tokens.colors.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Surface(
                onClick = onExportCsv,
                enabled = !busy,
                shape = tokens.shapes.sharp,
                color = tokens.colors.paperPure,
                border = BorderStroke(tokens.dimens.borderStructural, tokens.colors.inkPrimary),
                modifier = Modifier.fillMaxWidth().height(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "导出 CSV 流水表格",
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.inkPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun RestoreCard(
    busy: Boolean,
    onImport: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "恢复数据",
                style = tokens.typography.bodyStrong,
                color = tokens.colors.inkPrimary,
            )
            Text(
                text = "导入 JSON 将完整替换本机现有账本数据，操作前请确认文件来源。",
                style = tokens.typography.metaMono,
                color = tokens.colors.inkSecondary,
            )
            Surface(
                onClick = onImport,
                enabled = !busy,
                shape = tokens.shapes.sharp,
                color = tokens.colors.paperPure,
                border = BorderStroke(tokens.dimens.borderStructural, tokens.colors.alertInk),
                modifier = Modifier.fillMaxWidth().height(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "从 JSON 文件恢复",
                        style = tokens.typography.bodyStrong,
                        color = tokens.colors.alertInk,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
