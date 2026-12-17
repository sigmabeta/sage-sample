# `:core:ui:components:api`

The sample's configuration for SAGE's shared renderer suite (`:common:ui:composables`). The suite
itself — `ListModel.Content`, the per-model renderers (including the shared form rows), the `subs/`
and `utils/` building blocks, and the `@Preview` harnesses — lives in SAGE and is re-exported here
so every app gets it from one dependency.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.sage.compose.kmp)
}
```

It is multiplatform (`commonMain`) because its Compose code is shared by Android, desktop and the
browser.

## The seam

SAGE's `ListModel.Content` consults `LocalSageRenderers.current.contentFor` before its built-in
renderers, and falls through to the built-ins when it returns `null`. Every model the sample uses,
including the shared form rows, renders through SAGE's built-ins, so `SampleRenderers.kt` sets no
`contentFor` and only plugs in the preview art:

```kotlin
val SampleRenderers = SageRenderers(
    previewImage = { sourceInfo, modifier ->
        GeneratedBitmap(sourceInfo = sourceInfo.info.toString(), modifier = modifier)
    },
)
```

`previewImage` plugs SAGE's `:common:images-coil` generated art back into SAGE's inspection-mode
stand-in (`FakeImage`), keeping the Paparazzi goldens byte-identical.

The apps install this config with `ProvideSampleText` (in `ProvideSampleText.kt`), a thin wrapper
over SAGE's `ProvideSageRenderers` with `SampleRenderers`, which installs SAGE's
`LocalSageStringProvider` and `LocalSageRenderers` together.

## Surface

| Area | Contents |
|---|---|
| `SampleRenderers.kt` | `SampleRenderers`: `previewImage` (SAGE's `:common:images-coil` art) |
| `ProvideSampleText.kt` | `ProvideSampleText`, a thin wrapper over SAGE's `ProvideSageRenderers` with `SampleRenderers`. |

## Design choices

- Domain-specific models and their domain types are not part of the shared suite; an app adds its
  own alongside this module.
- Accessibility text uses `SampleStringId` + SAGE's `LocalSageStringProvider`, and SAGE's renderers
  read their eight `SageComponentStringId`s from the same provider through `ProvideSageRenderers`.
- The module has no tests: it is exercised through the app modules' render tests and previews.

## Module facts

- **Targets:** Android + JVM; JS (Node) when built with `-Psage.js`
- **Source sets:** `commonMain` (`SampleRenderers` + `ProvideSampleText`)

## Dependencies

| Dependency | Why |
|---|---|
| `sage.common.ui.composables` (`api`) | SAGE's shared renderer suite — `ListModel.Content`, `SageRenderers`, `ProvideSageRenderers`, the shared form rows, and (transitively) the `ListModel` vocabulary, `StringProvider`/`SageStringId`, `ActionSink`, `SourceInfo`/`ArtworkCorner` |
| `:core:strings:api` (`api`) | The shared `SampleStringId` vocabulary |
| `:common:images-coil` (SAGE) | `SampleRenderers.previewImage` draws generated art in previews |

## Conventions

- Renderers never read `R.string`. Accessibility text goes through `SampleStringId` /
  `SageComponentStringId` and the shared provider; the strings module owns the values.
- Keep renderers model-generic. Screen-specific models do not belong here; build forms from SAGE's
  shared form rows in `:common:ui:components`.
