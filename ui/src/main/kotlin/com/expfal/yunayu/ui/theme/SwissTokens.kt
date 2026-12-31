package com.expfal.yunayu.ui.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 瑞士白黑 + 荧光黄语义色槽位（支持浅色 / 暗黑双套 Token）。 */
@Immutable
data class YunayuColors(
    val paperPure: Color,
    val paperHeader: Color,
    val paperWarm: Color,
    val canvasStone: Color,
    val surfaceMuted: Color,
    val transferSurface: Color,
    val ghostZero: Color,
    val chartTrack: Color,
    val chartMidGrey: Color,
    val chartLightGrey: Color,
    val gridLine: Color,
    val cardBorder: Color,
    val dividerSubtle: Color,
    val dividerSoft: Color,
    val dividerWarm: Color,
    val transferBorder: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val inkOnDark: Color,
    val inkOnDarkMuted: Color,
    val darkDivider: Color,
    val volt: Color,
    val voltStroke: Color,
    val alertInk: Color,
    val alertBadgeBg: Color,
    val alertBadgeFg: Color,
    val alertBarFill: Color,
    val alertBarStroke: Color,
    val alertBlockFill: Color,
    val spineBackground: Color,
    val spineText: Color,
    val spineMuted: Color,
    val spineDivider: Color,
)

/** 瑞士白黑排版体系：全部金额与数字启用等宽数字 `tnum`，零外部字体依赖。 */
@Immutable
data class YunayuTypography(
    val heroInt: TextStyle,
    val heroAffix: TextStyle,
    val previewAmount: TextStyle,
    val displayStat: TextStyle,
    val tileTitle: TextStyle,
    val tileAmount: TextStyle,
    val bodyStrong: TextStyle,
    val body: TextStyle,
    val amountInline: TextStyle,
    val metaStrong: TextStyle,
    val metaMono: TextStyle,
    val keypadDigit: TextStyle,
    val keypadUtility: TextStyle,
    val ghostZero: TextStyle,
)

/** 建筑微圆角与三态气泡形状。 */
@Immutable
data class YunayuShapes(
    val sharp: RoundedCornerShape,
    val bubbleExpense: RoundedCornerShape,
    val bubbleIncome: RoundedCornerShape,
    val bubbleTransfer: RoundedCornerShape,
    val previewExpense: RoundedCornerShape,
    val previewIncome: RoundedCornerShape,
    val previewTransfer: RoundedCornerShape,
)

/** 竖脊、键盘与描边建筑尺寸。 */
@Immutable
data class YunayuDimens(
    val spineWidth: Dp,
    val keyCellHeight: Dp,
    val keyGridGap: Dp,
    val borderStructural: Dp,
    val borderCard: Dp,
    val borderFocus: Dp,
    val borderAnchor: Dp,
    val barHighlightStroke: Dp,
    val bubbleElevation: Dp,
)

/** 强类型设计 Token 聚合。 */
@Immutable
data class YunayuTokens(
    val colors: YunayuColors,
    val typography: YunayuTypography,
    val shapes: YunayuShapes,
    val dimens: YunayuDimens,
)

private val LightSwissColors = YunayuColors(
    paperPure = SwissPalette.PaperPure,
    paperHeader = SwissPalette.PaperHeader,
    paperWarm = SwissPalette.PaperWarm,
    canvasStone = SwissPalette.CanvasStone,
    surfaceMuted = SwissPalette.SurfaceMuted,
    transferSurface = SwissPalette.TransferSurface,
    ghostZero = SwissPalette.GhostZero,
    chartTrack = SwissPalette.ChartTrack,
    chartMidGrey = SwissPalette.ChartMidGrey,
    chartLightGrey = SwissPalette.ChartLightGrey,
    gridLine = SwissPalette.GridLine,
    cardBorder = SwissPalette.CardBorder,
    dividerSubtle = SwissPalette.DividerSubtle,
    dividerSoft = SwissPalette.DividerSoft,
    dividerWarm = SwissPalette.DividerWarm,
    transferBorder = SwissPalette.TransferBorder,
    inkPrimary = SwissPalette.InkPrimary,
    inkSecondary = SwissPalette.InkSecondary,
    inkMuted = SwissPalette.InkMuted,
    inkOnDark = SwissPalette.InkOnDark,
    inkOnDarkMuted = SwissPalette.InkOnDarkMuted,
    darkDivider = SwissPalette.DarkDivider,
    volt = SwissPalette.Volt,
    voltStroke = SwissPalette.VoltStroke,
    alertInk = SwissPalette.AlertInk,
    alertBadgeBg = SwissPalette.AlertBadgeBg,
    alertBadgeFg = SwissPalette.AlertBadgeFg,
    alertBarFill = SwissPalette.AlertBarFill,
    alertBarStroke = SwissPalette.AlertBarStroke,
    alertBlockFill = SwissPalette.AlertBlockFill,
    spineBackground = SwissPalette.InkPrimary,
    spineText = SwissPalette.InkOnDark,
    spineMuted = SwissPalette.InkOnDarkMuted,
    spineDivider = SwissPalette.DarkDivider,
)

private val DarkSwissColors = YunayuColors(
    paperPure = SwissPalette.DarkPaperPure,
    paperHeader = SwissPalette.DarkPaperHeader,
    paperWarm = SwissPalette.DarkPaperWarm,
    canvasStone = SwissPalette.DarkCanvasStone,
    surfaceMuted = SwissPalette.DarkSurfaceMuted,
    transferSurface = SwissPalette.DarkTransferSurface,
    ghostZero = SwissPalette.DarkGhostZero,
    chartTrack = SwissPalette.DarkChartTrack,
    chartMidGrey = SwissPalette.DarkChartMidGrey,
    chartLightGrey = SwissPalette.DarkChartLightGrey,
    gridLine = SwissPalette.DarkGridLine,
    cardBorder = SwissPalette.DarkCardBorder,
    dividerSubtle = SwissPalette.DarkDividerSubtle,
    dividerSoft = SwissPalette.DarkDividerSoft,
    dividerWarm = SwissPalette.DarkDividerWarm,
    transferBorder = SwissPalette.DarkTransferBorder,
    inkPrimary = SwissPalette.DarkInkPrimary,
    inkSecondary = SwissPalette.DarkInkSecondary,
    inkMuted = SwissPalette.DarkInkMuted,
    inkOnDark = SwissPalette.DarkInkOnDark,
    inkOnDarkMuted = SwissPalette.DarkInkOnDarkMuted,
    darkDivider = SwissPalette.DarkSpineDivider,
    volt = SwissPalette.Volt,
    voltStroke = SwissPalette.VoltStroke,
    alertInk = SwissPalette.DarkAlertInk,
    alertBadgeBg = SwissPalette.DarkAlertBadgeBg,
    alertBadgeFg = SwissPalette.DarkAlertBadgeFg,
    alertBarFill = SwissPalette.DarkAlertBarFill,
    alertBarStroke = SwissPalette.DarkAlertBarStroke,
    alertBlockFill = SwissPalette.DarkAlertBlockFill,
    spineBackground = SwissPalette.DarkSpineBg,
    spineText = SwissPalette.DarkSpineText,
    spineMuted = SwissPalette.DarkSpineMuted,
    spineDivider = SwissPalette.DarkSpineDivider,
)

private val SwissTypographyTokens = YunayuTypography(
    heroInt = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 44.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum",
    ),
    heroAffix = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
    ),
    previewAmount = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Black,
        fontSize = 40.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum",
    ),
    displayStat = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Black,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum",
    ),
    tileTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 18.sp,
        lineHeight = 22.sp,
    ),
    tileAmount = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Black,
        fontSize = 20.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum",
    ),
    bodyStrong = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    amountInline = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Black,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
    ),
    metaStrong = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
    ),
    metaMono = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
    ),
    keypadDigit = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum",
    ),
    keypadUtility = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
    ),
    ghostZero = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 72.sp,
        lineHeight = 72.sp,
        letterSpacing = (-2).sp,
        fontFeatureSettings = "tnum",
    ),
)

private val SwissShapesTokens = YunayuShapes(
    sharp = RoundedCornerShape(2.dp),
    bubbleExpense = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomEnd = 10.dp, bottomStart = 2.dp),
    bubbleIncome = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 2.dp),
    bubbleTransfer = RoundedCornerShape(8.dp),
    previewExpense = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomEnd = 12.dp, bottomStart = 2.dp),
    previewIncome = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 2.dp),
    previewTransfer = RoundedCornerShape(12.dp),
)

private val SwissDimensTokens = YunayuDimens(
    spineWidth = 48.dp,
    keyCellHeight = 52.dp,
    keyGridGap = 1.dp,
    borderStructural = 1.dp,
    borderCard = 1.dp,
    borderFocus = 1.5.dp,
    borderAnchor = 4.dp,
    barHighlightStroke = 2.dp,
    bubbleElevation = 1.dp,
)

internal val LightSwissTokens = YunayuTokens(
    colors = LightSwissColors,
    typography = SwissTypographyTokens,
    shapes = SwissShapesTokens,
    dimens = SwissDimensTokens,
)

internal val DarkSwissTokens = YunayuTokens(
    colors = DarkSwissColors,
    typography = SwissTypographyTokens,
    shapes = SwissShapesTokens,
    dimens = SwissDimensTokens,
)

val LocalYunayuTokens = staticCompositionLocalOf { LightSwissTokens }

/** 瑞士主题 Token 快捷访问入口。 */
object YunayuTheme {
    val tokens: YunayuTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalYunayuTokens.current
}

/**
 * 顶部状态栏自适应内边距：真机有真实 inset 时仅叠加克制余量 [realExtra]，避免双重留白；
 * Preview 等无 inset 环境下回退到 [fallback]。
 */
@Composable
fun smartStatusBarTopPadding(
    realExtra: Dp = 4.dp,
    fallback: Dp = 10.dp,
): Dp {
    val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    return if (inset > 0.dp) inset + realExtra else fallback
}

/**
 * 底部手势条自适应内边距：真机有真实 inset 时仅叠加克制余量 [realExtra]，避免双重留白；
 * Preview 等无 inset 环境下回退到 [fallback]。
 */
@Composable
fun smartNavBarBottomPadding(
    realExtra: Dp = 4.dp,
    fallback: Dp = 12.dp,
): Dp {
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (inset > 0.dp) inset + realExtra else fallback
}

/**
 * 仅用于随键盘抬升的底部输入栏（如「流」页）：键盘弹起时取 `ime + imeExtra`，
 * 否则回退到 [smartNavBarBottomPadding]，杜绝键盘与手势条双重叠加。
 */
@Composable
fun smartImeOrNavBottomPadding(
    imeExtra: Dp = 8.dp,
    navExtra: Dp = 4.dp,
    fallback: Dp = 12.dp,
): Dp {
    val ime = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    return if (ime > 0.dp) ime + imeExtra else smartNavBarBottomPadding(navExtra, fallback)
}
