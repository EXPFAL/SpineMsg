package com.expfal.yunayu.ui.screen.quickadd

import com.expfal.yunayu.domain.util.MoneyAmount
import com.expfal.yunayu.ui.util.AMOUNT_OPERATORS
import com.expfal.yunayu.ui.util.MAX_AMOUNT_INTEGER_DIGITS
import com.expfal.yunayu.ui.util.centsToAmountText
import com.expfal.yunayu.ui.util.evaluateAmountExpression
import java.math.BigDecimal
import java.math.RoundingMode

/** 「记」页内联算式的展示阶段。 */
enum class ComposerExpressionPhase {
    PLAIN,
    TRAILING_OPERATOR,
    PENDING,
    INVALID,
}

/** 「记」页气泡与算式行的纯函数推导结果。 */
data class ComposerExpressionUi(
    val phase: ComposerExpressionPhase,
    val lineText: String,
    val isError: Boolean,
    val bubbleAmountText: String,
)

private val HUNDRED = BigDecimal(100)
private const val DIVISION_SCALE = 6

/**
 * 根据输入文本推导「记」页的算式行文案与气泡单行金额。
 *
 * 复用 [evaluateAmountExpression] 保持求值口径与落库一致，仅在展示层收紧末尾运算符与异常原因。
 */
fun deriveComposerExpressionUi(amountText: String): ComposerExpressionUi {
    val opIndex = amountText.indexOfFirst { it in AMOUNT_OPERATORS }
    if (opIndex < 0) {
        return ComposerExpressionUi(
            phase = ComposerExpressionPhase.PLAIN,
            lineText = "",
            isError = false,
            bubbleAmountText = amountText.ifEmpty { "0" },
        )
    }

    val leftRaw = amountText.substring(0, opIndex)
    val operator = amountText[opIndex]
    val rightRaw = amountText.substring(opIndex + 1)
    val displayOp = if (operator == '-') '−' else operator
    val fallbackBubble = leftRaw.ifEmpty { "0" }

    if (rightRaw.isEmpty()) {
        return ComposerExpressionUi(
            phase = ComposerExpressionPhase.TRAILING_OPERATOR,
            lineText = "$leftRaw $displayOp …",
            isError = false,
            bubbleAmountText = fallbackBubble,
        )
    }

    val evaluated = evaluateAmountExpression(amountText)
    if (evaluated != null) {
        return ComposerExpressionUi(
            phase = ComposerExpressionPhase.PENDING,
            lineText = "$leftRaw $displayOp $rightRaw = $evaluated",
            isError = false,
            bubbleAmountText = evaluated,
        )
    }

    val reason = invalidReason(leftRaw, operator, rightRaw)
    return ComposerExpressionUi(
        phase = ComposerExpressionPhase.INVALID,
        lineText = "$leftRaw $displayOp $rightRaw · $reason",
        isError = true,
        bubbleAmountText = fallbackBubble,
    )
}

private fun invalidReason(
    leftRaw: String,
    operator: Char,
    rightRaw: String,
): String {
    if (leftRaw.isEmpty()) return "算式无效"
    val leftCents = MoneyAmount.parseToCents(leftRaw, allowZero = true) ?: return "算式无效"
    val rightCents = MoneyAmount.parseToCents(rightRaw, allowZero = true) ?: return "算式无效"

    if (operator == '÷' && rightCents == 0L) {
        return "不能除以 0"
    }

    val left = BigDecimal.valueOf(leftCents).divide(HUNDRED)
    val right = BigDecimal.valueOf(rightCents).divide(HUNDRED)
    val result = when (operator) {
        '+' -> left.add(right)
        '-' -> left.subtract(right)
        '×' -> left.multiply(right)
        '÷' -> left.divide(right, DIVISION_SCALE, RoundingMode.HALF_UP)
        else -> return "算式无效"
    }
    val cents = runCatching {
        result.multiply(HUNDRED).setScale(0, RoundingMode.HALF_UP).longValueExact()
    }.getOrNull() ?: return "超出 7 位上限"

    if (cents <= 0L) {
        return "结果需大于 0"
    }
    val evaluated = centsToAmountText(cents)
    if (evaluated.substringBefore('.').length > MAX_AMOUNT_INTEGER_DIGITS) {
        return "超出 7 位上限"
    }
    return "算式无效"
}
