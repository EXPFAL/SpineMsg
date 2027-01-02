package com.expfal.yunayu.ui.util

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * 瑞士物理触觉 4 档定义：
 * - [KEY_TAP]：按键轻触（10ms，振幅 60）
 * - [DETENT]：模式切换 / 求值成功 / 模板定位（16ms，振幅 120）
 * - [SAVE_CONFIRM]：记账或转账保存成功双拍（20ms - 停 50ms - 30ms，振幅 160 / 220）
 * - [WARNING]：无效算式求值 / 危险删除确认（15ms - 停 40ms - 15ms，振幅 255）
 */
enum class SwissHapticTier {
    KEY_TAP,
    DETENT,
    SAVE_CONFIRM,
    WARNING,
}

internal data class SwissHapticPattern(
    val timings: LongArray,
    val amplitudes: IntArray,
    val repeat: Int = -1,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SwissHapticPattern) return false
        return timings.contentEquals(other.timings) &&
            amplitudes.contentEquals(other.amplitudes) &&
            repeat == other.repeat
    }

    override fun hashCode(): Int {
        var result = timings.contentHashCode()
        result = 31 * result + amplitudes.contentHashCode()
        result = 31 * result + repeat
        return result
    }
}

internal fun swissHapticPattern(tier: SwissHapticTier): SwissHapticPattern =
    when (tier) {
        SwissHapticTier.KEY_TAP -> SwissHapticPattern(
            timings = longArrayOf(10L),
            amplitudes = intArrayOf(60),
            repeat = -1,
        )
        SwissHapticTier.DETENT -> SwissHapticPattern(
            timings = longArrayOf(16L),
            amplitudes = intArrayOf(120),
            repeat = -1,
        )
        SwissHapticTier.SAVE_CONFIRM -> SwissHapticPattern(
            timings = longArrayOf(20L, 50L, 30L),
            amplitudes = intArrayOf(160, 0, 220),
            repeat = -1,
        )
        SwissHapticTier.WARNING -> SwissHapticPattern(
            timings = longArrayOf(15L, 40L, 15L),
            amplitudes = intArrayOf(255, 0, 255),
            repeat = -1,
        )
    }

@Suppress("DEPRECATION")
internal fun isSystemHapticEnabled(context: Context): Boolean =
    runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.HAPTIC_FEEDBACK_ENABLED,
            1,
        ) != 0
    }.getOrDefault(true)

/**
 * 触发指定档位的物理触觉反馈（minSdk 26）。
 *
 * 遵守系统触感反馈开关，无震动器或异常时静默忽略。
 */
fun Context.performSwissHaptic(tier: SwissHapticTier) {
    runCatching {
        if (!isSystemHapticEnabled(this)) return
        val vibrator = ContextCompat.getSystemService(this, Vibrator::class.java)
            ?.takeIf { it.hasVibrator() } ?: return
        val pattern = swissHapticPattern(tier)
        val useAmplitude = vibrator.hasAmplitudeControl()
        val effect = if (pattern.timings.size == 1) {
            val amplitude = if (useAmplitude) pattern.amplitudes[0] else VibrationEffect.DEFAULT_AMPLITUDE
            VibrationEffect.createOneShot(pattern.timings[0], amplitude)
        } else {
            val amplitudes = if (useAmplitude) {
                pattern.amplitudes
            } else {
                IntArray(pattern.amplitudes.size) { index ->
                    if (pattern.amplitudes[index] == 0) 0 else VibrationEffect.DEFAULT_AMPLITUDE
                }
            }
            VibrationEffect.createWaveform(pattern.timings, amplitudes, pattern.repeat)
        }
        vibrator.vibrate(effect)
    }
}
