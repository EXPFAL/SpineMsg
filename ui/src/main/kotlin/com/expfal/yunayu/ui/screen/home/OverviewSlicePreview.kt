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
import com.expfal.yunayu.ui.util.BudgetPaceStatus
import com.expfal.yunayu.ui.util.OverviewPacingUi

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
    weightBlocks = listOf(
        ExpenseWeightBlock("聚餐火锅", "71%", "-¥128.00", 0.71f, weightRatio = 71f, shareFraction = 0.71f),
        ExpenseWeightBlock("咖啡", "17%", "-¥30.00", 0.17f, weightRatio = 17f, shareFraction = 0.17f),
        ExpenseWeightBlock("食堂午餐", "10%", "-¥18.50", 0.10f, weightRatio = 12f, shareFraction = 0.10f),
        ExpenseWeightBlock("地铁通勤", "2%", "-¥4.00", 0.06f, weightRatio = 2f, shareFraction = 0.02f),
    ),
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
    weightBlocks = listOf(
        ExpenseWeightBlock("聚餐火锅", "65%", "-¥420.00", 0.65f, weightRatio = 65f, shareFraction = 0.65f),
        ExpenseWeightBlock("咖啡", "19%", "-¥120.00", 0.19f, weightRatio = 19f, shareFraction = 0.19f),
        ExpenseWeightBlock("食堂午餐", "13%", "-¥82.60", 0.13f, weightRatio = 13f, shareFraction = 0.13f),
        ExpenseWeightBlock("地铁通勤", "3%", "-¥20.00", 0.06f, weightRatio = 3f, shareFraction = 0.03f),
    ),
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

private fun sampleSkewedOverviewState(): OverviewUiState = sampleNormalOverviewState().copy(
    weekCode = "W53",
    heroInt = "221",
    heroDecimal = ".51",
    monthRemainingOrOverBadge = "月剩 ¥2,569.00",
    weeklyExpenseSummary = "¥277.70 · 5 笔",
    weightBlocks = listOf(
        ExpenseWeightBlock("订阅：Google AI Pro", "49%", "-¥135.00", 0.49f, weightRatio = 49f, shareFraction = 0.49f),
        ExpenseWeightBlock("晚餐 KFC", "32%", "-¥89.70", 0.32f, weightRatio = 32f, shareFraction = 0.32f),
        ExpenseWeightBlock("追放 月卡", "11%", "-¥30.00", 0.11f, weightRatio = 12f, shareFraction = 0.11f),
        ExpenseWeightBlock("午餐 青椒肉丝盖饭", "6%", "-¥16.00", 0.06f, weightRatio = 6f, shareFraction = 0.06f),
    ),
    weeklyIncomeAmount = "+¥3.31",
    footerLeftText = "本周共计 6 笔收支",
    footerRightNetText = "净 -¥274.39",
    heldTotalText = "¥607.31",
)

private fun sampleFiveOverviewState(): OverviewUiState = sampleSkewedOverviewState().copy(
    weightBlocks = listOf(
        ExpenseWeightBlock(
            title = "订阅：Google AI Pro",
            percentText = "49%",
            amountText = "-¥135.00",
            barFraction = 13500f / 27770f,
            weightRatio = 49f,
            shareFraction = 13500f / 27770f,
        ),
        ExpenseWeightBlock(
            title = "晚餐 KFC",
            percentText = "32%",
            amountText = "-¥89.70",
            barFraction = 8970f / 27770f,
            weightRatio = 32f,
            shareFraction = 8970f / 27770f,
        ),
        ExpenseWeightBlock(
            title = "追放 月卡",
            percentText = "11%",
            amountText = "-¥30.00",
            barFraction = 3000f / 27770f,
            weightRatio = 12f,
            shareFraction = 3000f / 27770f,
        ),
        ExpenseWeightBlock(
            title = "午餐 青椒肉丝盖饭",
            percentText = "6%",
            amountText = "-¥16.00",
            barFraction = 1600f / 27770f,
            weightRatio = 12f,
            shareFraction = 1600f / 27770f,
        ),
        ExpenseWeightBlock(
            title = "便利店矿泉水",
            percentText = "2%",
            amountText = "-¥7.00",
            barFraction = 0.05f,
            weightRatio = 12f,
            shareFraction = 700f / 27770f,
        ),
    ),
)

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewSkewedWeightsPreview() {
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = sampleSkewedOverviewState(),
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

private fun sampleEvenOverviewState(): OverviewUiState = sampleNormalOverviewState().copy(
    weeklyExpenseSummary = "¥400.00 · 4 笔",
    weightBlocks = listOf(
        ExpenseWeightBlock("超市采买", "28%", "-¥112.00", 0.28f, shareFraction = 0.28f),
        ExpenseWeightBlock("午餐定食", "26%", "-¥104.00", 0.26f, shareFraction = 0.26f),
        ExpenseWeightBlock("打车出行", "24%", "-¥96.00", 0.24f, shareFraction = 0.24f),
        ExpenseWeightBlock("咖啡甜点", "22%", "-¥88.00", 0.22f, shareFraction = 0.22f),
    ),
)

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewMosaicEvenPreview() {
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = sampleEvenOverviewState(),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewMosaicSinglePreview() {
    val state = sampleNormalOverviewState().copy(
        weeklyExpenseSummary = "¥128.00 · 1 笔",
        weightBlocks = listOf(
            ExpenseWeightBlock("聚餐火锅", "100%", "-¥128.00", 1.0f, shareFraction = 1.0f),
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewMosaicPairSkewPreview() {
    val state = sampleNormalOverviewState().copy(
        weeklyExpenseSummary = "¥200.00 · 2 笔",
        weightBlocks = listOf(
            ExpenseWeightBlock("聚餐火锅", "80%", "-¥160.00", 0.80f, shareFraction = 0.80f),
            ExpenseWeightBlock("咖啡", "20%", "-¥40.00", 0.20f, shareFraction = 0.20f),
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewMosaicPairEvenPreview() {
    val state = sampleNormalOverviewState().copy(
        weeklyExpenseSummary = "¥200.00 · 2 笔",
        weightBlocks = listOf(
            ExpenseWeightBlock("超市采买", "55%", "-¥110.00", 0.55f, shareFraction = 0.55f),
            ExpenseWeightBlock("午餐定食", "45%", "-¥90.00", 0.45f, shareFraction = 0.45f),
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewMosaicTriplePreview() {
    val state = sampleNormalOverviewState().copy(
        weeklyExpenseSummary = "¥200.00 · 3 笔",
        weightBlocks = listOf(
            ExpenseWeightBlock("聚餐火锅", "60%", "-¥120.00", 0.60f, shareFraction = 0.60f),
            ExpenseWeightBlock("咖啡", "25%", "-¥50.00", 0.25f, shareFraction = 0.25f),
            ExpenseWeightBlock("食堂午餐", "15%", "-¥30.00", 0.15f, shareFraction = 0.15f),
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewMosaicLargeAmountPreview() {
    val state = sampleNormalOverviewState().copy(
        weeklyExpenseSummary = "¥151,148.56 · 4 笔",
        weightBlocks = listOf(
            ExpenseWeightBlock("季度房租与物业", "82%", "-¥123,456.78", 0.82f, shareFraction = 0.82f),
            ExpenseWeightBlock("公共交通出行", "8%", "-¥12,345.00", 0.08f, shareFraction = 0.08f),
            ExpenseWeightBlock("午餐 青椒肉丝盖饭", "6%", "-¥9,120.00", 0.06f, shareFraction = 0.06f),
            ExpenseWeightBlock("办公器材采买", "4%", "-¥6,226.78", 0.05f, shareFraction = 0.04f),
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewMosaicDarkPreview() {
    YunayuTheme(darkTheme = true) {
        OverviewContent(
            state = sampleNormalOverviewState(),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
            isDarkTheme = true,
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewMosaicDarkEvenPreview() {
    YunayuTheme(darkTheme = true) {
        OverviewContent(
            state = sampleEvenOverviewState(),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
            isDarkTheme = true,
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewMosaicOverBudgetPreview() {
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
fun OverviewEmptyPreview() {
    val state = sampleNormalOverviewState().copy(
        weeklyExpenseSummary = "¥0.00 · 0 笔",
        weightBlocks = emptyList(),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun OverviewMosaicTallK80Preview() {
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = sampleSkewedOverviewState(),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, showBackground = true)
@Composable
fun OverviewMosaicCompactScrollPreview() {
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = sampleSkewedOverviewState(),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun OverviewMosaicTallEvenPreview() {
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = sampleEvenOverviewState(),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun OverviewMosaicTallBackupPreview() {
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = sampleSkewedOverviewState().copy(showBackupReminder = true),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun OverviewMosaicFiveTallPreview() {
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = sampleFiveOverviewState(),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, showBackground = true)
@Composable
fun OverviewMosaicFiveCompactPreview() {
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = sampleFiveOverviewState(),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun OverviewMosaicRemainderPreview() {
    val base = sampleFiveOverviewState()
    val state = base.copy(
        weeklyExpenseSummary = "¥277.70 · 7 笔",
        weightBlocks = base.weightBlocks.dropLast(1) + ExpenseWeightBlock(
            title = "其余 3 笔",
            percentText = "2%",
            amountText = "-¥7.00",
            barFraction = 0.05f,
            weightRatio = 12f,
            shareFraction = 700f / 27770f,
            isRemainder = true,
            remainderCount = 3,
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun OverviewMosaicFiveEvenPreview() {
    val state = sampleNormalOverviewState().copy(
        weeklyExpenseSummary = "¥500.00 · 5 笔",
        weightBlocks = listOf(
            ExpenseWeightBlock("超市采买", "24%", "-¥120.00", 0.24f, weightRatio = 24f, shareFraction = 0.24f),
            ExpenseWeightBlock("午餐定食", "22%", "-¥110.00", 0.22f, weightRatio = 22f, shareFraction = 0.22f),
            ExpenseWeightBlock("打车出行", "20%", "-¥100.00", 0.20f, weightRatio = 20f, shareFraction = 0.20f),
            ExpenseWeightBlock("咖啡甜点", "18%", "-¥90.00", 0.18f, weightRatio = 18f, shareFraction = 0.18f),
            ExpenseWeightBlock("日常杂货", "16%", "-¥80.00", 0.16f, weightRatio = 16f, shareFraction = 0.16f),
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun OverviewMosaicFiveDarkPreview() {
    YunayuTheme(darkTheme = true) {
        OverviewContent(
            state = sampleFiveOverviewState(),
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
            isDarkTheme = true,
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewPacingNormalPreview() {
    val state = sampleNormalOverviewState().copy(
        pacing = OverviewPacingUi(
            status = BudgetPaceStatus.NORMAL,
            spendFillFraction = 0.30f,
            timeTickFraction = 4f / 7f,
            leftText = "节奏正常",
            rightText = "日均 ¥104.88",
            contentDescription = "本周预算节奏正常，已用 30%，时间进度 57%，日均安全 ¥104.88",
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewPacingFastPreview() {
    val state = sampleNormalOverviewState().copy(
        heroInt = "140",
        heroDecimal = ".00",
        pacing = OverviewPacingUi(
            status = BudgetPaceStatus.FAST,
            spendFillFraction = 0.77f,
            timeTickFraction = 3f / 7f,
            leftText = "偏快",
            rightText = "照此约 ¥1,073.33",
            contentDescription = "本周预算消耗偏快，照此本周约花 ¥1,073.33",
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewPacingOverPreview() {
    val state = sampleOverBudgetOverviewState().copy(
        pacing = OverviewPacingUi(
            status = BudgetPaceStatus.OVER,
            spendFillFraction = 1f,
            timeTickFraction = 4f / 7f,
            leftText = "本周已超",
            rightText = "日均 ¥0.00",
            contentDescription = "本周预算已超",
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewPacingUnsetPreview() {
    val state = sampleNormalOverviewState().copy(
        budgetConfigured = false,
        pacing = null,
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewPacingShortWeekPreview() {
    val state = sampleNormalOverviewState().copy(
        weekCode = "W53",
        remainingDaysText = "剩 2 天",
        pacing = OverviewPacingUi(
            status = BudgetPaceStatus.NORMAL,
            spendFillFraction = 0.40f,
            timeTickFraction = 2f / 3f,
            leftText = "节奏正常",
            rightText = "日均 ¥90.00",
            contentDescription = "本周预算节奏正常，已用 40%，时间进度 66%，日均安全 ¥90.00",
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, fontScale = 1.3f, showBackground = true)
@Composable
fun OverviewPacingCompactLargeFontPreview() {
    val state = sampleNormalOverviewState().copy(
        pacing = OverviewPacingUi(
            status = BudgetPaceStatus.FAST,
            spendFillFraction = 0.80f,
            timeTickFraction = 3f / 7f,
            leftText = "偏快",
            rightText = "照此约 ¥123,456.78",
            contentDescription = "本周预算消耗偏快，照此本周约花 ¥123,456.78",
        ),
    )
    YunayuTheme(darkTheme = false) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewPacingDarkPreview() {
    val state = sampleNormalOverviewState().copy(
        pacing = OverviewPacingUi(
            status = BudgetPaceStatus.NORMAL,
            spendFillFraction = 0.35f,
            timeTickFraction = 4f / 7f,
            leftText = "节奏正常",
            rightText = "日均 ¥104.88",
            contentDescription = "本周预算节奏正常，已用 35%，时间进度 57%，日均安全 ¥104.88",
        ),
    )
    YunayuTheme(darkTheme = true) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
            isDarkTheme = true,
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun OverviewPacingDarkOverPreview() {
    val state = sampleOverBudgetOverviewState().copy(
        pacing = OverviewPacingUi(
            status = BudgetPaceStatus.OVER,
            spendFillFraction = 1f,
            timeTickFraction = 4f / 7f,
            leftText = "本周已超",
            rightText = "日均 ¥0.00",
            contentDescription = "本周预算已超",
        ),
    )
    YunayuTheme(darkTheme = true) {
        OverviewContent(
            state = state,
            onNavSelect = {},
            onBlockClick = {},
            onToggleFunds = {},
            isDarkTheme = true,
        )
    }
}
