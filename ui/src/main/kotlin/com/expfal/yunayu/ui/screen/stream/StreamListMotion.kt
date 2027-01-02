package com.expfal.yunayu.ui.screen.stream

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.ui.Modifier

internal const val STREAM_ITEM_FADE_IN_MS = 180
internal const val STREAM_ITEM_FADE_OUT_MS = 160

/** 为「流」列表条目统一附加克制的入场淡入、无回弹重排与退场淡出动效。 */
internal fun Modifier.streamAnimateItem(scope: LazyItemScope): Modifier =
    with(scope) {
        animateItem(
            fadeInSpec = tween(durationMillis = STREAM_ITEM_FADE_IN_MS),
            placementSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            fadeOutSpec = tween(durationMillis = STREAM_ITEM_FADE_OUT_MS),
        )
    }

/** 生成稳定的日期头 LazyColumn key：避免同日金额汇总变化导致日期头重建闪烁。 */
internal fun streamHeaderKey(group: StreamDayGroup): String =
    if (group.dayKey != Long.MIN_VALUE) {
        "hdr-day-${group.dayKey}"
    } else {
        "hdr-${group.headerText}"
    }

/** 「流」列表自动滚底判定所需的不可变状态快照。 */
internal data class StreamScrollSnapshot(
    val filter: StreamFilter,
    val query: String,
    val extraSummary: String?,
    val loading: Boolean,
    val totalLazyItems: Int,
    val lastRecordKey: String?,
    val recordCount: Int,
)

/** 「流」列表状态变化后的滚动决策。 */
internal enum class StreamScrollDecision {
    NONE,
    JUMP_TO_BOTTOM,
    ANIMATE_TO_BOTTOM,
}

/**
 * 判定列表变更后是否需要滚到底部：
 * - 首次加载完成或切换筛选/搜索词时立即跳到底部；
 * - 仅当底部追加了新记录且变更前本就位于底部时，平滑滚动到底部；
 * - 删除、加载更早记录、多选进出及同日汇总刷新均不打断当前阅读位置。
 */
internal fun streamScrollDecision(
    previous: StreamScrollSnapshot?,
    current: StreamScrollSnapshot,
    wasNearBottom: Boolean,
): StreamScrollDecision {
    if (current.loading || current.totalLazyItems == 0) {
        return StreamScrollDecision.NONE
    }
    if (previous == null || (previous.loading && !current.loading)) {
        return StreamScrollDecision.JUMP_TO_BOTTOM
    }
    if (current.filter != previous.filter ||
        current.query != previous.query ||
        current.extraSummary != previous.extraSummary
    ) {
        return StreamScrollDecision.JUMP_TO_BOTTOM
    }
    if (current.recordCount > previous.recordCount &&
        current.lastRecordKey != previous.lastRecordKey &&
        wasNearBottom
    ) {
        return StreamScrollDecision.ANIMATE_TO_BOTTOM
    }
    return StreamScrollDecision.NONE
}
