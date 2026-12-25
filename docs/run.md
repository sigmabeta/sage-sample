# Run it

Prebuilt APKs and desktop installers are on the [download page](download.md); this page builds the
sample from source. It uses a modern, fully multiplatform Kotlin stack.

- **Kotlin Multiplatform**: shared code across Android, desktop (JVM) and the browser (Kotlin/JS)
- **Compose Multiplatform**: one UI for every target
- **SAGE**: the shared modules, renderers and Gradle convention plugins, as a Git submodule
- **Metro**: compile-time dependency injection
- **Voyager**: navigation
- **Ktor**: the server behind the browser app

## Prerequisites

| Tool | Version |
|------|---------|
| JDK | 25 or newer |
| Android SDK | platform 37.1, with `sdk.dir` set in `local.properties` |
| Git LFS | 3.x, for the screenshot tests |
| Node and Yarn | Node 22 and Yarn 1.22, for the browser app only |

Clone with the `sage` submodule:

```sh
git clone --recurse-submodules https://github.com/sigmabeta/sage-sample.git
cd sage-sample
```

Already cloned without submodules? Initialize it first:

```sh
git submodule update --init --recursive
```

Sign in with `demo` or `demo2`; the password for both is `sage`.

## Android

Install a debug build on a connected device:

```sh
./gradlew :apps:android:installDebug
```

Open a screen directly with a deep link:

```sh
adb shell am start -a android.intent.action.VIEW \
  -d "sagesample://browse/list-items" net.sigmabeta.sage.sample
```

## Desktop

Run the desktop app (Compose Multiplatform, JVM):

```sh
./gradlew :apps:jvm:run
```

It takes the same deep links as a launch argument:

```sh
./gradlew :apps:jvm:run --args="sagesample://browse/list-items"
```

## Web

Build the browser bundle and serve it with the Ktor server at <http://localhost:8080>:

```sh
./gradlew :apps:server:run -Psage.js=true
```

The browser deep-links from its address bar, for example `/browse/list-items`.
`SAGE_SAMPLE_PORT` and `SAGE_SAMPLE_BIND_HOST` change the listen address;
`SAGE_METRICS_PORT` and `SAGE_METRICS_BIND_HOST` configure the separate `/metrics` listener; a
second server on the same host needs its own `SAGE_METRICS_PORT`, or `off`, because a port clash
stops startup.

## Checks

`scripts/ci/verify.sh` runs the same checks CI does (ktlint, detekt, unit tests, Paparazzi
screenshot tests, Android lint, the APKs and the desktop build) and prints a pass/fail summary.
Add `--web` to include the browser bundle and server distribution.

```sh
git lfs pull
scripts/ci/verify.sh
```

## Learn more

- [Download](download.md): the current release and the nightly, as APKs and desktop installers
- [Architecture](https://github.com/sigmabeta/sage-sample/blob/main/docs/architecture.md): how the
  app is put together on SAGE
- [Development](https://github.com/sigmabeta/sage-sample/blob/main/docs/development.md): setup,
  versions, verification and updating SAGE
- [Module reference](https://github.com/sigmabeta/sage-sample/blob/main/docs/modules/README.md):
  one page per Gradle module
