# Architecture

The canonical reference for building an app on [SAGE](../sage). It is deliberately small: one
Android app module (`:apps:android`), one Compose Desktop app module (`:apps:jvm`), one
Kotlin/JS browser app (`:apps:js`), and one Ktor server (`:apps:server`) that serves the browser
bundle and the sample's JSON API. Eight multiplatform feature modules sit over shared `:core`
modules (a module-driven Home that shows a stable plan by default and can randomize 2–10 hero and
generated-image rows, Browse, a Content detail screen over seeded generated content, List Items —
as text-only, generated-image, and 50-item generated-image grid variants — Search, and the sample's
contribution to SAGE's shared Settings screen, whose Developer section opens SAGE's Component
Library gallery once unlocked). The data seams are split the way a real app would split them:
interfaces in `:core:repository:api`, deterministic in-process sources in `:core:repository:demo`
(Android + desktop), and an HTTP client in `:core:repository:remote` (browser, backed by
`apps:server`). A per-screen Paparazzi screenshot suite covers a phone/tablet device matrix, and
SAGE itself is a Git submodule consumed through a Gradle composite build.

## Layout

```
apps/android/               Android application
  SampleApplication.kt      builds the Metro AppScope graph in onCreate and starts Telemetry
  di/SampleAppGraph.kt      @DependencyGraph(AppScope::class) : ViewModelGraph
  di/SampleBindings.kt      app-side implementations of SAGE seams
  di/AndroidTelemetryBindings.kt  Android's part of Telemetry, and where crash files go
  MainActivity.kt           installs SAGE's launch theme, LocalMetroViewModelFactory, hosts the Compose UI
  res/values{,-night}/colors.xml  sage_launch_background matching SampleTheme's light/dark schemes
  res/values/drawables.xml  sage_launch_icon alias to the adaptive launcher icon
  res/font/inter_*.otf      bundled Inter weights for the Settings font picker
apps/jvm/                   Compose Desktop application (shares the feature modules)
  Main.kt                   builds the desktop Metro graph and opens the window
  di/JvmSampleAppGraph.kt   desktop @DependencyGraph(AppScope::class) : ViewModelGraph
  di/JvmSampleBindings.kt   JVM implementations of SAGE seams (logging, app info, storage, database)
  di/JvmTelemetryBindings.kt  the desktop's part of Telemetry, and where crash files go
  resources/fonts/inter_*.otf  bundled Inter weights for the Settings font picker
  resources/icons/sage-sample.png  the window icon on the classpath
  src/main/splash/splash.png  the launch splash SAGE packages into the app image
  icons/sage-sample.{png,ico,icns}  Linux, Windows and macOS installer icons
  ui/WindowDefaults.kt      default window size + stored keys (SAGE persists and restores it)
apps/js/                    Kotlin/JS browser application
  src/jsMain/kotlin/…/JsMain.kt  builds the web graph, mounts SampleApp in ComposeViewport
  di/WebSampleAppGraph.kt   browser @DependencyGraph(AppScope::class) : ViewModelGraph
  di/WebSampleBindings.kt   browser seams: app info, localStorage, Ktor client, browser history
  di/WebTelemetryBindings.kt  the browser's part of Telemetry
  ui/WebPlatformBack.kt     Escape -> the shared Back policy
  src/jsMain/resources/index.html  SPA shell (base href, splash + icon, favicon)
  src/jsMain/resources/sage-sample-icon.svg  the web app's icon and favicon
apps/server/                Ktor server; serves the JS bundle and the JSON API
  Main.kt                   config -> embeddedServer(Netty)
  SampleServer.kt           route stack shared with the tests (API, JSON 404, SPA fallback)
  ServerConfig.kt           SAGE_SAMPLE_PORT / SAGE_SAMPLE_BIND_HOST
  build.gradle.kts          copies the dev bundle for `run`, the production bundle for installDist
core/repository/api/        KMP repository interfaces, wire DTOs + API route constants
core/repository/cache/      KMP User-keyed favorites cache shared by the demo and remote sources
core/repository/demo/       JVM deterministic sources bound by Android/desktop (and used by the server)
core/repository/remote/     Ktor-client repository implementations used by the browser app
core/database/              Room KMP Users + Sessions over bundled SQLite (Android + JVM, no JS)
  schemas/                  committed Room schema JSON, one file per version
core/identity/              UserDirectory, SessionStore, Demo accounts, sign-in limiter over
                            :core:database (Android + JVM, no JS)
  fake/                     in-memory UserDirectory/SessionStore + FakeClock for JVM tests
core/models/api/            KMP domain models + Content detail route codec
core/nav/                   KMP destinations, route/Back/layout/chrome policy, URL + deep-link codec,
                            screen keys
core/strings/api/           SampleStringId: the one id vocabulary for all user-visible text
core/strings/real/          SampleStringProvider: the single id -> English table
core/ui/components/api/     the renderer config for SAGE's shared suite
  SampleRenderers.kt        sampleRenderers(): previewImage (:common:images-coil art) and overlay flag
  ProvideSampleText.kt      wrapper over SAGE's ProvideSageRenderers with sampleRenderers; collects ListItemOverlayProvider's overlay flow
  (the renderer suite itself — ListModel.Content, rows, form rows, subs/, utils/, previews — is
   SAGE's :common:ui:composables)
core/ui/theme/api/          SampleTheme, SampleLightColors/SampleDarkColors + SAGE's shared type scale
core/ui/shell/              KMP Compose app shell shared by every app, on SAGE's SageTabShell
  SampleApp.kt              composition root: theme/font + platform seams + navigation host
  SampleNavHost.kt          SAGE SageTabShell: tabs, top bar, route reports, gate restore, deep links
  SampleScreens.kt          one Voyager Screen per destination
  SampleTabs.kt             ShellTab definitions, roots, navigator holder, screenFor
  SampleShellRoute.kt       SampleRoute <-> ShellTarget mapping and browser URL codec
  SampleNavEffects.kt       one-shot SageEvent -> app navigation seam (CompositionLocal)
  SampleTitleBarSink.kt     width/in-shell/title locals; ReportShellTitle or Login's title sink
  SampleDeepLink.kt         composition local for SAGE's native deep-link source
core/ui/previews/           Paparazzi/@Preview harness shared by the screenshot modules
  ScreenPreview.kt          ListScreenPreview / ScreenPreview: VM-free ListState rendering
  fake/FakeModelGenerator.kt  deterministic domain models for fixtures
core/settings/              KMP preference vocabulary shared by every app
  FontChoice.kt             standard platform family or bundled Inter
  SimulateDelay.kt          none / 1s / 2s / 5s duration for every background load
  SampleSettingsManager.kt  StateFlow preferences over SAGE's Storage seam (theme excluded)
  StorageSampleSettingsManager.kt  Storage-backed preferences (theme excluded)
  SettingsManagerBindings.kt  graph providers for SAGE's General/Debug managers and overlay provider
  SampleDelayManager.kt     delay seam over SAGE's DelayManager, duration from Settings
core/telemetry/             KMP Telemetry shared by every app, over SAGE's :common:telemetry
  SampleTelemetryScreen.kt  the screens an Event can name
  SampleAction.kt           the allowed actions and settings
  SampleTelemetryBindings.kt  the reporter, over the app's SampleTelemetryPlatform
  SampleTelemetryLaunch.kt  Android and desktop launch: crash handler, reporter, earlier crashes
  fake/                     runs an app's launch against SAGE's TestCollector
core/viewmodel/             KMP ViewModel base shared by feature screens (Settings extends SageSettingsViewModel)
  SampleListViewModel.kt    SAGE ListViewModel with the sample's dispatchers and simulated delay
features/home/             multiplatform feature module (no Android dependencies)
  HomeState.kt             ListState: SAGE home section slots + screen-level empty/error policy
  HomeViewModel.kt         Metro-contributed ViewModel: fans module flows into their slots
  HomeModuleDefinition.kt  registered row type: typeId, priority, instance factory
  HomeModuleFactory.kt     builds the stable or randomized 2–10 instance plan
  HomeModuleBindings.kt    Metro set of HomeModuleDefinitions (`@Binds @IntoSet`)
  modules/                 BigImageModule (daily hero) and GridImagesModule (bounded row)
features/home/screenshot/  Paparazzi goldens for Home (content/loading/empty/error)
features/browse/            same shape; static destination rows (no loading/content)
features/browse/screenshot/ Paparazzi goldens for Browse
features/contentdetail/     detail layout: hero art, generated CTAs and label/value rows, related
                            scroller and image/name/caption items over one predetermined-seed item
features/contentdetail/screenshot/  Paparazzi goldens for Content detail
features/listitems/         List Items (NameCaption), List Items with Images
                            (ImageNameCaption over generated:// Coil art), and Grid of Images
                            (50 GridImage cells over generated:// Coil art)
features/listitems/screenshot/  Paparazzi goldens for all three List Items screens
features/login/             sign-in form over IdentityRepository; emits LoginEvent.SignedIn
features/login/screenshot/  Paparazzi goldens for Login (empty/filled/submitting/refused states)
features/search/            query + two deterministic generated result sets (list rows, grid)
features/search/screenshot/ Paparazzi goldens for Search
features/settings/          contribution to SAGE's shared Settings screen: font, Account and Simulation rows
features/settings/screenshot/  Paparazzi goldens for the shared Settings screen
features/componentlibrary/  SAGE component gallery (debug tool)
features/componentlibrary/screenshot/  Paparazzi goldens for the gallery (list/grid/columns)
benchmark/                  Android test APK: device UI-scroll and startup macrobenchmarks
  SampleSuite.kt            the app under test, Scenario ids and each Scenario's recipe
  UiScrollBenchmark.kt      one WARM scroll per core surface, started through its deep link
  StartupBenchmark.kt       cold/warm launch to Home's first content
uitest/                     Compose UI specs over the real shell and a fake graph (desktop + device)
  SampleUiTest.kt           runSampleUiTest(deepLink = "...") { } and the app's verbs over SAGE's SageUiTest
  harness/                  the fake Metro graph and its in-memory fakes
scripts/benchmark/          thin per-axis wrappers (device-ui.sh, device-startup.sh) over SAGE's device script
scripts/dev/                agent worktrees, ticket gates, worktree hygiene, Paparazzi diff review
CODING_STANDARDS.md         review-time rules (closed-set tests, intent mapping, text)
detekt-config.yml           ruleset read by the SAGE base plugins
sage/                       SAGE submodule (composite build)
```

The app's icons and splash images — the Android launcher resources, the desktop splash and
window/installer icons, the web SVG icon and `docs/assets/app-logo.svg` — are generated from one
source; don't edit them by hand.

## Module reference

[`docs/modules/`](modules/README.md) has one page per Gradle module — its job, build plugins,
dependencies and why they are there, key types, runtime wiring, and tests. Use it when you need
module detail; this document is the cross-cutting architecture.

## How the wiring works

### Composite build

`settings.gradle.kts` applies SAGE's `sage.settings` plugin (included through `pluginManagement`),
which copies `local.properties` into `sage/`, sets the repositories, creates the `libs` catalog from
SAGE's `gradle/libs.versions.toml` and enables type-safe project accessors. The sample then includes
SAGE and its build logic:

```kotlin
pluginManagement {
    // Listed here because sage.settings itself brings the Android and Kotlin plugins.
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    includeBuild("sage/sage-build-logic/sage-settings")
}
plugins { id("sage.settings") }

includeBuild("sage/sage-build-logic")
includeBuild("sage")
```

There are no `dependencySubstitution` rules: Gradle matches SAGE's published coordinates
(`net.sigmabeta.sage:list`, `net.sigmabeta.sage.android:themes`, …) to the included projects
automatically. Add a module by using its catalog alias, e.g. `libs.sage.common.ui.listScreens`.

### Conventions

`sage.settings` puts the Android and Kotlin plugins on the classpath. The root `build.gradle.kts`
declares the others SAGE's convention plugins apply by id (`detekt`, `ktlint`) with `apply false`, so
their runtime is on the shared classpath too. A feature module then only declares its convention:

```kotlin
plugins {
    alias(libs.plugins.sage.jvm)
    alias(libs.plugins.sage.di)
}
```

`detekt-config.yml` at the repo root is required: the SAGE base plugins configure detekt with the
consumer's `rootDir/detekt-config.yml`.

### Shared modules

`:core:strings:api`/`:real` own the `SampleStringId` vocabulary and the single English table;
`:core:ui:theme:api` owns `SampleTheme`; `:core:models:api` owns the domain types and the Content
detail route codec; `:core:nav` owns destinations plus the route/Back/layout/chrome policy and
screen keys; `:core:ui:shell` owns the composition root and the whole Compose/Voyager host. Both
apps and the screenshot harness consume them, so an app cannot drift from a golden or from the
other app.

### Screenshot tests

Each `:features:<x>:screenshot` module applies SAGE's `sage.screenshot` plugin, which
layers Paparazzi on the SAGE Android/Compose conventions. Its previews render hand-built
`ListState` fixtures through `:core:ui:previews` — never a ViewModel or repository — so goldens do
not depend on time, DI, or the demo delay. Fixtures get their domain rows from
`FakeModelGenerator`, and render with the shared `SampleStringProvider` and `SampleTheme`.

Goldens live beside the test in `src/test/snapshots/images/` and are Git LFS objects. CI checks them
out with LFS and runs `verifyPaparazziDebug`; the generic `test` task excludes the screenshot
modules so only that task owns the goldens. `scripts/dev/paparazzi-diff.sh` re-renders, ranks the
changed goldens by pixel difference, and writes `golden | diff | new` montages under
`build/paparazzi-review/`.

### Dependency injection — Metro, not Hilt

SAGE uses [Metro](https://github.com/ZacSweers/metro). There is no Hilt, KSP, or Dagger in this
app. The entry points:

- `@DependencyGraph(AppScope::class)` on `SampleAppGraph` declares the graph; it extends
  `ViewModelGraph`, which carries Metro's ViewModel multibinding map.
- `@SingleIn(AppScope::class)` marks app-lifetime bindings.
- `@BindingContainer` + `@ContributesTo(AppScope::class)` contributes a module from any module.
- `@Inject` (from `dev.zacsweers.metro`) marks injectable classes/constructors.
- `@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())` + `@ViewModelKey` puts a
  screen's view model in the ViewModel map, where `metroViewModel<...>()` finds it.
- `createGraphFactory<SampleAppGraph.Factory>().create(…)` builds it in `SampleApplication.onCreate`; Activity/Service
  code reads bindings from the graph rather than receiving member injection.

Every feature module applies SAGE's KMP conventions plus the Metro compiler plugin, so its view
model's constructor (and its ViewModel-map entry) is processed at compile time for every target. each app graph lists SAGE's `ViewModelFactoryBindings`
container, whose factory reads that map; each app installs it with `LocalMetroViewModelFactory`, and screens
call `metroViewModel<TheirViewModel>()`.

### Screens

SAGE splits a screen in two:

1. The feature owns the state machine. `HomeState : ListState` declares a title and a list of
   `ListModel`s; `HomeViewModel : SampleListViewModel<HomeState>` owns actions and analytics.
   `SampleListViewModel` (`:core:viewmodel`) is a thin subclass of SAGE's `ListViewModel`
   (an `androidx.lifecycle.ViewModel` with `uiStateActual` mapped from `ListState`) that supplies
   the sample's dispatchers and simulated delay; SAGE's base builds the scheduler, derivation and
   background delay from them. Metro resolves it per screen, so no graph accessor or shell is
   needed.
2. The shared shell owns rendering. `:core:ui:shell`'s `SampleScreens` resolves the view model
   with `metroViewModel<HomeViewModel>()`, observes `uiStateActual`, reports its title through
   `SampleScreenTitle` (SAGE's `ReportShellTitle` inside the shell), and passes the state to SAGE's `ListScreen` — or to `GridScreen`
   when `AdaptiveListScreen` sees more than one column. It supplies SAGE's shared `ListModel.Content`
   renderer (`:common:ui:composables`) to draw each model, SAGE's form rows included. Unknown model
   types fall through to a spacer, so features can add their own models without breaking either app.
3. The shared screen owns the foreground pair: `Resume` when it enters composition,
   `Pause` when it leaves. SAGE's `ListViewModel.sendAction` coalesces those transitions,
   so SAGE's extra title-change `Resume` does not run feature side effects twice.

Text goes through `StringProvider` and the shared `SampleStringId` enum (`:core:strings:api`), so
feature modules stay platform-agnostic. `:core:strings:real` is the single id → text table; every
app binds it and installs it at the composition root, and none owns a copy.

Home is module-driven over SAGE's `:common:home-modules` contract. `HomeModule` is the pluggable row
contract: a stable id, a priority, optional row settings, and a `Flow<LCE<HomeModuleSection>>`; the
contract also owns `HomeModuleSection`, `HomeSectionState`, `toSections()`, `withReport()` and
`toListItems()`. Row types register as `HomeModuleDefinition`s; `HomeModuleBindings` contributes
them through Metro's `@Multibinds Set` + `@Binds @IntoSet`, so adding a row is one binding line
rather than a factory switch. `HomeModuleFactory` builds the plan for each screen: the stable plan
(the default) renders one instance of every registered definition in priority order, while
disabling "Home shows same content" produces the demo's randomized plan — between 2 and 10
instances, every definition represented, repeated types assigned unique ids and data-id ranges.
`HomeViewModel` starts the sections with SAGE's `toSections()`, collects every instance in
parallel and patches only that module's slot with `withReport()` in `HomeState`; it also observes
the preference and rebuilds the plan in place when it changes, so the retained Home tab does not
need an app restart.

`HomeState` keeps SAGE's per-section rows — standard loading and error rows, `HorizontalScroller`
for multi-item rows, full width for a single-item row (the daily hero) — and adds only the
screen-level policy that collapses a settled plan to one `HOME_ALL_ERROR` or `HOME_EMPTY` row
using `hasEmitted`. Each instance gets a numbered section title and its own data-id range, so
repeated module types coexist without tripping SAGE's duplicate-id check. Each instance also
passes its id to the repository and its artwork URLs, so two instances of the same module render
different titles and generated art while re-visiting one instance reproduces its content. The
Settings screen's "Home shows same content" toggle switches between that stable plan and the
randomized one; Home observes the setting and swaps the plan without being recreated. The sample
ships two modules: `BigImageModule` picks one item per UTC day from the instance's generated
catalog and renders it as a width-capped `GridImageListModel`, and `GridImagesModule` asks the
repository for a bounded list and renders `GridImageListModel` cells.

The List Items screens share one seeded generator (`DemoContent.sampleItems` in
`:core:repository:demo`, exposed through `SampleItemRepository`/`GridOfImagesRepository`). The
text-only variant maps each `SampleItem`
to `NameCaptionListModel`; the image variant maps the same data to `ImageNameCaptionListModel`
with a deterministic `generated://` URL in its `SourceInfo`; Grid of Images asks the generator
for 50 items and maps them to `GridImageListModel` cells at a 160 dp column width. The shared
`ImageNameCaptionListItem` and `GridImage` renderers load those URLs through Coil, so the artwork
comes from SAGE's `:common:images-coil` fetcher rather than bundled bitmap assets.

Content Detail is a generic detail layout driven entirely by generated content. `ContentDetailState`
renders a hero image, a column of CTA rows whose text and icons both come from the seed, a block
of generated label/value rows, a horizontally scrolling "Related" row of `WideItemListModel`s, and
an "Items" list of `ImageNameCaptionListModel` rows. One `LCE<ContentDetail>` drives every section
through its own loading shape (`BIG_IMAGE`, `CTA` for the CTAs, `LABEL_VALUE` under a header for the details, `WIDE_ITEM` in a
scroller, `TEXT_CAPTION_IMAGE` for the items), and an error replaces the screen with a single
error row. The demo `ContentDetailRepository` (`:core:repository:demo`) builds the item from a
seed derived from the ID, so the content is random-looking but identical on every visit — the
"randomized content, predetermined seed" contract. When the ID came from a row, the detail's title
and hero artwork reuse that row's own name and artwork seed, so tapping a list row, grid cell, Home
tile or search result opens the item the user actually saw. Related rows and content parts embed
their parent ID (for example `content-detail:related:list-items:7:1`), so drilling into one also
keeps its name and thumbnail. The only fixed text on the screen is section chrome and the click
snackbar; titles, labels, CTA text, names and captions are generated. The first CTA is the
signed-in User's favorite toggle, backed by `FavoritesRepository`: Room rows on Android/desktop
(`DemoFavoritesRepository`), `/api/me/favorites` in the browser (`RemoteFavoritesRepository`), both
over the User-keyed `CachedFavoritesRepository` in `:core:repository:cache`.

Search keeps the same feature-state / app-rendering split, with a search shell: the
SAGE's `SearchScreen` (`:common:ui:search-screen`) overlays its `SearchField` on an adaptive results grid, with a status-bar scrim
and a back action in the bar. Because the field replaces the top bar, the app's `SearchScreen`
implements SAGE's `ShellChromeScreen` with `ShellChrome(showTopBar = false)`; the shell resets
chrome to its default on every route change, so Search does not restore it on disposal. The field
sends SAGE's `SearchQueryEntered` and
`SearchClearClicked`; `SearchViewModel` feeds them to SAGE's `SearchPipeline` (`:common:search`), which waits 300 ms
after typing and ignores queries shorter than three characters.
A settled query then runs two independent repository calls. The demo `SearchRepository` seeds
each call from the trimmed, lowercased query plus a list/grid salt, so the same query always produces
the same rows and `generated://` artwork, while each call independently picks a random count from
one to twenty results. The list call maps to `ImageNameCaptionListModel` rows and the grid call
to `GridImageListModel` cells; `SearchState` renders them as two headed sections, with per-section
loading and error rows. If both calls come back empty, the screen shows its no-results state.

### Web app and server

`:apps:js` is a Kotlin/JS browser executable gated behind `-Psage.js`. It builds a
`WebSampleAppGraph`, mounts the same `SampleApp` in a `ComposeViewport`, persists settings in
`window.localStorage`, and binds `:core:repository:remote` instead of the demo sources. Artwork is
drawn directly by `:common:images-coil` (SAGE) (`LocalForceFakeImages`), so the browser needs no Coil fetcher.

`:apps:server` is a Ktor/Netty server that holds Users and Sessions in a Room database file
(`SAGE_SAMPLE_DB_PATH`) through `:core:identity`. It serves the webpack bundle from
`src/main/resources/static` with an SPA fallback (`/browse/list-items` and `/settings` both return
`index.html`; a missing asset is a real 404) and a JSON API under `/api` backed by the same
`DemoContent` generators the demo repositories use. `/api/session` signs in (an HttpOnly,
`SameSite=Lax` `sage_session` cookie), reads and ends a Session; every other `/api` route except
`/api/health` is a 401 without one. Unknown `/api` paths are gated too, then a JSON 404, never the
shell. `SAGE_SAMPLE_PORT` / `SAGE_SAMPLE_BIND_HOST` control the listen address,
`SAGE_SAMPLE_SECURE_COOKIE` the cookie's `Secure` flag, and `SAGE_METRICS_PORT` /
`SAGE_METRICS_BIND_HOST` the separate `/metrics` listener (SAGE's `:common:server-metrics`); a
second server on the same host needs its own `SAGE_METRICS_PORT`, or `off`, because a port clash
stops startup.

`SampleRoute`/`SampleRouteUrl` (`:core:nav`) is the pure URL model:
`/home`, `/browse/list-items`, `/home/content-detail/list-items:7`; short links such as `/settings`
land on Home and are canonicalised. `SampleRouteUrl` is a facade over SAGE's `:common:route-url`
`RouteUrlCodec<SampleRoute>` (one rule per destination plus a Home canonicalisation hook), and
`SampleDeepLink` is a `DeepLinkParser` over the same codec. SAGE's `BrowserHistoryBridge<ShellTarget>` (configured in
`WebSampleBindings` over `encodeShellTarget`/`decodeShellTarget`, provided as
`LocalShellBrowserNavigation`) mirrors the shell's routes with `pushState`, applies `popstate` by
driving the shell's navigator, and lets Back use `history.back()` whenever an app entry exists
behind the current URL. Android and desktop pass no browser bridge.

The same route model carries native deep links. `SampleDeepLink` decodes
`sagesample://browse/list-items` (the URI authority is the first route segment, so a link mirrors
the web path) and also accepts a bare path for desktop launch arguments, both through SAGE's
`DeepLinkParser`. Android claims the scheme
in its manifest and offers the intent URI from `onCreate`/`onNewIntent`; desktop offers its first
parseable argument. Both map the route to a `ShellTarget` and offer it to SAGE's
`MutableShellDeepLinkSource` from `:common:ui:tab-shell`; `SampleNavHost` applies the pending target
through SAGE's `ShellDeepLinkEffect`, which consumes the applied target.

The renderer suite is SAGE's `:common:ui:composables`, which owns a renderer for every SAGE model
the sample uses (form rows included) plus the shared-element and animation-scale plumbing. The
sample contributes only the `previewImage` art and the list-item debug overlay flag through
`:core:ui:components:api`'s `sampleRenderers(showListItemDebugOverlay)`. Accessibility labels are
`SampleStringId`s (plus SAGE's `SageComponentStringId`s and `SageSettingsStringId`s) from the
shared strings modules; each composition root installs the graph's `StringProvider` and
`ListItemOverlayProvider` through `ProvideSampleText`, whose overlay-provider overload collects
`showListItemOverlayFlow` itself and delegates to a thin wrapper over SAGE's
`ProvideSageRenderers` with `sampleRenderers`, so the renderers never touch `R.string`.

### Navigation

Navigation uses SAGE's `SageTabShell` (`:common:ui:tab-shell`, from the pinned SAGE). The shared
`:core:ui:shell` declares the app's tabs and screens; each app supplies only its platform seams:

- **The Sign-in gate sits above the tabs.** `SampleApp` takes the graph's `IdentityRepository`, and
  `SampleSignInGateHost` follows its `state` through `SampleSignInGateHolder` (pure policy:
  `:core:nav`'s `SampleSignInGate`). While the startup check runs (`Checking`) it shows a blank
  surface; while Signed out it shows only Login on SAGE's `SageNavScaffold` and centred
  `SageTopBar` with `TopBarLeading.None`: no tabs, no menu, no back arrow. Login is a plain
  Voyager `Screen` in its own root `Navigator`, not a
  `SampleDestination`, so no route, URL or deep link names it, and its `LoginEvent`s are not
  navigation. Platform Back on either surface falls through to the host
  (`gateBackFallsThroughToHost`).
- **Signed in, the shell is keyed on the User.** It is composed only while Signed in, inside
  `key(user.id)`. A Sign out or a Session lost to a 401 removes it from composition, and Voyager
  then disposes every tab's inner navigator with its screens and view models; the next Sign in
  opens fresh tab stacks.
- **The gate keeps the route to restore.** A deep link that arrives while gated is taken off SAGE's
  `ShellDeepLinkSource`, held (the latest one wins) and consumed with the applied target; the shell
  opens on it after Sign in, Home otherwise. While open, the shell reports its active route to the gate, so a 401
  restores the screen the user was on. A deliberate sign-out (`SampleSignInGateHolder.signOut`)
  restores Home instead. The held route survives process restore as its `SampleRouteUrl` string, and
  the holder is built from the current state, so a recreated Signed-in shell never flashes the blank
  surface; known configuration changes recompose the same Activity in place.
- **On the web the URL is the request.** While gated, the history bridge is detached
  (`onShellDisposed`) and the URL is never rewritten, so `/browse/list-items` opened Signed out is
  still in the address bar at Login and is applied by `onShellReady` after Sign in. The shell
  skips the gate's restore route when a browser bridge is present.
- **Destinations** are in `SampleDestination`, which implements SAGE's `RouteDescriptor`.
- **Home, Browse and Search are tabs** (`SampleTabs.kt`), each a SAGE `ShellTab` owning a retained
  inner `Navigator` and a stable root screen, keyed by the destination's `destName`. SAGE's
  `SageTabShell` draws the bottom bar on compact windows and the rail from 600 dp, animates tab
  switches and pushes, leaves a switched-away tab at its root on the next entry, re-taps to pop
  the selected tab to its root, and keeps each tab's root view model and UI state (including the
  Search query and scroll position).
- **Back is SAGE's one policy**: a pushed screen pops inside the active tab, a non-home tab root
  selects Home, and the home root falls through to the host (Android's system Back finishes the
  activity; desktop/web call `onOuterBack`). The top-bar arrow, platform Back and
  `SageEvent.NavigateBack` all run it. Platform Back enters through SAGE's
  `LocalShellPlatformBack`: Android uses its default `BackHandler`, desktop provides
  `DesktopShellPlatformBack` (Escape/Backspace plus the mouse back button) and the web host
  provides `WebPlatformBack` (Escape).
- **Settings** is SAGE's shared settings screen (`:common:ui:settings-screen`), pushed from the
  top bar's menu onto the active tab as a tabless screen (`SettingsScreen` implements SAGE's
  `TablessScreen`). `:features:settings` supplies the app's rows through `SageSettingsContribution`.
- **Component Library** is pushed from the shared Settings screen's Developer section onto the
  active tab (`component-library`, non-top-level). The Developer section is hidden until the user
  unlocks it by tapping Build date five times; its Component library row emits
  `SageSettingsEvent.OpenComponentLibrary`, which the shell maps to the component-library route.
- **List Items, List Items with Images, Grid of Images, and Content Detail** are pushed from
  Browse onto the active tab. All four are non-top-level routes, so the back arrow returns to the
  screen they came from rather than resetting the stack. Grid of Images declares
  `ColumnType.Regular(160)`, so the shared screen renders it with SAGE's `GridScreen` rather than
  `ListScreen`; Content Detail declares `ColumnType.Staggered(320)`, so it keeps the
  single-column list on a compact window and becomes SAGE's staggered grid when the window fits
  more than one column.
- **Feature navigation is translated, not re-implemented.** Features emit SAGE
  `SageEvent`s (`NavigateTo`, `NavigateSingleTopLevel`, `NavigateBack`) through
  `SampleNavEffects`; `SampleNavAction`/`navActionFor` map a known top-level route to
  `ShowTopLevel` (select that tab) and any other route to
  `Push` onto the active tab (Settings and Component Library included), so a feature can reach Settings the same way
  the top-bar menu does. `NavigateBack` runs the shell's Back policy (`ShellNavigator.back`), and
  unknown routes or event types are ignored.
- **Deep links share the browser's route model.** `:core:nav`'s `SampleDeepLink` decodes
  `sagesample://browse/list-items` (the URI authority is the first route segment, so a link mirrors
  the web path) and accepts a bare path for desktop launch arguments. Android's manifest claims
  the scheme, `MainActivity` offers the intent URI from `onCreate`/`onNewIntent`, and desktop offers
  its first parseable argument; each maps the result to a `ShellTarget` and offers it to SAGE's
  `MutableShellDeepLinkSource`. `SampleNavHost` applies the pending target through SAGE's
  `ShellDeepLinkEffect` and consumes the applied target, so a process restore or other recreation, or a
  reopened window, cannot replay the link. While Signed out the gate takes the link instead and the
  shell opens on it after Sign in.
- **The top bar comes from the active route.** Screens report their SAGE
  `ListStateActual.title` through `SampleScreenTitle`, which calls SAGE's `ReportShellTitle`
  inside the shell. The shell shows the reported title and `shouldShowBack` choice (back arrow
  or the menu that opens Settings), falls back to the tab label, hides the bar when a screen
  declares `ShellChromeScreen` (Search does), and resets chrome and title on every route change.
  Navigation-tab labels and icons stay app-owned in `SampleDestination`.
- **Width classes** are SAGE's: 600 dp (compact → medium) and 840 dp (medium → expanded).
  `SampleNavHost` computes the window's class once and provides it via `LocalSampleWidthClass`,
  so the nav suite (bottom bar vs rail) and list/grid layout agree. A screen's
  `ColumnType.One` always renders as `ListScreen`; so does any column type that fits at most
  one column (including a wide `Regular`/`Staggered` on a narrow window, where integer
  division yields 0). More columns use `GridScreen` with `staggered` / `allowHorizScroller`
  from the column type.
- **Each screen resolves its own view model** with `metroViewModel<...>()`. Voyager gives every
  screen its own `ViewModelStoreOwner`, so a view model is retained while its screen stays in the
  back stack (even while another screen covers it) and is cleared when the screen is popped or
  removed; popping and re-pushing a screen builds a fresh one. SAGE's tab shell keeps each tab's
  inner navigator, so a tab root additionally survives switching away and back. Metro contributes
  only the factory (`@ContributesIntoMap` + `@ViewModelKey`); the instance lives in the Voyager
  store, which is why screen view models are not `@SingleIn`.

## Desktop app

`apps/jvm` renders the same UI with Compose Multiplatform desktop. It reuses the feature modules,
the shared `:core` modules and the shared `:core:ui:shell` host; `apps/jvm` keeps only the window,
the desktop graph/storage and the desktop platform seams. The seams differ:

- **Text:** every app binds the shared `SampleStringProvider` from `:core:strings:real`; there is no
  desktop text table and no id → `R.string` map.
- **Theme and font:** the shared `SampleApp` wraps `:core:ui:theme:api`'s
  `SampleTheme(darkTheme, fontFamily)`, with `darkTheme` selected by the shared `ThemeMode` from
  `GeneralSettingsManager.getThemeMode()` (`setting.general.theme`; Android's system bars read the
  same flow). `SettingsManagerBindings.provideGeneralSettingsManager` wraps `Storage` so a valid
  legacy `setting.appearance.theme` value is copied lazily on first theme read when the shared key
  is unset, before any collector observes a theme. `FontChoice` selects `FontFamily.Default` or
  Inter; each app loads its own copies of the Inter OTFs (Android `res/font`, desktop classpath
  `fonts/`) and passes the family in. `FontChoice` and `AnimationScale` live in
  `SampleSettingsManager`, outside any screen's view model; the shared settings managers are bound
  in `:core:settings`' `SettingsManagerBindings`.
- **View model stores:** Voyager supplies per-screen `ViewModelStoreOwner`s only on Android.
  The shell wraps every screen in SAGE's `WithPerScreenViewModelStore`, which on desktop and web
  keeps a store per navigator and screen, so a screen keeps its view model while it stays in the back stack. A popped
  screen's view model is cleared once its closing slide ends.
  Each tab's inner navigator is retained by `TabNavigator`, so a tab root's store survives
  switching tabs here exactly as it does on Android.
- **Back and lifecycle:** SAGE's `DesktopShellPlatformBack`, provided through
  `LocalShellPlatformBack`, feeds window Escape/Backspace and the mouse back button into the
  shared policy, and `rememberWindowFocusLifecycleOwner` turns window focus into the
  `Resume`/`Pause` pair screens expect.
- **Window size:** `rememberPersistedWindowState` restores the size the app was closed with
  through the same `Storage` seam, before the platform window exists, and saves it back while the
  window is floating. The position stays the platform's business.
- **Dispatchers and storage:** `JvmSampleBindings` provides `SageDispatchers` with
  `Dispatchers.Main` backed by `kotlinx-coroutines-swing` (the AWT event queue), plus the JVM
  `Hatchet`, `AppInfo`, and a properties-file `Storage` implementation.

The Metro graph is `JvmSampleAppGraph`; `Main.kt` builds it once and installs its
`metroViewModelFactory` above the window, exactly as `MainActivity` does on Android.

## Telemetry and crash reporting

The sample is an example of SAGE's shared Telemetry. What it sends, and what it never sends, is in
[privacy.md](privacy.md).

- **One module, three small parts.** `:core:telemetry` has everything the apps share. Each app adds only a
  `SampleTelemetryPlatform`: the endpoint, the device facts, the HTTP engine and where the queue lives. On Android and the
  desktop it also provides the `CrashDirectory`. The server sends nothing.
- **Only a release or nightly build that was told where to send reports.** SAGE's app plugins write the endpoint into
  the app (`telemetryEndpoint = true`), blank by default. A development build sends nothing even with an endpoint. The
  code is the same either way: a build that does not report makes no client and no file.
- **The graph lists SAGE's containers**: `TelemetryBindings` (which also binds `Analytics`, so the apps have no provider of
  their own), `StoredTelemetryConsentBindings`, and `CrashBindings` on Android and the desktop, with
  `ExitInfoCrashBindings` for Android's native crashes and ANRs.
- **Launch order matters.** `startTelemetry()` runs as soon as the graph exists, before anything else: in
  `Application.onCreate` on Android and first in the desktop's `main`. The browser puts its crash listeners up even
  before the graph, so its `main` makes the logger and passes it in.
- **The logger counts errors.** Each platform's `Hatchet` is SAGE's Telemetry version. A logged error becomes an `error`
  Event with the logger's tag and nothing else.
- **One place records screens.** `SampleSignInGateHost` knows the screen on display across all of the gate's surfaces, from the
  tab shell's routes or its own Login, and gives it to SAGE's `ScreenViewRecorder`. No screen or view model reports itself.
- **Nothing private fits.** A screen is an object without arguments, an action's detail is an enum or a boolean, and a search
  is only a number. `:uitest`'s `TelemetryTest` reads the request bodies of real use.
- **The user decides** in Settings' Privacy section, which SAGE's screen adds because `SettingsViewModel` passes it a
  `SageTelemetrySetting`.

## Adding a feature

1. Create `features/<name>` with the `sage.jvm` + `sage.di` convention, and depend on
   `projects.core.viewmodel` plus the SAGE modules it needs.
2. Add `:features:<name>` to `settings.gradle.kts` and to the `api(...)` list in
   `core/ui/shell/build.gradle.kts` (that is what puts the feature's view model on both app
   graphs).
3. Write a `<Name>State : ListState` and a `<Name>ViewModel : SampleListViewModel<<Name>State>`,
   using a `<Name>StringId : SageStringId` enum for text. (A screen built on a SAGE-hosted screen
   instead extends SAGE's base, as Settings' view model extends `SageSettingsViewModel`.) Annotate
   the view model with `@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())` +
   `@ViewModelKey`, and send `SageAction.InitNoArgs` from `init`.
4. Map the string ids in `SampleBindings`; no graph accessor is needed for the view model.
5. To make it reachable, add a `SampleDestination`, a `SampleScreen` (resolving it with
   `metroViewModel`), and a `screenFor` branch in `:core:ui:shell`'s `SampleTabs.kt` — plus a nav
   label in `:core:strings:real` and a `SampleTab` if it becomes a top-level tab.
   The compiler then asks for its name in Telemetry (`SampleTelemetryScreens.kt`).
