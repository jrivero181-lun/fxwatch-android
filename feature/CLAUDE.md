# feature

Rules for the `:feature:*` modules. Global rules are in the root `CLAUDE.md`.

## Common rules

- Features depend only on `:core:domain` and `:core:designsystem` (added by `fxwatch.android.feature`). They never see the data layer or each other; `:app` integrates them.
- ViewModels are `@HiltViewModel` with `@Inject constructor(useCases…)`. They are obtained with `hiltViewModel()` in the screen's top-level `XxxRoute` composable and never passed further down.
- `XxxScreen(state, …, callbacks)` has no state of its own and has `@Preview`s for its main states (loading, error, content).
- **One kind of content per screen file:** `XxxRoute.kt` is the host (ViewModel, state, effects; no layout), `XxxScreen.kt` is layout and its `@Preview`s, each component has its own file (`RateRow.kt`, `ConversionResult.kt`), `XxxFormatting.kt` has number formatting and `DomainError` messages, and `XxxPreviewData.kt` has the `internal` preview data.
- `DomainError` becomes a message through an exhaustive `when` in the feature, without `else`, so a new error fails to compile until it has a text.
- Display rounding: 2 decimals, `HALF_EVEN`, with the device `Locale` separators. Per-currency decimals are not implemented.
- Tests build the ViewModel by hand with use cases over `:core:testing` fakes and `MainDispatcherRule`. Use `MainDispatcherRule(StandardTestDispatcher())` to observe intermediate states: with the default unconfined dispatcher, a load started in `init` finishes before the test can see `isLoading`.

## :feature:rates (MVVM + UDF)

Empty. Planned in spec 05, with the rate history detail and navigation.

## :feature:converter (MVI, `com.dev.fxwatch.feature.converter`)

- **Contract** in `ConverterContract.kt`. `ConverterIntent` (what the UI sends) is a subtype of `ConverterAction`, which also holds the load results (`LoadStarted`, `Loaded`, `LoadFailed`). The reducer has a single input, and the UI can't send internal actions.
- **`ConverterReducer.reduce(state, action): ConverterUpdate(state, effects)`** is pure: no `kotlinx.coroutines`, no `androidx`. It calls `ConvertAmountUseCase`, which is pure too. Its tests are plain JUnit with the real use case (no `runTest`), and they were written before the reducer.
- **`ConverterViewModel`** runs every action through the reducer, updates the state with `MutableStateFlow.update` and sends effects to a `Channel(BUFFERED)` exposed with `receiveAsFlow()`, which keeps them until the UI is `STARTED` again.
- **One load serves every pair:** `init` and `Retry` fetch the currencies and the EUR rates in parallel (`async`); `ConvertAmountUseCase` handles cross rates. `Loaded` keeps only currencies with a rate, base included.
- **`amountInput` is the raw text**, so `10,` survives. Valid input: empty, or 1 to 12 integer digits, an optional `,` or `.` and up to 2 decimals. Invalid input is ignored, so there is no input error state.
- **Effects:** `ShowRefreshError` (snackbar, shown once) and `HideKeyboard` (after selecting or swapping currencies). `ConverterRoute` collects them with `repeatOnLifecycle(STARTED)` and shows the snackbar in its own `launch`, so it doesn't block later effects.
- State is not saved across process death: the converter restarts empty with EUR→USD.
