package com.dev.fxwatch.feature.rates.detail

import app.cash.turbine.test
import com.dev.fxwatch.core.domain.model.HistoryPeriod
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.usecase.GetRateHistoryUseCase
import com.dev.fxwatch.core.testing.MainDispatcherRule
import com.dev.fxwatch.core.testing.repository.FakeRatesRepository
import com.dev.fxwatch.core.testing.repository.FakeRatesRepository.HistoryRequest
import com.dev.fxwatch.feature.rates.DelayedRatesRepository
import com.dev.fxwatch.feature.rates.rateHistory
import com.dev.fxwatch.feature.rates.ratePoint
import com.dev.fxwatch.feature.rates.today
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RateDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val weekPoints = arrayOf(ratePoint(daysAgo = 5, value = "1.05"), ratePoint(value = "1.1"))
    private val monthPoints = arrayOf(ratePoint(daysAgo = 20, value = "1.0"), *weekPoints)
    private val yearPoints = arrayOf(ratePoint(daysAgo = 200, value = "0.9"), *monthPoints)

    private val fake = FakeRatesRepository().apply { history = rateHistory(*yearPoints) }
    private val rates = DelayedRatesRepository(fake)
    private val clock = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)

    private fun viewModel() = RateDetailViewModel("COP", GetRateHistoryUseCase(rates, clock))

    @Test
    fun `starts loading a month of USD against the quote`() = runTest {
        viewModel().state.test {
            assertEquals(RateDetailUiState(quote = "COP"), awaitItem())
            assertEquals(
                RateDetailUiState(quote = "COP", isLoading = false, history = rateHistory(*monthPoints)),
                awaitItem()
            )
        }
        assertEquals(HistoryRequest("USD", "COP", today.minusDays(30), today), fake.lastHistoryRequest)
    }

    @Test
    fun `selecting a period loads its range`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.state.test {
            assertEquals(HistoryPeriod.MONTH, awaitItem().period)

            viewModel.onPeriodSelected(HistoryPeriod.YEAR)
            val loading = RateDetailUiState(quote = "COP", period = HistoryPeriod.YEAR)
            assertEquals(loading, awaitItem())
            assertEquals(loading.copy(isLoading = false, history = rateHistory(*yearPoints)), awaitItem())
        }
        assertEquals(HistoryRequest("USD", "COP", today.minusDays(365), today), fake.lastHistoryRequest)
    }

    @Test
    fun `selecting the active period does nothing`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        val before = viewModel.state.value

        viewModel.onPeriodSelected(HistoryPeriod.MONTH)

        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun `a slow answer never replaces the last selected period`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        rates.latency = 1_000
        viewModel.onPeriodSelected(HistoryPeriod.YEAR)
        runCurrent()
        rates.latency = 10
        viewModel.onPeriodSelected(HistoryPeriod.WEEK)
        advanceUntilIdle()

        assertEquals(HistoryPeriod.WEEK, viewModel.state.value.period)
        assertEquals(rateHistory(*weekPoints), viewModel.state.value.history)
    }

    @Test
    fun `refreshError stays next to the history until a successful load`() = runTest {
        fake.refreshError = DomainError.Network
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(DomainError.Network, viewModel.state.value.refreshError)
        assertEquals(rateHistory(*monthPoints), viewModel.state.value.history)

        fake.refreshError = null
        viewModel.onPeriodSelected(HistoryPeriod.WEEK)
        advanceUntilIdle()

        assertNull(viewModel.state.value.refreshError)
    }

    @Test
    fun `retrying loads the selected period once the load error is gone`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        fake.error = DomainError.Server(503)
        viewModel.onPeriodSelected(HistoryPeriod.WEEK)
        advanceUntilIdle()
        assertEquals(
            RateDetailUiState(
                quote = "COP",
                period = HistoryPeriod.WEEK,
                isLoading = false,
                loadError = DomainError.Server(503)
            ),
            viewModel.state.value
        )

        fake.error = null
        viewModel.onRetry()
        advanceUntilIdle()

        assertNull(viewModel.state.value.loadError)
        assertEquals(rateHistory(*weekPoints), viewModel.state.value.history)
    }
}
