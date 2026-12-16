# `:core:strings:real`

The sample's single id → text table: `SampleStringProvider`, plus the app-graph bindings that every
app shares.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.metro)
}
```

Every app binds it into its Metro graph and installs it at the composition root; the screenshot
harness and `ComponentsPreview` use it directly. There is no Android `R.string` map and no desktop
copy; the only app-owned string resource is `app_name` for the manifest label.

## What it contains

| Piece | Role |
|---|---|
| `SampleStringProvider` | `StringProvider` delegating to SAGE's `MapStringProvider` over the sample's table plus `SageComponentStrings.english`. An unmapped id throws (`No sample string mapping for $id`), so a missing string fails loudly instead of rendering blank. SAGE's formatters handle the `%1$s` / `%1$d` / `%s` / `%d` specifiers. |
| `SampleStringProvider.string(id)` | Non-composable lookup for fixtures and the desktop window title. |
| `SharedAppBindings` | `@BindingContainer` `@ContributesTo(AppScope::class)` providing `StringProvider` → `SampleStringProvider` and `Analytics` → `NoopAnalytics(hatchet)`, both `@SingleIn(AppScope)`. Android, desktop, browser and UI-spec graphs share one copy. Each app still binds its own `Hatchet`, `AppInfo` and `Storage`. |

Values are a plain Kotlin map rather than Compose resources. The sample has a small, static,
English-only table and no resource-codegen need; a `composeResources` pipeline would add build
complexity without changing what the goldens pin.

## Dependencies

| Dependency | Why |
|---|---|
| `:core:strings:api` (`api`) | `SampleStringId` vocabulary |
| `sage.common.di` (`implementation`) | `AppScope`, `@BindingContainer`, `@Provides` |
| `sage.common.analytics` (`implementation`) | `Analytics`, `NoopAnalytics` |
| `sage.common.logging` (`implementation`) | `Hatchet`, passed to `NoopAnalytics` |
| `sage.common.ui.strings` (through `api`) | `MapStringProvider`, `SageComponentStrings`, `StringProvider`, `SageStringId` |

Test-only: JUnit 4, SAGE's `:testing:test-support` (`libs.sage.testing.testSupport`).

## Tests

`SampleStringProviderTest` (in `src/jvmTest`) uses SAGE's `assertStringTableCovers` to assert every
`SampleStringId` and every `SageComponentStringId` has non-blank text, exercises the positional-int,
positional-string and plain-specifier formatters, and checks that an unknown id throws
`IllegalStateException`.

## Module facts

- **Plugins:** `sage.kmp` + `sage.kmp.js` + Metro
- **Targets:** Android + JVM, plus JS under `-Psage.js`
- **Source sets:** `src/commonMain/kotlin`, tests in `src/jvmTest/kotlin`
- **Consumers:** every app graph, `:core:ui:previews`, `:core:ui:components:api`'s Android preview
  harness, the feature screenshot fixtures and `:uitest`
