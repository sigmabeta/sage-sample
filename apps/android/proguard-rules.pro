# Telemetry sends the simple names of the screens shown, of the classes that log errors and of the exceptions the
# app throws. Without this rule a minified release would send names that change with every build. The release is not
# minified today; the rule is here so that turning R8 on doesn't silently break those names.
-keepnames class net.sigmabeta.sage.sample.**
