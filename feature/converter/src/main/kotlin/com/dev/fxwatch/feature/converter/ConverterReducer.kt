package com.dev.fxwatch.feature.converter

import com.dev.fxwatch.core.domain.usecase.ConvertAmountUseCase
import javax.inject.Inject

class ConverterReducer @Inject constructor(private val convertAmount: ConvertAmountUseCase) {

    fun reduce(state: ConverterState, action: ConverterAction): ConverterUpdate = ConverterUpdate(state)
}
