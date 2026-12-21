# build-logic

- **detekt is not the Gradle plugin.** `fxwatch.quality` registers a `detekt` `JavaExec` task that runs `detekt-cli` on a JDK 17 toolchain, because detekt 1.23.x can't run in-process on the JDK 25 daemon. Config overrides: `config/detekt/detekt.yml` (includes `MagicNumber.ignoreEnums: true`, so enum entries like `HistoryPeriod.WEEK(7)` don't need constants).
- **`fxwatch.android.feature` adds the Compose UI test dependencies** (`ui-test-junit4`, `androidx-junit`, `ui-test-manifest`) and `espresso-core` from the catalog: the older Espresso that `ui-test-junit4` brings in fails on API 37 (`InputManager.getInstance`). The `:core:*` library modules have no instrumented tests and no runner, so `connectedDebugAndroidTest` reports a crashed run for them without failing the build.
- **JVM modules get a `testDebugUnitTest` alias** for `test`, so the repo-wide `testDebugUnitTest` command also runs their tests.
