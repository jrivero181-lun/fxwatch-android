package com.dev.fxwatch.feature.rates.list

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.feature.rates.R
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RatesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val filters = mutableListOf<RatesFilter>()
    private val queries = mutableListOf<String>()
    private val toggles = mutableListOf<String>()

    private fun text(id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun rateItem(
        code: String = "EUR",
        name: String = "Euro",
        rate: String = "0.92",
        isFavorite: Boolean = false
    ) = RateItem(code, name, BigDecimal(rate), isFavorite)

    private fun loadedState(
        rates: List<RateItem> = listOf(rateItem()),
        filter: RatesFilter = RatesFilter.ALL,
        favoriteError: DomainError? = null
    ) = RatesUiState(isLoading = false, rates = rates, filter = filter, favoriteError = favoriteError)

    private fun setScreen(state: RatesUiState, query: String = "") {
        composeRule.setContent {
            FxWatchTheme {
                RatesScreen(
                    state = state,
                    query = query,
                    onQueryChange = { queries += it },
                    onFilterSelected = { filters += it },
                    onRefresh = {},
                    onRetry = {},
                    onToggleFavorite = { toggles += it },
                    onRateClick = {}
                )
            }
        }
    }

    @Test
    fun tappingTheFavoritesChipSelectsThatFilter() {
        setScreen(loadedState())

        composeRule.onNodeWithText(text(R.string.rates_filter_favorites)).performClick()

        assertEquals(listOf(RatesFilter.FAVORITES), filters)
    }

    @Test
    fun typingInTheSearchFieldSendsTheQuery() {
        setScreen(loadedState())

        composeRule.onNodeWithContentDescription(text(R.string.rates_search_label)).performTextInput("peso")

        assertEquals(listOf("peso"), queries)
    }

    @Test
    fun tappingAStarTogglesThatCurrency() {
        setScreen(loadedState(rates = listOf(rateItem(code = "COP", name = "Peso colombiano"))))

        composeRule.onNodeWithContentDescription(text(R.string.rates_add_favorite, "COP")).performClick()

        assertEquals(listOf("COP"), toggles)
    }

    @Test
    fun aSearchWithoutResultsShowsTheSearchMessage() {
        setScreen(loadedState(rates = emptyList()), query = " zzz ")

        composeRule.onNodeWithText(text(R.string.rates_empty_search, "zzz")).assertExists()
        composeRule.onNodeWithText(text(R.string.rates_empty_favorites)).assertDoesNotExist()
    }

    @Test
    fun theFavoritesFilterWithoutFavoritesShowsTheFavoritesMessage() {
        setScreen(loadedState(rates = emptyList(), filter = RatesFilter.FAVORITES))

        composeRule.onNodeWithText(text(R.string.rates_empty_favorites)).assertExists()
    }

    @Test
    fun theFavoritesFilterWithAFavoriteErrorShowsOnlyTheBanner() {
        setScreen(loadedState(rates = emptyList(), filter = RatesFilter.FAVORITES, favoriteError = DomainError.Storage))

        composeRule.onNodeWithText(text(R.string.rates_empty_favorites)).assertDoesNotExist()
        val storage = text(R.string.rates_error_storage)
        composeRule.onNodeWithText(text(R.string.rates_favorite_error, storage)).assertExists()
    }
}
