package com.expfal.yunayu.app.widget

import com.expfal.yunayu.ui.util.formatCents
import kotlin.math.floor

const val WIDGET_WIDE_THRESHOLD_DP = 220f
const val WIDGET_EYEBROW_FONT_SP = 11
const val WIDGET_QUICK_ADD_FONT_SP = 13

private const val FONT_SCALE_FALLBACK_THRESHOLD = 1.3f
private const val COMPACT_AVAILABLE_DP = 94f
private const val WIDE_AVAILABLE_DP = 116f
private const val COMPACT_MAX_AMOUNT_SP = 18
private const val WIDE_MAX_AMOUNT_SP = 22
private const val SUBTITLE_DEFAULT_SP = 11
private const val MIN_FONT_SP = 8
private const val ASCII_EM = 0.62f
private const val NON_ASCII_EM = 1.00f
private const val ASCII_LIMIT = 0x80

private const val LABEL_EYEBROW_NORMAL = "本周还可花"
private const val LABEL_EYEBROW_OVER = "本周已超支"
private const val LABEL_EYEBROW_NO_BUDGET = "持有资金"
private const val LABEL_EYEBROW_ERROR = "读取失败"
private const val LABEL_PRIMARY_ERROR = "点击打开应用"
private const val LABEL_SUBTITLE_MONTHLY_PREFIX = "本月剩 "
private const val LABEL_SUBTITLE_NO_BUDGET = "点此设置月度预算"
private const val LABEL_SUBTITLE_ERROR = "打开应用后自动重试"
private const val LABEL_QUICK_ADD_FULL = "＋ 记一笔"
private const val LABEL_QUICK_ADD_SHORT = "＋"

/** 小组件数据加载状态：区分正常加载与读取失败，避免异常伪装为零余额。 */
sealed interface WidgetLoadState {
    data class Loaded(
        val budgetCents: Long,
        val weeklyRemainingCents: Long,
        val monthlyRemainingCents: Long,
        val spentThisWeekCents: Long,
        val heldCents: Long,
    ) : WidgetLoadState

    data object LoadError : WidgetLoadState
}

enum class WidgetVisualState {
    NORMAL,
    OVER_BUDGET,
    NO_BUDGET,
    LOAD_ERROR,
}

enum class WidgetSizeTier {
    COMPACT,
    WIDE,
}

enum class WidgetTextColorRole {
    PRIMARY,
    MUTED,
    ALERT_INK,
}

data class WidgetPresentation(
    val visualState: WidgetVisualState,
    val eyebrow: String,
    val primaryText: String,
    val subtitle: String,
    val isAmountMonospace: Boolean,
    val isSubtitleMonospace: Boolean,
    val showOverAnchor: Boolean,
    val eyebrowColor: WidgetTextColorRole,
    val primaryColor: WidgetTextColorRole,
    val showEyebrow: Boolean,
    val showSubtitle: Boolean,
    val primaryFontSp: Int,
    val subtitleFontSp: Int,
    val quickAddText: String,
)

/** 瑞士金额：无空格 ¥ 前缀；负数负号在 ¥ 之前；固定两位小数与千分位，沿用 formatCents。 */
fun formatWidgetYuan(cents: Long): String =
    if (cents < 0L) "-¥" + formatCents(cents).removePrefix("-") else "¥" + formatCents(cents)

fun resolveWidgetVisualState(state: WidgetLoadState): WidgetVisualState =
    when (state) {
        WidgetLoadState.LoadError -> WidgetVisualState.LOAD_ERROR
        is WidgetLoadState.Loaded -> when {
            state.budgetCents <= 0L -> WidgetVisualState.NO_BUDGET
            state.weeklyRemainingCents <= 0L && state.spentThisWeekCents > 0L -> WidgetVisualState.OVER_BUDGET
            else -> WidgetVisualState.NORMAL
        }
    }

fun widgetSizeTier(widthDp: Float): WidgetSizeTier =
    if (widthDp >= WIDGET_WIDE_THRESHOLD_DP) WidgetSizeTier.WIDE else WidgetSizeTier.COMPACT

fun estimatedEm(text: String): Float {
    var total = 0f
    for (ch in text) {
        total += if (ch.code < ASCII_LIMIT) ASCII_EM else NON_ASCII_EM
    }
    return total
}

fun amountFontSp(
    text: String,
    tier: WidgetSizeTier,
    fontScale: Float,
): Int {
    val maxSp = when (tier) {
        WidgetSizeTier.COMPACT -> COMPACT_MAX_AMOUNT_SP
        WidgetSizeTier.WIDE -> WIDE_MAX_AMOUNT_SP
    }
    val availableDp = when (tier) {
        WidgetSizeTier.COMPACT -> COMPACT_AVAILABLE_DP
        WidgetSizeTier.WIDE -> WIDE_AVAILABLE_DP
    }
    val em = estimatedEm(text)
    if (em <= 0f || fontScale <= 0f) return maxSp
    val fitted = floor(availableDp / (fontScale * em)).toInt()
    return fitted.coerceIn(MIN_FONT_SP, maxSp)
}

fun subtitleFontSp(
    subtitle: String,
    fontScale: Float,
): Int {
    val em = estimatedEm(subtitle)
    if (em <= 0f || fontScale <= 0f) return SUBTITLE_DEFAULT_SP
    if (fontScale * em * SUBTITLE_DEFAULT_SP <= WIDE_AVAILABLE_DP) return SUBTITLE_DEFAULT_SP
    return floor(WIDE_AVAILABLE_DP / (fontScale * em)).toInt().coerceIn(MIN_FONT_SP, SUBTITLE_DEFAULT_SP)
}

fun showEyebrow(
    tier: WidgetSizeTier,
    fontScale: Float,
): Boolean = !(tier == WidgetSizeTier.COMPACT && fontScale > FONT_SCALE_FALLBACK_THRESHOLD)

fun showSubtitle(
    tier: WidgetSizeTier,
    fontScale: Float,
): Boolean = tier == WidgetSizeTier.WIDE && fontScale <= FONT_SCALE_FALLBACK_THRESHOLD

fun quickAddLabel(fontScale: Float): String =
    if (fontScale > FONT_SCALE_FALLBACK_THRESHOLD) LABEL_QUICK_ADD_SHORT else LABEL_QUICK_ADD_FULL

fun widgetPresentation(
    state: WidgetLoadState,
    tier: WidgetSizeTier,
    fontScale: Float,
): WidgetPresentation {
    val visualState = resolveWidgetVisualState(state)
    val eyebrowVisible = showEyebrow(tier, fontScale)
    val subtitleVisible = showSubtitle(tier, fontScale)
    val quickAdd = quickAddLabel(fontScale)

    return when (visualState) {
        WidgetVisualState.LOAD_ERROR -> buildPresentation(
            visualState = visualState,
            eyebrow = LABEL_EYEBROW_ERROR,
            primaryText = LABEL_PRIMARY_ERROR,
            subtitle = LABEL_SUBTITLE_ERROR,
            isAmountMonospace = false,
            isSubtitleMonospace = false,
            showOverAnchor = false,
            eyebrowColor = WidgetTextColorRole.ALERT_INK,
            primaryColor = WidgetTextColorRole.PRIMARY,
            tier = tier,
            fontScale = fontScale,
            showEyebrow = eyebrowVisible,
            showSubtitle = subtitleVisible,
            quickAddText = quickAdd,
        )

        WidgetVisualState.NO_BUDGET -> {
            val loaded = state as WidgetLoadState.Loaded
            buildPresentation(
                visualState = visualState,
                eyebrow = LABEL_EYEBROW_NO_BUDGET,
                primaryText = formatWidgetYuan(loaded.heldCents),
                subtitle = LABEL_SUBTITLE_NO_BUDGET,
                isAmountMonospace = true,
                isSubtitleMonospace = false,
                showOverAnchor = false,
                eyebrowColor = WidgetTextColorRole.MUTED,
                primaryColor = WidgetTextColorRole.PRIMARY,
                tier = tier,
                fontScale = fontScale,
                showEyebrow = eyebrowVisible,
                showSubtitle = subtitleVisible,
                quickAddText = quickAdd,
            )
        }

        WidgetVisualState.OVER_BUDGET -> {
            val loaded = state as WidgetLoadState.Loaded
            buildPresentation(
                visualState = visualState,
                eyebrow = LABEL_EYEBROW_OVER,
                primaryText = formatWidgetYuan(loaded.weeklyRemainingCents.coerceAtLeast(0L)),
                subtitle = LABEL_SUBTITLE_MONTHLY_PREFIX + formatWidgetYuan(loaded.monthlyRemainingCents),
                isAmountMonospace = true,
                isSubtitleMonospace = true,
                showOverAnchor = true,
                eyebrowColor = WidgetTextColorRole.ALERT_INK,
                primaryColor = WidgetTextColorRole.ALERT_INK,
                tier = tier,
                fontScale = fontScale,
                showEyebrow = eyebrowVisible,
                showSubtitle = subtitleVisible,
                quickAddText = quickAdd,
            )
        }

        WidgetVisualState.NORMAL -> {
            val loaded = state as WidgetLoadState.Loaded
            buildPresentation(
                visualState = visualState,
                eyebrow = LABEL_EYEBROW_NORMAL,
                primaryText = formatWidgetYuan(loaded.weeklyRemainingCents),
                subtitle = LABEL_SUBTITLE_MONTHLY_PREFIX + formatWidgetYuan(loaded.monthlyRemainingCents),
                isAmountMonospace = true,
                isSubtitleMonospace = true,
                showOverAnchor = false,
                eyebrowColor = WidgetTextColorRole.MUTED,
                primaryColor = WidgetTextColorRole.PRIMARY,
                tier = tier,
                fontScale = fontScale,
                showEyebrow = eyebrowVisible,
                showSubtitle = subtitleVisible,
                quickAddText = quickAdd,
            )
        }
    }
}

private fun buildPresentation(
    visualState: WidgetVisualState,
    eyebrow: String,
    primaryText: String,
    subtitle: String,
    isAmountMonospace: Boolean,
    isSubtitleMonospace: Boolean,
    showOverAnchor: Boolean,
    eyebrowColor: WidgetTextColorRole,
    primaryColor: WidgetTextColorRole,
    tier: WidgetSizeTier,
    fontScale: Float,
    showEyebrow: Boolean,
    showSubtitle: Boolean,
    quickAddText: String,
): WidgetPresentation = WidgetPresentation(
    visualState = visualState,
    eyebrow = eyebrow,
    primaryText = primaryText,
    subtitle = subtitle,
    isAmountMonospace = isAmountMonospace,
    isSubtitleMonospace = isSubtitleMonospace,
    showOverAnchor = showOverAnchor,
    eyebrowColor = eyebrowColor,
    primaryColor = primaryColor,
    showEyebrow = showEyebrow,
    showSubtitle = showSubtitle,
    primaryFontSp = amountFontSp(primaryText, tier, fontScale),
    subtitleFontSp = subtitleFontSp(subtitle, fontScale),
    quickAddText = quickAddText,
)
