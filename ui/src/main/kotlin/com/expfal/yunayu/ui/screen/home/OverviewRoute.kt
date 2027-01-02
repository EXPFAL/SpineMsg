package com.expfal.yunayu.ui.screen.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expfal.yunayu.domain.model.RecentTransaction
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.ui.component.SwissNavDestination
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetUiState
import com.expfal.yunayu.ui.screen.budget.MonthlyBudgetViewModel
import com.expfal.yunayu.ui.screen.stream.StreamDrillRequest
import com.expfal.yunayu.ui.util.buildOverviewPacing
import com.expfal.yunayu.ui.util.formatCents
import com.expfal.yunayu.ui.util.localDateOf
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import kotlin.math.abs
import kotlin.math.roundToInt

/** 返回本地 ISO 周编号，如 `W52`。 */
internal fun currentIsoWeekCode(today: LocalDate = LocalDate.now()): String {
    val week = today.get(WeekFields.ISO.weekOfWeekBasedYear())
    return "W${week.toString().padStart(2, '0')}"
}

/** 星期中文单字标签（周一至周日）。 */
private val WEEKDAY_CN = listOf("一", "二", "三", "四", "五", "六", "日")

private data class WeightSource(
    val title: String,
    val cents: Long,
    val transactionId: Long?,
    val isRemainder: Boolean,
    val remainderCount: Int,
)

private fun txDisplayTitle(tx: RecentTransaction): String =
    tx.note?.takeIf { it.isNotBlank() } ?: tx.tagName ?: "未分类"

/** 最大余数法分配整数百分比，确保展示百分比之和恒为 100。 */
internal fun largestRemainderPercents(parts: List<Long>, denom: Long): List<Int> {
    if (parts.isEmpty()) return emptyList()
    if (denom <= 0L) return List(parts.size) { 0 }
    val floors = parts.map { ((it * 100L) / denom).toInt() }
    val remainders = parts.map { (it * 100L) % denom }
    var left = 100 - floors.sum()
    val order = parts.indices.sortedWith(
        compareByDescending<Int> { remainders[it] }
            .thenByDescending { parts[it] }
            .thenBy { it },
    )
    val result = floors.toMutableList()
    var k = 0
    while (left > 0 && k < order.size) {
        result[order[k]] += 1
        left -= 1
        k += 1
    }
    return result
}

/** 纯映射函数：将真实 [HomeUiState] 与 [MonthlyBudgetUiState] 转换为 [OverviewUiState]。 */
internal fun mapToOverviewUiState(
    homeState: HomeUiState,
    budgetState: MonthlyBudgetUiState,
    fundsExpanded: Boolean,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): OverviewUiState {
    val weekStart = today.with(DayOfWeek.MONDAY)
    val weekEnd = weekStart.plusDays(6)
    val todayDayIdx = today.dayOfWeek.value - 1

    val weekTx = homeState.recent.filter { tx ->
        val d = localDateOf(tx.occurredAt, zoneId)
        !d.isBefore(weekStart) && !d.isAfter(weekEnd)
    }
    val weekExpenses = weekTx.filter { it.type == TransactionType.EXPENSE }
    val weekIncomes = weekTx.filter { it.type == TransactionType.INCOME }
    val weekExpenseCents = weekExpenses.sumOf { it.amountCents }
    val weekIncomeCents = weekIncomes.sumOf { it.amountCents }
    val weekNetCents = weekIncomeCents - weekExpenseCents

    // 预算与超支判定（诚实反映 MonthlyBudgetSnapshot）
    val snapshot = budgetState.snapshot
    val budgetConfigured = budgetState.budgetCents > 0L && snapshot != null
    val rawQuota = snapshot?.weeklyQuotaCents ?: 0L
    val spentThisWeek = snapshot?.spentThisWeekCents ?: weekExpenseCents
    val isOverBudget = budgetConfigured && rawQuota > 0L && spentThisWeek > rawQuota && snapshot.weeklyRemainingCents == 0L
    val heroCents = when {
        !budgetConfigured -> 0L
        isOverBudget -> spentThisWeek - rawQuota
        else -> snapshot.weeklyRemainingCents
    }
    val (heroInt, heroDec) = formatCents(abs(heroCents)).split(".").let { parts ->
        parts.first() to ".${parts.getOrElse(1) { "00" }}"
    }
    val overPercent = if (isOverBudget && rawQuota > 0L) {
        (((spentThisWeek - rawQuota).toDouble() / rawQuota) * 100.0).roundToInt().coerceAtLeast(1)
    } else {
        0
    }
    val monthOrOverBadge = when {
        !budgetConfigured -> ""
        isOverBudget -> "超出 $overPercent%"
        else -> "月剩 ¥${formatCents(snapshot.remainingCents)}"
    }
    val weekDaysLeft = (ChronoUnit.DAYS.between(today, weekEnd).toInt() + 1).coerceAtLeast(1)

    // 7 天日节奏柱图（基于本周实际支出）
    val weekStartMs = weekStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
    val weekEndMs = weekStart.plusDays(7).atStartOfDay(zoneId).toInstant().toEpochMilli()
    val dailyTotals = LongArray(7)
    val dailyCounts = IntArray(7)
    weekExpenses.forEach { tx ->
        val idx = (localDateOf(tx.occurredAt, zoneId).dayOfWeek.value - 1).coerceIn(0, 6)
        dailyTotals[idx] += tx.amountCents
        dailyCounts[idx] += 1
    }
    val maxDayCents = dailyTotals.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val dailyBars = (0 until 7).map { idx ->
        val dayDate = weekStart.plusDays(idx.toLong())
        val dayCents = dailyTotals[idx]
        val isToday = idx == todayDayIdx
        val height = if (dayCents > 0L) {
            (dayCents.toFloat() / maxDayCents).coerceIn(0.14f, 0.96f)
        } else {
            0.04f
        }
        val mm = dayDate.monthValue.toString().padStart(2, '0')
        val dd = dayDate.dayOfMonth.toString().padStart(2, '0')
        DailyRhythmBar(
            heightFraction = height,
            isActive = dayCents > 0L && !isToday,
            isToday = isToday,
            isOverBudget = isToday && isOverBudget,
            dayLabel = if (isToday) "今日" else "周${WEEKDAY_CN[idx]}",
            dateLabel = "$mm.$dd",
            amountText = if (dayCents > 0L) "¥${formatCents(dayCents)}" else "—",
            expenseCount = dailyCounts[idx],
            startMs = dayDate.atStartOfDay(zoneId).toInstant().toEpochMilli(),
            endMs = dayDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli(),
        )
    }

    // 本周支出权重（1～5 笔逐笔展示，>= 6 笔为前 4 笔 + 其余 N 笔）
    val sortedExpenses = weekExpenses.sortedByDescending { it.amountCents }
    val denom = weekExpenseCents.coerceAtLeast(1L)
    val sources: List<WeightSource> = if (sortedExpenses.size <= 5) {
        sortedExpenses.map { tx ->
            WeightSource(
                title = txDisplayTitle(tx),
                cents = tx.amountCents,
                transactionId = tx.id,
                isRemainder = false,
                remainderCount = 0,
            )
        }
    } else {
        val top = sortedExpenses.take(4).map { tx ->
            WeightSource(
                title = txDisplayTitle(tx),
                cents = tx.amountCents,
                transactionId = tx.id,
                isRemainder = false,
                remainderCount = 0,
            )
        }
        val rest = sortedExpenses.drop(4)
        val restCents = rest.sumOf { it.amountCents }
        top + WeightSource(
            title = "其余 ${rest.size} 笔",
            cents = restCents,
            transactionId = null,
            isRemainder = true,
            remainderCount = rest.size,
        )
    }
    val percents = largestRemainderPercents(sources.map { it.cents }, weekExpenseCents)
    val blocks = sources.mapIndexed { i, s ->
        ExpenseWeightBlock(
            title = s.title,
            percentText = "${percents[i]}%",
            amountText = "-¥${formatCents(s.cents)}",
            barFraction = (s.cents.toFloat() / denom).coerceIn(0.05f, 1f),
            weightRatio = percents[i].coerceAtLeast(12).toFloat(),
            transactionId = s.transactionId,
            shareFraction = (s.cents.toFloat() / denom).coerceIn(0f, 1f),
            isRemainder = s.isRemainder,
            remainderCount = s.remainderCount,
        )
    }

    val heldSign = if (homeState.heldCents < 0L) "-¥" else "¥"
    val heldTotalText = "$heldSign${formatCents(abs(homeState.heldCents))}"
    val heldAccounts = homeState.heldByAccount
        .filter { it.accountId != null || it.balanceCents != 0L }
        .map { acc ->
            val sign = if (acc.balanceCents < 0L) "-¥" else "¥"
            HeldAccountLine(
                name = acc.accountName ?: "未指定",
                amountText = "$sign${formatCents(abs(acc.balanceCents))}",
            )
        }

    val netPrefix = if (weekNetCents >= 0L) "净 +¥" else "净 -¥"
    return OverviewUiState(
        weekCode = currentIsoWeekCode(today),
        isOverBudget = isOverBudget,
        heroLabel = if (isOverBudget) "▲ 本周已超" else "本周还可花",
        heroSign = if (isOverBudget) "-¥" else "¥",
        heroInt = heroInt,
        heroDecimal = heroDec,
        monthRemainingOrOverBadge = monthOrOverBadge,
        remainingDaysText = "剩 $weekDaysLeft 天",
        dailyBars = dailyBars,
        weeklyExpenseSummary = "¥${formatCents(weekExpenseCents)} · ${weekExpenses.size} 笔",
        weightBlocks = blocks,
        weeklyIncomeLabel = "本周收入 · ${weekIncomes.size} 笔",
        weeklyIncomeAmount = "+¥${formatCents(weekIncomeCents)}",
        footerLeftText = "本周共计 ${weekTx.size} 笔收支",
        footerRightNetText = "$netPrefix${formatCents(abs(weekNetCents))}",
        heldTotalText = heldTotalText,
        heldAccounts = heldAccounts,
        fundsExpanded = fundsExpanded,
        budgetConfigured = budgetConfigured,
        showBackupReminder = homeState.showBackupReminder,
        todayDayLabel = WEEKDAY_CN[todayDayIdx],
        weekStartMs = weekStartMs,
        weekEndMs = weekEndMs,
        pacing = buildOverviewPacing(
            snapshot = snapshot,
            budgetConfigured = budgetConfigured,
            isOverBudget = isOverBudget,
            today = today,
        ),
    )
}

internal sealed interface OverviewBlockClickAction {
    data class DrillToStream(val request: StreamDrillRequest) : OverviewBlockClickAction
    data class EditTransaction(val transactionId: Long) : OverviewBlockClickAction
    object OpenStream : OverviewBlockClickAction
}

internal fun resolveOverviewBlockClick(
    block: ExpenseWeightBlock,
    weekStartMs: Long,
    weekEndMs: Long,
): OverviewBlockClickAction {
    val txId = block.transactionId
    return when {
        block.isRemainder -> {
            if (weekEndMs > weekStartMs) {
                OverviewBlockClickAction.DrillToStream(
                    StreamDrillRequest(
                        startMs = weekStartMs,
                        endMs = weekEndMs,
                        typeFilter = TransactionType.EXPENSE,
                    ),
                )
            } else {
                OverviewBlockClickAction.OpenStream
            }
        }
        txId != null -> OverviewBlockClickAction.EditTransaction(txId)
        else -> OverviewBlockClickAction.OpenStream
    }
}

/** 真实 ViewModel 绑定的「览」路由。 */
@Composable
internal fun OverviewRoute(
    homeViewModel: HomeViewModel,
    budgetViewModel: MonthlyBudgetViewModel,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavSelect: (SwissNavDestination) -> Unit,
    onSetupBudget: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onOpenBackup: () -> Unit,
    onDrillToStream: (StreamDrillRequest) -> Unit,
    onOpenWeeklyReport: () -> Unit,
    embeddedInSpine: Boolean = false,
) {
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val budgetState by budgetViewModel.uiState.collectAsStateWithLifecycle()
    var fundsExpanded by rememberSaveable { mutableStateOf(false) }

    val uiState = remember(homeState, budgetState, fundsExpanded) {
        mapToOverviewUiState(homeState, budgetState, fundsExpanded)
    }

    OverviewContent(
        state = uiState,
        onNavSelect = onNavSelect,
        onBlockClick = { block ->
            when (val action = resolveOverviewBlockClick(block, uiState.weekStartMs, uiState.weekEndMs)) {
                is OverviewBlockClickAction.DrillToStream -> onDrillToStream(action.request)
                is OverviewBlockClickAction.EditTransaction -> onEditTransaction(action.transactionId)
                OverviewBlockClickAction.OpenStream -> onNavSelect(SwissNavDestination.STREAM)
            }
        },
        onToggleFunds = { fundsExpanded = !fundsExpanded },
        onHeroClick = onSetupBudget,
        onDailyBarClick = { bar ->
            if (bar.endMs > bar.startMs) {
                onDrillToStream(
                    StreamDrillRequest(
                        startMs = bar.startMs,
                        endMs = bar.endMs,
                        typeFilter = TransactionType.EXPENSE,
                    ),
                )
            }
        },
        onOpenWeeklyReport = onOpenWeeklyReport,
        onIncomeClick = {
            if (uiState.weekEndMs > uiState.weekStartMs) {
                onDrillToStream(
                    StreamDrillRequest(
                        startMs = uiState.weekStartMs,
                        endMs = uiState.weekEndMs,
                        typeFilter = TransactionType.INCOME,
                    ),
                )
            } else {
                onNavSelect(SwissNavDestination.STREAM)
            }
        },
        onFooterSummaryClick = {
            if (uiState.weekEndMs > uiState.weekStartMs) {
                onDrillToStream(
                    StreamDrillRequest(
                        startMs = uiState.weekStartMs,
                        endMs = uiState.weekEndMs,
                        typeFilter = null,
                    ),
                )
            } else {
                onNavSelect(SwissNavDestination.STREAM)
            }
        },
        onOpenBackup = onOpenBackup,
        onDismissBackup = homeViewModel::dismissBackupReminder,
        isDarkTheme = isDarkTheme,
        onToggleTheme = onToggleTheme,
        embeddedInSpine = embeddedInSpine,
    )
}
