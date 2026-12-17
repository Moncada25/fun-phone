package com.bookverse.contacts.domain.expenses

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountExpressionEvaluatorTest {
    private fun evaluate(expression: String, fractionDigits: Int = 2) =
        AmountExpressionEvaluator.evaluate(expression, fractionDigits)?.toPlainString()

    private fun type(keys: String, fractionDigits: Int = 2) =
        keys.fold("") { expression, key -> AmountExpressionEvaluator.append(expression, key, fractionDigits) }

    @Test
    fun aPlainNumberIsItsOwnResult() {
        assertEquals("12000", evaluate("12000", 0))
        assertEquals("12.50", evaluate("12.5"))
    }

    @Test
    fun addsAndSubtractsFromLeftToRight() {
        assertEquals("15500", evaluate("12000+3500", 0))
        assertEquals("8", evaluate("10-5+3", 0))
    }

    @Test
    fun multiplicationAndDivisionBindTighter() {
        assertEquals("14", evaluate("2+3*4", 0))
        assertEquals("7", evaluate("10-12/4", 0))
        assertEquals("2", evaluate("8/2/2", 0))
    }

    @Test
    fun roundsToTheFractionDigitsOfTheCurrency() {
        assertEquals("3.33", evaluate("10/3"))
        assertEquals("3", evaluate("10/3", 0))
        assertEquals("0.67", evaluate("2/3"))
        assertEquals("33333", evaluate("100000/3", 0))
    }

    @Test
    fun ignoresADanglingOperatorOrSeparator() {
        assertEquals("12", evaluate("12+", 0))
        assertEquals("12", evaluate("12*", 0))
        assertEquals("12.00", evaluate("12."))
    }

    @Test
    fun divisionByZeroNegativeResultsAndEmptyInputHaveNoResult() {
        assertNull(evaluate("5/0"))
        assertNull(evaluate("5-8"))
        assertNull(evaluate(""))
        assertNull(evaluate("+"))
        assertEquals("0.00", evaluate("5-5"))
    }

    @Test
    fun largeAmountsKeepTheirDigits() {
        assertEquals(BigDecimal("123456789012"), AmountExpressionEvaluator.evaluate("123456789000+12", 0))
    }

    @Test
    fun typingReplacesARepeatedOperatorAndNeverStartsWithOne() {
        assertEquals("12*3", type("12+*3"))
        assertEquals("5", type("+5"))
        assertEquals("12+3", type("12.+3"))
    }

    @Test
    fun typingAllowsOneSeparatorPerOperandAndLimitsItsDecimals() {
        assertEquals("1.25+0.5", type("1.2.57+.5"))
        assertEquals("125", type("1.25", fractionDigits = 0))
    }

    @Test
    fun typingDropsALeadingZeroButKeepsZeroBeforeTheSeparator() {
        assertEquals("7", type("07"))
        assertEquals("0.7", type("0.7"))
        assertEquals("10+5", type("10+05"))
    }

    @Test
    fun typingIgnoresUnknownKeysAndStopsAtTheMaximumLength() {
        assertEquals("12", type("1a2"))
        assertEquals(40, type("9".repeat(60)).length)
    }

    @Test
    fun backspaceRemovesTheLastKey() {
        assertEquals("12", AmountExpressionEvaluator.backspace("12+"))
        assertEquals("", AmountExpressionEvaluator.backspace(""))
    }
}
