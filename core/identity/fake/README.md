# `:core:identity:fake`

Deterministic in-memory fakes for the identity seam, used from test source sets only. They let
identity-dependent code run without Room, PBKDF2 hashing, the system clock or a real database.

```kotlin
plugins {
    alias(libs.plugins.sage.jvm)   // plain JVM on purpose: callers are JVM test source sets
}

dependencies {
    api(projects.core.identity)
    api(projects.core.repository.api)
    implementation(libs.kotlinx.coroutines.core)
}
```

## Why plain JVM

The callers are JVM test trees — `:apps:server` and the feature tests use it through
`testImplementation`, and `:uitest`'s harness binds its client-side fake. Building this as a plain
`sage.jvm` module also proves `:core:identity`'s API is usable from a non-multiplatform module.
Depend on it with `testImplementation`; nothing shipped may reference it.

## Public API

### Server-side fakes (`FakeIdentity.kt`)

| Type | Behaviour |
|---|---|
| `FakeClock(var now: Instant)` | A `kotlin.time.Clock` a test sets by hand. |
| `FakeUserDirectory` | In-memory `UserDirectory` with plaintext passwords, exact username/password matching, and readable ids (`user-1`, `user-2`, … in registration order). `registerDemoAccount` delegates to `register`, so a Demo account registers like any other User. |
| `FakeSessionStore(clock = Clock.System)` | In-memory `SessionStore` with readable tokens (`session-1`, …). Enforces `SESSION_LIFETIME` absolute expiry against the clock, allows several Sessions per User, and supports lookup and revocation. |

### Client-side fake (`FakeIdentityRepository.kt`)

`FakeIdentityRepository` implements `:core:repository:api`'s `IdentityRepository` for tests that sit
above the seam (features, the shell, the UI-spec graph). It starts in `initial`, records every
attempt in `signInCalls`, answers `outcome` or throws `failure`, and an accepted outcome moves
`state` to `SignedIn(user)`. `gate` holds each attempt open until the test completes it, so an
in-flight state can be observed. `signOut` increments `signOutCalls` and sets `SignedOut`.
`mutableState` is exposed so a test can drive `Checking` or `SignedIn` directly.

## Dependencies

| Dependency | Why |
|---|---|
| `:core:identity` (`api`) | `UserDirectory`, `SessionStore`, `DemoAccount`, `Session`, `IssuedSession`, `SESSION_LIFETIME` |
| `:core:repository:api` (`api`) | `IdentityRepository`, `IdentityState`, `SignInOutcome` |
| `kotlinx-coroutines-core` | `StateFlow` and `CompletableDeferred` in the client fake |

Test-only: JUnit 4 and `kotlinx-coroutines-test`.

## Tests

`src/test/.../FakeIdentityTest.kt` pins the fakes themselves: exact credential matching and unique
user ids, session lookup/revocation/stacking per User, 30-day expiry against `FakeClock` (live one
millisecond before expiry, gone at it), and seeding plus Sign in through the real shared
`SignInService` (`demo`/`sage` accepted, `demo2`/`nope` rejected). The fakes deliberately keep the
real observable rules so tests that build on them cannot pass against a weaker contract.

## Module facts

- **Plugin:** `sage.jvm`
- **Targets:** JVM only
- **Source sets:** `src/main/kotlin`, `src/test/kotlin`
- **Consumers:** JVM test source sets of `:apps:server`, `:core:repository:demo`, `:features:login`,
  `:features:settings`, and `:uitest`'s harness
