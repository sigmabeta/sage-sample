# `:core:repository:demo`

The deterministic in-process data source. Android and desktop bind it; `:apps:server` calls the same
generators to answer the browser's requests.

```kotlin
plugins {
    alias(libs.plugins.sage.jvm)   // JVM-only: SAGE's StringGenerator lives in a JVM source set
    alias(libs.plugins.metro)
}
```

## Why JVM-only

The content generators use SAGE's `ui.strings` `StringGenerator`, which is published from a JVM
source set and therefore has no JS variant. Keeping this module JVM-only is what lets the feature
modules and repository interfaces stay multiplatform without dragging the generator into the
browser; the browser uses `:core:repository:remote` instead.

## Generators

`DemoContent` is a pure object and the single source of truth for the sample's data:

| Function | Result |
|---|---|
| `homeItemCount(seed)`, `homeItem(seed, index)`, `homeGrid(seed, limit)` | An 18-item seeded Home catalog per module seed |
| `contentDetail(ContentId)` | Full detail seeded from a 64-bit FNV-1a hash of the ID; its title is the source row's own name when the ID came from a surface; `null` for an unknown namespace |
| `sampleItems(offset, limit, total)` | A window of the seeded List Items / Grid catalog; offsets past the end return an empty page |
| `searchResults(query, kind)` / `searchResultsForSeed(seed)` | Deterministic results seeded by the normalized query + kind, or by the seed a route carries; fewer than `MIN_SEARCH_QUERY_LENGTH` characters returns empty, otherwise 1–20 rows |

The same seed produces the same rows on Android, desktop and the server. The Settings demo outcome
(content/empty/error) is applied by the repository wrappers, not by `DemoContent`, so the server
always returns content and only the local clients simulate terminal states.

## Bindings

`DemoRepositories.kt` contains `DemoHomeRepository`, `DemoContentDetailRepository`,
`DemoSampleItemRepository`, `DemoGridOfImagesRepository` and `DemoSearchRepository`. Each is
`@SingleIn` + `@ContributesBinding(AppScope)` + `@Inject`, and reads
`SampleSettingsManager.demoOutcome` when a load is requested (not at construction):
`CONTENT` generates, `EMPTY` returns empty content, `ERROR` throws `demoOutcomeFailure()` (or emits
`LCE.Error` with the operation name for flows). `DemoContentDetailRepository` has no outcome
branch; a missing ID is its explicit not-found result.

`DemoFavoritesRepository` is the Android and desktop `FavoritesRepository`: it delegates to
`:core:repository:cache`'s `CachedFavoritesRepository` over `DemoFavoritesSource`, which stores
favorites as rows in the app's `SampleDatabase` (`favorites` table) keyed by User id.

## Identity

`DemoIdentityRepository` is the Android and desktop `IdentityRepository`: `:core:identity`'s
`SignInService` and `SessionStore` run in-process with the fixed limiter client key `"local"`. The
Session token is kept in SAGE `Storage` (`identity.session_token`; empty means none), so it survives
a restart. At startup it seeds the Demo accounts and looks the stored token up: a live Session is
`SignedIn`, and an unknown, revoked or expired one is cleared and `SignedOut`. Seeding and Sign in
run PBKDF2 on `SageDispatchers.computation` (seeding and startup lookup run on the disk/computation
dispatchers). Sign in waits for the startup check and seeds, revokes the Session it replaces, then
persists the new token; Sign out waits for startup, revokes the stored Session, clears the token and
sets `SignedOut`.

`DemoIdentityBindings` builds `RoomUserDirectory`, `RoomSessionStore` and `SignInService` (with
`SignInLimiter()`) over a `SampleDatabase` that the app provides. This module never builds the
database: the Android app ships this JVM library against `:core:database`'s Android variant, which
has no `SampleDatabases` (the JVM builders), so the app chooses `AndroidSampleDatabases.file(context)`
or `SampleDatabases.file(path)`. The database comes in transitively through `:core:identity`'s
`api` dependency.

## Dependencies

| Dependency | Why |
|---|---|
| `:core:repository:api` (`api`) | The repository and identity seams, `User`, `IdentityState`, `SignInOutcome` |
| `:core:repository:cache` (`implementation`) | The User-keyed favorites cache |
| `:core:settings` (`api`) | The Settings demo outcome read per load |
| `:core:identity` (`api`) | Identity rules, Room stores, `SignInService`, `DemoAccounts`, and `:core:database` types |
| `sage.common.di` (`implementation`) | `AppScope` and Metro `@SingleIn`/`@ContributesBinding` |
| `sage.common.ui.strings` (`api`) | `StringGenerator` for generated content |
| `sage.common.appcomm` (`api`) | `LCE` |
| `sage.common.storage.common` (`implementation`) | The `Storage` seam for the Session token |
| `sage.common.coroutines` (`implementation`) | `SageDispatchers` |

Test-only: `:core:identity:fake`, JUnit 4, `kotlinx-coroutines-test` and SAGE `test-support`
(`FakeStorage`).

## Tests

- `DemoIdentityRepositoryTest` — startup with a missing, valid, expired or unknown token, seeding,
  every Sign in outcome, throttling, Sign out, Session replacement and a rejected Sign in keeping
  the stored Session.
- `DemoFavoritesRepositoryTest` — favorites stored per User in Room, isolation between `demo` and
  `demo2`, persistence across a new repository over the same database, and signed-out refusal.

The content repository tests live beside the features that consume them (`:features:home`,
`:features:contentdetail`, `:features:listitems`, `:features:search`), with a `jvmTest` dependency on
this module. They pin determinism, paging, empty/error outcomes and outcome re-reads.

## Module facts

- **Plugins:** `sage.jvm` + Metro
- **Targets:** JVM only
- **Source sets:** `src/main/kotlin`, tests in `src/test/kotlin`
- **Consumers:** `:apps:android` and `:apps:jvm` (bound in their graphs), `:apps:server` (calls
  `DemoContent` directly)
