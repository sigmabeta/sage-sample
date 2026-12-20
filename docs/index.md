---
hide:
  - navigation
  - toc
---

<h1 class="sample-sr-only">SAGE Sample</h1>

<div class="sample-hero">
  <div class="sample-hero__text">
    <p>The reference app for <a href="https://github.com/sigmabeta/sage">SAGE</a>. One Kotlin
    Multiplatform codebase with a shared Compose UI that runs on Android, on the desktop and in a
    web browser, and the patterns other SAGE apps copy.</p>
    <p>
      <a class="md-button md-button--primary" href="download/">Download</a>
      <a class="md-button" href="run/">Run it</a>
      <a class="md-button" href="https://github.com/sigmabeta/sage-sample/blob/main/docs/architecture.md">Read the architecture</a>
    </p>
  </div>
  <figure class="sample-shot">
    <img src="assets/sample-home.png" alt="SAGE Sample's Home screen on a tablet, with a featured item and rows of generated artwork" width="625" height="1000">
  </figure>
</div>

---

## What's inside

Every screen is filled with generated content, so there is no real data to set up: the same item
always shows the same name and artwork, wherever you open it.

<div class="grid cards" markdown>

-   :material-account-key-outline:{ .lg .middle } &nbsp; __Sign in__

    ---

    Demo accounts `demo` and `demo2`, both with the password `sage`. Users and sessions live in a
    real database, so favorites follow you.

-   :material-home-outline:{ .lg .middle } &nbsp; __Home__

    ---

    A featured item that changes daily, followed by rows of generated artwork. A setting builds
    a different random set of rows instead.

-   :material-view-grid-outline:{ .lg .middle } &nbsp; __Browse and detail__

    ---

    A text list, a list with images, a grid of 50 images, and a detail screen with actions,
    a favorite toggle and related items.

-   :material-magnify:{ .lg .middle } &nbsp; __Search__

    ---

    Results as a list and as a grid. The same query always gives the same results.

-   :material-cog-outline:{ .lg .middle } &nbsp; __Settings__

    ---

    SAGE's shared settings screen: light, dark or system theme, the system font or Inter, a
    simulated loading delay, the list-item debug overlay and the UI component gallery.

-   :material-devices:{ .lg .middle } &nbsp; __Every window__

    ---

    Phones get a bottom navigation bar; wider windows get a side rail and multi-column grids.
    Deep links open any screen directly.

</div>

## How it's built

<div class="grid cards" markdown>

-   :material-puzzle-outline:{ .lg .middle } &nbsp; __Features own state__

    ---

    Each feature module is a ViewModel over SAGE's list models. It emits events; the app decides
    where they navigate and how they render.

-   :material-needle:{ .lg .middle } &nbsp; __Metro and Voyager__

    ---

    Compile-time dependency injection with Metro, and Voyager navigation with one retained stack
    per tab.

-   :material-camera-outline:{ .lg .middle } &nbsp; __Tested on every target__

    ---

    Paparazzi screenshot goldens for every screen state, UI specs that run headless on the desktop
    and on a device, and device benchmarks for scrolling and startup.

</div>

---

<p style="text-align: center; color: var(--md-default-fg-color--light);">
SAGE Sample is an open-source app by
<a href="https://github.com/sigmabeta">sigmabeta</a>.
</p>
