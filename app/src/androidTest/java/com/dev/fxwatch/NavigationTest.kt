package com.dev.fxwatch

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.dev.fxwatch.feature.converter.R as ConverterR
import com.dev.fxwatch.feature.rates.R as RatesR
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class NavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun text(id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    private val ratesTitle get() = text(RatesR.string.rates_title)
    private val ratesTab get() = text(R.string.nav_rates)
    private val converterTab get() = text(R.string.nav_converter)
    private val sendLabel get() = text(ConverterR.string.converter_send_label)
    private val back = "Volver"

    // "Convertir" is both the converter tab and its title, so tabs are found as selectable nodes
    private fun tab(label: String) = composeRule.onNode(hasText(label) and isSelectable())

    private fun detailTitle(quote: String) = text(RatesR.string.rate_detail_title, quote)

    private fun openDetail(quote: String) {
        composeRule.onNodeWithText(quote).performClick()
        composeRule.onNodeWithText(detailTitle(quote)).assertExists()
    }

    @Test
    fun opensOnRatesAndTheBottomBarSwitchesToConverterAndBack() {
        composeRule.onNodeWithText(ratesTitle).assertExists()

        tab(converterTab).performClick()
        composeRule.onNodeWithText(sendLabel).assertExists()

        tab(ratesTab).performClick()
        composeRule.onNodeWithText(ratesTitle).assertExists()
    }

    @Test
    fun theListShowsEurAndLeavesOutTheUsdBase() {
        composeRule.onNodeWithText("EUR").assertExists()
        composeRule.onNodeWithText("USD").assertDoesNotExist()
    }

    @Test
    fun aRateOpensItsDetailWithoutBottomBarAndBackReturnsToTheList() {
        openDetail("GBP")
        tab(ratesTab).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(back).performClick()

        composeRule.onNodeWithText(ratesTitle).assertExists()
    }

    @Test
    fun aDoubleTapOnBackFromTheDetailKeepsTheList() {
        openDetail("GBP")

        composeRule.onNodeWithContentDescription(back).performTouchInput {
            click()
            click()
        }

        composeRule.onNodeWithText(ratesTitle).assertExists()
    }

    @Test
    fun convertFromTheDetailOpensTheConverterToThatCurrencyAndBackReturnsToTheDetail() {
        openDetail("GBP")

        composeRule.onNodeWithText(text(RatesR.string.rate_detail_convert)).performClick()

        val receiveLabel = text(ConverterR.string.converter_receive_label)
        val to = text(ConverterR.string.converter_currency_button, receiveLabel, "GBP")
        composeRule.onNodeWithContentDescription(to).assertExists()

        composeRule.onNodeWithContentDescription(back).performClick()
        composeRule.onNodeWithText(detailTitle("GBP")).assertExists()
    }

    @Test
    fun theConverterTabKeepsItsAmountAfterVisitingRates() {
        tab(converterTab).performClick()
        composeRule.onNodeWithContentDescription(sendLabel).performTextReplacement("25")

        tab(ratesTab).performClick()
        tab(converterTab).performClick()

        // Without focus the amount is formatted with the device separators
        composeRule.onNodeWithContentDescription(sendLabel).assert(hasText("25", substring = true))
    }
}
