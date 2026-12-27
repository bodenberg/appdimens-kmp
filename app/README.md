# AppDimens Demo (KMP)

Sample application demonstrating **AppDimens Dynamic KMP** on every supported platform.

## Targets

| Target | Entry point |
|--------|-------------|
| **JVM desktop** | `jvmMain/kotlin/com/example/app/main.kt` (`application { mainClass = … }`) |
| **iOS** | `iosMain/kotlin/com/example/app/MainViewController.kt` (`MainViewController()` exported to the framework) |
| **macOS** | `macosMain/kotlin/com/example/app/main.kt` (native `Window` + NSApplication run loop) |
| **Web / wasmJs** | `wasmJsMain/kotlin/com/example/app/main.kt` (browser) |
| **Android** | see the `app-android` module (Android-only variant) |

## Run

```bash
./gradlew :app:run                 # desktop (JVM)
./gradlew :app:wasmJsBrowserRun    # web
./gradlew :app:linkDebugFrameworkIosArm64   # iOS framework for Xcode
./gradlew :app:linkDebugExecutableMacosArm64 # macOS binary
```

## Content

One screen shows the whole library, with any of the 12 strategies chosen from a menu:

- `SdpDemoScreen.kt` — the current screen, sizes by axis, inverters, conditions by orientation, device and size, the builder, and auto-resize.
- `CustomStrategyDemo.kt` — your own strategies: DSL, code, text formula, presets and a JSON document.
- `ScreenAndUnitsDemo.kt` — text that follows (`.ssp`) or ignores (`.sem`) the font size, and physical units.
- `DemoCalcRouting.kt` — sends each value to the chosen strategy.

`SdpDemoScreenTest` opens the demo in windows of several sizes and checks what it shows: `./gradlew :app:jvmTest`.

The `app-android` module is the Android-only variant (release builds with R8 + `proguard-rules.pro`).

See the [main README](../README.md) for the library documentation.
