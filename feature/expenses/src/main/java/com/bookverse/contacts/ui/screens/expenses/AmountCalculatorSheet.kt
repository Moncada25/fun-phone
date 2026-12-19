package com.bookverse.contacts.ui.screens.expenses

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.domain.expenses.AmountExpressionEvaluator
import com.bookverse.contacts.feature.expenses.R
import com.bookverse.contacts.ui.components.FormSheet
import com.bookverse.contacts.ui.utils.rememberHapticClick
import java.text.DecimalFormatSymbols

const val AMOUNT_CALCULATOR_DISPLAY_TAG = "expense_amount_calculator_display"

private const val BACKSPACE = '<'

private data class CalculatorKey(
    val key: Char,
    val label: String,
    @param:StringRes val descriptionRes: Int? = null,
)

private fun calculatorRows(decimalSeparator: Char): List<List<CalculatorKey>> = listOf(
    listOf(
        CalculatorKey('7', "7"),
        CalculatorKey('8', "8"),
        CalculatorKey('9', "9"),
        CalculatorKey(AmountExpressionEvaluator.DIVIDE, "\u00F7", R.string.expense_calculator_divide),
    ),
    listOf(
        CalculatorKey('4', "4"),
        CalculatorKey('5', "5"),
        CalculatorKey('6', "6"),
        CalculatorKey(AmountExpressionEvaluator.MULTIPLY, "\u00D7", R.string.expense_calculator_multiply),
    ),
    listOf(
        CalculatorKey('1', "1"),
        CalculatorKey('2', "2"),
        CalculatorKey('3', "3"),
        CalculatorKey(AmountExpressionEvaluator.SUBTRACT, "\u2212", R.string.expense_calculator_subtract),
    ),
    listOf(
        CalculatorKey(
            AmountExpressionEvaluator.DECIMAL,
            decimalSeparator.toString(),
            R.string.expense_calculator_decimal,
        ),
        CalculatorKey('0', "0"),
        CalculatorKey(BACKSPACE, "\u232B", R.string.expense_calculator_backspace),
        CalculatorKey(AmountExpressionEvaluator.ADD, "+", R.string.expense_calculator_add),
    ),
)

internal fun formatAmountExpression(expression: String, symbols: DecimalFormatSymbols): String {
    val transformation = AmountVisualTransformation(symbols.groupingSeparator, symbols.decimalSeparator)
    val builder = StringBuilder()
    val operand = StringBuilder()
    fun flush() {
        if (operand.isNotEmpty()) {
            builder.append(transformation.filter(AnnotatedString(operand.toString())).text.text)
            operand.clear()
        }
    }
    expression.forEach { char ->
        when (char) {
            AmountExpressionEvaluator.ADD -> {
                flush()
                builder.append(" + ")
            }
            AmountExpressionEvaluator.SUBTRACT -> {
                flush()
                builder.append(" \u2212 ")
            }
            AmountExpressionEvaluator.MULTIPLY -> {
                flush()
                builder.append(" \u00D7 ")
            }
            AmountExpressionEvaluator.DIVIDE -> {
                flush()
                builder.append(" \u00F7 ")
            }
            else -> operand.append(char)
        }
    }
    flush()
    return builder.toString().trim()
}

@Composable
internal fun AmountCalculatorSheet(
    initialAmount: String,
    fractionDigits: Int,
    symbols: DecimalFormatSymbols,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var expression by rememberSaveable { mutableStateOf(initialAmount) }
    val result = remember(expression, fractionDigits) {
        AmountExpressionEvaluator.evaluate(expression, fractionDigits)
    }
    val resultRaw = result?.stripTrailingZeros()?.toPlainString()
    val rows = remember(symbols) { calculatorRows(symbols.decimalSeparator) }
    FormSheet(
        title = stringResource(R.string.expense_amount_label),
        onDismiss = onDismiss,
        onConfirm = { onConfirm(resultRaw.orEmpty()) },
        confirmLabel = stringResource(CoreUiR.string.apply),
        confirmEnabled = expression.isEmpty() || result != null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(AMOUNT_CALCULATOR_DISPLAY_TAG)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = formatAmountExpression(expression, symbols).ifEmpty { "0" },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
            )
            Text(
                text = when {
                    resultRaw != null -> stringResource(
                        R.string.expense_calculator_result,
                        formatAmountExpression(resultRaw, symbols),
                    )
                    expression.isEmpty() -> ""
                    else -> stringResource(R.string.expense_calculator_invalid)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = if (resultRaw == null && expression.isNotEmpty()) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.End,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { key ->
                        CalculatorKeyButton(
                            key = key,
                            enabled = key.key != AmountExpressionEvaluator.DECIMAL || fractionDigits > 0,
                            onClick = {
                                expression = if (key.key == BACKSPACE) {
                                    AmountExpressionEvaluator.backspace(expression)
                                } else {
                                    AmountExpressionEvaluator.append(expression, key.key, fractionDigits)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorKeyButton(
    key: CalculatorKey,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = key.descriptionRes?.let { stringResource(it) }
    val isDigit = key.key.isDigit()
    Surface(
        onClick = rememberHapticClick(onClick),
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 56.dp)
            .semantics {
                role = Role.Button
                if (description != null) contentDescription = description
            },
        shape = MaterialTheme.shapes.medium,
        color = if (isDigit) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = key.label,
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}
