package com.dev.fxwatch.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.dev.fxwatch.feature.converter.ConverterRoute
import com.dev.fxwatch.feature.rates.detail.RateDetailRoute
import com.dev.fxwatch.feature.rates.list.RatesRoute

@Composable
fun FxWatchNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(navController = navController, startDestination = Rates, modifier = modifier) {
        composable<Rates> { entry ->
            RatesRoute(onRateClick = { code -> entry.ifResumed { navController.navigate(RateDetail(code)) } })
        }
        composable<Converter> {
            ConverterRoute()
        }
        composable<RateDetail> { entry ->
            RateDetailRoute(
                quote = entry.toRoute<RateDetail>().quote,
                onBack = { entry.ifResumed { navController.popBackStack() } },
                onConvert = { code -> entry.ifResumed { navController.navigate(ConvertTo(code)) } }
            )
        }
        composable<ConvertTo> { entry ->
            ConverterRoute(
                initialTo = entry.toRoute<ConvertTo>().to,
                onBack = { entry.ifResumed { navController.popBackStack() } }
            )
        }
    }
}

// A second tap during a transition reaches an entry that is no longer resumed.
private inline fun NavBackStackEntry.ifResumed(action: () -> Unit) {
    if (lifecycle.currentState == Lifecycle.State.RESUMED) action()
}
