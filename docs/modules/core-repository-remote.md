# `:core:repository:remote`

HTTP implementations of the repository seams, bound by the browser app.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.metro)
    alias(libs.plugins.kotlin.serialization)
}
```

## Pieces

| Type | Role |
|---|---|
| `SampleApiClient` | Typed GET over an `HttpClient`: appends `SampleApiParams`, decodes JSON, and throws the server's message in an `HttpException` for non-2xx responses. A 401 on a GET is not thrown: it reports the refusal to `RemoteSessionState`, waits until Signed in again and retries, so the screen stays loading and recovers without an error row. `send(method, path)` sends a JSON `{}` body (the server requires `application/json` on state-changing calls); a 401 there reports the refusal and throws instead of replaying the change for the next User. |
| `RemoteSessionState` | The shared `IdentityState` (`@SingleIn` + `@Inject`); `rejected(sentWith)` ignores a 401 for a Session older than the current one; `awaitSignedIn` suspends until signed in. |
| `RemoteIdentityRepository` | `IdentityRepository` over `/api/session`: `GET` at startup (200 → Signed in; 401/no answer → Signed out), JSON `POST` to Sign in (200/401/429 + `Retry-After`; 5xx, other statuses and network failures are `Unreachable`), JSON `DELETE` to Sign out (Signed out locally whatever the answer). |
| `RemoteFavoritesRepository` | `/api/me/favorites` behind `:core:repository:cache`'s User-keyed cache: `GET` on load (malformed ids ignored), JSON `PUT`/`DELETE` per content id. |
| `RemoteHomeRepository` | Count/item/grid endpoints; reads the Settings demo outcome per call. |
| `RemoteContentDetailRepository` | `/api/content`; a null or malformed wire detail is the not-found state. |
| `RemoteSampleItemRepository` / `RemoteGridOfImagesRepository` | Paged item endpoints. |
| `RemoteSearchRepository` | `/api/search` with `q` + `kind`. |

The repositories are `@SingleIn` + `@ContributesBinding(AppScope)` + `@Inject`. `SampleApiClient` is
provided by the browser app's graph with the page origin as its base URL, the `RemoteSessionState`,
and JSON content negotiation. The API is same-origin only: the Session is an HttpOnly `SameSite=Lax`
cookie the browser sends, and Kotlin never handles the token.

The Settings demo outcome is applied client-side and read when a load is collected: `EMPTY` returns
an empty success and `ERROR` fails without issuing a request. The server always returns content.
`RemoteContentDetailRepository` has no outcome branch.

## Dependencies

| Dependency | Why |
|---|---|
| `:core:repository:api` (`api`) | Seams, wire DTOs, routes |
| `:core:repository:cache` (`implementation`) | User-keyed favorites cache |
| `:core:settings` (`api`) | Demo outcome |
| `sage.common.di` (`implementation`) | `AppScope` and Metro annotations |
| `sage.common.connectivity` (`api`) | `HttpException` thrown on non-2xx answers |
| `ktor-client-core`, `ktor-client-content-negotiation` (`api`) | HTTP client and JSON bodies |
| `ktor-serialization-kotlinx-json`, `kotlinx-serialization-json` (`implementation`) | Wire JSON |
| `kotlinx-coroutines-core` (`implementation`) | Flows and the startup/session coroutines |
| `ktor-client-js` (`jsMain`, only when `-Psage.js`) | Browser engine |

Test-only (`jvmTest`): JUnit 4, `kotlinx-coroutines-test`, Ktor `MockEngine`, content negotiation and
JSON.

## Tests

`RemoteRepositoriesTest` runs on the JVM against Ktor's `MockEngine` and covers endpoint paths and
query parameters, wire decoding, the client-side outcome branches (no request in EMPTY/ERROR),
non-2xx error messages and failing list requests becoming `LCE.Error` with the operation name.
`RemoteIdentityRepositoryTest` covers the startup check (200, 401, unreachable), every Sign in
outcome (including `Retry-After` parsing), Sign out, a content call's 401 → Signed out → retried
after Sign in, and a stale 401 not signing out a newer Sign in. `RemoteFavoritesRepositoryTest`
covers loading, JSON `PUT`/`DELETE`, reverting a refused change, and a 401 on a change signing out
without replaying it.

## Module facts

- **Plugins:** `sage.kmp` + `sage.kmp.js` + Metro + `kotlin.serialization`
- **Targets:** Android + JVM, plus JS under `-Psage.js`
- **Source sets:** `src/commonMain/kotlin` (plus `jsMain` when JS is enabled), tests in
  `src/jvmTest/kotlin`
- **Consumers:** `:apps:js` (the browser app); `:apps:android` and `:apps:jvm` bind
  `:core:repository:demo` instead
