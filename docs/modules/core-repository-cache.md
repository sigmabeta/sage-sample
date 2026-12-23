# `:core:repository:cache`

The User-keyed favorites cache that both favorites implementations put in front of their store.
`:core:repository:api` keeps only the `FavoritesRepository` seam; this module holds the concrete
cache, so the seams module stays interfaces, wire DTOs and route constants.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
}
```

Multiplatform because its two users are on different targets: `:core:repository:demo` (JVM, Room
rows) and `:core:repository:remote` (KMP including JS, `/api/me/favorites`). Both take it as an
`implementation` dependency; features never see it.

## Types

- `FavoritesSource` — where favorites are really kept: `suspend load(user): Set<ContentId>` and
  `suspend set(user, contentId, favorite)` (throws when the change cannot be saved).
- `CachedFavoritesRepository(identity, source, scope)` — a `FavoritesRepository` holding one User's
  set in memory. It is app-scoped and outlives a Sign out, so it is keyed by User id: the held set
  is dropped whenever `identity` leaves `SignedIn` or switches User, and it only emits for the
  currently signed-in User. Signed out, `favorites` is empty and `setFavorite` returns `FAILED`.
  Writes are serialized by a mutex, applied optimistically to the flow, and rolled back when the
  source throws (`FAILED`); cancellation is rolled back and rethrown. A write that asks for what is
  already so returns `UNCHANGED`. After a failed load the flow emits empty and stays open; the next
  write loads again, and the flow then emits what the source holds. If that load fails too, the
  write returns `FAILED`.

## Dependencies

| Dependency | Why |
|---|---|
| `:core:repository:api` (`api`) | `FavoritesRepository`, `IdentityRepository`, `IdentityState`, `User` |
| `:core:models:api` (through `api`) | `ContentId` |
| `kotlinx-coroutines-core` | `Flow`, `StateFlow`, `Mutex`, `flatMapLatest` |

Test-only: JUnit 4 and `kotlinx-coroutines-test`.

## Tests

`CachedFavoritesRepositoryTest` (`jvmTest`): signed out has no favorites and cannot change any; a
signed-in User sees what the source holds for them; (un-)favoriting reaches the source and the
flow; a source failure reverts the change and returns `FAILED`; asking for what is already so returns
`UNCHANGED`; favorites that failed to load appear once a later write has loaded them; signing in as another User never
shows the previous User's set (with or without a Signed out step); and signing out drops the cache
so the next Sign in reads the source again.

## Module facts

- **Plugins:** `sage.kmp` + `sage.kmp.js`
- **Targets:** Android + JVM, plus JS under `-Psage.js`
- **Source sets:** `src/commonMain/kotlin`, tests in `src/jvmTest/kotlin`
- **Consumers:** `:core:repository:demo` and `:core:repository:remote` (internal implementation
  dependencies)
