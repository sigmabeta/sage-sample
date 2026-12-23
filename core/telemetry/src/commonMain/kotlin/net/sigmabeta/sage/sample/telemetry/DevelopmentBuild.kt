package net.sigmabeta.sage.sample.telemetry

/** The version SAGE gives a build that is neither a release nor a nightly. */
private const val DEV_VERSION_NAME = "0.0.0-dev"

/**
 * Whether [versionName] is a development build's. Desktop and browser apps have no build type to ask, and Telemetry
 * sends `AppInfo.isDebug` as the build's environment, `debug` or `release`.
 */
fun isDevelopmentBuild(versionName: String): Boolean = versionName == DEV_VERSION_NAME
