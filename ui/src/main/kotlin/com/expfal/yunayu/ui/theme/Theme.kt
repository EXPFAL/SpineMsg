package com.expfal.yunayu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Yunayu 品牌形状：大圆角主卡（20dp）、轻圆角小控件（12dp）。 */
internal val YUNAYU_SHAPES: Shapes = Shapes(
    large = RoundedCornerShape(24.dp),
    medium = RoundedCornerShape(18.dp),
    small = RoundedCornerShape(12.dp),
)

/** Yunayu 品牌排版：金额专用 style 启用粗体与等宽数字 `tnum`。 */
internal val YUNAYU_TYPOGRAPHY: Typography = Typography().let { base ->
    base.copy(
        headlineLarge = base.headlineLarge.copy(
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
        ),
        displayLarge = base.displayLarge.copy(
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
        ),
        headlineMedium = base.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
        ),
        titleLarge = base.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
        ),
    )
}

/**
 * SpineMsg Material3 主题：瑞士白黑灰纸阶 + 荧光黄焦点；深色自动切换为炭纸灰阶，并提供 LocalYunayuTokens。
 */
@Composable
fun YunayuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            background = SwissPalette.DarkPaperWarm,
            surface = SwissPalette.DarkPaperPure,
            surfaceContainer = SwissPalette.DarkPaperHeader,
            surfaceContainerLow = SwissPalette.DarkSurfaceMuted,
            surfaceContainerHigh = SwissPalette.DarkCanvasStone,
            surfaceVariant = SwissPalette.DarkSurfaceMuted,
            primary = SwissPalette.DarkInkPrimary,
            onPrimary = SwissPalette.DarkInkOnDark,
            primaryContainer = SwissPalette.DarkSurfaceMuted,
            onPrimaryContainer = SwissPalette.DarkInkPrimary,
            secondary = SwissPalette.Volt,
            onSecondary = SwissPalette.VoltStroke,
            secondaryContainer = SwissPalette.DarkSurfaceMuted,
            onSecondaryContainer = SwissPalette.DarkInkPrimary,
            tertiary = SwissPalette.DarkInkPrimary,
            tertiaryContainer = SwissPalette.DarkSurfaceMuted,
            onSurface = SwissPalette.DarkInkPrimary,
            onSurfaceVariant = SwissPalette.DarkInkSecondary,
            outline = SwissPalette.DarkInkPrimary,
            outlineVariant = SwissPalette.DarkCardBorder,
            error = SwissPalette.DarkAlertInk,
        )
    } else {
        lightColorScheme(
            background = SwissPalette.PaperWarm,
            surface = SwissPalette.PaperPure,
            surfaceContainer = SwissPalette.PaperHeader,
            surfaceContainerLow = SwissPalette.SurfaceMuted,
            surfaceContainerHigh = SwissPalette.CanvasStone,
            surfaceVariant = SwissPalette.SurfaceMuted,
            primary = SwissPalette.InkPrimary,
            onPrimary = SwissPalette.InkOnDark,
            primaryContainer = SwissPalette.CanvasStone,
            onPrimaryContainer = SwissPalette.InkPrimary,
            secondary = SwissPalette.Volt,
            onSecondary = SwissPalette.InkPrimary,
            secondaryContainer = SwissPalette.SurfaceMuted,
            onSecondaryContainer = SwissPalette.InkPrimary,
            tertiary = SwissPalette.InkPrimary,
            tertiaryContainer = SwissPalette.CanvasStone,
            onSurface = SwissPalette.InkPrimary,
            onSurfaceVariant = SwissPalette.InkSecondary,
            outline = SwissPalette.InkPrimary,
            outlineVariant = SwissPalette.CardBorder,
            error = SwissPalette.AlertInk,
        )
    }
    val swissTokens = if (darkTheme) DarkSwissTokens else LightSwissTokens
    CompositionLocalProvider(LocalYunayuTokens provides swissTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = YUNAYU_SHAPES,
            typography = YUNAYU_TYPOGRAPHY,
            content = content,
        )
    }
}
