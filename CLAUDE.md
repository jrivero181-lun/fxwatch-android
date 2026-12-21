# CLAUDE.md

Guidance for Claude Code in this repository. Layer details live in nested files, loaded when you work in that folder:

- [`core/CLAUDE.md`](core/CLAUDE.md): decisions for domain, testing, network, database, data and the design system.
- [`feature/CLAUDE.md`](feature/CLAUDE.md): ViewModel and screen rules, MVVM + UDF in rates, the MVI converter contract.
- [`build-logic/CLAUDE.md`](build-logic/CLAUDE.md): detekt setup and the JVM test alias.
- [`REVIEW.md`](REVIEW.md): what code review checks and how to write comments.

## Project state

Done: domain and fakes, Hilt (spec 01), offline-first rates repository (spec 02), favorites (spec 03), design system and MVI converter (spec 04), `:feature:rates` and navigation in `:app` (spec 05).

In progress: spec 06, the redesign of rates and converter, in three PRs. PR 1 (USD base and localized currency names) is done; PR 2 (rates list and detail) and PR 3 (converter and bottom bar) are next.

Next, for future specs (full list under "Next" in `README.md`): first the known bugs (converter precision, favorites errors mapped in `RatesViewModel`), then rates pagination (15 to 20 items, through the API or locally, if it pays off), currency search shared through a domain use case for the rates list and the converter dropdowns, a favorites screen opened from the rates top bar, smoother loading and search, a Baseline Profile, the last update date in the list, design system texts as resources, and layouts updated to the upcoming designs. The items left out of spec 05 are listed there too.

## Modules

- `:core:domain`, `:core:testing`: pure Kotlin/JVM (`fxwatch.jvm.library`). No Android.
- `:core:network`: Retrofit API, DTOs and `NetworkModule` (Hilt + kotlinx.serialization).
- `:core:database`: Room entities, DAOs, `FxWatchDatabase` and `DatabaseModule` (`fxwatch.android.room`).
- `:core:data`: mappers, `dataCall`, repositories and the `ClockModule`, `DispatchersModule`, `LocaleModule` and `RepositoryModule` bindings.
- `:core:designsystem`: `FxWatchTheme` and shared Compose components (`fxwatch.android.library` + `fxwatch.android.compose`).
- `:feature:converter`, `:feature:rates`: `fxwatch.android.feature` adds Compose, Hilt, `:core:domain`, `:core:designsystem` and, for tests, `:core:testing`.
- `:app`: `MainActivity` shows `FxWatchTheme { FxWatchApp() }`. `navigation/` owns the type-safe destinations, `FxWatchNavHost` and the bottom bar; features only get arguments and callbacks. Instrumented tests swap `RepositoryModule` for `FakeRepositoryModule` (`@TestInstallIn`).

Dependencies: `:app` → `:feature:*` → `:core:domain` ← `:core:data` ← `:app`, `:core:data` → `:core:network`, `:core:database`, and `:feature:*` → `:core:designsystem`. Domain depends on nothing. Features never see the data layer or each other. Network and database don't depend on domain or on each other.

New code goes in its module, not in `:app`. A new module needs a `build.gradle.kts` applying a convention plugin (plus `android { namespace }`) and an `include` in `settings.gradle.kts`.

## Build setup

The tooling is newer than most examples online:

- **AGP 9 with built-in Kotlin.** No `org.jetbrains.kotlin.android` plugin and no `kotlinOptions` block. Android modules apply AGP (plus `org.jetbrains.kotlin.plugin.compose`); only JVM modules apply `org.jetbrains.kotlin.jvm`.
- **Release minification is `optimization { enable = true }`**, not `isMinifyEnabled`/`proguardFiles`. R8 keep rules live in `app/src/main/keepRules/*.keep`; there is no `proguard-rules.pro`.
- **`compileSdk { version = release(37) }`**, targetSdk 37, minSdk 26 and Java 17, all in `build-logic` `AndroidConfig.kt`.
- **`build-logic/` is an included build** with the convention plugins. They reach the classpath through its `implementation` dependencies, so the root build file has no `apply false` entries; don't add them. Modules reference each other with type-safe accessors (`projects.core.domain`).
- **Version catalog only** (`gradle/libs.versions.toml`). Compose artifacts take their version from the BOM. Repositories are declared only in `settings.gradle.kts` (`FAIL_ON_PROJECT_REPOS`).
- **The configuration cache is on**, so build logic must stay compatible. Gradle 9.6.0 runs on a JDK 25 daemon provisioned by foojay.
- **ktlint follows `.editorconfig`** (`android_studio`); fix with `./gradlew ktlintFormat`. ktlint wants top-level `const val` in SCREAMING_CASE and detekt wants PascalCase, so use a `companion object` constant instead.

## Project rules

- **Clean Architecture:** `:core:domain` has no Android. `:feature:rates` uses MVVM + UDF and `:feature:converter` uses MVI.
- **Hilt with KSP, never kapt** (kapt breaks with AGP 9's built-in Kotlin). Hilt is applied only through `fxwatch.android.hilt`.
- **Constructor injection only.** `@Inject lateinit var` only in `@AndroidEntryPoint` and `@HiltAndroidTest` classes, which JUnit can't construct.
- Pure JVM modules use only `javax.inject` (`@Inject constructor`, `@Qualifier`): no `@Module`, `@InstallIn` or `@HiltViewModel`.
- Domain interfaces are bound with `@Binds` in the implementing module (`:core:data`), in an `@InstallIn(SingletonComponent::class)` module under `di/`. Features never bind them.
- Repositories and data sources are `@Singleton`; use cases are unscoped (stateless, cheap). ViewModel rules are in `feature/CLAUDE.md`.
- Inject anything nondeterministic or environment-specific, never create it inline: `Clock`, `Locale`, dispatchers (`@IoDispatcher`, `@DefaultDispatcher`), network clients, DataStore.
- **Tests:** every new domain class or ViewModel has tests (JUnit, MockK, Turbine, `runTest`). Prefer `:core:testing` fakes over mocks. Unit tests build classes by hand without Hilt; `@HiltAndroidTest` and `@TestInstallIn` are only for instrumented and UI tests.
- **Dependencies** only through the version catalog; plugins only through build-logic.
- **Commits** follow Conventional Commits (`feat:`, `fix:`, `test:`, `refactor:`, `docs:`, `chore:`).
- **Architectural decisions:** give a 3-line explanation for each one.

## Commands

Run from the repo root: `./gradlew` in Git Bash, `.\gradlew.bat` in PowerShell.

```
# before finishing
./gradlew ktlintCheck detekt testDebugUnitTest
# single instrumented test class
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.dev.fxwatch.ExampleInstrumentedTest
```
