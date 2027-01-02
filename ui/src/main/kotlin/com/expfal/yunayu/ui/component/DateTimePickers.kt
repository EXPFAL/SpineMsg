package com.expfal.yunayu.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.expfal.yunayu.ui.theme.YunayuTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

private val WHEEL_ITEM_HEIGHT = 36.dp
private val WEEKDAY_LABELS = listOf("一", "二", "三", "四", "五", "六", "日")

private val LocalDateSaver = Saver<LocalDate, Long>(
    save = { it.toEpochDay() },
    restore = { LocalDate.ofEpochDay(it) },
)

private val NullableLocalDateSaver = Saver<LocalDate?, Long>(
    save = { it?.toEpochDay() ?: Long.MIN_VALUE },
    restore = { if (it == Long.MIN_VALUE) null else LocalDate.ofEpochDay(it) },
)

private val YearMonthSaver = Saver<YearMonth, Int>(
    save = { it.year * 12 + (it.monthValue - 1) },
    restore = { YearMonth.of(it / 12, (it % 12) + 1) },
)

@Composable
private fun SwissPickerDialog(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp.dp - 48.dp).coerceAtLeast(240.dp)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = maxDialogHeight),
            shape = tokens.shapes.sharp,
            color = tokens.colors.paperPure,
            border = BorderStroke(tokens.dimens.borderFocus, tokens.colors.inkPrimary),
            shadowElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickerHeaderRow(
    title: String,
    badge: @Composable () -> Unit,
    rightContent: @Composable () -> Unit = {},
) {
    val tokens = YunayuTheme.tokens
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
                Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                    badge()
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                rightContent()
            }
        },
    ) { measurables, constraints ->
        val minGapPx = 8.dp.roundToPx()
        val verticalGapPx = 6.dp.roundToPx()
        val relaxedConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val rightPlaceable = measurables[1].measure(relaxedConstraints)
        val leftPlaceable = measurables[0].measure(relaxedConstraints)

        val fitsOnOneLine = leftPlaceable.width + minGapPx + rightPlaceable.width <= constraints.maxWidth
        val layoutWidth = constraints.maxWidth
        if (fitsOnOneLine) {
            val layoutHeight = maxOf(leftPlaceable.height, rightPlaceable.height)
            layout(layoutWidth, layoutHeight) {
                leftPlaceable.placeRelative(0, (layoutHeight - leftPlaceable.height) / 2)
                rightPlaceable.placeRelative(
                    layoutWidth - rightPlaceable.width,
                    (layoutHeight - rightPlaceable.height) / 2,
                )
            }
        } else {
            val layoutHeight = leftPlaceable.height + verticalGapPx + rightPlaceable.height
            layout(layoutWidth, layoutHeight) {
                leftPlaceable.placeRelative(0, 0)
                rightPlaceable.placeRelative(
                    (layoutWidth - rightPlaceable.width).coerceAtLeast(0),
                    leftPlaceable.height + verticalGapPx,
                )
            }
        }
    }
}

/**
 * 日期 + 时间选择弹窗：瑞士白黑锐角弹窗内集成月历 + 滚轮选时 + 昨天/此刻快捷按钮。
 */
@Composable
fun DateTimePickerFlow(
    initialMillis: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val zone = ZoneId.systemDefault()
    val initialZoned = remember(initialMillis) { Instant.ofEpochMilli(initialMillis).atZone(zone) }
    var selectedDate by rememberSaveable(initialMillis, stateSaver = LocalDateSaver) {
        mutableStateOf(initialZoned.toLocalDate())
    }
    var displayedMonth by rememberSaveable(initialMillis, stateSaver = YearMonthSaver) {
        mutableStateOf(YearMonth.from(initialZoned.toLocalDate()))
    }
    var selectedHour by rememberSaveable(initialMillis) { mutableIntStateOf(initialZoned.hour) }
    var selectedMinute by rememberSaveable(initialMillis) { mutableIntStateOf(initialZoned.minute) }
    var wheelSyncToken by remember { mutableIntStateOf(0) }

    SwissPickerDialog(onDismiss = onDismiss) {
        PickerHeaderRow(
            title = "选择时间",
            badge = {
                Surface(
                    shape = tokens.shapes.sharp,
                    color = tokens.colors.inkPrimary,
                ) {
                    Text(
                        text = "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日 " +
                            "${"%02d".format(selectedHour)}:${"%02d".format(selectedMinute)}",
                        style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                        color = tokens.colors.inkOnDark,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            },
            rightContent = {
                QuickDatePill(label = "昨天") {
                    val yesterday = LocalDate.now().minusDays(1)
                    selectedDate = yesterday
                    displayedMonth = YearMonth.from(yesterday)
                }
                QuickDatePill(label = "此刻") {
                    val now = LocalDateTime.now()
                    selectedDate = now.toLocalDate()
                    displayedMonth = YearMonth.from(now.toLocalDate())
                    selectedHour = now.hour
                    selectedMinute = now.minute
                    wheelSyncToken++
                }
            },
        )

        YunayuCalendarCard(
            displayedMonth = displayedMonth,
            selectedDate = selectedDate,
            rangeStart = null,
            rangeEnd = null,
            onPrevMonth = { displayedMonth = displayedMonth.minusMonths(1) },
            onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
            onSelectDate = { selectedDate = it },
        )

        TimeWheelCard(
            hour = selectedHour,
            minute = selectedMinute,
            syncToken = wheelSyncToken,
            onHourChange = { selectedHour = it },
            onMinuteChange = { selectedMinute = it },
        )

        SheetActionRow(
            secondaryLabel = "取消",
            onSecondary = onDismiss,
            primaryLabel = "确定",
            primaryEnabled = true,
            onPrimary = {
                val localTime = LocalTime.of(selectedHour, selectedMinute)
                val millis = selectedDate.atTime(localTime).atZone(zone).toInstant().toEpochMilli()
                onConfirm(millis)
            },
        )
    }
}

/**
 * 单日期选择弹窗：复用 [YunayuCalendarCard]，用于订阅起始日 / 已记至等纯日期表单字段。
 */
@Composable
internal fun YunayuDateSheet(
    title: String,
    initialDate: LocalDate,
    allowClear: Boolean = false,
    onConfirm: (LocalDate) -> Unit,
    onClear: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    var displayedMonth by rememberSaveable(initialDate, stateSaver = YearMonthSaver) {
        mutableStateOf(YearMonth.from(initialDate))
    }
    var selectedDate by rememberSaveable(initialDate, stateSaver = LocalDateSaver) {
        mutableStateOf(initialDate)
    }

    SwissPickerDialog(onDismiss = onDismiss) {
        PickerHeaderRow(
            title = title,
            badge = {
                Surface(
                    shape = tokens.shapes.sharp,
                    color = tokens.colors.inkPrimary,
                ) {
                    Text(
                        text = "${selectedDate.year}-${"%02d".format(selectedDate.monthValue)}-" +
                            "%02d".format(selectedDate.dayOfMonth),
                        style = tokens.typography.metaMono.copy(fontWeight = FontWeight.Bold),
                        color = tokens.colors.inkOnDark,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            },
            rightContent = {
                QuickDatePill(label = "今天") {
                    val today = LocalDate.now()
                    selectedDate = today
                    displayedMonth = YearMonth.from(today)
                }
            },
        )

        YunayuCalendarCard(
            displayedMonth = displayedMonth,
            selectedDate = selectedDate,
            rangeStart = null,
            rangeEnd = null,
            onPrevMonth = { displayedMonth = displayedMonth.minusMonths(1) },
            onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
            onSelectDate = { selectedDate = it },
        )

        SheetActionRow(
            secondaryLabel = if (allowClear && onClear != null) "清除" else "取消",
            onSecondary = {
                if (allowClear && onClear != null) onClear() else onDismiss()
            },
            primaryLabel = "确定",
            primaryEnabled = true,
            onPrimary = { onConfirm(selectedDate) },
        )
    }
}

/**
 * 日期范围选择弹窗：复用 [YunayuCalendarCard]，点选起止日并以中性灰底高亮区间。
 */
@Composable
internal fun YunayuDateRangeSheet(
    onConfirm: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    var displayedMonth by rememberSaveable(stateSaver = YearMonthSaver) {
        mutableStateOf(YearMonth.now())
    }
    var rangeStart by rememberSaveable(stateSaver = NullableLocalDateSaver) {
        mutableStateOf(null)
    }
    var rangeEnd by rememberSaveable(stateSaver = NullableLocalDateSaver) {
        mutableStateOf(null)
    }

    SwissPickerDialog(onDismiss = onDismiss) {
        val preview = when {
            rangeStart != null && rangeEnd != null ->
                "${rangeStart!!.monthValue}/${rangeStart!!.dayOfMonth} - " +
                    "${rangeEnd!!.monthValue}/${rangeEnd!!.dayOfMonth}"
            rangeStart != null ->
                "${rangeStart!!.monthValue}/${rangeStart!!.dayOfMonth} 起"
            else -> "轻点选择起止日"
        }
        PickerHeaderRow(
            title = "选择日期范围",
            badge = {},
            rightContent = {
                Surface(
                    shape = tokens.shapes.sharp,
                    color = if (rangeStart != null) tokens.colors.inkPrimary else tokens.colors.surfaceMuted,
                ) {
                    Text(
                        text = preview,
                        style = tokens.typography.metaMono.copy(
                            fontWeight = if (rangeStart != null) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (rangeStart != null) tokens.colors.inkOnDark else tokens.colors.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            },
        )

        YunayuCalendarCard(
            displayedMonth = displayedMonth,
            selectedDate = null,
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            onPrevMonth = { displayedMonth = displayedMonth.minusMonths(1) },
            onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
            onSelectDate = { date ->
                val start = rangeStart
                val end = rangeEnd
                when {
                    start == null || end != null -> {
                        rangeStart = date
                        rangeEnd = null
                    }
                    date.isBefore(start) -> {
                        rangeStart = date
                        rangeEnd = start
                    }
                    else -> rangeEnd = date
                }
            },
        )

        SheetActionRow(
            secondaryLabel = "取消",
            onSecondary = onDismiss,
            primaryLabel = "确定",
            primaryEnabled = rangeStart != null,
            onPrimary = {
                val start = rangeStart ?: return@SheetActionRow
                val end = rangeEnd ?: start
                onConfirm(start, end)
            },
        )
    }
}

@Composable
internal fun YunayuCalendarCard(
    displayedMonth: YearMonth,
    selectedDate: LocalDate?,
    rangeStart: LocalDate?,
    rangeEnd: LocalDate?,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val today = remember { LocalDate.now() }
    val firstDayOffset = remember(displayedMonth) {
        displayedMonth.atDay(1).dayOfWeek.value - 1
    }
    val daysInMonth = remember(displayedMonth) { displayedMonth.lengthOfMonth() }
    val totalCells = firstDayOffset + daysInMonth
    val weekCount = (totalCells + 6) / 7

    Surface(
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "上个月",
                        tint = tokens.colors.inkPrimary,
                    )
                }
                Text(
                    text = "${displayedMonth.year}年 ${displayedMonth.monthValue}月",
                    style = tokens.typography.bodyStrong.copy(fontFeatureSettings = "tnum"),
                    color = tokens.colors.inkPrimary,
                )
                IconButton(onClick = onNextMonth, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "下个月",
                        tint = tokens.colors.inkPrimary,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = tokens.colors.dividerSoft)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                WEEKDAY_LABELS.forEach { label ->
                    Text(
                        text = label,
                        style = tokens.typography.metaMono,
                        color = tokens.colors.inkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            for (week in 0 until weekCount) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                ) {
                    for (dayOfWeek in 0 until 7) {
                        val cellIndex = week * 7 + dayOfWeek
                        val day = cellIndex - firstDayOffset + 1
                        if (day in 1..daysInMonth) {
                            val date = displayedMonth.atDay(day)
                            val isSelected = selectedDate == date || rangeStart == date || rangeEnd == date
                            val isInRange = rangeStart != null && rangeEnd != null &&
                                !date.isBefore(rangeStart) && !date.isAfter(rangeEnd) && !isSelected
                            val isToday = date == today
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .background(
                                        if (isInRange) tokens.colors.surfaceMuted else Color.Transparent,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(tokens.shapes.sharp)
                                        .background(
                                            when {
                                                isSelected -> tokens.colors.inkPrimary
                                                isToday && !isInRange -> tokens.colors.surfaceMuted
                                                else -> Color.Transparent
                                            },
                                        )
                                        .then(
                                            if (isToday && !isSelected && !isInRange) {
                                                Modifier.border(
                                                    width = tokens.dimens.borderStructural,
                                                    color = tokens.colors.inkPrimary,
                                                    shape = tokens.shapes.sharp,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { onSelectDate(date) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = day.toString(),
                                        style = tokens.typography.metaMono.copy(
                                            fontWeight = when {
                                                isSelected || isToday -> FontWeight.Bold
                                                else -> FontWeight.Medium
                                            },
                                        ),
                                        color = when {
                                            isSelected -> tokens.colors.inkOnDark
                                            else -> tokens.colors.inkPrimary
                                        },
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(36.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeWheelCard(
    hour: Int,
    minute: Int,
    syncToken: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "具体时间",
                    style = tokens.typography.metaStrong,
                    color = tokens.colors.inkSecondary,
                )
                Text(
                    text = "24 小时制",
                    style = tokens.typography.metaMono,
                    color = tokens.colors.inkMuted,
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WHEEL_ITEM_HEIGHT * 3),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WHEEL_ITEM_HEIGHT)
                        .background(tokens.colors.surfaceMuted),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    HorizontalDivider(thickness = tokens.dimens.borderStructural, color = tokens.colors.inkPrimary)
                    HorizontalDivider(thickness = tokens.dimens.borderStructural, color = tokens.colors.inkPrimary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    NumberWheel(
                        count = 24,
                        selectedValue = hour,
                        syncToken = syncToken,
                        onValueChange = onHourChange,
                        modifier = Modifier.width(88.dp),
                    )
                    Text(
                        text = ":",
                        style = tokens.typography.tileAmount,
                        color = tokens.colors.inkPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    NumberWheel(
                        count = 60,
                        selectedValue = minute,
                        syncToken = syncToken,
                        onValueChange = onMinuteChange,
                        modifier = Modifier.width(88.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NumberWheel(
    count: Int,
    selectedValue: Int,
    syncToken: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = YunayuTheme.tokens
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedValue.coerceIn(0, count - 1))
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val scope = rememberCoroutineScope()
    val centerIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo
                .minByOrNull { info -> kotlin.math.abs((info.offset + info.size / 2) - viewportCenter) }
                ?.index
                ?: listState.firstVisibleItemIndex
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { centerIndex }
            .distinctUntilChanged()
            .collect { index -> onValueChange(index.coerceIn(0, count - 1)) }
    }

    LaunchedEffect(syncToken) {
        if (syncToken > 0) {
            listState.animateScrollToItem(selectedValue.coerceIn(0, count - 1))
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = WHEEL_ITEM_HEIGHT),
        modifier = modifier.height(WHEEL_ITEM_HEIGHT * 3),
    ) {
        items(count) { value ->
            val isCenter = value == centerIndex
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WHEEL_ITEM_HEIGHT)
                    .clickable {
                        scope.launch { listState.animateScrollToItem(value) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "%02d".format(value),
                    style = if (isCenter) {
                        tokens.typography.tileAmount
                    } else {
                        tokens.typography.metaMono
                    },
                    color = if (isCenter) tokens.colors.inkPrimary else tokens.colors.inkMuted,
                )
            }
        }
    }
}

@Composable
private fun QuickDatePill(label: String, onClick: () -> Unit) {
    val tokens = YunayuTheme.tokens
    Surface(
        onClick = onClick,
        shape = tokens.shapes.sharp,
        color = tokens.colors.paperPure,
        border = BorderStroke(tokens.dimens.borderCard, tokens.colors.cardBorder),
    ) {
        Text(
            text = label,
            style = tokens.typography.metaStrong,
            color = tokens.colors.inkPrimary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun SheetActionRow(
    secondaryLabel: String,
    onSecondary: () -> Unit,
    primaryLabel: String,
    primaryEnabled: Boolean,
    onPrimary: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            onClick = onSecondary,
            shape = tokens.shapes.sharp,
            color = tokens.colors.paperPure,
            border = BorderStroke(tokens.dimens.borderStructural, tokens.colors.inkPrimary),
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = secondaryLabel,
                    style = tokens.typography.bodyStrong,
                    color = tokens.colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Surface(
            onClick = onPrimary,
            enabled = primaryEnabled,
            shape = tokens.shapes.sharp,
            color = if (primaryEnabled) tokens.colors.volt else tokens.colors.surfaceMuted,
            border = BorderStroke(
                width = if (primaryEnabled) tokens.dimens.borderFocus else tokens.dimens.borderCard,
                color = if (primaryEnabled) tokens.colors.voltStroke else tokens.colors.cardBorder,
            ),
            modifier = Modifier
                .weight(1.4f)
                .height(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = primaryLabel,
                    style = tokens.typography.bodyStrong.copy(fontWeight = FontWeight.Black),
                    color = if (primaryEnabled) tokens.colors.voltStroke else tokens.colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** 供测试或非 Compose 路径：把本地日期与时分合成毫秒。 */
fun combineLocalDateTimeMillis(
    date: LocalDate,
    hour: Int,
    minute: Int,
    zoneId: ZoneId = ZoneId.systemDefault(),
): Long = date.atTime(LocalTime.of(hour, minute)).atZone(zoneId).toInstant().toEpochMilli()
