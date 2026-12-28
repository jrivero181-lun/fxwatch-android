package com.dev.fxwatch.feature.converter

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.test.platform.app.InstrumentationRegistry
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme
import java.math.BigDecimal
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ConverterScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<ConverterIntent>()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val locale: Locale get() = context.resources.configuration.locales[0]

    private fun text(id: Int, vararg args: Any): String = context.getString(id, *args)

    private val sendLabel get() = text(R.string.converter_send_label)
    private val receiveLabel get() = text(R.string.converter_receive_label)

    private fun rateLine(state: ConverterState) =
        text(R.string.converter_rate_line, state.from, checkNotNull(state.rate).formatRate(locale), state.to)

    private fun setScreen(state: ConverterState) {
        composeRule.setContent {
            FxWatchTheme {
                ConverterScreen(state = state, snackbarHostState = SnackbarHostState(), onIntent = { intents += it })
            }
        }
    }

    @Test
    fun theAmountHasTwoDecimalsWithoutFocusAndTheTypedTextWithFocus() {
        setScreen(previewResultState)
        val field = composeRule.onNodeWithContentDescription(sendLabel)

        field.assertTextEquals("100".formatAmountInput(locale))

        field.performClick()

        field.assertTextEquals("100")
    }

    @Test
    fun tappingTheFormattedAmountPutsTheCursorAtTheEndOfTheTypedText() {
        val amountInput = "1000.5"
        setScreen(previewResultState.copy(amountInput = amountInput))
        val field = composeRule.onNodeWithContentDescription(sendLabel)

        field.performClick()

        field.assert(
            SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(amountInput.length))
        )
    }

    @Test
    fun openingTheCurrencySheetClearsTheAmountFocus() {
        setScreen(previewResultState)
        val field = composeRule.onNodeWithContentDescription(sendLabel)
        field.performClick()

        composeRule.onNodeWithContentDescription(text(R.string.converter_currency_button, receiveLabel, "COP"))
            .performClick()

        field.assertIsNotFocused()
    }

    @Test
    fun typingAnAmountSendsAmountChanged() {
        setScreen(previewResultState)

        composeRule.onNodeWithContentDescription(sendLabel).performTextReplacement("25")

        assertEquals(listOf(ConverterIntent.AmountChanged("25")), intents)
    }

    @Test
    fun theSwapButtonSendsSwapCurrencies() {
        setScreen(previewResultState)

        composeRule.onNodeWithContentDescription(text(R.string.converter_swap)).performClick()

        assertEquals(listOf(ConverterIntent.SwapCurrencies), intents)
    }

    @Test
    fun aQuickAmountSendsSelectQuickAmount() {
        setScreen(previewResultState)

        composeRule.onNodeWithText(500.formatQuickAmount(locale)).performClick()

        assertEquals(listOf(ConverterIntent.SelectQuickAmount(500)), intents)
    }

    @Test
    fun choosingTheTargetCurrencyInTheSheetSendsSelectTo() {
        setScreen(previewResultState)

        composeRule.onNodeWithContentDescription(text(R.string.converter_currency_button, receiveLabel, "COP"))
            .performClick()
        composeRule.onNodeWithText(text(R.string.converter_receive_picker_title)).assertExists()
        composeRule.onNodeWithText("EUR").performClick()

        assertEquals(listOf(ConverterIntent.SelectTo("EUR")), intents)
        composeRule.onNodeWithText(text(R.string.converter_receive_picker_title)).assertDoesNotExist()
    }

    @Test
    fun choosingTheSourceCurrencyInTheSheetSendsSelectFrom() {
        setScreen(previewResultState)

        composeRule.onNodeWithContentDescription(text(R.string.converter_currency_button, sendLabel, "USD"))
            .performClick()
        composeRule.onNodeWithText("GBP").performClick()

        assertEquals(listOf(ConverterIntent.SelectFrom("GBP")), intents)
    }

    @Test
    fun anEmptyAmountShowsAZeroResultAndKeepsTheRateLine() {
        setScreen(previewEmptyAmountState)

        // The placeholder of the empty field and the result
        composeRule.onAllNodesWithText(BigDecimal.ZERO.formatAmount(locale)).assertCountEquals(2)
        composeRule.onNodeWithText(rateLine(previewEmptyAmountState)).assertExists()
    }

    @Test
    fun aConversionErrorReplacesTheResultAndTheRateLine() {
        setScreen(previewConversionErrorState)

        composeRule.onNodeWithText(text(R.string.converter_error_rate_unavailable, "JPY")).assertExists()
        composeRule.onNodeWithText(rateLine(previewResultState)).assertDoesNotExist()
        composeRule.onNodeWithText(BigDecimal.ZERO.formatAmount(locale)).assertDoesNotExist()
    }
}
