package com.dev.fxwatch.feature.converter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme
import java.math.BigDecimal

@Composable
internal fun SendAmountCard(
    amountInput: String,
    currency: String,
    onAmountChange: (String) -> Unit,
    onCurrencyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    val focusManager = LocalFocusManager.current
    val label = stringResource(R.string.converter_send_label)
    var focused by remember { mutableStateOf(false) }
    // True until the field reacts to the tap that focused it, whose cursor belongs to the formatted text
    var justFocused by remember { mutableStateOf(false) }
    var selection by remember { mutableStateOf(TextRange.Zero) }
    val formatted = remember(amountInput, locale) { amountInput.formatAmountInput(locale) }
    val placeholder = remember(locale) { BigDecimal.ZERO.formatAmount(locale) }
    // The raw text while typing, so the cursor never jumps; formatted otherwise
    val value = if (focused) {
        TextFieldValue(
            amountInput,
            selection
        )
    } else {
        TextFieldValue(formatted, TextRange(formatted.length))
    }
    val style = MaterialTheme.typography.displaySmall

    AmountCard(
        label = label,
        currency = currency,
        onCurrencyClick = onCurrencyClick,
        modifier = modifier.border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium)
    ) {
        BasicTextField(
            value = value,
            onValueChange = { new ->
                val wasJustFocused = justFocused
                justFocused = false
                if (wasJustFocused && new.text == formatted && new.text != amountInput) return@BasicTextField
                selection = new.selection
                if (new.text != amountInput) onAmountChange(new.text)
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged {
                    if (it.isFocused && !focused) {
                        selection = TextRange(amountInput.length)
                        justFocused = true
                    }
                    focused = it.isFocused
                }
                .semantics { contentDescription = label },
            textStyle = style.copy(color = colors.onSurface),
            singleLine = true,
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            decorationBox = { innerTextField ->
                Box {
                    if (value.text.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = style,
                            color = colors.onSurfaceVariant
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

@Composable
internal fun ReceiveAmountCard(state: ConverterState, onCurrencyClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    val error = state.conversionError
    val rate = state.rate
    val rateText = remember(rate, locale) { rate?.formatRate(locale) }
    val result = state.result
    // Without a result or an error the amount is empty, so zero shows as a placeholder
    val resultText = remember(result, locale) { (result ?: BigDecimal.ZERO).formatAmount(locale) }

    AmountCard(
        label = stringResource(R.string.converter_receive_label),
        currency = state.to,
        onCurrencyClick = onCurrencyClick,
        modifier = modifier.background(colors.surfaceContainer, MaterialTheme.shapes.medium),
        footer = {
            if (error == null && rateText != null) {
                Text(
                    text = stringResource(R.string.converter_rate_line, state.from, rateText, state.to),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    ) {
        if (error != null) {
            Text(
                text = error.message(LocalResources.current),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.error
            )
        } else {
            BasicText(
                text = resultText,
                style = MaterialTheme.typography.displaySmall.copy(
                    color = if (result == null) colors.onSurfaceVariant else colors.onSurface
                ),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 34.sp)
            )
        }
    }
}

@Composable
private fun AmountCard(
    label: String,
    currency: String,
    onCurrencyClick: () -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
    amount: @Composable () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) { amount() }
            CurrencyButton(label = label, currency = currency, onClick = onCurrencyClick)
        }
        footer()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyButton(label: String, currency: String, onClick: () -> Unit) {
    val description = stringResource(R.string.converter_currency_button, label, currency)
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = description },
        contentPadding = ButtonDefaults.TextButtonContentPadding
    ) {
        Text(
            text = currency,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary
        )
        ExposedDropdownMenuDefaults.TrailingIcon(expanded = false, modifier = Modifier.size(20.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun AmountCardsPreview() {
    FxWatchTheme {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SendAmountCard(amountInput = "100", currency = "USD", onAmountChange = {}, onCurrencyClick = {})
            ReceiveAmountCard(state = previewResultState, onCurrencyClick = {})
            ReceiveAmountCard(state = previewConversionErrorState, onCurrencyClick = {})
        }
    }
}
