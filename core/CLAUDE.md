# core

Decisions for the `:core:*` modules. Global rules are in the root `CLAUDE.md`.

## :core:domain (`com.dev.fxwatch.core.domain`)

Models mirror the API objects but are not DTOs; parsing belongs to the data layer. Use cases: one class per action, with a single `operator fun invoke`.

- **Cached results:** `RatesRepository` returns `DomainResult<Cached<T>>`. `Cached.refreshError` is set when the network refresh failed and the cache was served, so the UI can warn without losing the data. `Failure` means there was no cache either.
- **Errors:** use `DomainResult`, not `kotlin.Result`, which only carries an untyped `Throwable`. Repositories return `DomainResult` and don't throw for expected failures. Only the data layer maps exceptions (`IOException`, HTTP codes) to `DomainError.Data`, and never with `runCatching`, which swallows `CancellationException`: rethrow it. Programming errors (e.g. rates with mixed bases) still throw (`require`).
- **Adding a `DomainError` breaks every exhaustive `when` on it.** This is intended: the compiler points to every place that must handle the new case.
- **Money is `BigDecimal`, dates are `java.time.LocalDate`.** `ConvertAmountUseCase` divides with `MathContext.DECIMAL64` (16 significant digits, `HALF_EVEN`). Rounding for display belongs to presentation, not the domain.
- **`RateHistory.changePercent`** compares the first and last points with `DECIMAL64`. It is `null` with fewer than two points or a zero first rate.
- **`ConvertAmountUseCase` is pure and synchronous.** It takes the rates as a parameter, so the converter loads them once and recomputes on every keystroke. Neither currency has to be the base: it goes through a cross rate, with the base counting as rate 1.
- **"Today" is injected:** `GetRateHistoryUseCase` takes a `java.time.Clock` with no default value, bound by `ClockModule`. The binding is unscoped so each injection picks up the current system time zone.
- **Currency names follow the device language:** `GetCurrenciesUseCase` takes a `Provider<Locale>` (bound by `LocaleModule`, unscoped) and reads it on every call. Only `FIAT` names are replaced, by `java.util.Currency` names with a capital first letter. Unknown codes, or names equal to the code, keep the API name. Tests that don't check names use `CurrencyType.OTHER`, so they don't depend on the JDK or device names.
- **`MatchesCurrencyQueryUseCase`** is the currency search: code or name contains the query, ignoring case, accents (NFD) and surrounding spaces. A blank query matches everything. It filters in memory, because Room doesn't know the localized names.
- `kotlinx-coroutines-core` is `api`, because `Flow` is part of the public API.
- `javax.inject` is `api` and is the only DI dependency. The `@IoDispatcher` and `@DefaultDispatcher` qualifiers live in `di/`, visible to features and data; their bindings live in `:core:data`.

## :core:testing (`com.dev.fxwatch.core.testing`)

- The fakes have their own tests (`FakeRatesRepositoryTest`), because other tests rely on them honoring the repository contracts. Update those tests when a fake changes.

## :core:network (`com.dev.fxwatch.core.network`)

- `retrofit` and `kotlinx-serialization-json` are `api`: `FrankfurterApi` throws `HttpException` and the DTOs are `@Serializable`.
- Rates are `BigDecimal` read from the literal JSON number (`BigDecimalSerializer`), never through `Double`.
- The base URL is `BuildConfig.FRANKFURTER_BASE_URL`. Body logging is added only in debug builds.
- The serialization plugin is applied with `pluginManager.apply(...)` after the `plugins {}` block, because it's only on the classpath through build-logic.

## :core:database (`com.dev.fxwatch.core.database`)

- One Room database for rates, currencies and favorites. `rates` holds both the latest rates and the history (PK `base, quote, date`).
- `LocalDate` and `BigDecimal` are stored as text. Never use `REAL` for money.
- Schemas are exported to `core/database/schemas/` and committed. There is no `fallbackToDestructiveMigration`, because favorites are user data: every version bump needs a migration.
- `room-runtime` is `api`, because `:core:data` runs transactions on `FxWatchDatabase`.

## :core:data (`com.dev.fxwatch.core.data`)

- Only this module sees DTOs and entities. Mappers, repositories and modules are `internal`, except `RepositoryModule`: it is public so `:app` tests can name it in `@TestInstallIn(replaces)`, and its `@Binds` stay `internal`.
- `dataCall` (`error/`) is the only place that maps exceptions to `DomainError.Data`.
- `OfflineFirstRatesRepository` always tries the network first and always answers from Room.
- `RoomFavoritesRepository` maps every write failure to `Storage` and applies `distinctUntilChanged()`, because Room re-emits after an ignored insert. Read failures propagate to the collector.
- Tests run on Robolectric with an in-memory database: `setQueryCoroutineContext(testDispatcher)` plus `allowMainThreadQueries()`, and a `FakeFrankfurterApi`. Closing the database cancels Room's scope instead of failing the write, so write-failure tests use a DAO fake that throws `SQLiteException`.

## :core:designsystem (`com.dev.fxwatch.core.designsystem`)

- **Light theme only, no dynamic color.** `FxWatchTheme` uses `lightColorScheme` with the FxWatch palette (seed `#006A60`); roles outside the palette keep Material defaults, except `background`/`onBackground`, which take the `surface`/`onSurface` values so every `Scaffold` uses the design background `#F4FBF8`. Don't add `darkColorScheme` or `dynamicLightColorScheme` without an approved palette.
- **"Up" is `FxWatchTheme.extendedColors.success`** (`#146C2E`), exposed through `LocalExtendedColors`, because Material 3 has no such role. "Down" is `colorScheme.error`. Don't reuse `tertiary` for it.
- **Inter is bundled** as static TTFs in `res/font` (OFL, `LICENSE-Inter.txt`), so it works offline and in previews. Every `Typography` style uses it. The design changes only `displaySmall` (34 sp, 600, tabular figures with `tnum`, which the TTFs include), `headlineSmall` (24 sp, 600), `titleMedium` (15 sp, 500), `titleSmall` (13 sp, 500) and `bodyMedium` (13 sp, 400).
- Shapes: `small = 8.dp` (chips), `medium = 16.dp` (cards); buttons keep the Material 3 full shape.
- Theme values are `internal`; only `FxWatchTheme`, `ExtendedColors`, `LocalExtendedColors` and the components are public.
- Components (`component/`) are stateless and don't validate: features own the logic. Each one has a `@Preview` wrapped in `FxWatchTheme`. Add a component only when a feature uses it. Components that need domain models stay in their feature (`RateRow`).
- `FxWatchTopBar` shows the back arrow only when `onBack` isn't `null`. Its title is `headlineSmall`, and 4 dp of extra start padding on top of `TopAppBar`'s 16 dp give the design's 20 dp margin.
- `FxWatchFilterChip` is the only chip style (rates filters, detail periods, converter quick amounts): 8 dp radius, `secondaryContainer` when selected, transparent with an `outline` border otherwise, no check icon. Callers set a height other than the default 32 dp.
- There is no shared text field: the converter amount is a `BasicTextField` in its `AmountCard`, and the rates search has its own `CurrencySearchField`. Each has a single consumer.
- The module has no `strings.xml`, so the `ErrorState` retry label ("Reintentar") and the `FxWatchTopBar` back description ("Volver") are inline.
