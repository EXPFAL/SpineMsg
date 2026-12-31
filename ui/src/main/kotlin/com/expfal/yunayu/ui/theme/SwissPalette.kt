package com.expfal.yunayu.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 瑞士白黑 + 荧光黄定稿色板（含浅色与暗黑两套炭纸灰阶，仅主题层使用）。
 *
 * 严格遵循 R02（先灰度后上色）与 R13（9 档中性灰阶），
 * 所有浅底上的荧光黄区块必须叠加 [VoltStroke] 第二结构通道。
 */
internal object SwissPalette {
    // 浅色中性纸阶（R13）
    val PaperPure = Color(0xFFFFFFFF)
    val PaperHeader = Color(0xFFFAFAFA)
    val PaperWarm = Color(0xFFEFEFE9)
    val CanvasStone = Color(0xFFE8E8E1)
    val SurfaceMuted = Color(0xFFF2F2EE)
    val TransferSurface = Color(0xFFDCDCD3)
    val GhostZero = Color(0xFFDFDFDA)
    val ChartTrack = Color(0xFFDCDCD6)

    // 浅色线条与图表灰阶
    val GridLine = Color(0xFFE0E0D8)
    val CardBorder = Color(0xFFCECEC5)
    val DividerSubtle = Color(0xFFCFCFC6)
    val DividerSoft = Color(0xFFE5E5E0)
    val DividerWarm = Color(0xFFD6D6CE)
    val TransferBorder = Color(0xFFB8B8AD)
    val ChartMidGrey = Color(0xFF737373)
    val ChartLightGrey = Color(0xFFD4D4CE)

    // 浅色墨黑与文字明度（R03）
    val InkPrimary = Color(0xFF0D0D0D)
    val InkSecondary = Color(0xFF525252)
    val InkMuted = Color(0xFF737373)
    val InkOnDark = Color(0xFFFAFAFA)
    val InkOnDarkMuted = Color(0xFFA3A3A3)
    val DarkDivider = Color(0xFF333333)

    // 唯一强焦点（R06 + R02）
    val Volt = Color(0xFFD9FF00)
    val VoltStroke = Color(0xFF0D0D0D)

    // 浅色超支原地调制（R14 浅底深字 + 高对比信号红实心主块）
    val AlertInk = Color(0xFF991B1B)
    val AlertBadgeBg = Color(0xFFFEE2E2)
    val AlertBadgeFg = Color(0xFF7F1D1D)
    val AlertBarFill = Color(0xFFDC2626)
    val AlertBarStroke = Color(0xFF7F1D1D)
    val AlertBlockFill = Color(0xFFB91C1C)

    // 暗黑瑞士炭纸灰阶（保留 #D9FF00 荧光黄焦点）
    val DarkPaperPure = Color(0xFF1B1B19)
    val DarkPaperHeader = Color(0xFF141413)
    val DarkPaperWarm = Color(0xFF181816)
    val DarkCanvasStone = Color(0xFF111110)
    val DarkSurfaceMuted = Color(0xFF222220)
    val DarkTransferSurface = Color(0xFF262623)
    val DarkGhostZero = Color(0xFF2E2E2B)
    val DarkChartTrack = Color(0xFF2A2A27)

    val DarkGridLine = Color(0xFF2C2C29)
    val DarkCardBorder = Color(0xFF2E2E2B)
    val DarkDividerSubtle = Color(0xFF2B2B28)
    val DarkDividerSoft = Color(0xFF262623)
    val DarkDividerWarm = Color(0xFF292926)
    val DarkTransferBorder = Color(0xFF444440)
    val DarkChartMidGrey = Color(0xFF8A8A85)
    val DarkChartLightGrey = Color(0xFF3E3E3A)

    val DarkInkPrimary = Color(0xFFF5F5F0)
    val DarkInkSecondary = Color(0xFFA3A39E)
    val DarkInkMuted = Color(0xFF7A7A75)
    val DarkInkOnDark = Color(0xFF0D0D0D)
    val DarkInkOnDarkMuted = Color(0xFF525252)

    val DarkAlertInk = Color(0xFFFCA5A5)
    val DarkAlertBadgeBg = Color(0xFF450A0A)
    val DarkAlertBadgeFg = Color(0xFFFECACA)
    val DarkAlertBarFill = Color(0xFFEF4444)
    val DarkAlertBarStroke = Color(0xFFFCA5A5)
    val DarkAlertBlockFill = Color(0xFF991B1B)

    // 左 48dp 黑竖脊独立槽位（浅/深双模式保持沉稳建筑脊柱）
    val DarkSpineBg = Color(0xFF070707)
    val DarkSpineText = Color(0xFFF5F5F0)
    val DarkSpineMuted = Color(0xFF8A8A85)
    val DarkSpineDivider = Color(0xFF262623)
}
