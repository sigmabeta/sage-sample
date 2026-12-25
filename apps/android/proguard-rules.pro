# Telemetry sends the simple names of the screens shown, of the classes that log errors and of the exceptions the
# app throws. Without this rule a minified release would send names that change with every build.
-keepnames class net.sigmabeta.sage.sample.**

# A Telemetry screen is a nested type of a sealed interface; with `-keepnames` alone R8 may drop the outer
# type, which turns its simpleName into the binary name (`SampleTelemetryScreen$Home`). Keeping both the outer type and its nested types
# lets Telemetry read `Home`, the wire name the telemetry screens test pins.
-keep class net.sigmabeta.sage.sample.telemetry.SampleTelemetryScreen
-keep class net.sigmabeta.sage.sample.telemetry.SampleTelemetryScreen$*
