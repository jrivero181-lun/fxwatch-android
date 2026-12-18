package com.dev.fxwatch.feature.converter

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

@Composable
fun ConverterRoute(modifier: Modifier = Modifier, initialTo: String? = null, onBack: (() -> Unit)? = null) {
    val viewModel = hiltViewModel<ConverterViewModel, ConverterViewModel.Factory> { it.create(initialTo) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val resources = LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    is ConverterEffect.ShowRefreshError -> this@repeatOnLifecycle.launch {
                        val message = effect.error.message(resources)
                        snackbarHostState.showSnackbar(resources.getString(R.string.converter_refresh_error, message))
                    }
                    ConverterEffect.HideKeyboard -> focusManager.clearFocus()
                }
            }
        }
    }

    ConverterScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
        modifier = modifier,
        onBack = onBack
    )
}
