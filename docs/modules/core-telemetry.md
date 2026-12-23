# `:core:telemetry`

The sample's Telemetry, shared by every app: which screens and actions can be sent, the reporter, and the launch code
for Android and the desktop. SAGE's [`:common:telemetry`](../../sage/common/telemetry/README.md) and
[`:common:crash`](../../sage/common/crash/README.md) do the work; [Privacy](../privacy.md) says what is sent.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.metro)
}
```

## What it contains

| Piece | Role |
|---|---|
| `SampleTelemetryScreen` | One object per screen that an Event can name, Login included. SAGE sends the object's class name, so these are the wire names. They have no arguments: no content id can be sent. |
| `SampleAction`, `SampleSetting` | The closed list of actions, and the settings a `setting_changed` can name. |
| `SampleTelemetryPlatform` | What differs between the apps: endpoint, device facts, HTTP client, file system and queue path. Each app provides one. |
| `SampleTelemetryBindings` | The one `TelemetryReporter`, as `sage-sample`, over that. |
| `ErrorForwarderBindings` (Android, desktop) | The one `TelemetryErrorForwarder` the logger and the launch code share. The browser makes its own before its graph exists. |
| `SampleTelemetryLaunch`, `startTelemetry()` (Android, desktop) | The graph accessors for the launch, and the launch itself: crash handler, reporter, error forwarder, then the crashes of earlier runs. |

A graph also lists SAGE's `TelemetryBindings` (which binds `Analytics` too), `StoredTelemetryConsentBindings` and, on
Android and the desktop, `CrashBindings`.

## Who records what

- **Screens:** only `:core:ui:shell`'s `SampleSignInGateHost`, through SAGE's `ScreenViewRecorder`. It counts a screen once it
  has stayed for half a second, so the ones a deep link passes through don't count.
- **Searches:** `:features:search`'s `SearchTelemetryReporter`, with the number of results.
- **Favorites and settings:** their view models, once the change is made.

To add an action, add a `SampleAction` and a row in [Privacy](../privacy.md). Its detail can only be an enum or a boolean.

## `:core:telemetry:fake`

Plain `sage.jvm`, for test source sets only. `bodiesOfOneLaunch` and `bodiesOfTwoLaunches` run an Android or desktop
graph's launch the way a user would, once or twice over the same files, against SAGE's `TestCollector`.

## Dependencies

| Dependency | Why |
|---|---|
| SAGE `telemetry` (`api`) | `Telemetry`, its consent and the reporter |
| SAGE `crash` (`api`, Android and desktop) | Crash files and sending them at the next launch |
| SAGE `di`, coroutines | `AppScope`; the scope that sends earlier crashes |

## Tests

`SampleEventsTest` (the request a collector gets, a silent build, consent off) is in `commonTest`. CI and
`scripts/ci/verify.sh` run it on the JVM only; for the browser, run it yourself:

```sh
./gradlew :core:telemetry:jvmTest
./gradlew -Psage.js=true :core:telemetry:jsTest
```

The apps' `JvmTelemetryLaunchTest` and
`AndroidTelemetryLaunchTest` run their real graphs against `TestCollector`, and `:uitest`'s `TelemetryTest` checks what the
real screens send.
