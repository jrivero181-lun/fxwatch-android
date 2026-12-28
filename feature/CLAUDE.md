# feature

Rules for the `:feature:*` modules. Global rules are in the root `CLAUDE.md`.

## Common rules

- Features depend only on `:core:domain` and `:core:designsystem` (added by `fxwatch.android.feature`). They never see the data layer or each other; `:app` integrates them.
- ViewModels are `@HiltViewModel` with `@Inject constructor(useCases…)`. Features never depend on Navigation: `:app` owns the destinations and passes arguments and callbacks to each `XxxRoute`. They are obtained with `hiltViewModel()` in the screen's top-level `XxxRoute` composable and never passed further down.
- **Screen arguments use `@AssistedInject`**, the only exception to `@Inject constructor`: the ViewModel has an `@AssistedFactory` and the route passes the argument to `hiltViewModel`. `SavedStateHandle.toRoute()` would tie the feature to Navigation.
- `XxxScreen(state, …, callbacks)` has no state of its own and has `@Preview`s for its main states (loading, error, content). The only UI state allowed is purely visual and never reaches the ViewModel: focus, or which sheet is open.
- **One kind of content per screen file:** `XxxRoute.kt` is the host (ViewModel, state, effects; no layout), `XxxScreen.kt` is layout and its `@Preview`s, each component has its own file (`RateRow.kt`, `AmountCard.kt`), `XxxFormatting.kt` has number formatting and `DomainError` messages, and `XxxPreviewData.kt` has the `internal` preview data.
- `DomainError` becomes a message through an exhaustive `when` in the feature, without `else`, so a new error fails to compile until it has a text.
- Display rounding is `HALF_EVEN` with the device `Locale` separators. Amounts have 2 decimals; rates have 4, or 4 significant digits below 1. Per-currency decimals are not implemented.
- **UI tests** (`src/androidTest`) test `XxxScreen` with `createComposeRule`, without Hilt or a ViewModel, recording the callbacks.
- Tests build the ViewModel by hand with use cases over `:core:testing` fakes and `MainDispatcherRule`. Use `MainDispatcherRule(StandardTestDispatcher())` to observe intermediate states: with the default unconfined dispatcher, a load started in `init` finishes before the test can see `isLoading`.

## :feature:rates (MVVM + UDF, `com.dev.fxwatch.feature.rates`)

- **One `StateFlow<UiState>` per screen, events as functions, no effects channel.** Warnings are state fields shown in `WarningBanner`, so they stay visible while the data is old. The one exception is `RatesViewModel.query`, snapshot state (`mutableStateOf`) for the search field: a `StateFlow`, even a separate one, reaches the field a frame late through `collectAsStateWithLifecycle`, and an IME with composition can lose keystrokes. `RatesUiState.query` is the search already applied to `rates`, never read by the field.
- **`list/`:** `RatesViewModel` combines the load with the favorites through `stateIn(WhileSubscribed(5_000))`. The base is always USD. A new load is ignored while another one runs.
- **A failed refresh keeps the list:** with rates loaded the error goes to `refreshError`; `loadError` is only for an empty screen. `refreshError` is only about the rates, not the currency names.
- **Filter and search:** `state.rates` only holds the rows that pass both the `RatesFilter` and `MatchesCurrencyQueryUseCase`, locally and without debounce, favorites first. `loadError` and `refreshError` depend on the loaded rates, not the filtered ones. Filter and query survive refresh, retry and tab switches. The screen scrolls to the top when `state.filter` or `state.query` changes (so after the new rows arrive), with `requestScrollToItem` before layout; not on the first composition. The data status, banners and empty-list messages are `LazyColumn` items and only the search field and chips are a `stickyHeader`, so the rows keep room in landscape and pull to refresh still works.
- **Rates without a known currency are left out**, like in the converter: Room keeps the last rate of retired currencies.
- **Favorites can fail to read.** The flow is caught and shows the rates without favorites. `catch` ends it, so retry and refresh observe it again. Until then a toggle only observes it again: the stars are not reliable, and toggling would flip a stored favorite the user can't see. `ToggleFavoriteUseCase` also reads first and can throw, so `onToggleFavorite` catches it. Toggles run one at a time (`Mutex`), because the use case reads and then writes.
- **`detail/`:** selecting a period cancels the previous load, so an old answer never replaces the new one. Offline data may not cover the period, so the dates of the first and last points are shown next to the change.
- `RateChart` is a `Canvas` line placed by date. `Float` is used only for drawing coordinates.

## :feature:converter (MVI, `com.dev.fxwatch.feature.converter`)

- **Contract** in `ConverterContract.kt`. `ConverterIntent` (what the UI sends) is a subtype of `ConverterAction`, which also holds the load results (`LoadStarted`, `Loaded`, `LoadFailed`). The reducer has a single input, and the UI can't send internal actions.
- **`ConverterReducer.reduce(state, action): ConverterUpdate(state, effects)`** is pure: no `kotlinx.coroutines`, no `androidx`. It calls `ConvertAmountUseCase`, which is pure too. Its tests are plain JUnit with the real use case (no `runTest`), and they were written before the reducer.
- **`ConverterViewModel`** runs every action through the reducer, updates the state with `MutableStateFlow.update` and sends effects to a `Channel(BUFFERED)` exposed with `receiveAsFlow()`, which keeps them until the UI is `STARTED` again.
- **One load serves every pair:** `init` and `Retry` fetch the currencies and the USD rates in parallel (`async`); `ConvertAmountUseCase` handles cross rates. `Loaded` keeps only currencies with a rate, base included.
- **`amountInput` is the raw text**, so `10,` survives. It starts at `100`. Valid input: empty, or 1 to 12 integer digits, an optional `,` or `.` and up to 2 decimals. Invalid input is ignored, so there is no input error state.
- **`rate`** is what one unit of `from` is worth in `to`, computed with `ConvertAmountUseCase` on `Loaded`, `SelectFrom`, `SelectTo` and `SwapCurrencies`, even without an amount; typing doesn't change it. It is `null` without rates or with a `conversionError`.
- **Quick amounts** are `ConverterState.QuickAmounts` (50, 100, 500, 1000). `SelectQuickAmount` writes the amount and recalculates; `selectedQuickAmount` compares by value, so `100,00` selects 100.
- **Effects:** `ShowRefreshError` (snackbar, shown once) and `HideKeyboard` (after selecting or swapping currencies, or picking a quick amount). `ConverterRoute` collects them with `repeatOnLifecycle(STARTED)` and shows the snackbar in its own `launch`, so it doesn't block later effects.
- **`initialTo`** (`@Assisted`, nullable) sets the target currency when the converter is opened from a rate detail; `null` keeps USD→COP. `ConverterRoute` takes an optional `onBack` for the top bar arrow.
- **Screen:** `SendAmountCard` shows the raw text with focus and the amount with 2 decimals without it; the focus is local to the card. `ReceiveAmountCard` shows the result on one line (auto-sized), the rate line, or the `conversionError` instead of both; an empty amount still checks the pair, so zero (as a placeholder) only shows when it has a rate. Opening the currency sheet clears the field focus, and focusing the field puts the cursor at the end of the raw text. `CurrencyPickerSheet` is a `ModalBottomSheet`; which card opened it is `rememberSaveable` in `ConverterScreen`. The column scrolls and uses `imePadding`.
- **Formatting:** `ConverterFormatting.kt` repeats the rates `formatRate` rule, because features can't see each other. Move it to a shared place if a third consumer appears.
- State is not saved across process death: the converter restarts with 100 USD→COP (or USD→`initialTo`).
