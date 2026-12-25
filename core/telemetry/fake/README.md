# `:core:telemetry:fake`

`bodiesOfOneLaunch` and `bodiesOfTwoLaunches`: run an Android or desktop graph's Telemetry launch the way a user would,
against SAGE's `TestCollector`, and return what it sent. `launched` starts one launch and ends it again.
`withSilentCrashHandler`, `simulateCrash`, `awaitAfter`, `sent`, `crashEvents`, `awaitContains`,
`awaitNewDelivered`, `unreachableEndpoint` and `textOrEmpty` are the shared parts of the crash-launch tests; each
platform keeps how it reads its crash marker and paths. For test source sets only. See
[`:core:telemetry`](../../../docs/modules/core-telemetry.md).
