# `:core:repository:api`

The sample's data seams plus the JSON contract shared by `:apps:server` and
`:core:repository:remote`. Features depend only on the interfaces here; each app binds an
implementation (`:core:repository:demo` on Android/desktop, `:core:repository:remote` on the web).

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.kotlin.serialization)
}
```

## Seams

| Interface | Methods | Used by |
|---|---|---|
| `HomeRepository` | `suspend itemCount(seed)`, `suspend itemAt(seed, index)`, `gridImages(seed, limit): Flow<LCE<List<HomeItem>>>` | Home modules |
| `ContentDetailRepository` | `load(ContentId): Flow<LCE<ContentDetail?>>` (`null` is explicit not-found) | Content detail |
| `SampleItemRepository` | `load(offset, limit)` + `load()` | List Items, List Items with Images |
| `GridOfImagesRepository` | `load(offset, limit)` + `load()` | Grid of Images |
| `SearchRepository` | `searchList(query)`, `searchGrid(query)` | Search |
| `IdentityRepository` | `state: StateFlow<IdentityState>`, `suspend signIn(username, password): SignInOutcome`, `suspend signOut()` | Login, Sign-in gate, Settings |
| `FavoritesRepository` | `favorites: Flow<Set<ContentId>>`, `suspend setFavorite(contentId, favorite): FavoriteChange` | Content detail favorites |

`itemCount`/`itemAt` are suspend because the browser's implementation performs HTTP; the demo
implementation is a direct call. The list calls carry operation-name constants and catalogue sizes
(`LIST_ITEMS_*`, `GRID_OF_IMAGES_*`, `CONTENT_DETAIL_OPERATION_NAME`) so features and
implementations agree. `SearchResultKind`, `searchSeedFor`, `normalizeSearchQuery`,
`MIN_SEARCH_QUERY_LENGTH`, `MIN_SEARCH_RESULT_COUNT`, `MAX_SEARCH_RESULT_COUNT` and the operation
names live here too: the demo generator, the HTTP client and Search's artwork/content-id derivation
all use the same deterministic seed.

## Identity

`IdentityRepository` is the client's Session behind one seam. `IdentityState` is `Checking` (the
startup check has not answered; the gate shows neither Login nor content, so a signed-in client does
not flash Login), `SignedOut`, or `SignedIn(user: User)`. `SignInOutcome` is `Accepted(user)`,
`Rejected`, `Throttled(retryAfter: Duration)` or `Unreachable`. `User(id, username)` is this
module's own type, not `:core:identity`'s, because this module compiles to JS. `state` also drops to
`SignedOut` on its own when the identity source refuses the Session (a content call answered 401 on
the web); no screen reports that itself.

`SignOutRequested(source)` is the `SageEvent` a feature emits to ask the app to sign out
deliberately, so the gate can restore Home rather than the screen the user signed out from. It
lives here because features and `:core:nav` already depend on this module.

## Favorites

`FavoritesRepository` exposes the signed-in User's favorites and a settable/removable toggle. `setFavorite`
returns a `FavoriteChange`: `CHANGED`, `UNCHANGED` when they already were as asked, or `FAILED`, with `favorites`
as they were, when the client is signed out or the store could not save. Both implementations put `:core:repository:cache`'s User-keyed cache in front of their store.

## Wire models

`RepositoryWire.kt` defines `@Serializable` DTOs separate from the domain models, plus their
mappings (`toDto`, `toDomain`, `toDomainOrNull`). The one place they differ materially is icons: a
`ContentAction` carries SAGE's sealed `Icon` in the app and a stable wire name (for example
`"play"`) on the wire. `Icon.wireName()` / `iconFromWireName()` convert in both directions, and an
unknown name falls back to `Icon.Description` rather than failing a screen. A malformed content id
in a wire detail decodes to `null` through `toDomainOrNull`.

`SampleApiRoutes` and `SampleApiParams` own every path and query parameter name:

- `SampleApiRoutes` — `HEALTH`, `HOME_COUNT`, `HOME_ITEM`, `HOME_GRID`, `CONTENT_DETAIL`,
  `LIST_ITEMS`, `GRID_OF_IMAGES`, `SEARCH`, `SESSION`, `ME_FAVORITES`, `ME_FAVORITE_PARAM`,
  `meFavorite(contentId)`.
- `SampleApiParams` — `SEED`, `INDEX`, `LIMIT`, `OFFSET`, `CONTENT_ID`, `QUERY`, `KIND`.
- `normalizedPage(offset, limit)` clamps paging to `0..` and `1..MAX_PAGE_LIMIT`, defaulting
  `limit` to `DEFAULT_PAGE_LIMIT`.

The Session resource (`/api/session`) takes `SignInRequest(username, password)`, answers with
`SessionResponse(user: UserDto(id, username))`, and failures are `ApiErrorResponse(error)`. Favorites
answer with `FavoritesResponse(contentIds)`; `PUT`/`DELETE` `/api/me/favorites/{contentId}` are
answered `204`. The Session token rides in an HttpOnly cookie the server sets, so no DTO carries it.
Row shapes: `HomeCountResponse`, `HomeItemResponse`, `HomeItemsResponse`, `SampleItemsResponse`,
`SearchResultsResponse`, `ContentDetailResponse`, `HealthResponse`; `docs/modules/apps-server.md`
lists every status.

## Dependencies

| Dependency | Why |
|---|---|
| `:core:models:api` (`api`) | Domain rows and the Content detail route codec |
| `sage.common.appcomm` (`api`) | `LCE` and `SageEvent` |
| `kotlinx-coroutines-core` (`api`) | `Flow`, `StateFlow` |
| `kotlinx-serialization-json` (`api`) | `@Serializable` wire DTOs |

## Tests

`RepositoryWireTest` round-trips every simple row and a full `ContentDetail` including icons,
checks every icon's wire name round trip and unique names (unknown name returns `null`), asserts
malformed content ids decode to `null`, and pins the paging bounds and defaults.

## Module facts

- **Plugins:** `sage.kmp` + `sage.kmp.js` + `kotlin.serialization`
- **Targets:** Android + JVM, plus JS under `-Psage.js`
- **Source sets:** `src/commonMain/kotlin`, tests in `src/jvmTest/kotlin`
- **Consumers:** every feature, `:core:repository:demo`, `:core:repository:remote`,
  `:apps:server`, `:core:nav`
