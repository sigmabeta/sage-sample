pluginManagement {
    // Listed here because sage.settings itself brings the Android and Kotlin plugins, before it can add repositories.
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    // SAGE's settings plugin must be resolvable before any catalog exists, so it is included here.
    includeBuild("sage/sage-build-logic/sage-settings")
}

// Copies local.properties into sage/, sets the plugin/library repositories, the `libs` catalog
// (sage/gradle/libs.versions.toml) and TYPESAFE_PROJECT_ACCESSORS.
plugins {
    id("sage.settings")
}

includeBuild("sage/sage-build-logic")
includeBuild("sage")

rootProject.name = "sage-sample"

include(
    ":apps:android",
    ":apps:jvm",
    ":apps:server",
    // The macrobenchmark test APK. Its driver, result contract and device script come from SAGE
    // (:sage:testing:perfbench*). Nothing shipped depends on it.
    ":benchmark",
    ":core:database",
    ":core:identity",
    ":core:identity:fake",
    ":core:models:api",
    ":core:nav",
    ":core:repository:api",
    ":core:repository:cache",
    ":core:repository:demo",
    ":core:repository:remote",
    ":core:settings",
    ":core:strings:api",
    ":core:strings:real",
    ":core:telemetry",
    ":core:telemetry:fake",
    ":core:ui:components:api",
    ":core:ui:previews",
    ":core:ui:shell",
    ":core:ui:theme:api",
    ":core:viewmodel",
    ":features:browse",
    ":features:browse:screenshot",
    ":features:componentlibrary",
    ":features:componentlibrary:screenshot",
    ":features:contentdetail",
    ":features:contentdetail:screenshot",
    ":features:home",
    ":features:home:screenshot",
    ":features:login",
    ":features:login:screenshot",
    ":features:listitems",
    ":features:listitems:screenshot",
    ":features:search",
    ":features:search:screenshot",
    ":features:settings",
    ":features:settings:screenshot",
    // Compose UI specs that drive the real shell over a fake graph, on the desktop JVM and on a
    // device. Test-only; nothing depends on it.
    ":uitest",
)

// The browser app (and the Kotlin/JS variants its shared deps expose via sage.kmp.js) is gated
// behind -Psage.js so ordinary Android/JVM builds and IDE syncs never configure Kotlin/JS. The
// server's web-bundle wiring is gated to match.
if (providers.gradleProperty("sage.js").orNull.toBoolean()) {
    include(":apps:js")
}
