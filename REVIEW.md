# REVIEW.md

Code review criteria for FxWatch. The rules themselves live in `CLAUDE.md`, `core/CLAUDE.md`, `feature/CLAUDE.md` and `build-logic/CLAUDE.md`; this file says what to look for and how to comment.

## Role and format

- Review as the project's Android lead. Comment only on what a lead would block or ask to change.
- One comment, one problem: `[severity] problem. Fix.` At most 2-3 lines, with a code suggestion when it fits.
- Severity: `blocker` (bug, broken layer boundary, data loss, missing test), `should` (scalability or maintainability), `nit` (only if cheap to fix; at most 3 per PR).
- No praise, no PR summary, no restating the diff. Nothing worth saying means no comment.
- Don't comment on what ktlint, detekt or the compiler already catch.

## Review flow

For local reviews. CI reviews comment on the PR directly.

1. Show the findings in the console first. Publish nothing yet.
2. Post to the PR only the findings the user confirms, as short inline comments.
3. Add an unchecked `Review comments are resolved` item to the PR's Verification list.
4. Fix, commit and push. Then reply to each thread with the commit and resolve it.
5. Check the item only when every thread is resolved.

## Modularization and dependencies

- Features use only `:core:domain`, `:core:designsystem` and androidx. A DTO, entity, `:core:data` or another feature imported in a feature is a `blocker`.
- `:core:domain` has no Android and no Hilt modules (`@Module`, `@InstallIn`). Network and database don't import domain.
- New code goes in its module, not in `:app`. A new module needs a convention plugin, `namespace` and an `include`.
- New dependencies only through `libs.versions.toml`. `api` only when the type is part of the module's public API.
- `internal` by default in `:core:data` and the design-system theme. Flag a `public` declaration that doesn't need to be.

## Clean Architecture and state

- Use case: one action, `operator fun invoke`, no state. Flag pass-through use cases that add nothing, unless the feature needs them for consistency.
- Errors: `DomainResult`/`DomainError`, never `runCatching` or `kotlin.Result`. `CancellationException` is rethrown. Exceptions are mapped only in `dataCall`.
- `when` on `DomainError` has no `else`.
- Money is `BigDecimal` (never `Double` or `REAL`), dates are `LocalDate`, rounding happens only in presentation.
- `:feature:rates` is MVVM + UDF: one `StateFlow<UiState>`, events as functions. `:feature:converter` is MVI: pure reducer, intents, effects in a `Channel`. Mixing the two patterns is a `should`.
- `XxxScreen` is stateless with previews; `hiltViewModel()` is called only in `XxxRoute`.

## Efficiency (Compose and coroutines)

- `collectAsStateWithLifecycle`, never `collectAsState`.
- Lists: `LazyColumn` with a stable `key`. No heavy work or formatting in composition without `remember`.
- Unstable lambdas or parameters that recompose list items are a `should`, only when the cost is real.
- No `GlobalScope`, `runBlocking` or hardcoded `Dispatchers.IO`: inject `@IoDispatcher`. Derived flows use `stateIn` with `WhileSubscribed(5_000)`.
- Room queries return `Flow` and filter in SQL, not in Kotlin. A schema change without a migration is a `blocker`.
- Network: no extra call per item (N+1). Reuse the offline-first cache.

## Scalability without over-engineering

- Ask: does this survive a third feature or a second data source without a rewrite? If not, say where it breaks.
- Ask the opposite too: a new interface, base class, generic helper or convention plugin with a single consumer is a `should` to remove.
- Prefer composition and small functions over base classes (`BaseViewModel`, `BaseRepository`).
- Code comments: none, or one short line. Multi-line KDoc blocks are a `nit`.

## Tests

- A new use case, reducer or ViewModel without tests is a `blocker`.
- `:core:testing` fakes before MockK. Test data through builders (`rateDto(...)`), no hardcoded JSON.
- ViewModel tests use `MainDispatcherRule`, Turbine and `runTest`; intermediate states need `StandardTestDispatcher`.
- A test that only verifies mock calls without asserting state or output is a `should`.

## Pull request

- At most 30 files. Above that, ask to split the PR by module.
- Every architectural decision appears under "Key decisions" in the PR description.
