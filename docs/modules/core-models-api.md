# `:core:models:api`

The sample's shared domain model: the types features, navigation and the screenshot generator all
speak, plus the Content detail route codec that belongs to `ContentId`.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
}
```

## Contents

| Type | Used by |
|---|---|
| `HomeItem(id, title)` | Home repository, modules, `:core:ui:previews`' generator |
| `SampleItem(id, name, caption)` | List Items repositories, states, generator |
| `SearchResult(id, name, caption)` | Search repository, state, generator |
| `ContentDetail`, `ContentDetailField`, `ContentAction(icon: Icon)`, `RelatedContent`, `ContentItem` | Content detail repository/state, generator |
| `ContentId` | Every surface that opens Content detail and the route codec |
| `ContentArtworkSize(width, height, corner: ArtworkCorner?)` | The optional artwork cache hint carried by a Content detail route |
| `contentDetailRoute(id, artwork)`, `contentDetailIdFromRoute`, `contentDetailArtworkFromRoute`, `contentIdOrNull`, `relatedContentId`, `contentItemContentId`, `contentHeroImageSeed`, `contentDetailRelatedImageSeed`, `contentDetailItemImageSeed`, `isKnownContentId`, `DEFAULT_CONTENT_ID`, `CONTENT_DETAIL_ROUTE` | Every feature that links to detail, `:core:nav`, `:core:ui:shell` |

`ContentId` is validated in its constructor: non-empty and restricted to `A-Za-z0-9_.:-`, so an ID
can travel in a route without escaping. `contentIdOrNull` is the non-throwing parse for untrusted
route text. It is a plain data class rather than a value class because the browser compiles the
same contract and `@JvmInline` is JVM-only.

The route codec moved with `ContentId`: it is the destination's data contract, not a
content-detail-feature detail, and `:core:nav` must decode a route without depending on a feature.
`ContentArtworkSize` (`256x256` or `256x256:16`, with `circle` for a circular corner) is a cache
hint, not content: the hero is still seeded by the ID. Routes without it decode to `null`.
Related and part IDs embed the parent ID (`content-detail:related:<parent>:<row>`) so equal numeric
row ids in different details do not collide; a route's ID is also its artwork seed through
`contentHeroImageSeed`. `isKnownContentId` accepts the namespaces the demo repository can generate
(`home`, `browse`, `search`, `list-items`, `list-items-with-images`, `grid-of-images`,
`content-detail`), which keeps a stale or hand-typed link in the explicit not-found state.

Keeping the models here is what lets `FakeModelGenerator` live in the preview harness and return
real domain objects, rather than a parallel fake vocabulary.

## Tests

`ContentDetailRouteTest` pins `ContentId` validation (allowed characters rejected/accepted,
non-throwing parse), route encode/decode, missing and malformed ids decoding to `null`, namespaced
and nested related/part IDs, source-matched hero artwork seeds, the deterministic fallback seed for
Browse and unrecognized IDs, and `isKnownContentId`'s accepted namespaces.

## Module facts

- **Plugins:** `sage.kmp` + `sage.kmp.js` (multiplatform; no Compose, no Android)
- **Targets:** Android + JVM, plus JS under `-Psage.js`
- **Source sets:** `src/commonMain/kotlin`, tests in `src/jvmTest/kotlin`
- **Dependencies:** `sage.common.ui.iconsApi` (`api`, for `ContentAction.icon`),
  `sage.common.images` (`api`, for `ContentArtworkSize.corner`'s `ArtworkCorner`)
- **Consumers:** every feature, `:core:nav`, `:core:repository:api`, `:core:ui:previews` and
  `:core:ui:shell`
