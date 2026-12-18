package com.dev.fxwatch.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dev.fxwatch.R
import kotlinx.serialization.Serializable

@Serializable
data object Rates

@Serializable
data object Converter

@Serializable
data class RateDetail(val quote: String)

@Serializable
data class ConvertTo(val to: String)

enum class TopLevelDestination(val route: Any, @param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    RATES(Rates, R.string.nav_rates, R.drawable.ic_rates),
    CONVERTER(Converter, R.string.nav_converter, R.drawable.ic_converter)
}
