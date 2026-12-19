package com.bookverse.contacts.domain.expenses

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

object AmountExpressionEvaluator {
    const val ADD = '+'
    const val SUBTRACT = '-'
    const val MULTIPLY = '*'
    const val DIVIDE = '/'
    const val DECIMAL = '.'

    private const val MAX_LENGTH = 40
    private val operators = setOf(ADD, SUBTRACT, MULTIPLY, DIVIDE)

    fun append(expression: String, key: Char, fractionDigits: Int): String {
        val operand = expression.takeLastWhile { it !in operators }
        return when {
            key in operators -> when {
                expression.isEmpty() -> expression
                expression.last() in operators -> expression.dropLast(1) + key
                expression.last() == DECIMAL -> expression.dropLast(1) + key
                else -> expression + key
            }
            key == DECIMAL -> when {
                fractionDigits <= 0 || DECIMAL in operand -> expression
                operand.isEmpty() -> expression + "0" + DECIMAL
                else -> expression + DECIMAL
            }
            !key.isDigit() || expression.length >= MAX_LENGTH -> expression
            operand == "0" -> expression.dropLast(1) + key
            DECIMAL in operand && operand.substringAfter(DECIMAL).length >= fractionDigits -> expression
            else -> expression + key
        }
    }

    fun backspace(expression: String): String = expression.dropLast(1)

    fun evaluate(expression: String, fractionDigits: Int): BigDecimal? {
        val trimmed = expression.trimEnd { it in operators || it == DECIMAL }
        if (trimmed.isEmpty()) return null
        val values = ArrayDeque<BigDecimal>()
        val pending = ArrayDeque<Char>()
        var index = 0
        while (index < trimmed.length) {
            val start = index
            while (index < trimmed.length && trimmed[index] !in operators) index++
            val value = trimmed.substring(start, index).toBigDecimalOrNull() ?: return null
            val previous = pending.lastOrNull()
            if (previous == MULTIPLY || previous == DIVIDE) {
                pending.removeLast()
                val left = values.removeLast()
                values.addLast(
                    if (previous == MULTIPLY) {
                        left.multiply(value)
                    } else {
                        if (value.signum() == 0) return null
                        left.divide(value, MathContext.DECIMAL64)
                    },
                )
            } else {
                values.addLast(value)
            }
            if (index < trimmed.length) {
                pending.addLast(trimmed[index])
                index++
            }
        }
        var total = values.removeFirst()
        while (pending.isNotEmpty()) {
            val value = values.removeFirst()
            total = if (pending.removeFirst() == ADD) total.add(value) else total.subtract(value)
        }
        if (total.signum() < 0) return null
        return total.setScale(fractionDigits.coerceAtLeast(0), RoundingMode.HALF_UP)
    }
}
