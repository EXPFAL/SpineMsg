package com.expfal.yunayu.ui.screen.stream

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.ui.theme.YunayuTheme
import com.expfal.yunayu.ui.util.SwissHapticTier
import com.expfal.yunayu.ui.util.performSwissHaptic
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

internal const val SWIPE_TRIGGER_DP = 72f
internal const val SWIPE_MAX_DP = 96f
private const val SWIPE_OVER_THRESHOLD_DAMPING = 0.5f
private const val SWIPE_RAW_MAX_DP = SWIPE_TRIGGER_DP + (SWIPE_MAX_DP - SWIPE_TRIGGER_DP) / SWIPE_OVER_THRESHOLD_DAMPING

/** 气泡双向滑动松手后的触发动作。 */
internal enum class StreamSwipeOutcome {
    NONE,
    REPEAT,
    DELETE,
}

/** 将原始水平位移（dp）映射为带超阈阻尼与硬上限的视觉位移（dp）。 */
internal fun streamSwipeVisualOffset(rawDp: Float): Float {
    val magnitude = abs(rawDp)
    if (magnitude <= SWIPE_TRIGGER_DP) return rawDp
    val damped = min(SWIPE_MAX_DP, SWIPE_TRIGGER_DP + (magnitude - SWIPE_TRIGGER_DP) * SWIPE_OVER_THRESHOLD_DAMPING)
    return sign(rawDp) * damped
}

/** 根据松手时的视觉位移（dp）与启用状态判定最终动作；速度不单独触发。 */
internal fun streamSwipeOutcome(
    visualOffsetDp: Float,
    enabled: Boolean,
): StreamSwipeOutcome {
    if (!enabled) return StreamSwipeOutcome.NONE
    return when {
        visualOffsetDp >= SWIPE_TRIGGER_DP -> StreamSwipeOutcome.REPEAT
        visualOffsetDp <= -SWIPE_TRIGGER_DP -> StreamSwipeOutcome.DELETE
        else -> StreamSwipeOutcome.NONE
    }
}

private fun visualToRawDp(visualDp: Float): Float {
    val magnitude = abs(visualDp)
    if (magnitude <= SWIPE_TRIGGER_DP) return visualDp
    val clamped = min(SWIPE_MAX_DP, magnitude)
    val rawMagnitude = SWIPE_TRIGGER_DP + (clamped - SWIPE_TRIGGER_DP) / SWIPE_OVER_THRESHOLD_DAMPING
    return sign(visualDp) * rawMagnitude
}

/**
 * 「流」气泡双向滑动容器：
 * - 右滑过 72dp 露出「+ 再记」，松手回弹后触发再记一笔；
 * - 左滑过 72dp 露出「删除」，松手回弹后打开二次确认弹窗；
 * - [previewOffsetDp] 仅用于 Compose Preview 展示中间态，运行时为 `null`。
 */
@Composable
internal fun StreamSwipeBubble(
    enabled: Boolean,
    bubbleAlignment: Alignment,
    onRepeat: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
    previewOffsetDp: Float? = null,
    content: @Composable () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    val density = LocalDensity.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnRepeat by rememberUpdatedState(onRepeat)
    val currentOnDelete by rememberUpdatedState(onDelete)

    val visualOffsetPx = remember { Animatable(0f) }
    var rawOffsetDp by remember { mutableFloatStateOf(0f) }
    var lastTriggeredSign by remember { mutableIntStateOf(0) }

    val gestureEnabled = previewOffsetDp == null && enabled && (onRepeat != null || onDelete != null)

    LaunchedEffect(gestureEnabled) {
        if (!gestureEnabled) {
            rawOffsetDp = 0f
            lastTriggeredSign = 0
            visualOffsetPx.snapTo(0f)
        }
    }

    val displayOffsetPx = if (previewOffsetDp != null) {
        with(density) { previewOffsetDp.dp.toPx() }
    } else {
        visualOffsetPx.value
    }

    val customAccessibilityActions = if (enabled && previewOffsetDp == null) {
        buildList {
            if (onRepeat != null) {
                add(
                    CustomAccessibilityAction("再记一笔") {
                        onRepeat()
                        true
                    },
                )
            }
            if (onDelete != null) {
                add(
                    CustomAccessibilityAction("删除") {
                        onDelete()
                        true
                    },
                )
            }
        }
    } else {
        emptyList()
    }

    val draggableState = rememberDraggableState { deltaPx ->
        val deltaDp = with(density) { deltaPx.toDp().value }
        val nextRaw = (rawOffsetDp + deltaDp).coerceIn(-SWIPE_RAW_MAX_DP, SWIPE_RAW_MAX_DP)
        val clampedRaw = when {
            nextRaw > 0f && currentOnRepeat == null -> 0f
            nextRaw < 0f && currentOnDelete == null -> 0f
            else -> nextRaw
        }
        rawOffsetDp = clampedRaw
        val nextVisualDp = streamSwipeVisualOffset(clampedRaw)
        if (abs(nextVisualDp) < SWIPE_TRIGGER_DP) {
            lastTriggeredSign = 0
        } else {
            val currentSign = if (nextVisualDp > 0f) 1 else -1
            if (currentSign != lastTriggeredSign) {
                context.performSwissHaptic(SwissHapticTier.DETENT)
                lastTriggeredSign = currentSign
            }
        }
        val nextVisualPx = with(density) { nextVisualDp.dp.toPx() }
        scope.launch {
            visualOffsetPx.snapTo(nextVisualPx)
        }
    }

    val semanticsModifier = if (customAccessibilityActions.isNotEmpty()) {
        Modifier.semantics { customActions = customAccessibilityActions }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .then(semanticsModifier)
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                enabled = gestureEnabled,
                onDragStarted = {
                    val currentVisualDp = with(density) { visualOffsetPx.value.toDp().value }
                    rawOffsetDp = visualToRawDp(currentVisualDp)
                    lastTriggeredSign = 0
                },
                onDragStopped = {
                    val releaseVisualDp = streamSwipeVisualOffset(rawOffsetDp)
                    val outcome = streamSwipeOutcome(releaseVisualDp, currentEnabled)
                    rawOffsetDp = 0f
                    lastTriggeredSign = 0
                    scope.launch {
                        visualOffsetPx.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                        if (currentEnabled) {
                            when (outcome) {
                                StreamSwipeOutcome.REPEAT -> currentOnRepeat?.invoke()
                                StreamSwipeOutcome.DELETE -> currentOnDelete?.invoke()
                                StreamSwipeOutcome.NONE -> Unit
                            }
                        }
                    }
                },
            ),
    ) {
        if (displayOffsetPx != 0f) {
            val absDp = with(density) { abs(displayOffsetPx).toDp() }
            val pastThreshold = absDp.value >= SWIPE_TRIGGER_DP
            val isRightSwipe = displayOffsetPx > 0f
            val slotShape = tokens.shapes.sharp
            val slotBg = when {
                isRightSwipe && pastThreshold -> tokens.colors.inkPrimary
                isRightSwipe -> tokens.colors.paperWarm
                pastThreshold -> tokens.colors.alertInk
                else -> tokens.colors.surfaceMuted
            }
            val slotFg = when {
                isRightSwipe && pastThreshold -> tokens.colors.inkOnDark
                isRightSwipe -> tokens.colors.inkPrimary
                pastThreshold -> tokens.colors.paperPure
                else -> tokens.colors.alertInk
            }
            val slotBorderColor = when {
                pastThreshold -> null
                isRightSwipe -> tokens.colors.inkPrimary
                else -> tokens.colors.alertInk
            }
            val slotLabel = if (isRightSwipe) "+ 再记" else "删除"

            Box(modifier = Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier
                        .align(if (isRightSwipe) Alignment.CenterStart else Alignment.CenterEnd)
                        .width(absDp)
                        .fillMaxHeight()
                        .clip(slotShape)
                        .clipToBounds()
                        .background(slotBg)
                        .then(
                            if (slotBorderColor != null) {
                                Modifier.border(tokens.dimens.borderStructural, slotBorderColor, slotShape)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = slotLabel,
                        style = tokens.typography.metaStrong,
                        color = slotFg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(displayOffsetPx.roundToInt(), 0) },
            contentAlignment = bubbleAlignment,
        ) {
            content()
        }
    }
}
