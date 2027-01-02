package com.expfal.yunayu.ui.screen.report

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.BudgetLineMode
import java.time.LocalDate

private fun sampleMonthTrendPoints(): List<SwissTrendPoint> = listOf(
    SwissTrendPoint("7月", 0.52f),
    SwissTrendPoint("8月", 0.68f),
    SwissTrendPoint("9月", 0.61f),
    SwissTrendPoint("10月", 0.76f),
    SwissTrendPoint("11月", 0.64f),
    SwissTrendPoint("12月", 0.94f, isCurrent = true),
)

private fun sampleYearTrendPoints(selectedMonth: Int): List<SwissTrendPoint> {
    val heights = listOf(
        0.42f, 0.38f, 0.65f, 0.51f, 0.58f, 0.74f,
        0.69f, 0.81f, 0.62f, 0.92f, 0.77f, 0.85f,
    )
    return heights.mapIndexed { index, height ->
        val month = index + 1
        SwissTrendPoint(
            label = "${month}月",
            heightFraction = height,
            isCurrent = month == selectedMonth,
            axisLabel = month.toString(),
        )
    }
}

private fun sampleSevenCategorySection(): SwissCategorySection {
    val children = listOf(
        SwissCategoryIndexRow(
            rankText = "05",
            label = "交通",
            amountText = "¥320.00",
            percent = 4,
            shareFraction = 0.034f,
            tone = SwissShareTone.REST,
            drill = SwissCategoryDrill(setOf(50L), false),
        ),
        SwissCategoryIndexRow(
            rankText = "06",
            label = "日用",
            amountText = "¥210.00",
            percent = 2,
            shareFraction = 0.023f,
            tone = SwissShareTone.REST,
            drill = SwissCategoryDrill(setOf(60L), false),
        ),
        SwissCategoryIndexRow(
            rankText = "07",
            label = "未分类",
            amountText = "¥110.00",
            percent = 1,
            shareFraction = 0.012f,
            tone = SwissShareTone.REST,
            drill = SwissCategoryDrill(emptySet(), true),
        ),
    )
    return SwissCategorySection(
        state = SwissCategorySectionState.CONTENT,
        countText = "共 7 类",
        rows = listOf(
            SwissCategoryIndexRow(
                rankText = "01",
                label = "餐饮",
                amountText = "¥4,820.00",
                percent = 52,
                shareFraction = 0.520f,
                tone = SwissShareTone.RANK_1,
                drill = SwissCategoryDrill(setOf(10L), false),
            ),
            SwissCategoryIndexRow(
                rankText = "02",
                label = "设备",
                amountText = "¥1,950.00",
                percent = 21,
                shareFraction = 0.210f,
                tone = SwissShareTone.RANK_2,
                drill = SwissCategoryDrill(setOf(20L), false),
            ),
            SwissCategoryIndexRow(
                rankText = "03",
                label = "学习",
                amountText = "¥1,110.00",
                percent = 12,
                shareFraction = 0.120f,
                tone = SwissShareTone.RANK_3,
                drill = SwissCategoryDrill(setOf(30L), false),
            ),
            SwissCategoryIndexRow(
                rankText = "04",
                label = "娱乐",
                amountText = "¥750.00",
                percent = 8,
                shareFraction = 0.081f,
                tone = SwissShareTone.RANK_4,
                drill = SwissCategoryDrill(setOf(40L), false),
            ),
            SwissCategoryIndexRow(
                rankText = "",
                label = "其余 3 类",
                amountText = "¥640.00",
                percent = 7,
                shareFraction = 0.069f,
                tone = SwissShareTone.REST,
                drill = null,
                children = children,
                restCount = 3,
            ),
        ),
    )
}

internal fun sampleDenseReportState(
    restExpanded: Boolean = false,
): ReportSwissUiState = ReportSwissUiState(
    weekCode = "W52",
    title = "12 月支出统计",
    totalExpenseText = "¥9,270.00",
    deltaText = "较上月 +12%",
    balanceBadgeText = "结余 +¥1,654.50",
    trendTitle = "近 6 月支出趋势",
    trendAverageText = "均 ¥8,420.00",
    meanLineFractionFromBottom = 0.72f,
    trendPoints = sampleMonthTrendPoints(),
    categorySection = sampleSevenCategorySection(),
    restExpanded = restExpanded,
    topShareText = "占 62%",
    topExpenses = listOf(
        SwissTopExpenseRow("宿舍换新显示器与人体工学支架套装", "12.22 · 设备 · 银行卡", "-¥3,699.00"),
        SwissTopExpenseRow("期末多科专业教材及实验耗材采购", "12.16 · 学习 · 微信零钱", "-¥2,486.50"),
        SwissTopExpenseRow("跨年同学聚餐海底捞含饮品打车", "12.28 · 餐饮 · 支付宝", "-¥1,780.00"),
    ),
    footerSummaryText = "日均 ¥331.07 · 共 7 类",
    topSectionTitle = "本期大额 Top 3",
)

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ReportDensePreview() {
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState(),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ReportEmptyPreview() {
    YunayuTheme(darkTheme = false) {
        EmptyLedgerContent(
            weekCode = "W52",
            periodLabel = "12 月 · 新账本",
            onNavSelect = {},
            onSetupBudgetClick = {},
            onQuickAddClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 820, showBackground = true)
@Composable
fun ReportCategoriesManyCollapsedPreview() {
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState(restExpanded = false),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 960, showBackground = true)
@Composable
fun ReportCategoriesManyExpandedPreview() {
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState(restExpanded = true),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 820, showBackground = true)
@Composable
fun ReportCategoriesFivePreview() {
    val fiveSection = SwissCategorySection(
        state = SwissCategorySectionState.CONTENT,
        countText = "共 5 类",
        rows = listOf(
            SwissCategoryIndexRow("01", "餐饮", "¥3,200.00", 40, 0.40f, SwissShareTone.RANK_1, SwissCategoryDrill(setOf(1L), false)),
            SwissCategoryIndexRow("02", "设备", "¥2,000.00", 25, 0.25f, SwissShareTone.RANK_2, SwissCategoryDrill(setOf(2L), false)),
            SwissCategoryIndexRow("03", "学习", "¥1,440.00", 18, 0.18f, SwissShareTone.RANK_3, SwissCategoryDrill(setOf(3L), false)),
            SwissCategoryIndexRow("04", "交通", "¥880.00", 11, 0.11f, SwissShareTone.RANK_4, SwissCategoryDrill(setOf(4L), false)),
            SwissCategoryIndexRow("05", "日用", "¥480.00", 6, 0.06f, SwissShareTone.REST, SwissCategoryDrill(setOf(5L), false)),
        ),
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                categorySection = fiveSection,
                footerSummaryText = "日均 ¥285.71 · 共 5 类",
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 720, showBackground = true)
@Composable
fun ReportCategoriesFewSinglePreview() {
    val singleSection = SwissCategorySection(
        state = SwissCategorySectionState.CONTENT,
        countText = "共 1 类",
        rows = listOf(
            SwissCategoryIndexRow("01", "餐饮", "¥1,200.00", 100, 1.0f, SwissShareTone.RANK_1, SwissCategoryDrill(setOf(1L), false)),
        ),
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                totalExpenseText = "¥1,200.00",
                deltaText = "较上月 —",
                categorySection = singleSection,
                footerSummaryText = "日均 ¥40.00 · 共 1 类",
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 720, showBackground = true)
@Composable
fun ReportCategoriesFewTwoPreview() {
    val twoSection = SwissCategorySection(
        state = SwissCategorySectionState.CONTENT,
        countText = "共 2 类",
        rows = listOf(
            SwissCategoryIndexRow("01", "餐饮", "¥1,800.00", 75, 0.75f, SwissShareTone.RANK_1, SwissCategoryDrill(setOf(1L), false)),
            SwissCategoryIndexRow("02", "交通", "¥600.00", 25, 0.25f, SwissShareTone.RANK_2, SwissCategoryDrill(setOf(2L), false)),
        ),
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                totalExpenseText = "¥2,400.00",
                deltaText = "较上月 -5%",
                categorySection = twoSection,
                footerSummaryText = "日均 ¥80.00 · 共 2 类",
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 820, showBackground = true)
@Composable
fun ReportYearTrendH1SelectedPreview() {
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                title = "2026 年度支出统计",
                deltaText = "较上年 0%",
                trendTitle = "全年各月支出趋势",
                trendPoints = sampleYearTrendPoints(selectedMonth = 3),
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 820, showBackground = true)
@Composable
fun ReportYearTrendH2SelectedPreview() {
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                title = "2026 年度支出统计",
                deltaText = "较上年 +8%",
                trendTitle = "全年各月支出趋势",
                trendPoints = sampleYearTrendPoints(selectedMonth = 10),
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 760, showBackground = true)
@Composable
fun ReportIncomeOnlyPreview() {
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                totalExpenseText = "¥0.00",
                deltaText = "较上月 —",
                balanceBadgeText = "结余 +¥8,500.00",
                trendPoints = sampleMonthTrendPoints().map { it.copy(heightFraction = 0.05f) },
                categorySection = SwissCategorySection(
                    state = SwissCategorySectionState.NO_EXPENSE,
                    countText = "共 0 类",
                    rows = emptyList(),
                    emptyText = "本期只有收入，没有支出",
                ),
                topSectionTitle = "本期大额 Top 0",
                topShareText = "占 0%",
                topExpenses = emptyList(),
                topEmptyText = "本期没有支出记录",
                footerSummaryText = "日均 ¥0.00 · 共 0 类",
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 720, showBackground = true)
@Composable
fun ReportEmptyWeekPreview() {
    YunayuTheme(darkTheme = false) {
        EmptyLedgerContent(
            weekCode = "W52",
            periodLabel = "本周",
            emptyTitle = "还没有本周流水",
            onNavSelect = {},
            onSetupBudgetClick = {},
            onQuickAddClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 720, showBackground = true)
@Composable
fun ReportEmptyMonthPreview() {
    YunayuTheme(darkTheme = false) {
        EmptyLedgerContent(
            weekCode = "W52",
            periodLabel = "本月",
            emptyTitle = "还没有本月流水",
            onNavSelect = {},
            onSetupBudgetClick = {},
            onQuickAddClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 720, showBackground = true)
@Composable
fun ReportEmptyYearPreview() {
    YunayuTheme(darkTheme = false) {
        EmptyLedgerContent(
            weekCode = "W52",
            periodLabel = "今年",
            emptyTitle = "还没有本年流水",
            onNavSelect = {},
            onSetupBudgetClick = {},
            onQuickAddClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 960, fontScale = 1.35f, showBackground = true)
@Composable
fun ReportLargeAmountFontScalePreview() {
    val largeSection = sampleSevenCategorySection().copy(
        rows = sampleSevenCategorySection().rows.mapIndexed { idx, row ->
            if (idx == 0) row.copy(amountText = "¥123,456.78") else row
        },
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                totalExpenseText = "¥148,290.12",
                trendTitle = "全年各月支出趋势",
                trendPoints = sampleYearTrendPoints(selectedMonth = 10),
                categorySection = largeSection,
                topExpenses = listOf(
                    SwissTopExpenseRow("大额数码设备采购含保险与延保服务", "12.22 · 设备 · 银行卡", "-¥12,345.00"),
                    SwissTopExpenseRow("年度租房押金及物业预存费用", "12.16 · 居住 · 银行卡", "-¥8,400.00"),
                ),
                topSectionTitle = "本期大额 Top 2",
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 820, showBackground = true)
@Composable
fun ReportDarkPreview() {
    YunayuTheme(darkTheme = true) {
        ReportSwissContent(
            state = sampleDenseReportState(restExpanded = false).copy(
                title = "2026 年度支出统计",
                trendTitle = "全年各月支出趋势",
                trendPoints = sampleYearTrendPoints(selectedMonth = 10),
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
            isDarkTheme = true,
        )
    }
}

private fun sampleOutlierDailyExpenses(): Map<Int, Long> = mapOf(
    1 to 2_200L,
    2 to 3_600L,
    3 to 1_900L,
    5 to 4_800L,
    6 to 3_100L,
    8 to 2_700L,
    9 to 4_200L,
    10 to 300_000L,
    12 to 3_900L,
    13 to 2_400L,
    15 to 5_000L,
    16 to 2_800L,
    18 to 4_100L,
    19 to 3_300L,
    21 to 2_600L,
    22 to 4_500L,
    24 to 2_100L,
    25 to 3_700L,
    27 to 4_900L,
    28 to 3_200L,
    30 to 2_900L,
)

private fun sampleMonthHeatmap(
    monthStart: LocalDate,
    dailyExpenseCents: Map<Int, Long>,
    today: LocalDate,
    incomeOnly: Boolean = false,
): SwissMonthHeatmap = SwissMonthHeatmap(
    monthStart = monthStart,
    cells = buildMonthHeatmapCells(
        monthStart = monthStart,
        dailyExpenseCents = dailyExpenseCents,
        today = today,
    ),
    activeDays = dailyExpenseCents.count { it.value > 0L },
    incomeOnly = incomeOnly,
)

@Preview(widthDp = 360, heightDp = 960, showBackground = true)
@Composable
fun ReportHeatmapMonthOutlierPreview() {
    val heatmap = sampleMonthHeatmap(
        monthStart = LocalDate.of(2026, 12, 1),
        dailyExpenseCents = sampleOutlierDailyExpenses(),
        today = LocalDate.of(2027, 1, 5),
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(heatmap = heatmap),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 960, showBackground = true)
@Composable
fun ReportHeatmapFebruaryPreview() {
    val heatmap = sampleMonthHeatmap(
        monthStart = LocalDate.of(2027, 2, 1),
        dailyExpenseCents = mapOf(
            1 to 2_400L,
            4 to 6_800L,
            9 to 3_200L,
            14 to 18_500L,
            21 to 4_100L,
            27 to 9_200L,
        ),
        today = LocalDate.of(2027, 3, 2),
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                title = "2 月支出统计",
                heatmap = heatmap,
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 960, showBackground = true)
@Composable
fun ReportHeatmapLeapFebruaryPreview() {
    val heatmap = sampleMonthHeatmap(
        monthStart = LocalDate.of(2024, 2, 1),
        dailyExpenseCents = mapOf(
            2 to 3_000L,
            8 to 7_500L,
            15 to 12_000L,
            23 to 4_500L,
            29 to 22_000L,
        ),
        today = LocalDate.of(2027, 1, 5),
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                title = "2024 年 2 月支出统计",
                heatmap = heatmap,
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 960, showBackground = true)
@Composable
fun ReportHeatmapSixRowsPreview() {
    val heatmap = sampleMonthHeatmap(
        monthStart = LocalDate.of(2026, 8, 1),
        dailyExpenseCents = sampleOutlierDailyExpenses(),
        today = LocalDate.of(2027, 1, 5),
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                title = "8 月支出统计",
                heatmap = heatmap,
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 960, showBackground = true)
@Composable
fun ReportHeatmapCurrentMonthPreview() {
    val heatmap = sampleMonthHeatmap(
        monthStart = LocalDate.of(2027, 1, 1),
        dailyExpenseCents = mapOf(
            1 to 2_500L,
            3 to 6_200L,
            5 to 4_000L,
            8 to 9_800L,
            11 to 3_100L,
            15 to 25_000L,
        ),
        today = LocalDate.of(2027, 1, 15),
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                title = "1 月支出统计",
                heatmap = heatmap,
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 960, showBackground = true)
@Composable
fun ReportHeatmapIncomeOnlyPreview() {
    val heatmap = sampleMonthHeatmap(
        monthStart = LocalDate.of(2026, 12, 1),
        dailyExpenseCents = emptyMap(),
        today = LocalDate.of(2027, 1, 5),
        incomeOnly = true,
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                totalExpenseText = "¥0.00",
                deltaText = "较上月 —",
                balanceBadgeText = "结余 +¥8,500.00",
                trendPoints = sampleMonthTrendPoints().map { it.copy(heightFraction = 0.05f) },
                categorySection = SwissCategorySection(
                    state = SwissCategorySectionState.NO_EXPENSE,
                    countText = "共 0 类",
                    rows = emptyList(),
                    emptyText = "本期只有收入，没有支出",
                ),
                topSectionTitle = "本期大额 Top 0",
                topShareText = "占 0%",
                topExpenses = emptyList(),
                topEmptyText = "本期没有支出记录",
                footerSummaryText = "日均 ¥0.00 · 共 0 类",
                heatmap = heatmap,
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 960, fontScale = 1.35f, showBackground = true)
@Composable
fun ReportHeatmapFontScalePreview() {
    val heatmap = sampleMonthHeatmap(
        monthStart = LocalDate.of(2026, 12, 1),
        dailyExpenseCents = sampleOutlierDailyExpenses(),
        today = LocalDate.of(2027, 1, 5),
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(heatmap = heatmap),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 960, showBackground = true)
@Composable
fun ReportHeatmapDarkPreview() {
    val heatmap = sampleMonthHeatmap(
        monthStart = LocalDate.of(2027, 1, 1),
        dailyExpenseCents = mapOf(
            2 to 2_800L,
            6 to 5_400L,
            10 to 9_200L,
            15 to 26_000L,
        ),
        today = LocalDate.of(2027, 1, 15),
    )
    YunayuTheme(darkTheme = true) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                title = "1 月支出统计",
                heatmap = heatmap,
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
            isDarkTheme = true,
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ReportBudgetLineMonthInsidePreview() {
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                budgetLineMode = BudgetLineMode.INSIDE,
                budgetLineFractionFromBottom = 0.80f,
                budgetLegendText = "当前月预算 ¥8,800.00",
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ReportBudgetLineMonthPinnedTopPreview() {
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                budgetLineMode = BudgetLineMode.PINNED_TOP,
                budgetLineFractionFromBottom = null,
                budgetLegendText = "↑ 当前月预算 ¥18,000.00",
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ReportBudgetLineWeeklyPreview() {
    val weekPoints = listOf(
        SwissTrendPoint("W47", 0.58f),
        SwissTrendPoint("W48", 0.72f),
        SwissTrendPoint("W49", 0.44f),
        SwissTrendPoint("W50", 0.86f),
        SwissTrendPoint("W51", 0.61f),
        SwissTrendPoint("W52", 0.94f, isCurrent = true),
    )
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                title = "本周支出统计",
                deltaText = "较上周 +8%",
                trendTitle = "近 6 周支出趋势",
                trendAverageText = "均 ¥640.00",
                meanLineFractionFromBottom = 0.62f,
                trendPoints = weekPoints,
                budgetLineMode = BudgetLineMode.INSIDE,
                budgetLineFractionFromBottom = 0.78f,
                budgetLegendText = "当前周预算 ¥677.41",
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ReportBudgetLineAnnualPreview() {
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                title = "2026 年度支出统计",
                deltaText = "较上年 +8%",
                trendTitle = "全年各月支出趋势",
                trendPoints = sampleYearTrendPoints(selectedMonth = 10),
                budgetLineMode = BudgetLineMode.INSIDE,
                budgetLineFractionFromBottom = 0.75f,
                budgetLegendText = "当前月预算 ¥8,000.00",
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 372, heightDp = 760, showBackground = true)
@Composable
fun ReportBudgetLineUnsetPreview() {
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                budgetLineMode = BudgetLineMode.NONE,
                budgetLineFractionFromBottom = null,
                budgetLegendText = "",
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 820, fontScale = 1.35f, showBackground = true)
@Composable
fun ReportBudgetLineLargeFontWrapPreview() {
    YunayuTheme(darkTheme = false) {
        ReportSwissContent(
            state = sampleDenseReportState().copy(
                trendAverageText = "均 ¥12,840.50",
                budgetLineMode = BudgetLineMode.PINNED_TOP,
                budgetLineFractionFromBottom = null,
                budgetLegendText = "↑ 当前月预算 ¥25,000.00",
            ),
            onNavSelect = {},
            onViewDetailsClick = {},
        )
    }
}
