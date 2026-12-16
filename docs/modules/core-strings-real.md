# `:core:strings:real`

The sample's single id → text table: `SampleStringProvider`.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.metro)
}
```

Every app binds it into its Metro graph and installs it at the composition root; the screenshot
harness and `ComponentsPreview` use it directly. There is no Android `R.string` map and no desktop
copy any more — the only app-owned string resource is `app_name` for the manifest label.

## What it contains

| Piece | Role |
|---|---|
| `SampleStringProvider` | `StringProvider` delegating to SAGE's `MapStringProvider` over the sample's table plus `SageComponentStrings.english`. An unmapped id throws, so a missing string fails loudly instead of rendering blank. SAGE's `formatPlaceholders` handles the `%1$s` / `%1$d` / `%s` / `%d` specifiers. |
| `SampleStringProvider.string(id)` | Non-composable lookup for fixtures and the desktop window title. |
| `SharedAppBindings` | `@ContributesTo(AppScope::class)` container binding `StringProvider` to `SampleStringProvider` and `Analytics` to `NoopAnalytics`, so the Android, desktop, browser and UI-spec graphs share one copy. Each app still binds its own `Hatchet`, `AppInfo` and `Storage`. |

Values are a plain Kotlin map rather than Compose resources. The sample has a small, static,
English-only table and no resource-codegen need; a `composeResources` pipeline (and its
Paparazzi classpath workaround) would add build complexity without changing what the goldens pin.

## Tests

`SampleStringProviderTest` (in `src/jvmTest`) uses SAGE's `assertStringTableCovers` to assert every
`SampleStringId` and `SageComponentStringId` has non-blank text, exercises the positional/plain
formatters, and checks that an unknown id throws.

## Module facts

- **Plugins:** `sage.kmp`, Metro
- **Source set:** `src/commonMain` (+ `src/jvmTest`)
- **Dependencies:** `projects.core.strings.api` (`api`); SAGE `di`, `analytics` and `logging`;
  test-only `libs.sage.testing.testSupport`
- **Consumers:** `:apps:android`, `:apps:jvm`, `:core:ui:previews`, `:core:ui:components:api`'s
  Android preview harness.
