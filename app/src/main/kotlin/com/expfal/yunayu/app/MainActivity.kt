package com.expfal.yunayu.app

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import com.expfal.yunayu.app.notify.LocalNotifications
import com.expfal.yunayu.app.widget.YunayuWidgetUpdater
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetViewModel
import com.expfal.yunayu.ui.screen.home.ACTION_QUICK_ADD
import com.expfal.yunayu.ui.screen.home.ACTION_WEEKLY_REPORT
import com.expfal.yunayu.ui.screen.home.EXTRA_OPEN_QUICK_ADD
import com.expfal.yunayu.ui.screen.home.EXTRA_OPEN_SUBSCRIPTION_MANAGE
import com.expfal.yunayu.ui.screen.home.EXTRA_OPEN_WEEKLY_REPORT
import com.expfal.yunayu.ui.screen.home.HomeScreen
import com.expfal.yunayu.ui.screen.home.HomeViewModel
import com.expfal.yunayu.ui.theme.ThemeViewModel
import com.expfal.yunayu.ui.theme.YunayuTheme
import dagger.hilt.android.AndroidEntryPoint

/** 应用入口：SpineMsg 锁定浅色瑞士主题 + 零闪烁冷启动 + 倒 L 墨黑状态栏常驻纯白图标。 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var openWeeklyReport by mutableStateOf(false)
    private var openSubscriptionManage by mutableStateOf(false)
    private var openQuickAdd by mutableStateOf(false)
    private val themeViewModel: ThemeViewModel by viewModels()
    private val homeViewModel: HomeViewModel by viewModels()
    private val budgetViewModel: MonthlyBudgetViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // 首帧前等待首页与预算初始快照就绪（上限 900ms 兜底），避免冷启动从无到有闪烁
        val launchAt = SystemClock.uptimeMillis()
        splashScreen.setKeepOnScreenCondition {
            val withinBudget = SystemClock.uptimeMillis() - launchAt < SPLASH_MAX_HOLD_MS
            withinBudget && (homeViewModel.uiState.value.loading || budgetViewModel.uiState.value.loading)
        }
        splashScreen.setOnExitAnimationListener { viewProvider ->
            applySwissSystemBars()
            viewProvider.view.animate()
                .alpha(0f)
                .setDuration(SPLASH_FADE_MS)
                .withEndAction {
                    viewProvider.remove()
                    applySwissSystemBars()
                }
                .start()
        }

        openWeeklyReport = intent.consumeOpenWeeklyReport()
        openSubscriptionManage = intent.consumeOpenSubscriptionManage()
        openQuickAdd = intent.consumeOpenQuickAdd()
        applySwissSystemBars()
        LocalNotifications.requestIfNeeded(this)
        setContent {
            // 暂时停用深色模式，全局锁定浅色瑞士纸墨配色
            YunayuTheme(darkTheme = false) {
                HomeScreen(
                    openWeeklyReport = openWeeklyReport,
                    onOpenWeeklyReportConsumed = { openWeeklyReport = false },
                    openSubscriptionManage = openSubscriptionManage,
                    onOpenSubscriptionManageConsumed = { openSubscriptionManage = false },
                    openQuickAdd = openQuickAdd,
                    onOpenQuickAddConsumed = { openQuickAdd = false },
                    homeViewModel = homeViewModel,
                    budgetViewModel = budgetViewModel,
                    themeViewModel = themeViewModel,
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySwissSystemBars()
        }
    }

    override fun onResume() {
        super.onResume()
        YunayuWidgetUpdater.requestUpdate(applicationContext)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.consumeOpenWeeklyReport()) {
            openWeeklyReport = true
        }
        if (intent.consumeOpenSubscriptionManage()) {
            openSubscriptionManage = true
        }
        if (intent.consumeOpenQuickAdd()) {
            openQuickAdd = true
        }
    }

    /** 统一施加倒 L 墨黑状态栏盖帽（纯白图标）与浅色底部手势条（深色图标）。 */
    private fun applySwissSystemBars() {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        ViewCompat.requestApplyInsets(window.decorView)
    }

    private fun Intent?.consumeOpenWeeklyReport(): Boolean {
        if (this == null) return false
        val byAction = action == ACTION_WEEKLY_REPORT
        val byExtra = getBooleanExtra(EXTRA_OPEN_WEEKLY_REPORT, false)
        if (!byAction && !byExtra) return false
        removeExtra(EXTRA_OPEN_WEEKLY_REPORT)
        if (byAction) action = Intent.ACTION_MAIN
        return true
    }

    private fun Intent?.consumeOpenSubscriptionManage(): Boolean {
        if (this == null || !getBooleanExtra(EXTRA_OPEN_SUBSCRIPTION_MANAGE, false)) return false
        removeExtra(EXTRA_OPEN_SUBSCRIPTION_MANAGE)
        return true
    }

    private fun Intent?.consumeOpenQuickAdd(): Boolean {
        if (this == null) return false
        val byAction = action == ACTION_QUICK_ADD
        val byExtra = getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false)
        if (!byAction && !byExtra) return false
        removeExtra(EXTRA_OPEN_QUICK_ADD)
        if (byAction) action = Intent.ACTION_MAIN
        return true
    }

    private companion object {
        const val SPLASH_MAX_HOLD_MS = 900L
        const val SPLASH_FADE_MS = 160L
    }
}
