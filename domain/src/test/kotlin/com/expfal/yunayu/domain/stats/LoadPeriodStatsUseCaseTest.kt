package com.expfal.yunayu.domain.stats

import com.expfal.yunayu.domain.model.AccountFilter
import com.expfal.yunayu.domain.model.CategoryExpense
import com.expfal.yunayu.domain.model.RecentTransaction
import com.expfal.yunayu.domain.model.Tag
import com.expfal.yunayu.domain.model.TagDeleteImpact
import com.expfal.yunayu.domain.model.Transaction
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.domain.model.WindowTotals
import com.expfal.yunayu.domain.report.model.ReportPeriodType
import com.expfal.yunayu.domain.repository.TagRepository
import com.expfal.yunayu.domain.repository.TransactionRepository
import com.expfal.yunayu.domain.util.TimeWindows
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class LoadPeriodStatsUseCaseTest {

    @Test
    fun `weekly stats computes totals trend categories and top 3 expenses`() = runTest {
        val today = LocalDate.of(2026, 12, 28) // Monday
        val currentWindow = TimeWindows.weekWindow(today)
        val prevWindow = TimeWindows.weekWindow(today.minusWeeks(1))

        val repo = FakeTxRepo(
            totalsByWindow = mapOf(
                (currentWindow.startInclusiveMs to currentWindow.endExclusiveMs) to WindowTotals(50_000L, 12_000L),
                (prevWindow.startInclusiveMs to prevWindow.endExclusiveMs) to WindowTotals(0L, 10_000L),
            ),
            categories = listOf(
                CategoryExpense(tagName = "外出就餐", cents = 7_200L, tagId = 1L),
                CategoryExpense(tagName = "学习资料", cents = 4_800L, tagId = 2L),
            ),
            transactions = listOf(
                tx(1L, 1_500L, TransactionType.EXPENSE, 100L),
                tx(2L, 5_000L, TransactionType.EXPENSE, 200L),
                tx(3L, 2_500L, TransactionType.EXPENSE, 300L),
                tx(4L, 3_000L, TransactionType.EXPENSE, 400L),
                tx(5L, 50_000L, TransactionType.INCOME, 500L),
            ),
        )
        val stats = LoadPeriodStatsUseCase(repo)(ReportPeriodType.WEEKLY, today, today)

        assertTrue(stats.isCurrentPeriod)
        assertEquals("本周", stats.label)
        assertEquals(50_000L, stats.incomeCents)
        assertEquals(12_000L, stats.expenseCents)
        assertEquals(38_000L, stats.netCents)
        assertEquals(12_000L, stats.dailyAvgExpenseCents) // Monday = 1 elapsed day
        assertEquals(20, stats.expenseDeltaPercent)
        assertEquals(6, stats.trend.size)
        assertTrue(stats.trend.last().isSelected)
        assertEquals(listOf(2L, 4L, 3L), stats.topExpenses.map { it.id })
        assertEquals(listOf(60, 40), stats.categories.map { it.percent })
    }

    @Test
    fun `past month uses full month days for daily average`() = runTest {
        val today = LocalDate.of(2026, 12, 28)
        val nov = LocalDate.of(2026, 11, 15)
        val novWindow = TimeWindows.monthWindow(nov)
        val repo = FakeTxRepo(
            totalsByWindow = mapOf(
                (novWindow.startInclusiveMs to novWindow.endExclusiveMs) to WindowTotals(0L, 30_000L),
            ),
            transactions = (1..7).map { i -> tx(i.toLong(), i * 1_000L, TransactionType.EXPENSE, i.toLong()) },
        )

        val stats = LoadPeriodStatsUseCase(repo)(ReportPeriodType.MONTHLY, nov, today)

        assertFalse(stats.isCurrentPeriod)
        assertEquals("11 月", stats.label)
        assertEquals(1_000L, stats.dailyAvgExpenseCents) // 30_000 / 30 days
        assertEquals(5, stats.topExpenses.size)
    }

    @Test
    fun `annual stats computes 12 months trend, top 10, root categories and income categories`() = runTest {
        val today = LocalDate.of(2026, 12, 28)
        val yearWindow = TimeWindows.yearWindow(2026)
        val repo = FakeTxRepo(
            totalsByWindow = mapOf(
                (yearWindow.startInclusiveMs to yearWindow.endExclusiveMs) to WindowTotals(20_000L, 10_000L),
            ),
            categories = listOf(
                CategoryExpense("外出就餐", 6_000L, 11L),
                CategoryExpense("交通出行", 2_000L, 12L),
                CategoryExpense("学习资料", 2_000L, 21L),
            ),
            incomeCategories = listOf(
                CategoryExpense("生活费", 15_000L, 31L),
                CategoryExpense("兼职经营", 5_000L, 32L),
            ),
            transactions = (1..12).map { i -> tx(i.toLong(), i * 1_000L, TransactionType.EXPENSE, i.toLong()) },
        )
        val tagRepo = FakeTagRepo(
            listOf(
                Tag(1L, "生活", null),
                Tag(11L, "外出就餐", 1L),
                Tag(12L, "交通出行", 1L),
                Tag(2L, "学习", null),
                Tag(21L, "学习资料", 2L),
            ),
        )

        val stats = LoadPeriodStatsUseCase(repo, tagRepo)(ReportPeriodType.ANNUAL, today, today)

        assertTrue(stats.isCurrentPeriod)
        assertEquals("今年", stats.label)
        assertEquals(12, stats.trend.size)
        assertTrue(stats.trend.last().isSelected)
        assertEquals(10, stats.topExpenses.size)
        assertEquals(listOf("生活", "学习"), stats.expenseRootCategories.map { it.rootName })
        assertEquals(listOf(80, 20), stats.expenseRootCategories.map { it.percent })
        assertEquals(setOf(11L, 12L), stats.expenseRootCategories.first().leafTagIds)
        assertEquals(listOf(75, 25), stats.incomeCategories.map { it.percent })
    }

    @Test
    fun `monthly stats aggregates daily expenses in cents excluding income and zero days`() = runTest {
        val zone = ZoneId.systemDefault()
        val jan = LocalDate.of(2027, 1, 15)
        val janWindow = TimeWindows.monthWindow(jan)
        val day3Morning = LocalDateTime.of(2027, 1, 3, 9, 30).atZone(zone).toInstant().toEpochMilli()
        val day3Evening = LocalDateTime.of(2027, 1, 3, 21, 15).atZone(zone).toInstant().toEpochMilli()
        val day15Expense = LocalDateTime.of(2027, 1, 15, 12, 0).atZone(zone).toInstant().toEpochMilli()
        val day15Income = LocalDateTime.of(2027, 1, 15, 18, 0).atZone(zone).toInstant().toEpochMilli()
        val day20IncomeOnly = LocalDateTime.of(2027, 1, 20, 10, 0).atZone(zone).toInstant().toEpochMilli()

        val repo = FakeTxRepo(
            totalsByWindow = mapOf(
                (janWindow.startInclusiveMs to janWindow.endExclusiveMs) to WindowTotals(100_000L, 12_345L),
            ),
            transactions = listOf(
                tx(1L, 2_000L, TransactionType.EXPENSE, day3Morning),
                tx(2L, 3_550L, TransactionType.EXPENSE, day3Evening),
                tx(3L, 6_795L, TransactionType.EXPENSE, day15Expense),
                tx(4L, 50_000L, TransactionType.INCOME, day15Income),
                tx(5L, 50_000L, TransactionType.INCOME, day20IncomeOnly),
            ),
        )

        val stats = LoadPeriodStatsUseCase(repo)(ReportPeriodType.MONTHLY, jan, LocalDate.of(2027, 1, 25))

        assertEquals(
            mapOf(
                3 to 5_550L,
                15 to 6_795L,
            ),
            stats.dailyExpenseCents,
        )
        assertFalse(stats.dailyExpenseCents.containsKey(1))
        assertFalse(stats.dailyExpenseCents.containsKey(20))
    }

    @Test
    fun `monthly daily expense aggregation splits 23_59 and next day 00_00 in system zone`() = runTest {
        val zone = ZoneId.systemDefault()
        val jan = LocalDate.of(2027, 1, 1)
        val janWindow = TimeWindows.monthWindow(jan)
        val beforeMidnight = LocalDateTime.of(2027, 1, 10, 23, 59, 59).atZone(zone).toInstant().toEpochMilli()
        val atMidnight = LocalDateTime.of(2027, 1, 11, 0, 0, 0).atZone(zone).toInstant().toEpochMilli()

        val repo = FakeTxRepo(
            totalsByWindow = mapOf(
                (janWindow.startInclusiveMs to janWindow.endExclusiveMs) to WindowTotals(0L, 3_000L),
            ),
            transactions = listOf(
                tx(1L, 1_200L, TransactionType.EXPENSE, beforeMidnight),
                tx(2L, 1_800L, TransactionType.EXPENSE, atMidnight),
            ),
        )

        val stats = LoadPeriodStatsUseCase(repo)(ReportPeriodType.MONTHLY, jan, LocalDate.of(2027, 1, 20))

        assertEquals(
            mapOf(
                10 to 1_200L,
                11 to 1_800L,
            ),
            stats.dailyExpenseCents,
        )
    }

    @Test
    fun `weekly and annual stats leave dailyExpenseCents empty`() = runTest {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.of(2027, 1, 15)
        val txAt = LocalDateTime.of(2027, 1, 15, 14, 0).atZone(zone).toInstant().toEpochMilli()
        val repo = FakeTxRepo(
            transactions = listOf(tx(1L, 4_500L, TransactionType.EXPENSE, txAt)),
        )

        val weeklyStats = LoadPeriodStatsUseCase(repo)(ReportPeriodType.WEEKLY, today, today)
        val annualStats = LoadPeriodStatsUseCase(repo)(ReportPeriodType.ANNUAL, today, today)

        assertTrue(weeklyStats.dailyExpenseCents.isEmpty())
        assertTrue(annualStats.dailyExpenseCents.isEmpty())
    }

    private fun tx(id: Long, cents: Long, type: TransactionType, at: Long) = RecentTransaction(
        id = id,
        amountCents = cents,
        type = type,
        tagName = "分类$id",
        accountName = "微信",
        note = "备注$id",
        occurredAt = at,
    )

    private class FakeTxRepo(
        private val totalsByWindow: Map<Pair<Long, Long>, WindowTotals> = emptyMap(),
        private val categories: List<CategoryExpense> = emptyList(),
        private val incomeCategories: List<CategoryExpense> = emptyList(),
        private val transactions: List<RecentTransaction> = emptyList(),
    ) : TransactionRepository {
        override suspend fun add(transaction: Transaction): Long = 0L
        override suspend fun delete(transactionId: Long) = Unit
        override fun observeExpenseSumBetween(startInclusiveMs: Long, endExclusiveMs: Long): Flow<Long> = flowOf(0L)
        override fun observeIncomeSumExcludingTagBetween(
            startInclusiveMs: Long,
            endExclusiveMs: Long,
            excludedTagName: String,
        ): Flow<Long> = flowOf(0L)
        override fun observeRecent(limit: Int): Flow<List<RecentTransaction>> = flowOf(emptyList())
        override fun observeHeldCents(): Flow<Long> = flowOf(0L)
        override suspend fun getWindowTotals(startInclusiveMs: Long, endExclusiveMs: Long): WindowTotals =
            totalsByWindow[startInclusiveMs to endExclusiveMs] ?: WindowTotals(0L, 0L)
        override suspend fun getExpenseByCategory(startInclusiveMs: Long, endExclusiveMs: Long): List<CategoryExpense> =
            categories
        override suspend fun getIncomeByCategory(startInclusiveMs: Long, endExclusiveMs: Long): List<CategoryExpense> =
            incomeCategories
        override fun observeFiltered(
            startInclusiveMs: Long?,
            endExclusiveMs: Long?,
            tagIds: List<Long>,
            noteKeyword: String?,
            accountFilter: AccountFilter,
            limit: Int,
            type: TransactionType?,
            uncategorizedOnly: Boolean,
        ): Flow<List<RecentTransaction>> = flowOf(emptyList())
        override fun observeUncategorizedCount(): Flow<Int> = flowOf(0)
        override suspend fun getUncategorized(): List<RecentTransaction> = emptyList()
        override suspend fun assignTags(assignments: Map<Long, List<Long>>) = Unit
        override suspend fun getOccurredAtsByTagIds(tagIds: List<Long>): List<Long> = emptyList()
        override suspend fun getById(id: Long): Transaction? = null
        override suspend fun updateTransaction(transaction: Transaction) = Unit
        override suspend fun countUncategorizedBetween(startInclusiveMs: Long, endExclusiveMs: Long): Int = 0
        override suspend fun getMaxExpenseCentsBetween(startInclusiveMs: Long, endExclusiveMs: Long): Long? = null
        override suspend fun getBetween(startInclusiveMs: Long, endExclusiveMs: Long): List<RecentTransaction> =
            transactions
    }

    private class FakeTagRepo(private val tags: List<Tag>) : TagRepository {
        override fun observeChildren(parentId: Long?): Flow<List<Tag>> = flowOf(emptyList())
        override fun observeAll(): Flow<List<Tag>> = flowOf(tags)
        override suspend fun getChildren(parentId: Long?): List<Tag> = tags.filter { it.parentId == parentId }
        override suspend fun getAll(): List<Tag> = tags
        override suspend fun getRecentUsedTags(sinceEpochMillis: Long, type: TransactionType, limit: Int): List<Tag> = emptyList()
        override suspend fun updateSortOrder(tags: List<Tag>) = Unit
        override suspend fun addSubTag(parentId: Long, name: String, icon: String?): Long = 0L
        override suspend fun addRootTag(name: String, icon: String?): Long = 0L
        override suspend fun renameTag(tagId: Long, newName: String) = Unit
        override suspend fun getDeleteImpact(tagId: Long): TagDeleteImpact = TagDeleteImpact(0, 0, emptyList())
        override suspend fun deleteTag(tagId: Long) = Unit
    }
}
