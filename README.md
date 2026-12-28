# FxWatch

[![CI](https://github.com/jrivero181-lun/fxwatch-android/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/jrivero181-lun/fxwatch-android/actions/workflows/ci.yml)

An Android app for tracking exchange rates and converting currencies, built with Kotlin, Jetpack Compose and a modular Clean Architecture.

> **Status: in development.** The rates list with search, favorites filter and history (MVVM + UDF), the currency converter (MVI) and the navigation between them are in place, on top of an offline-first data layer, with the design layouts and a USD base.

## Screenshots

| Rates and favorites | Rate history | Converter |
|---|---|---|
| <img src="docs/screenshots/rates.webp" width="260" alt="Rates list with search, filters and favorites"> | <img src="docs/screenshots/rate-detail.webp" width="260" alt="USD to COP history with periods and chart"> | <img src="docs/screenshots/converter.webp" width="260" alt="Converter from 100 USD to COP with quick amounts"> |

## Roadmap

- [x] Domain models, repository contracts and use cases
- [x] Shared test fakes
- [x] Hilt foundation with KSP
- [x] CI with static analysis, unit tests and debug build
- [x] Network, local storage and the offline-first rates repository
- [x] Favorites repository
- [x] Design system (theme, Inter typography, shared components)
- [x] Converter screen (MVI)
- [x] Rates screen (MVVM + UDF), rate history and navigation
- [x] Redesign of rates and converter: USD base, localized currency names, currency search and favorites filter in the rates list, quick amounts and a currency sheet in the converter, and the screen layouts of the design

### Next

Planned for future specs, not scheduled yet:

- [ ] Fix the known bugs before the new features: converter precision with very large amounts, and favorites read errors mapped in `RatesViewModel` instead of the data layer
- [ ] Pagination of the rates list in pages of 15 to 20 items: through the API if it supports it, locally otherwise. Check first whether it pays off: the list has about 170 currencies and `LazyColumn` only composes the visible rows
- [ ] The rates search (`MatchesCurrencyQueryUseCase`) in the converter currency sheet
- [ ] Favorites screen, opened from an icon in the rates top bar
- [ ] Smoother loading and search: cached data first, skeletons instead of a spinner
- [ ] Baseline Profile for startup and list scrolling
- [ ] Daily change and last update date of the rates in the list
- [ ] Inline texts of `:core:designsystem` ("Volver", "Reintentar") moved to string resources
- [ ] Also left out of spec 05:
  - Selectable base currency
  - Toggling favorites from the rate detail
  - Chart gestures, axes and markers
  - Dark theme and dynamic color
  - State restored after process death, and deep links
  - Reactive rates, cache TTL and WorkManager refresh
  - Instrumented tests in CI

## Tech stack

- **UI:** Jetpack Compose, Material 3, Inter
- **Async:** Kotlin Coroutines, Flow
- **Network:** Retrofit, OkHttp, kotlinx.serialization ([Frankfurter API v2](https://frankfurter.dev))
- **Storage:** Room
- **DI:** Hilt with KSP
- **Testing:** JUnit, MockK, Turbine, Robolectric, hand-written fakes
- **Quality:** ktlint, detekt, Android Lint, GitHub Actions
- **Build:** AGP 9 with built-in Kotlin, convention plugins, version catalog, configuration cache

## Architecture

```text
:app → :feature:* → :core:domain ← :core:data ← :app
        :feature:* → :core:designsystem
                                     :core:data → :core:network, :core:database
```

| Module | Responsibility | Status |
| --- | --- | --- |
| `:app` | Integrates features and data, assembles the DI graph, owns navigation | Done |
| `:feature:rates` | Rates list and rate history detail (MVVM + UDF) | Done |
| `:feature:converter` | Currency converter screen (MVI) | Done |
| `:core:domain` | Models, repository contracts and use cases in pure Kotlin | Done |
| `:core:data` | Repository implementations, mappers and error mapping | Done |
| `:core:network` | Frankfurter API client and DTOs | Done |
| `:core:database` | Room database for rates, currencies and favorites | Done |
| `:core:designsystem` | `FxWatchTheme`, Inter typography and shared Compose components | Done |
| `:core:testing` | Shared fakes and test utilities | Done |
| `build-logic` | Gradle convention plugins | Done |

### Key decisions

- **Framework-free domain:** `:core:domain` has no Android or Hilt dependency, so it is tested on the JVM.
- **Typed errors:** repositories return `DomainResult` instead of throwing for expected failures.
- **Offline-first:** Room is the source of truth. Each request refreshes from the network and answers from Room, and a failed refresh still serves the cache along with its error.
- **Precise money:** amounts use `BigDecimal`, and display rounding belongs to presentation.
- **Pure conversion:** rates are loaded once and the converter can recompute on every keystroke.
- **MVI converter:** a pure reducer turns each intent or load result into a new state plus one-off effects, so it is tested without coroutines.
- **Type-safe navigation:** `:app` owns the `@Serializable` destinations and passes arguments and callbacks to the features, which never depend on Navigation.
- **Deterministic tests:** `Clock` and dispatchers are injected, and unit tests use fakes without Hilt.

### MVVM + UDF vs MVI

The two features use different presentation patterns on purpose, so they can be compared on the same data.

| | MVVM + UDF (`:feature:rates`) | MVI (`:feature:converter`) |
| --- | --- | --- |
| Event input | One ViewModel function per event (`onRefresh()`, `onToggleFavorite(code)`) | A single `onIntent(ConverterIntent)` entry point |
| State | One `StateFlow<UiState>`, built with `combine` and `stateIn` | One `StateFlow<ConverterState>`, updated only by the reducer |
| Where the logic lives | In the ViewModel, next to the coroutines | In a pure `ConverterReducer`; the ViewModel only loads data and dispatches |
| Warnings and effects | Warnings are state fields shown in a banner while the data is old | One-off effects (`ShowRefreshError` snackbar, `HideKeyboard`) through a `Channel` |
| Concurrency | Guards in the ViewModel: a running load ignores new ones, a new period cancels the old load, toggles run behind a `Mutex` | Loads run in the ViewModel; the reducer is synchronous and never races |
| Tests | ViewModel tests with `runTest`, Turbine and fakes | Plain JUnit reducer tests without coroutines, plus a few ViewModel tests |
| Number of files | Fewer types: `UiState` and the ViewModel | More types: contract (intents, actions, state, effects), reducer and ViewModel |
| When to choose it | Screens driven by data loading with few user interactions | Screens with many interactions on the same state, where every transition should be testable |

## Getting started

Requires JDK 17+ and Android SDK 37. Gradle provisions its JDK 25 daemon automatically. The app targets Android 8.0 (API 26) and later.

```bash
git clone https://github.com/jrivero181-lun/fxwatch-android.git
cd fxwatch-android
./gradlew assembleDebug
```

### Run the app

Open the project in Android Studio and run the `app` configuration on an emulator or device with API 26 or later. From the command line, with a device connected or an emulator running:

```bash
./gradlew installDebug
adb shell am start -n com.dev.fxwatch/.MainActivity
```

No API key is needed: the [Frankfurter API](https://frankfurter.dev) is public. The first launch needs a connection; after that, the app shows the saved rates offline.

The app opens on the rates list ("Inicio"). The bottom bar switches between the rates and the converter ("Convertir"), and a rate opens its history with a button to convert to that currency.

### Tests

Run the quality checks and unit tests:

```bash
./gradlew ktlintCheck detekt testDebugUnitTest
```

Run the instrumented tests on a connected device or emulator. They use fake repositories, so they don't need a network connection:

```bash
./gradlew connectedDebugAndroidTest
```

On Windows PowerShell, use `.\gradlew.bat`.
