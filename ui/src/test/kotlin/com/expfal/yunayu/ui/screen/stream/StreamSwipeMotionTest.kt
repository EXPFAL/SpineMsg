package com.expfal.yunayu.ui.screen.stream

import com.expfal.yunayu.ui.component.BubbleKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class StreamSwipeMotionTest {

    @Test
    fun `streamSwipeVisualOffset clamps linearly up to threshold and damps symmetrically beyond`() {
        assertEquals(0f, streamSwipeVisualOffset(0f))
        assertEquals(48f, streamSwipeVisualOffset(48f))
        assertEquals(72f, streamSwipeVisualOffset(72f))
        assertEquals(84f, streamSwipeVisualOffset(96f))
        assertEquals(96f, streamSwipeVisualOffset(120f))
        assertEquals(96f, streamSwipeVisualOffset(200f))

        assertEquals(-48f, streamSwipeVisualOffset(-48f))
        assertEquals(-72f, streamSwipeVisualOffset(-72f))
        assertEquals(-84f, streamSwipeVisualOffset(-96f))
        assertEquals(-96f, streamSwipeVisualOffset(-120f))
        assertEquals(-96f, streamSwipeVisualOffset(-200f))
    }

    @Test
    fun `streamSwipeOutcome requires threshold and enabled state`() {
        assertEquals(StreamSwipeOutcome.NONE, streamSwipeOutcome(71.9f, enabled = true))
        assertEquals(StreamSwipeOutcome.REPEAT, streamSwipeOutcome(72f, enabled = true))
        assertEquals(StreamSwipeOutcome.NONE, streamSwipeOutcome(-71.9f, enabled = true))
        assertEquals(StreamSwipeOutcome.DELETE, streamSwipeOutcome(-72f, enabled = true))

        assertEquals(StreamSwipeOutcome.NONE, streamSwipeOutcome(90f, enabled = false))
        assertEquals(StreamSwipeOutcome.NONE, streamSwipeOutcome(-90f, enabled = false))
    }

    @Test
    fun `streamHeaderKey stays stable across same-day summary changes`() {
        val sampleItem = StreamBubbleItem(
            id = 1L,
            kind = BubbleKind.EXPENSE,
            note = "午饭",
            amountText = "-¥10.00",
            metaText = "12:00",
            expandedDetail = "分类：餐食 · 支出",
        )
        val beforeDelete = StreamDayGroup(
            headerText = "12.31 周四 · 支 ¥10.00",
            items = listOf(sampleItem),
            dayKey = 20_453L,
        )
        val afterDelete = StreamDayGroup(
            headerText = "12.31 周四 · 支 ¥4.00",
            items = listOf(sampleItem.copy(amountText = "-¥4.00")),
            dayKey = 20_453L,
        )
        val nextDay = beforeDelete.copy(headerText = "01.01 周五 · 支 ¥10.00", dayKey = 20_454L)
        val previewFallback = StreamDayGroup(headerText = "12.31 周四 · 支 ¥10.00", items = emptyList())

        assertEquals(streamHeaderKey(beforeDelete), streamHeaderKey(afterDelete))
        assertEquals("hdr-day-20453", streamHeaderKey(beforeDelete))
        assertNotEquals(streamHeaderKey(beforeDelete), streamHeaderKey(nextDay))
        assertEquals("hdr-12.31 周四 · 支 ¥10.00", streamHeaderKey(previewFallback))
    }

    @Test
    fun `streamScrollDecision handles initial load delete loadMore append and filter switch`() {
        val initial = StreamScrollSnapshot(
            filter = StreamFilter.ALL,
            query = "",
            extraSummary = null,
            loading = false,
            totalLazyItems = 6,
            lastRecordKey = "false-10",
            recordCount = 4,
        )

        // 首次加载（无前置快照或从 loading=true 转成 false）
        assertEquals(
            StreamScrollDecision.JUMP_TO_BOTTOM,
            streamScrollDecision(previous = null, current = initial, wasNearBottom = false),
        )
        assertEquals(
            StreamScrollDecision.JUMP_TO_BOTTOM,
            streamScrollDecision(
                previous = initial.copy(loading = true, totalLazyItems = 0, lastRecordKey = null, recordCount = 0),
                current = initial,
                wasNearBottom = false,
            ),
        )

        // 加载中或空列表不滚动
        assertEquals(
            StreamScrollDecision.NONE,
            streamScrollDecision(previous = initial, current = initial.copy(loading = true), wasNearBottom = true),
        )
        assertEquals(
            StreamScrollDecision.NONE,
            streamScrollDecision(previous = initial, current = initial.copy(totalLazyItems = 0), wasNearBottom = true),
        )

        // 删除记录（包含删除最后一条）：不滚底
        assertEquals(
            StreamScrollDecision.NONE,
            streamScrollDecision(
                previous = initial,
                current = initial.copy(totalLazyItems = 5, lastRecordKey = "false-9", recordCount = 3),
                wasNearBottom = true,
            ),
        )

        // 加载更早记录：记录数增加但 lastRecordKey 不变，不滚底
        assertEquals(
            StreamScrollDecision.NONE,
            streamScrollDecision(
                previous = initial,
                current = initial.copy(totalLazyItems = 12, recordCount = 9),
                wasNearBottom = true,
            ),
        )

        // 底部新增记录：仅当变更前在底部时平滑滚底
        val appended = initial.copy(totalLazyItems = 7, lastRecordKey = "false-11", recordCount = 5)
        assertEquals(
            StreamScrollDecision.ANIMATE_TO_BOTTOM,
            streamScrollDecision(previous = initial, current = appended, wasNearBottom = true),
        )
        assertEquals(
            StreamScrollDecision.NONE,
            streamScrollDecision(previous = initial, current = appended, wasNearBottom = false),
        )

        // 切换筛选 / 搜索词 / 附加摘要：跳到底部
        assertEquals(
            StreamScrollDecision.JUMP_TO_BOTTOM,
            streamScrollDecision(
                previous = initial,
                current = initial.copy(filter = StreamFilter.EXPENSE),
                wasNearBottom = false,
            ),
        )
        assertEquals(
            StreamScrollDecision.JUMP_TO_BOTTOM,
            streamScrollDecision(
                previous = initial,
                current = initial.copy(query = "咖啡"),
                wasNearBottom = false,
            ),
        )
        assertEquals(
            StreamScrollDecision.JUMP_TO_BOTTOM,
            streamScrollDecision(
                previous = initial,
                current = initial.copy(extraSummary = "微信零钱"),
                wasNearBottom = false,
            ),
        )
    }
}
