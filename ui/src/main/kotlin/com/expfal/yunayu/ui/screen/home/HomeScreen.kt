package com.expfal.yunayu.ui.screen.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expfal.yunayu.ui.component.SWISS_FEEDBACK_AUTO_DISMISS_MS
import com.expfal.yunayu.ui.component.SwissFeedbackMessage
import com.expfal.yunayu.ui.component.SwissFeedbackStrip
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.component.SwissSpineScaffold
import com.expfal.yunayu.ui.screen.assets.AssetsManageScreen
import com.expfal.yunayu.ui.screen.assets.AssetsTab
import com.expfal.yunayu.ui.screen.assets.BackupSpineScreen
import com.expfal.yunayu.ui.screen.assets.TagSpineScreen
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetSheet
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetViewModel
import com.expfal.yunayu.ui.screen.quickadd.ComposerRoute
import com.expfal.yunayu.ui.screen.report.ReportRoute
import com.expfal.yunayu.ui.screen.report.ReportViewModel
import com.expfal.yunayu.ui.screen.stream.ComposerPrefillRequest
import com.expfal.yunayu.ui.screen.stream.StreamDrillRequest
import com.expfal.yunayu.ui.screen.stream.StreamRoute
import com.expfal.yunayu.ui.screen.transactionmanage.EditTransactionScreen
import com.expfal.yunayu.ui.screen.transactionmanage.EditTransferScreen
import com.expfal.yunayu.ui.theme.ThemeViewModel
import com.expfal.yunayu.ui.theme.YunayuTheme
import kotlinx.coroutines.delay

/** Intent extra：周日通知点击后打开本周统计。 */
const val EXTRA_OPEN_WEEKLY_REPORT = "com.expfal.yunayu.OPEN_WEEKLY_REPORT"

/** Intent extra：订阅提醒点击后打开订阅管理。 */
const val EXTRA_OPEN_SUBSCRIPTION_MANAGE = "com.expfal.yunayu.OPEN_SUBSCRIPTION_MANAGE"

/** Intent extra：小组件 / 快捷入口点击后直接打开「记一笔」。 */
const val EXTRA_OPEN_QUICK_ADD = "com.expfal.yunayu.OPEN_QUICK_ADD"

/** Intent action：系统快捷方式 / 快捷磁贴 / 小组件直达「记一笔」。 */
const val ACTION_QUICK_ADD = "com.expfal.yunayu.action.QUICK_ADD"

/** Intent action：系统快捷方式直达本周统计。 */
const val ACTION_WEEKLY_REPORT = "com.expfal.yunayu.action.WEEKLY_REPORT"

/** 精确判定首页全局反馈条是否为错误消息（错误常驻至手动关闭）。 */
internal fun isHomeErrorMessage(message: String): Boolean =
    message == "操作失败，请重试" || message == "刚才没记上，再试一次"

/**
 * 脊讯（SpineMsg）7 页平级主宿主：
 * - 单一常驻倒 L 墨黑状态栏盖帽 + 48dp 竖脊（切页零闪烁）；
 * - 右侧工作区使用克制的方向性滑动 + 淡入淡出过渡；
 * - 交易/转账编辑以独立层级从右侧滑入覆盖。
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    openWeeklyReport: Boolean = false,
    onOpenWeeklyReportConsumed: () -> Unit = {},
    openSubscriptionManage: Boolean = false,
    onOpenSubscriptionManageConsumed: () -> Unit = {},
    openQuickAdd: Boolean = false,
    onOpenQuickAddConsumed: () -> Unit = {},
    homeViewModel: HomeViewModel = viewModel(),
    budgetViewModel: MonthlyBudgetViewModel = viewModel(),
    themeViewModel: ThemeViewModel = viewModel(),
) {
    val tokens = YunayuTheme.tokens
    var activeDestination by rememberSaveable { mutableStateOf(SwissNavDestination.OVERVIEW) }
    var assetsInitialTab by rememberSaveable { mutableStateOf(AssetsTab.ACCOUNTS) }
    var showBudgetSetup by rememberSaveable { mutableStateOf(false) }
    var editingTransactionId by remember { mutableStateOf<Long?>(null) }
    var editingTransferId by remember { mutableStateOf<Long?>(null) }
    var lastTxId by remember { mutableStateOf<Long?>(null) }
    var lastTfId by remember { mutableStateOf<Long?>(null) }
    var streamDrillRequest by remember { mutableStateOf<StreamDrillRequest?>(null) }
    var composerPrefillRequest by remember { mutableStateOf<ComposerPrefillRequest?>(null) }

    LaunchedEffect(editingTransactionId) {
        if (editingTransactionId != null) lastTxId = editingTransactionId
    }
    LaunchedEffect(editingTransferId) {
        if (editingTransferId != null) lastTfId = editingTransferId
    }

    val reportViewModel: ReportViewModel = viewModel()
    // 暂时停用深色模式，锁定浅色瑞士纸墨配色
    val isDarkTheme = false
    val toggleTheme: () -> Unit = {}

    var feedback by remember { mutableStateOf<SwissFeedbackMessage?>(null) }
    var feedbackSeq by remember { mutableIntStateOf(0) }

    fun postFeedback(message: String) {
        feedbackSeq += 1
        feedback = SwissFeedbackMessage(
            text = message,
            isError = isHomeErrorMessage(message),
            seq = feedbackSeq,
        )
    }

    val showMessage: (String) -> Unit = { message -> postFeedback(message) }

    val navigateTo: (SwissNavDestination) -> Unit = { target ->
        composerPrefillRequest = null
        if (target == SwissNavDestination.ASSETS) assetsInitialTab = AssetsTab.ACCOUNTS
        activeDestination = target
    }

    LaunchedEffect(openWeeklyReport) {
        if (!openWeeklyReport) return@LaunchedEffect
        reportViewModel.openThisWeek()
        activeDestination = SwissNavDestination.REPORT
        onOpenWeeklyReportConsumed()
    }

    LaunchedEffect(openSubscriptionManage) {
        if (!openSubscriptionManage) return@LaunchedEffect
        assetsInitialTab = AssetsTab.SUBSCRIPTIONS
        activeDestination = SwissNavDestination.ASSETS
        onOpenSubscriptionManageConsumed()
    }

    LaunchedEffect(openQuickAdd) {
        if (!openQuickAdd) return@LaunchedEffect
        composerPrefillRequest = null
        activeDestination = SwissNavDestination.COMPOSER
        onOpenQuickAddConsumed()
    }

    LaunchedEffect(homeViewModel) {
        homeViewModel.events.collect { event ->
            when (event) {
                is HomeEvent.Saved -> {
                    event.feedbackMessage?.let(::postFeedback)
                }
            }
        }
    }

    LaunchedEffect(feedback?.seq) {
        val current = feedback ?: return@LaunchedEffect
        if (!current.isError) {
            delay(SWISS_FEEDBACK_AUTO_DISMISS_MS)
            if (feedback?.seq == current.seq) {
                feedback = null
            }
        }
    }

    val hasEditorOpen = editingTransactionId != null || editingTransferId != null
    BackHandler(enabled = !hasEditorOpen && activeDestination != SwissNavDestination.OVERVIEW) {
        activeDestination = SwissNavDestination.OVERVIEW
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 单一常驻倒 L 墨黑状态栏盖帽 + 左侧 48dp 黑竖脊，切页时完全不重建
        SwissSpineScaffold(
            active = activeDestination,
            weekCode = currentIsoWeekCode(),
            onSelect = navigateTo,
            containerColor = tokens.colors.canvasStone,
            isDarkTheme = isDarkTheme,
            onToggleTheme = toggleTheme,
            showThemeToggle = false,
        ) {
            AnimatedContent(
                targetState = activeDestination,
                transitionSpec = {
                    val movingDown = targetState.ordinal > initialState.ordinal
                    val enter = fadeIn(tween(durationMillis = 150, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(durationMillis = 170, easing = FastOutSlowInEasing)) {
                            if (movingDown) it / 28 else -it / 28
                        }
                    val exit = fadeOut(tween(durationMillis = 100, easing = FastOutLinearInEasing)) +
                        slideOutVertically(tween(durationMillis = 120, easing = FastOutLinearInEasing)) {
                            if (movingDown) -it / 28 else it / 28
                        }
                    (enter togetherWith exit).using(SizeTransform(clip = false))
                },
                label = "swissPane",
            ) { dest ->
                when (dest) {
                    SwissNavDestination.OVERVIEW -> OverviewRoute(
                        homeViewModel = homeViewModel,
                        budgetViewModel = budgetViewModel,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = toggleTheme,
                        onNavSelect = navigateTo,
                        onSetupBudget = { showBudgetSetup = true },
                        onEditTransaction = { id -> editingTransactionId = id },
                        onOpenBackup = { activeDestination = SwissNavDestination.BACKUP },
                        onDrillToStream = { req ->
                            streamDrillRequest = req
                            activeDestination = SwissNavDestination.STREAM
                        },
                        onOpenWeeklyReport = {
                            reportViewModel.openThisWeek()
                            activeDestination = SwissNavDestination.REPORT
                        },
                        embeddedInSpine = true,
                    )
                    SwissNavDestination.STREAM -> StreamRoute(
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = toggleTheme,
                        onNavSelect = navigateTo,
                        onEditTransaction = { id -> editingTransactionId = id },
                        onEditTransfer = { id -> editingTransferId = id },
                        onShowMessage = showMessage,
                        onRepeatRecord = { req ->
                            composerPrefillRequest = req
                            activeDestination = SwissNavDestination.COMPOSER
                        },
                        drillRequest = streamDrillRequest,
                        onDrillConsumed = { streamDrillRequest = null },
                        embeddedInSpine = true,
                    )
                    SwissNavDestination.COMPOSER -> ComposerRoute(
                        budgetViewModel = budgetViewModel,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = toggleTheme,
                        onNavSelect = navigateTo,
                        onSaved = { feedbackMessage ->
                            activeDestination = SwissNavDestination.STREAM
                            homeViewModel.notifySaved(feedbackMessage)
                        },
                        onShowMessage = showMessage,
                        prefillRequest = composerPrefillRequest,
                        onPrefillConsumed = { composerPrefillRequest = null },
                        embeddedInSpine = true,
                    )
                    SwissNavDestination.REPORT -> ReportRoute(
                        reportViewModel = reportViewModel,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = toggleTheme,
                        onNavSelect = navigateTo,
                        onSetupBudget = { showBudgetSetup = true },
                        onEditTransaction = { id -> editingTransactionId = id },
                        onDrillToStream = { req ->
                            streamDrillRequest = req
                            activeDestination = SwissNavDestination.STREAM
                        },
                        embeddedInSpine = true,
                    )
                    SwissNavDestination.ASSETS -> AssetsManageScreen(
                        initialTab = assetsInitialTab,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = toggleTheme,
                        onNavSelect = { target -> activeDestination = target },
                        embeddedInSpine = true,
                    )
                    SwissNavDestination.TAGS -> TagSpineScreen(
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = toggleTheme,
                        onNavSelect = navigateTo,
                        embeddedInSpine = true,
                    )
                    SwissNavDestination.BACKUP -> BackupSpineScreen(
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = toggleTheme,
                        onNavSelect = navigateTo,
                        embeddedInSpine = true,
                    )
                }
            }
        }

        // 编辑交易叠层
        AnimatedVisibility(
            visible = editingTransactionId != null,
            enter = slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 5 } +
                fadeIn(tween(150)),
            exit = slideOutHorizontally(tween(160, easing = FastOutLinearInEasing)) { it / 5 } +
                fadeOut(tween(120)),
        ) {
            lastTxId?.let { txId ->
                EditTransactionScreen(
                    transactionId = txId,
                    onBack = { editingTransactionId = null },
                    onSaved = { editingTransactionId = null },
                )
            }
        }

        // 编辑转账叠层
        AnimatedVisibility(
            visible = editingTransferId != null,
            enter = slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 5 } +
                fadeIn(tween(150)),
            exit = slideOutHorizontally(tween(160, easing = FastOutLinearInEasing)) { it / 5 } +
                fadeOut(tween(120)),
        ) {
            lastTfId?.let { tfId ->
                EditTransferScreen(
                    transferId = tfId,
                    onBack = { editingTransferId = null },
                    onSaved = { editingTransferId = null },
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = tokens.dimens.spineWidth),
        ) {
            SwissFeedbackStrip(
                feedback = feedback,
                onDismiss = { feedback = null },
            )
        }
    }

    if (showBudgetSetup) {
        MonthlyBudgetSheet(
            viewModel = budgetViewModel,
            onDismissRequest = { showBudgetSetup = false },
        )
    }
}
