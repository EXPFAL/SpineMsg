package com.expfal.yunayu.ui.screen.quickadd

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ComposerExpressionTest {

    @Test
    fun `plain amounts produce PLAIN phase and empty line`() {
        val empty = deriveComposerExpressionUi("")
        assertEquals(ComposerExpressionPhase.PLAIN, empty.phase)
        assertEquals("", empty.lineText)
        assertFalse(empty.isError)
        assertEquals("0", empty.bubbleAmountText)

        val zero = deriveComposerExpressionUi("0")
        assertEquals(ComposerExpressionPhase.PLAIN, zero.phase)
        assertEquals("", zero.lineText)
        assertFalse(zero.isError)
        assertEquals("0", zero.bubbleAmountText)

        val twelve = deriveComposerExpressionUi("12")
        assertEquals(ComposerExpressionPhase.PLAIN, twelve.phase)
        assertEquals("", twelve.lineText)
        assertFalse(twelve.isError)
        assertEquals("12", twelve.bubbleAmountText)
    }

    @Test
    fun `trailing operator produces TRAILING_OPERATOR phase and left bubble amount`() {
        val plus = deriveComposerExpressionUi("12+")
        assertEquals(ComposerExpressionPhase.TRAILING_OPERATOR, plus.phase)
        assertEquals("12 + …", plus.lineText)
        assertFalse(plus.isError)
        assertEquals("12", plus.bubbleAmountText)

        val mul = deriveComposerExpressionUi("12×")
        assertEquals(ComposerExpressionPhase.TRAILING_OPERATOR, mul.phase)
        assertEquals("12 × …", mul.lineText)
        assertFalse(mul.isError)
        assertEquals("12", mul.bubbleAmountText)

        val minus = deriveComposerExpressionUi("12-")
        assertEquals(ComposerExpressionPhase.TRAILING_OPERATOR, minus.phase)
        assertEquals("12 − …", minus.lineText)
        assertFalse(minus.isError)
        assertEquals("12", minus.bubbleAmountText)
    }

    @Test
    fun `pending expressions compute lineText and single-line bubble amount`() {
        val addZeroDot = deriveComposerExpressionUi("12+0.")
        assertEquals(ComposerExpressionPhase.PENDING, addZeroDot.phase)
        assertEquals("12 + 0. = 12", addZeroDot.lineText)
        assertFalse(addZeroDot.isError)
        assertEquals("12", addZeroDot.bubbleAmountText)

        val addEight = deriveComposerExpressionUi("12+8")
        assertEquals(ComposerExpressionPhase.PENDING, addEight.phase)
        assertEquals("12 + 8 = 20", addEight.lineText)
        assertFalse(addEight.isError)
        assertEquals("20", addEight.bubbleAmountText)

        val divThree = deriveComposerExpressionUi("100÷3")
        assertEquals(ComposerExpressionPhase.PENDING, divThree.phase)
        assertEquals("100 ÷ 3 = 33.33", divThree.lineText)
        assertFalse(divThree.isError)
        assertEquals("33.33", divThree.bubbleAmountText)

        val sub = deriveComposerExpressionUi("20-3.5")
        assertEquals(ComposerExpressionPhase.PENDING, sub.phase)
        assertEquals("20 − 3.5 = 16.5", sub.lineText)
        assertFalse(sub.isError)
        assertEquals("16.5", sub.bubbleAmountText)
    }

    @Test
    fun `invalid expressions report specific reasons and unicode minus`() {
        val divZero = deriveComposerExpressionUi("10÷0")
        assertEquals(ComposerExpressionPhase.INVALID, divZero.phase)
        assertEquals("10 ÷ 0 · 不能除以 0", divZero.lineText)
        assertTrue(divZero.isError)
        assertEquals("10", divZero.bubbleAmountText)

        val mulZeroDot = deriveComposerExpressionUi("12×0.")
        assertEquals(ComposerExpressionPhase.INVALID, mulZeroDot.phase)
        assertEquals("12 × 0. · 结果需大于 0", mulZeroDot.lineText)
        assertTrue(mulZeroDot.isError)
        assertEquals("12", mulZeroDot.bubbleAmountText)

        val negative = deriveComposerExpressionUi("5-10")
        assertEquals(ComposerExpressionPhase.INVALID, negative.phase)
        assertEquals("5 − 10 · 结果需大于 0", negative.lineText)
        assertTrue(negative.isError)
        assertEquals("5", negative.bubbleAmountText)

        val overflow = deriveComposerExpressionUi("9999999+9999999")
        assertEquals(ComposerExpressionPhase.INVALID, overflow.phase)
        assertEquals("9999999 + 9999999 · 超出 7 位上限", overflow.lineText)
        assertTrue(overflow.isError)
        assertEquals("9999999", overflow.bubbleAmountText)
    }
}
