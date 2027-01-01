# SAGE Sample

A small demo app that shows what an app built on [SAGE](https://github.com/sigmabeta/sage) looks and
feels like. The same app runs on Android, on the desktop and in a web browser. Every screen is filled
with generated content, so there is no real data to set up: the same item always shows the same name
and artwork, wherever you open it.

## What you can do

- **Sign in** with one of the demo accounts: `demo` or `demo2`, both with the password `sage`.
- **Home** shows a featured item that changes daily, followed by rows of generated artwork. A setting
  makes Home build a different random set of rows instead.
- **Browse** opens a text list, a list with images, a grid of 50 images and a detail screen.
- **Content detail** shows a large image, action buttons (including a favorite toggle), details,
  related items and more items below. Tapping any row, tile or search result opens the item you saw.
- **Search** returns a list of results and a grid of results. The same query always gives the same
  results.
- **Settings** uses SAGE's shared settings screen to pick light, dark or system theme, the system
  font or Inter, and a simulated loading delay of up to five seconds. Unlocking the Developer
  section reveals the list-item debug overlay and opens a gallery of SAGE's UI components.

The layout adapts to the window. Narrow windows such as phones get a bottom navigation bar; wider ones
get a side rail and, where a screen allows it, multi-column grids. Links such as `sagesample://browse/list-items` open a
screen directly on Android and the desktop, and the browser does the same from its address bar.

## Privacy

Published builds can send a little Telemetry: which screens are opened, a few actions, and crashes. Never what you type,
and Settings turns it off. A build you make yourself sends nothing. [Privacy](docs/privacy.md) lists all of it.

## Building

| Tool | Version |
|------|---------|
| JDK | 25 or newer |
| Android SDK | platform 37.1, with `sdk.dir` set in `local.properties` |
| Git LFS | 3.x, for the screenshot tests |
| Node and Yarn | Node 22 and Yarn 1.22, for the browser app only |

```bash
git clone --recurse-submodules https://github.com/sigmabeta/sage-sample.git
cd sage-sample

./gradlew :apps:android:installDebug                  # install on a connected Android device
./gradlew :apps:jvm:run                               # run the desktop app
./gradlew :apps:server:run -Psage.js=true             # serve the browser app at http://localhost:8080
```

If you cloned without `--recurse-submodules`, run `git submodule update --init --recursive` first.
`./gradlew build` compiles everything and runs the checks.

## Documentation

| Document | Covers |
|----------|--------|
| [Website](https://sigmabeta.github.io/sage-sample/) | The app's landing page, built from `docs/` with MkDocs (`scripts/ci/gen-download-page.sh > docs/download.md`, then `mkdocs serve` to preview) |
| [Development](docs/development.md) | Setup, deep links, the server, versions, verification and updating SAGE |
| [Privacy](docs/privacy.md) | What the app sends, which builds send it, and how to turn it off |
| [Architecture](docs/architecture.md) | How the app is put together on SAGE: layout, wiring, screens, navigation |
| [Module reference](docs/modules/README.md) | One page per Gradle module |
| [Benchmarks](benchmark/README.md) | Device scroll and startup benchmarks |
| [UI tests](uitest/README.md) | UI specs that run on the desktop and on a device |
| [Decisions](docs/adr/) | Architecture decision records |
| [Glossary](GLOSSARY.md) | The terms the code and docs use |
| [Coding standards](CODING_STANDARDS.md) | Review-time rules |
