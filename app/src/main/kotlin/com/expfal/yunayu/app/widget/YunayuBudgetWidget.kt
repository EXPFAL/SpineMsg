package com.expfal.yunayu.app.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.util.Log
import androidx.annotation.ColorRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.expfal.yunayu.app.MainActivity
import com.expfal.yunayu.app.R
import com.expfal.yunayu.domain.repository.MonthlyBudgetRepository
import com.expfal.yunayu.domain.repository.TransactionRepository
import com.expfal.yunayu.domain.usecase.MonthlyBudgetEngine
import com.expfal.yunayu.ui.screen.home.ACTION_QUICK_ADD
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import androidx.glance.unit.ColorProvider as GlanceColorProvider

private val COMPACT_SIZE = DpSize(140.dp, 110.dp)
private val WIDE_SIZE = DpSize(250.dp, 110.dp)

/**
 * 桌面小组件：瑞士工业仪表卡，跟随系统浅色/深色，展示「本周还可花 / 本周已超支 / 持有资金 / 读取失败」
 * 并提供唯一荧光黄「＋ 记一笔」入口。
 */
class YunayuBudgetWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT_SIZE, WIDE_SIZE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = loadWidgetState(context)
        provideContent {
            val glanceContext = LocalContext.current
            val size = LocalSize.current
            val colors = resolveWidgetColors(glanceContext)
            val tier = widgetSizeTier(size.width.value)
            val fontScale = glanceContext.resources.configuration.fontScale
            val presentation = widgetPresentation(
                state = state,
                tier = tier,
                fontScale = fontScale,
            )

            BudgetWidgetContent(
                context = glanceContext,
                presentation = presentation,
                colors = colors,
                tier = tier,
            )
        }
    }

    private suspend fun loadWidgetState(context: Context): WidgetLoadState {
        return try {
            val entry = EntryPointAccessors.fromApplication(
                context.applicationContext,
                WidgetEntryPoint::class.java,
            )
            val budgetCents = entry.monthlyBudgetRepository().observeMonthlyBudgetCents().first()
            if (budgetCents > 0L) {
                val snapshot = entry.monthlyBudgetEngine().observeSnapshot(LocalDate.now()).first()
                WidgetLoadState.Loaded(
                    budgetCents = budgetCents,
                    weeklyRemainingCents = snapshot.weeklyRemainingCents,
                    monthlyRemainingCents = snapshot.remainingCents,
                    spentThisWeekCents = snapshot.spentThisWeekCents,
                    heldCents = 0L,
                )
            } else {
                val held = entry.transactionRepository().observeHeldCents().first()
                WidgetLoadState.Loaded(
                    budgetCents = budgetCents,
                    weeklyRemainingCents = 0L,
                    monthlyRemainingCents = 0L,
                    spentThisWeekCents = 0L,
                    heldCents = held,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to load budget widget state", e)
            WidgetLoadState.LoadError
        }
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun monthlyBudgetRepository(): MonthlyBudgetRepository
        fun monthlyBudgetEngine(): MonthlyBudgetEngine
        fun transactionRepository(): TransactionRepository
    }

    companion object {
        private const val TAG = "YunayuBudgetWidget"
    }
}

private data class WidgetColors(
    val primary: GlanceColorProvider,
    val muted: GlanceColorProvider,
    val alertInk: GlanceColorProvider,
    val onAction: GlanceColorProvider,
) {
    fun resolve(role: WidgetTextColorRole): GlanceColorProvider =
        when (role) {
            WidgetTextColorRole.PRIMARY -> primary
            WidgetTextColorRole.MUTED -> muted
            WidgetTextColorRole.ALERT_INK -> alertInk
        }
}

private fun resolveWidgetColors(context: Context): WidgetColors = WidgetColors(
    primary = widgetColor(context, R.color.widget_text_primary),
    muted = widgetColor(context, R.color.widget_text_muted),
    alertInk = widgetColor(context, R.color.widget_alert_ink),
    onAction = widgetColor(context, R.color.widget_on_action),
)

private fun widgetColor(context: Context, @ColorRes resId: Int): GlanceColorProvider {
    fun resolve(night: Boolean): Color {
        val config = Configuration(context.resources.configuration)
        val mode = if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode
        return Color(context.createConfigurationContext(config).resources.getColor(resId, null))
    }
    return ColorProvider(day = resolve(false), night = resolve(true))
}

@Composable
private fun BudgetWidgetContent(
    context: Context,
    presentation: WidgetPresentation,
    colors: WidgetColors,
    tier: WidgetSizeTier,
) {
    val openHomeIntent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_MAIN
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openQuickAddIntent = Intent(context, MainActivity::class.java).apply {
        action = ACTION_QUICK_ADD
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    val cardBackgroundRes = if (presentation.showOverAnchor) {
        R.drawable.bg_widget_card_over
    } else {
        R.drawable.bg_widget_card
    }

    val rootModifier = when (tier) {
        WidgetSizeTier.COMPACT ->
            GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(cardBackgroundRes))
                .clickable(actionStartActivity(openHomeIntent))
                .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)

        WidgetSizeTier.WIDE ->
            GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(cardBackgroundRes))
                .clickable(actionStartActivity(openHomeIntent))
                .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
    }

    Box(
        modifier = rootModifier,
        contentAlignment = Alignment.Center,
    ) {
        when (tier) {
            WidgetSizeTier.WIDE -> WideWidgetContent(
                presentation = presentation,
                colors = colors,
                openQuickAddIntent = openQuickAddIntent,
            )

            WidgetSizeTier.COMPACT -> CompactWidgetContent(
                presentation = presentation,
                colors = colors,
                openQuickAddIntent = openQuickAddIntent,
            )
        }
    }
}

@Composable
private fun CompactWidgetContent(
    presentation: WidgetPresentation,
    colors: WidgetColors,
    openQuickAddIntent: Intent,
) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderAndPrimary(
            presentation = presentation,
            colors = colors,
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Spacer(modifier = GlanceModifier.defaultWeight())
        QuickAddSquare(
            label = presentation.quickAddText,
            onActionColor = colors.onAction,
            intent = openQuickAddIntent,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(32.dp),
        )
    }
}

@Composable
private fun WideWidgetContent(
    presentation: WidgetPresentation,
    colors: WidgetColors,
    openQuickAddIntent: Intent,
) {
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderAndPrimary(
                presentation = presentation,
                colors = colors,
            )
            if (presentation.showSubtitle) {
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = presentation.subtitle,
                    style = TextStyle(
                        color = colors.muted,
                        fontSize = presentation.subtitleFontSp.sp,
                        fontFamily = if (presentation.isSubtitleMonospace) FontFamily.Monospace else null,
                    ),
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        QuickAddSquare(
            label = presentation.quickAddText,
            onActionColor = colors.onAction,
            intent = openQuickAddIntent,
            modifier = GlanceModifier
                .width(80.dp)
                .height(48.dp),
        )
    }
}

@Composable
private fun HeaderAndPrimary(
    presentation: WidgetPresentation,
    colors: WidgetColors,
) {
    if (presentation.showEyebrow) {
        Text(
            text = presentation.eyebrow,
            style = TextStyle(
                color = colors.resolve(presentation.eyebrowColor),
                fontSize = WIDGET_EYEBROW_FONT_SP.sp,
            ),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
    }
    Text(
        text = presentation.primaryText,
        style = TextStyle(
            color = colors.resolve(presentation.primaryColor),
            fontSize = presentation.primaryFontSp.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = if (presentation.isAmountMonospace) FontFamily.Monospace else null,
        ),
        maxLines = 1,
    )
}

@Composable
private fun QuickAddSquare(
    label: String,
    onActionColor: GlanceColorProvider,
    intent: Intent,
    modifier: GlanceModifier = GlanceModifier,
) {
    Box(
        modifier = GlanceModifier
            .background(ImageProvider(R.drawable.bg_widget_action_pill))
            .clickable(actionStartActivity(intent))
            .then(modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = onActionColor,
                fontSize = WIDGET_QUICK_ADD_FONT_SP.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
    }
}
