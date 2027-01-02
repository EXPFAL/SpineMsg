package com.expfal.yunayu.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.theme.smartNavBarBottomPadding
import com.expfal.yunayu.ui.util.SwissHapticTier
import com.expfal.yunayu.ui.util.performSwissHaptic
import kotlin.math.cos
import kotlin.math.sin

/** 左 48dp 黑竖脊一级导航：7 个单字平级页面（高频 4 项 | 配置 3 项）。 */
enum class SwissNavDestination(val label: String) {
    OVERVIEW("览"),
    STREAM("流"),
    COMPOSER("记"),
    REPORT("统"),
    ASSETS("资"),
    TAGS("签"),
    BACKUP("备"),
}

/**
 * 瑞士白黑左 48dp 黑竖脊页面骨架。
 *
 * - 顶部周标（`W52`）；
 * - 中部两段分组：高频区 `览 / 流 / 记 / 统` 与配置区 `资 / 签 / 备`；
 * - 底部纯几何日/月图标切换日间/夜间模式。
 */
@Composable
fun SwissSpineScaffold(
    active: SwissNavDestination,
    weekCode: String,
    onSelect: (SwissNavDestination) -> Unit,
    containerColor: Color,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    showThemeToggle: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val context = LocalContext.current
    val onSpineSelect: (SwissNavDestination) -> Unit = { destination ->
        if (destination != active) {
            context.performSwissHaptic(SwissHapticTier.KEY_TAP)
        }
        onSelect(destination)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(containerColor),
    ) {
        // 顶部通栏墨黑状态栏盖帽，与左侧 48dp 黑竖脊无缝连成「倒 L 建筑画框」
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(tokens.colors.spineBackground),
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .width(tokens.dimens.spineWidth)
                    .fillMaxHeight()
                    .background(tokens.colors.spineBackground)
                    .padding(
                        top = 10.dp,
                        bottom = smartNavBarBottomPadding(realExtra = 2.dp, fallback = 14.dp),
                    ),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = weekCode,
                    style = tokens.typography.metaMono.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = tokens.colors.volt,
                    maxLines = 1,
                    softWrap = false,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        listOf(
                            SwissNavDestination.OVERVIEW,
                            SwissNavDestination.STREAM,
                            SwissNavDestination.COMPOSER,
                            SwissNavDestination.REPORT,
                        ).forEach { destination ->
                            SpineNavItem(
                                destination = destination,
                                isSelected = active == destination,
                                onClick = { onSpineSelect(destination) },
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(1.dp)
                            .background(tokens.colors.spineDivider),
                    )
                    Spacer(Modifier.height(10.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        listOf(
                            SwissNavDestination.ASSETS,
                            SwissNavDestination.TAGS,
                            SwissNavDestination.BACKUP,
                        ).forEach { destination ->
                            SpineNavItem(
                                destination = destination,
                                isSelected = active == destination,
                                onClick = { onSpineSelect(destination) },
                            )
                        }
                    }
                }

                if (showThemeToggle) {
                    SpineThemeToggle(
                        isDarkTheme = isDarkTheme,
                        onClick = onToggleTheme,
                    )
                } else {
                    Spacer(Modifier.height(14.dp))
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SpineNavItem(
    destination: SwissNavDestination,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val bgColor = if (isSelected) tokens.colors.volt else Color.Transparent
    val fgColor = if (isSelected) tokens.colors.voltStroke else tokens.colors.spineMuted
    val weight = if (isSelected) FontWeight.Bold else FontWeight.Medium
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .clip(tokens.shapes.sharp)
            .background(bgColor)
            .semantics {
                selected = isSelected
                contentDescription = destination.label
            }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = destination.label,
            style = tokens.typography.metaStrong.copy(fontWeight = weight),
            color = fgColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun SpineThemeToggle(
    isDarkTheme: Boolean,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val iconColor = tokens.colors.spineMuted
    val desc = if (isDarkTheme) "切换日间模式" else "切换夜间模式"
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(tokens.shapes.sharp)
            .semantics { contentDescription = desc }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val strokePx = 1.6.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)
            if (isDarkTheme) {
                // 纯几何新月轮廓（两圆弧交叠）
                val moonPath = Path().apply {
                    val rOuter = size.minDimension * 0.42f
                    val ovalOuter = androidx.compose.ui.geometry.Rect(
                        center.x - rOuter,
                        center.y - rOuter,
                        center.x + rOuter,
                        center.y + rOuter,
                    )
                    arcTo(ovalOuter, startAngleDegrees = -50f, sweepAngleDegrees = 260f, forceMoveTo = true)
                    val cxInner = center.x + rOuter * 0.52f
                    val cyInner = center.y - rOuter * 0.30f
                    val rInner = rOuter * 0.78f
                    val ovalInner = androidx.compose.ui.geometry.Rect(
                        cxInner - rInner,
                        cyInner - rInner,
                        cxInner + rInner,
                        cyInner + rInner,
                    )
                    arcTo(ovalInner, startAngleDegrees = 175f, sweepAngleDegrees = -135f, forceMoveTo = false)
                    close()
                }
                drawPath(
                    path = moonPath,
                    color = iconColor,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            } else {
                // 纯几何太阳（空心圆 + 8 条短光芒）
                val sunR = size.minDimension * 0.21f
                drawCircle(
                    color = iconColor,
                    radius = sunR,
                    center = center,
                    style = Stroke(width = strokePx),
                )
                val rayInner = size.minDimension * 0.34f
                val rayOuter = size.minDimension * 0.48f
                for (i in 0 until 8) {
                    val rad = Math.toRadians((i * 45).toDouble())
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()
                    drawLine(
                        color = iconColor,
                        start = Offset(center.x + cosA * rayInner, center.y + sinA * rayInner),
                        end = Offset(center.x + cosA * rayOuter, center.y + sinA * rayOuter),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}
