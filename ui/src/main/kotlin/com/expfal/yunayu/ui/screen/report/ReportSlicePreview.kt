package com.expfal.yunayu.ui.screen.report

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.expfal.yunayu.ui.theme.YunayuTheme

internal fun sampleDenseReportState(): ReportSwissUiState = ReportSwissUiState(
    weekCode = "W52",
    title = "12 月支出统计",
    totalExpenseText = "¥12,845.50",
    balanceBadgeText = "结余 +¥1,654.50",
    trendAverageText = "均 ¥9,820.00",
    meanLineFractionFromBottom = 0.72f,
    trendPoints = listOf(
        SwissTrendPoint("7月", 0.52f),
        SwissTrendPoint("8月", 0.68f),
        SwissTrendPoint("9月", 0.61f),
        SwissTrendPoint("10月", 0.76f),
        SwissTrendPoint("11月", 0.64f),
        SwissTrendPoint("12月", 0.94f, isCurrent = true),
    ),
    categoryCountText = "共 8 类",
    segments = listOf(
        SwissCategorySegment("餐饮", 35),
        SwissCategorySegment("设备", 32),
        SwissCategorySegment("学习", 20),
        SwissCategorySegment("其余 5 类", 13),
    ),
    topShareText = "占 62%",
    topExpenses = listOf(
        SwissTopExpenseRow("宿舍换新显示器与人体工学支架套装", "12.22 · 设备 · 银行卡", "-¥3,699.00"),
        SwissTopExpenseRow("期末多科专业教材及实验耗材采购", "12.16 · 学习 · 微信零钱", "-¥2,486.50"),
        SwissTopExpenseRow("跨年同学聚餐海底捞含饮品打车", "12.28 · 餐饮 · 支付宝", "-¥1,780.00"),
    ),
    footerSummaryText = "共 34 笔支出 · 8 个分类",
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
