package com.expfal.yunayu.ui.screen.home

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.tooling.preview.Preview
import com.expfal.yunayu.ui.theme.YunayuTheme

private val SampleNormalHeldAccounts = listOf(
    HeldAccountLine("微信零钱", "¥1,280.50"),
    HeldAccountLine("支付宝", "¥2,140.00"),
    HeldAccountLine("银行卡", "¥1,400.00"),
)

private val SampleOverBudgetHeldAccounts = listOf(
    HeldAccountLine("微信零钱", "¥1,110.40"),
    HeldAccountLine("支付宝", "¥1,848.00"),
    HeldAccountLine("银行卡", "¥1,400.00"),
)

internal fun sampleNormalOverviewState(): OverviewUiState = OverviewUiState(
    weekCode = "W52",
    isOverBudget = false,
    heroLabel = "本周还可花",
    heroSign = "¥",
    heroInt = "419",
    heroDecimal = ".50",
    monthRemainingOrOverBadge = "月剩 ¥1,140.00",
    remainingDaysText = "剩 3 天",
    dailyBars = listOf(
        DailyRhythmBar(heightFraction = 0.04f),
        DailyRhythmBar(heightFraction = 0.04f),
        DailyRhythmBar(heightFraction = 0.92f, isActive = true),
        DailyRhythmBar(heightFraction = 0.40f, isToday = true),
        DailyRhythmBar(heightFraction = 0.04f),
        DailyRhythmBar(heightFraction = 0.04f),
        DailyRhythmBar(heightFraction = 0.04f),
    ),
    weeklyExpenseSummary = "¥180.50 · 4 笔",
    dominantBlock = ExpenseWeightBlock("聚餐火锅", "71%", "-¥128.00", 0.71f, weightRatio = 71f),
    secondaryLeftBlock = ExpenseWeightBlock("咖啡", "17%", "-¥30.00", 0.17f, weightRatio = 17f),
    secondaryRightBlock = ExpenseWeightBlock("食堂午餐", "10%", "-¥18.50", 0.10f, weightRatio = 12f),
    slimRowBlock = ExpenseWeightBlock("地铁通勤", "2%", "-¥4.00", 0.06f, weightRatio = 2f),
    weeklyIncomeLabel = "本周收入 · 1 笔",
    weeklyIncomeAmount = "+¥120.00",
    footerLeftText = "本周共计 5 笔收支",
    footerRightNetText = "净 -¥60.50",
    heldTotalText = "¥4,820.50",
    heldAccounts = SampleNormalHeldAccounts,
)

internal fun sampleOverBudgetOverviewState(): OverviewUiState = OverviewUiState(
    weekCode = "W52",
    isOverBudget = true,
    heroLabel = "▲ 本周已超",
    heroSign = "-¥",
    heroInt = "42",
    heroDecimal = ".60",
    monthRemainingOrOverBadge = "超出 7%",
    remainingDaysText = "剩 3 天",
    dailyBars = listOf(
        DailyRhythmBar(heightFraction = 0.04f),
        DailyRhythmBar(heightFraction = 0.04f),
        DailyRhythmBar(heightFraction = 0.62f, isActive = true),
        DailyRhythmBar(heightFraction = 0.96f, isToday = true, isOverBudget = true),
        DailyRhythmBar(heightFraction = 0.04f),
        DailyRhythmBar(heightFraction = 0.04f),
        DailyRhythmBar(heightFraction = 0.04f),
    ),
    weeklyExpenseSummary = "¥642.60 · 4 笔",
    dominantBlock = ExpenseWeightBlock("聚餐火锅", "65%", "-¥420.00", 0.65f, weightRatio = 65f),
    secondaryLeftBlock = ExpenseWeightBlock("咖啡", "19%", "-¥120.00", 0.19f, weightRatio = 19f),
    secondaryRightBlock = ExpenseWeightBlock("食堂午餐", "13%", "-¥82.60", 0.13f, weightRatio = 13f),
    slimRowBlock = ExpenseWeightBlock("地铁通勤", "3%", "-¥20.00", 0.06f, weightRatio = 3f),
    weeklyIncomeLabel = "本周收入 · 1 笔",
    weeklyIncomeAmount = "+¥120.00",
    footerLeftText = "本周 5 笔收支 · 1 笔转账",
    footerRightNetText = "净 -¥522.60",
    heldTotalText = "¥4,358.40",
    heldAccounts = SampleOverBudgetHeldAccounts,
)

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewNormalPreview() {
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = sampleNormalOverviewState(),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewOverBudgetPreview() {
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = sampleOverBudgetOverviewState(),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewSkewedWeightsPreview() {
    val skewed = sampleNormalOverviewState().copy(
        weekCode = "W53",
        heroInt = "221",
        heroDecimal = ".51",
        monthRemainingOrOverBadge = "月剩 ¥2,569.00",
        weeklyExpenseSummary = "¥277.70 · 5 笔",
        dominantBlock = ExpenseWeightBlock("订阅：Google AI Pro", "49%", "-¥135.00", 0.49f, weightRatio = 49f),
        secondaryLeftBlock = ExpenseWeightBlock("晚餐 KFC", "32%", "-¥89.70", 0.32f, weightRatio = 32f),
        secondaryRightBlock = ExpenseWeightBlock("追放 月卡", "11%", "-¥30.00", 0.11f, weightRatio = 12f),
        slimRowBlock = ExpenseWeightBlock("午餐 青椒肉丝盖饭", "6%", "-¥16.00", 0.06f, weightRatio = 6f),
        weeklyIncomeAmount = "+¥3.31",
        footerLeftText = "本周共计 6 笔收支",
        footerRightNetText = "净 -¥274.39",
        heldTotalText = "¥607.31",
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = skewed,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewGrayscalePreview() {
    val grayFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    YunayuTheme(darkTheme = false) {
        Box(
            modifier = Modifier.drawWithContent {
                val paint = Paint().apply { colorFilter = grayFilter }
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(
                        bounds = Rect(0f, 0f, size.width, size.height),
                        paint = paint,
                    )
                    drawContent()
                    canvas.restore()
                }
            },
        ) {
            OverviewContent(
                state = sampleNormalOverviewState(),
                onNavSelect = {},
                onBlockClick = {},
                onToggleFunds = {},
            )
        }
    }
}
