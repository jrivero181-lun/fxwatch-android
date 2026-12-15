# FxWatch

[![CI](https://github.com/jrivero181-lun/fxwatch-android/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/jrivero181-lun/fxwatch-android/actions/workflows/ci.yml)

An Android app for tracking exchange rates and converting currencies, built with Kotlin, Jetpack Compose and a modular Clean Architecture.

> **Status: in development.** The domain and data layers, the design system and the currency converter (MVI) are in place. The rates screen, navigation and wiring the screens into the app are next.

## Roadmap

- [x] Domain models, repository contracts and use cases
- [x] Shared test fakes
- [x] Hilt foundation with KSP
- [x] CI with static analysis, unit tests and debug build
- [x] Network, local storage and the offline-first rates repository
- [x] Favorites repository
- [x] Design system (theme, Inter typography, shared components)
- [x] Converter screen (MVI)
- [ ] Rates screen (MVVM + UDF), rate history and navigation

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
| `:app` | Integrates features and data, assembles the DI graph | Placeholder UI |
| `:feature:rates` | Exchange rates screen (MVVM + UDF) | Planned |
| `:feature:converter` | Currency converter screen (MVI) | Done, not yet in `:app` |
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
- **Deterministic tests:** `Clock` and dispatchers are injected, and unit tests use fakes without Hilt.

## Getting started

Requires JDK 17+ and Android SDK 37. Gradle provisions its JDK 25 daemon automatically. The app targets Android 8.0 (API 26) and later.

```bash
git clone https://github.com/jrivero181-lun/fxwatch-android.git
cd fxwatch-android
./gradlew assembleDebug
```

Run the quality checks and unit tests:

```bash
./gradlew ktlintCheck detekt testDebugUnitTest
```

On Windows PowerShell, use `.\gradlew.bat`.
