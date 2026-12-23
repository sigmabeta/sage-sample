plugins {
    // Plain JVM: its callers are the desktop and Android apps' JVM test source sets. Depend on it with
    // `testImplementation` only.
    alias(libs.plugins.sage.jvm)
}

sageJvm {
    // Test-only and never on a device: it runs the JDK's own HTTP server.
    androidApiCheck = false
}

dependencies {
    api(projects.core.telemetry)
    implementation(libs.kotlinx.coroutines.core)
}
