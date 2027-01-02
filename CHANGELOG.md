# Changelog

All notable changes to **AppDimens Dynamic KMP** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [3.3.0] — not published yet

### Changed — results change slightly outside Android

- **The window keeps its fraction.** On desktop, iOS, macOS and the web, a window of 411.43 dp was read as 411 dp; now every calculation uses 411.43, as the
  [shared specification](https://github.com/bodenberg/appdimens/blob/main/conformance/SPEC.md#1-inputs) asks. Sizes move by up to 1/300 of the value (0.05 dp in `16.sdp`), and `100.spaceW` fills the window without
  a gap of up to 1 dp. Android gives whole dp, so nothing changes there.
- `ScreenConfiguration` and `DimenMetrics` have new fields `widthDp`, `heightDp` and `smallestWidthDp` (`Float`). `screenWidthDp`, `screenHeightDp` and `smallestScreenWidthDp` are still `Int`.
  Build the snapshot of a live window with `ScreenConfiguration.ofWindow(widthDp, heightDp, densityDpi)`.
- The density of the window is rounded to the nearest dpi instead of cut, as on the other platforms.

### Added

- **Custom scaling strategies — new module `appdimens-kmp-custom`** (`:library-custom`, pure `commonMain`).
  - Define your own strategy with a DSL (`scalingStrategy("brand") { … }`) or with JSON in the cross-platform format shared by every AppDimens library.
  - Simplest form: write the formula — `16.cdp("base * pow(sw / 360, 0.8)")`, `scalingFormula("…")` (shared per text, also `ScalingStrategies.formula("…")`) or typed code with autocomplete, `scalingFormula { base * pow(sw / 360f, 0.8f) }` (the scope exposes the same names as the text language). Formulas shaped `base * (…)` with no `base` inside are screen-only: the `(…)` part is evaluated once per window, bit-identical to evaluating the formula per value. `explain()` shows the formula.
  - Programmable factor in plain Kotlin: `CustomScaleStrategy { (width / 360f).coerceIn(0.85f, 1.8f) }`. It runs once per window, so each value costs one multiply.
  - Curves: linear, power, logarithmic, interpolated, constant, breakpoints, a free-form text `expression("…")` (JSON-serializable, same result on every platform), or a pure `custom { }` lambda; plus a per-value `formula("…")`.
  - Configurable: reference frame, axis, factor and value bounds, aspect ratio, font-scale policy, and rules per device class / screen range / orientation / multi-window.
  - Strategies can extend built-ins and presets (`tabletFriendly`, `compactFirst`, `tvSafe`, `wearable`, `gameHud`, `readableText`).
  - APIs: `16.cdp(Brand)` / `14.csp(Brand)` / `cdpPx` / `cspPx`, `ProvideScalingStrategy`, `ScalingStrategies.default`, `Brand.dp(16)`, `explainCurrent()`, and `code.custom` (`16.cdp(appContext, Brand)` → px).
  - The device class is chosen per target via `expect`/`actual`.
- **Core:** `DimenCache.CalcType.CUSTOM` (ordinal 15) + `DimenCache.buildCustomKey`. The strategy id lives in the key's sensitivity bits, so strategies never alias. Factor-only strategies take the one-multiply bypass lane; value-dependent ones are cached per window snapshot.

### Fixed

- **Inches were 25.4 times too small.** `toDpFromInch`, `toPxFromInch`, `toSpFromInch`, `toInch`, `.inch` and the radius in inches divided by 25.4 although `xdpi` already is pixels per inch. `1f.inch` on a 160 dpi screen is now 160 dp, as on Android, not 6.3.
- **Auto-resize steps no longer drift.** Each step is `min + i × step` instead of a running `Float` sum, which moved the last candidates of long ranges.
- **Custom strategies:** formulas and JSON documents nested without end are refused with the normal error (more than 64 levels, or 300 operators in a formula). They crashed the app with a `StackOverflowError`.
- **Web: `defaultPlatformContext()` no longer divides the window by `devicePixelRatio`.** `innerWidth` is already in CSS px (dp), so a 390 px wide window on a 3x screen was read as 130 dp. Only code outside `AppDimensProvider` was affected.

---

### CI

- **Shared conformance cases.** `conformance/` answers the 15,976 cases of the AppDimens family with this library's sources, on the JVM and on Kotlin/JS; `./conformance/run.sh` runs them and `verify-full` has a job for it.
- **`verify-apple` removed.** `verify-full` already compiles and tests every module on macOS, so each change asked for two Macs to do the same work; macOS runners are scarce and jobs were cancelled while waiting.
- **Downloads are steadier.** Gradle reads Google's mirror of Maven Central first and waits longer when a repository answers 429.
- **`verify-full` replaces `verify-linux`.** The single `check` job (40+ min, OOM / "log was not found" on ubuntu-latest) became a matrix of parallel jobs covering every module: JVM tests, Android host tests plus the app build, JS (Node), Wasm (Chrome), Linux x64 tests plus Linux arm64 / Windows compiles, and Apple tests (iOS Simulator + macOS) plus the iOS device compile. Each job uploads its test reports when it fails.
- **Linux/Windows test resolution fixed.** `org.jetbrains.compose.ui:ui` moved from `commonTest` to `composeTest`: Compose Multiplatform publishes no linux/mingw `ui`, so `linuxX64Test` could not resolve its dependencies.


## [3.2.0]

### Fixed

- **Compose version independence for consumers.** `library/consumer-rules.pro` now keeps `androidx.compose.*` packages. The library references Compose via `compileOnly` (no version pin), but a minifying consumer app using a different Compose BOM could have those classes stripped by R8, causing `NoClassDefFoundError` / "class not found" at runtime. The keep rules guarantee the consumer's single Compose runtime stays present and linkable, so the library works with any Compose version — no conflict.
- **Library Compose tests.** Added `compose.runtime` + `compose.ui` as test-scoped dependencies in the `appdimens.kmp-library` convention plugin so the library's own Compose tests (`composeTest`) have a Compose runtime at test time (`NoClassDefFoundError: androidx/compose/ui/unit/DensityKt` fixed).

---

## [1.0.1] — 2026-08-15

### Fixed (audit findings from the 1.0.0 release)

- **`fastPartition` race condition (release blocker).** The fast partition was published through two independent atomics (`fastPartition` + `fastPartitionMetrics`); a valid thread interleaving could pair one window/snapshot's partition with another window's metrics and return a wrong dimension under concurrency. Metrics and partition are now published as **one** atomic `FastPartitionSlot(metrics, partition)` — the impossible `partition(B) + metrics(A)` state is eliminated.
- **Android context cache cycle.** `WeakHashMap<Context, AndroidAppDimensContext>` was neutralized because the value held the key strongly, keeping Activities/Contexts alive indefinitely. The value is now a `WeakReference<AndroidAppDimensContext>`, so discarded Activities are collectable again.
- **Configuration listeners never unregistered.** `registerConfigurationListener` now returns a `ConfigurationRegistration` with `dispose()`; the Android registry unregisters `ComponentCallbacks` and drops per-app listener sets when the last listener is removed — no more listener/context accumulation.
- **Weak race-test assertions (false negatives).** `DimenCacheRaceTest` now requires the **exact expected value** per key/snapshot (it no longer accepts “any valid value” from another key), and a wrong transient read is counted even if a later `peek()` was corrected by another thread.
- **`WeakIdentityHashMap` structural defect (JVM/Android).** The previous `WeakHashMap<WeakKey<K>, V>` made the weak *wrapper* the WeakHashMap's weak key: nothing strongly referenced the wrapper after insertion, so the GC could drop live entries while the original key was still strongly reachable (lost memoization, re-registered listeners, lost `dispose()` handles). Replaced with a **strong `HashMap` of `IdentityWeakReference` wrappers + `ReferenceQueue`** — entries now live exactly as long as their referent and are drained deterministically.
- **Native `MetricsScopeHolder` not thread-local.** The Kotlin/Native actual was a single shared mutable `var` in a global object — two workers resolving concurrently could observe each other's `current` (same cross-snapshot contamination class the `FastPartitionSlot` fix eliminated on JVM). The holder is now **`@ThreadLocal`**: every worker gets its own instance.
- **Native/Web “identity” maps used `equals()`.** `SynchronizedIdentityMap` and `WebIdentityMap` were backed by `LinkedHashMap`, which compares with `equals()` — two distinct but equal window handles collapsed into one key. Both now compare with **`===`** (identity), matching the JVM/Android semantics.
- **Configuration-listener lifecycle still could retain an Activity.** The registered listener captured the window context (`{ onContextConfigChanged(context) }`), forming a value→key cycle in the weak watcher map; and `remember` in the Compose provider never disposed the registration. The listener is now **context-free** (a real config change invalidates the global fast slots; the next `metricsFor` rebuilds from the live context), the watcher is **reference-counted** (`acquireConfigWatcher` / `releaseConfigWatcher`), the Android `AppDimensProvider` acquires on composition and releases via `DisposableEffect`, and the Android registry holds listeners **weakly** (pruning dead references) — a destroyed Activity is collectable even without an explicit `dispose()`.
- **Apple CI referenced a nonexistent task.** `verify-apple.yml` ran `:library:linkDebugFrameworkIosSimulatorArm64`, but this library publishes KMP Maven variants (no `binaries.framework` configured), so the task does not exist and the gate could never be green. The link step was removed — the compile steps remain the correct Apple gates.
- **Broken wasmJs web distribution (samples).** The custom `index.html` in `app` and `benchlab` still referenced a legacy `skiko.js` script that Compose Multiplatform 1.11 no longer emits — the skiko runtime is bundled **inside** the webpack UMD bundle (`app.js` / `benchlab.js`), which fetches its `.wasm` chunks at runtime. The stale `<script src="skiko.js">` tag (404 in production) was removed from both templates; verified in headless Firefox that the fixed dist loads `index.html → bundle.js → both .wasm chunks` with zero 404s.

### Added

- **Full KMP target matrix.** Added classic **Kotlin/JS** (`js`, IR), **Linux** (`linuxX64` + `linuxArm64`) and **Windows** (`mingwX64`) targets on every library module, driven by the shared **`appdimens.kmp-library`** convention plugin (`build-logic`) — no more duplicated target setup across modules. Linux/Windows expose the `code` API only (`defaultPlatformContext() = null`; build an `AppDimensContext` from a `ScreenConfiguration` or use the `DimenMetrics` overloads).
- **Restored CI gates.** `verify-linux` (Linux + JVM + JS + wasm tests on ubuntu) and `verify-apple` (macOS runner compiling `iosSimulatorArm64` / `macosArm64`) re-added as release gates.

### Changed

- **Encapsulated diagnostics API.** `DimenCache.isInitialized` is now a plain `Boolean` and `cacheStats()` returns an immutable `CacheStats` (`hits` / `misses` / `evictions`); the experimental atomics are `internal`, keeping the public ABI clean.
- **Distribution hardening.** Gradle wrapper pins `distributionSha256Sum`; the Compose dev repository was removed from `settings.gradle.kts`; `LICENSE` (Apache-2.0) and signed Maven publishing (with sources) are configured; BOM coordinates derive from the shared `appdimens.version` property.
- **wasmJs browser tests selectable.** `-Pappdimens.wasmTestBrowser=firefox|chrome|safari` (default `chrome`) on the convention plugin.
- **BenchLab headless automation.** `AUTO_START` now auto-exports the report on completion and guards against overlapping runs.

### Added

- **GC / identity / lifecycle tests.** `WeakIdentityMapGcTest` (JVM: entry survives GC while the key is strongly reachable; entry disappears after the key dies), `WeakIdentityMapSemanticsTest` (all targets: `===` identity, bounded eviction), `ConfigWatcherLifecycleTest` (all targets: reference-counted acquire/release, dispose, re-register) and `MetricsScopeHolderNativeTest` (Kotlin/Native: two workers never cross `current`; nested `withMetrics` restores the outer value).

### Verified

- `assemble` for all 19 modules on all configured targets — ✅
- Tests: JVM (104), Kotlin/JS (99), linuxX64 (88), wasmJs/Firefox (99), Android host (93) — 0 failures
- Compile: `mingwX64` (Windows) + `linuxArm64` + iOS (`iosArm64`/`iosSimulatorArm64`) + macOS (`macosArm64`) — ✅
- BenchLab desktop (release, real window): **Dynamic 3.3 ns/op vs Lib #2 342 ns/op — ×95–104 faster**, anti-DCE checksums identical (bit-identical precision)
- BenchLab on device (Xiaomi, release, R8): **Dynamic 23.9 ns/op vs Lib #2 1.3 µs/op — ×54 faster**, values 1:1
- Formulas validated bit-identical against the official `appdimens-dynamic` Android library
- **Published to Maven Central** — all 15 artifacts (`appdimens-kmp` core + 13 strategy modules + `appdimens-kmp-bom`) at `io.github.bodenberg:*:1.0.1`, GPG-signed, with full KMP variant matrix (Android AAR, JVM, iOS, macOS, JS, wasmJs, Linux x64/arm64, Windows mingwX64); consumer fixture resolved from Central (BOM + core + percent + power) and executed successfully

---

## [1.0.0] — 2026-08-15

First stable Kotlin Multiplatform release.

### Added

- **Full KMP port** — same packages/API/math as the Android original (`appdimens-kmp`), compiled for Android, JVM, iOS (`iosArm64`/`iosSimulatorArm64`), macOS (`macosArm64`) and wasmJs (browser).
- **Platform-neutral `AppDimensContext`** — non-Compose APIs take a window handle instead of an Android `Context`; per-platform adapters (Android `Context`, AWT window, `UIScreen`, `NSScreen`, browser viewport).
- **Event-driven config watcher** — Android keeps the `ComponentCallbacks2` listener; desktop/web/iOS/macOS rebuild the snapshot on live window configuration (resize-aware on every platform).
- **Specialized kernels** — `resolveSdpPx`, `resolveSdpDp`, `resolveSdpaPx`, `resolveSdpaDp`, `resolveHdpPx`, `resolveHdpDp`, `resolveWdpPx`, `resolveWdpDp` — one kernel per family/qualifier, zero branches, volatile load + identity compare + legacy multiply order.
- **`fastMetricsForCode`** — non-Compose fast-lane resolution: skips the ThreadLocal probe (one volatile load, one identity compare, two float multiplies on hit).
- **Compose fast lane** — reads `metricsScope ?: LocalDimenMetrics` (one CompositionLocal + one multiply), no `LocalContext`.
- **DimenMetrics eager AR** — `normalizedAspectRatio` / `logNormalizedAspectRatio` are plain `val` (no hidden `synchronized` probe in the SDPA fast lane).
- **R8 pre-shrink for all AARs** — all 14 library modules ship R8-optimized bytecode (`optimization { minify = true }` + `-optimizationpasses 10` + `-allowaccessmodification`).
- **BenchLab KMP** — competitor benchmark (Dynamic vs SDPS vs Lib #2) that runs on Android, JVM, iOS, macOS and the browser.
- **BOM** — `appdimens-kmp-bom` version alignment for multi-module consumers.

[3.3.0]: https://github.com/bodenberg/appdimens-kmp/releases/tag/3.3.0
[3.2.0]: https://github.com/bodenberg/appdimens-kmp/releases/tag/3.2.0
[1.0.1]: https://github.com/bodenberg/appdimens-kmp/releases/tag/1.0.1
[1.0.0]: https://github.com/bodenberg/appdimens-kmp/releases/tag/1.0.0
