package com.expfal.yunayu.ui.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

/** [moveItem]、[reorderTargetIndex] 与 [reorderTargetBySlots] 纯函数的 JVM 单元测试。 */
class ReorderTest {

    @Test
    fun `moveItem moves element forward`() {
        assertEquals(listOf(2, 3, 1), moveItem(listOf(1, 2, 3), 0, 2))
        assertEquals(listOf(1, 3, 2), moveItem(listOf(1, 2, 3), 1, 2))
    }

    @Test
    fun `moveItem moves element backward`() {
        assertEquals(listOf(3, 1, 2), moveItem(listOf(1, 2, 3), 2, 0))
        assertEquals(listOf(2, 1, 3), moveItem(listOf(1, 2, 3), 1, 0))
    }

    @Test
    fun `moveItem clamps bounds and handles no-op`() {
        assertEquals(listOf(2, 3, 1), moveItem(listOf(1, 2, 3), 0, 99))
        assertEquals(listOf(3, 1, 2), moveItem(listOf(1, 2, 3), 2, -5))
        assertEquals(listOf(1, 2, 3), moveItem(listOf(1, 2, 3), 1, 1))
        assertEquals(emptyList<Int>(), moveItem(emptyList<Int>(), 0, 0))
        assertEquals(listOf(1), moveItem(listOf(1), 0, 0))
    }

    @Test
    fun `reorderTargetIndex converts offset to row delta`() {
        assertEquals(0, reorderTargetIndex(5, 100, 0f))
        assertEquals(0, reorderTargetIndex(5, 100, 49f))
        assertEquals(1, reorderTargetIndex(5, 100, 50f))
        assertEquals(2, reorderTargetIndex(5, 100, 150f))
        assertEquals(-1, reorderTargetIndex(5, 100, -60f))
    }

    @Test
    fun `reorderTargetIndex clamps to bounds and guards degenerate input`() {
        assertEquals(4, reorderTargetIndex(5, 100, 9999f))
        assertEquals(-4, reorderTargetIndex(5, 100, -9999f))
        assertEquals(0, reorderTargetIndex(1, 100, 500f))
        assertEquals(0, reorderTargetIndex(5, 0, 500f))
    }

    @Test
    fun `long press without movement yields original list reference`() {
        val list = listOf(1, 2, 3)
        assertEquals(0, reorderTargetIndex(itemCount = 3, itemHeight = 100, dragOffsetY = 0f))
        assertSame(list, moveItem(list, 0, 0))
    }

    @Test
    fun `reorderTargetBySlots matches equal height slot centers`() {
        val equalSlots = List(5) { index ->
            ReorderSlot(key = index, top = index * 100f, height = 100f)
        }
        val startIndex = 1
        val startCenter = equalSlots[startIndex].center // 150f

        listOf(0f, 40f, 100f, 200f, -100f, 9999f, -9999f).forEach { offset ->
            val expected = (startIndex + reorderTargetIndex(5, 100, offset)).coerceIn(0, 4)
            assertEquals(expected, reorderTargetBySlots(equalSlots, startIndex, startCenter + offset))
        }
    }

    @Test
    fun `reorderTargetBySlots crosses midlines on unequal height slots downward and upward`() {
        // 槽位高度：48 / 72 / 96 px → 中线分别为 24 / 84 / 168
        val slots = listOf(
            ReorderSlot(key = 1L, top = 0f, height = 48f),
            ReorderSlot(key = 2L, top = 48f, height = 72f),
            ReorderSlot(key = 3L, top = 120f, height = 96f),
        )

        // 从 0 向下拖
        assertEquals(0, reorderTargetBySlots(slots, startIndex = 0, draggedCenterY = 24f))
        assertEquals(0, reorderTargetBySlots(slots, startIndex = 0, draggedCenterY = 83.9f))
        assertEquals(1, reorderTargetBySlots(slots, startIndex = 0, draggedCenterY = 84f))
        assertEquals(1, reorderTargetBySlots(slots, startIndex = 0, draggedCenterY = 167.9f))
        assertEquals(2, reorderTargetBySlots(slots, startIndex = 0, draggedCenterY = 168f))

        // 从 2 向上拖
        assertEquals(2, reorderTargetBySlots(slots, startIndex = 2, draggedCenterY = 168f))
        assertEquals(2, reorderTargetBySlots(slots, startIndex = 2, draggedCenterY = 84.1f))
        assertEquals(1, reorderTargetBySlots(slots, startIndex = 2, draggedCenterY = 84f))
        assertEquals(1, reorderTargetBySlots(slots, startIndex = 2, draggedCenterY = 24.1f))
        assertEquals(0, reorderTargetBySlots(slots, startIndex = 2, draggedCenterY = 24f))
    }

    @Test
    fun `reorderTargetBySlots clamps bounds and guards single or empty snapshots`() {
        val slots = listOf(
            ReorderSlot(key = 1L, top = 0f, height = 48f),
            ReorderSlot(key = 2L, top = 48f, height = 72f),
            ReorderSlot(key = 3L, top = 120f, height = 96f),
        )
        assertEquals(2, reorderTargetBySlots(slots, startIndex = 0, draggedCenterY = 9999f))
        assertEquals(0, reorderTargetBySlots(slots, startIndex = 2, draggedCenterY = -9999f))

        val single = listOf(ReorderSlot(key = 1L, top = 0f, height = 48f))
        assertEquals(0, reorderTargetBySlots(single, startIndex = 0, draggedCenterY = 500f))
        assertEquals(2, reorderTargetBySlots(emptyList(), startIndex = 2, draggedCenterY = 500f))
    }
}
