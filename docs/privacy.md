# Privacy

SAGE Sample can send a small amount of **Telemetry**: which screens were opened, a few actions, and crashes. It is
there to show whether a published version works. There are no advertising or third-party analytics SDKs. This page
lists everything that is sent.

## Which builds send

Only releases and nightlies send Telemetry, and only when given a server to send to; development builds never do,
even when given one. The address and its write token are supplied when a release or a nightly is built, and are not
in the source code. Any other build sends nothing: one you make yourself from the source or a fork, a development
build, or a release made without them. It makes no request and keeps no list of unsent Events.

On Android only the `release` type can send. A `debug` build never does.

## Turning it off

Telemetry is on until you turn it off in **Settings → Privacy → Share usage and crash data**. From then on nothing new
is recorded, and what was still waiting is deleted instead of sent. Later launches send nothing, until you turn it on
again.

## What is sent

Each **Event** has a name, a time, a severity (always `INFO`) and a few fields:

| Event | When | Fields |
| --- | --- | --- |
| `app_open` | The app starts | none |
| `screen_view` | A screen is open for half a second or more, and it is a different kind of screen from the last one sent | `screen`: its type, such as `Home`, `ContentDetail` or `Login`. Never which item it shows |
| `search_performed` | A search has finished, whether it found anything or not | `result_count`: how many results, and `screen`: `Search`. Never what you searched for |
| `action` | You add or remove a favorite, or change a setting | `action`: `favorite_toggled` or `setting_changed`. `detail`: `on` or `off` for a favorite, never which item; the setting and its new value for a setting, such as `theme=dark` |
| `error` | The app logs an error. Once for each part of the app that logs one, and only a limited number each time the app runs | `operation`: the name of that part of the app. Never the error's text |
| `crash` | The app crashed. Android and the desktop send it the next time the app starts, the browser at once | The kind of error, the thread it happened on, where in the code it happened, and the names of the parts of the app that had just logged an error. Not the error's message |

Android 11 and later also sends crashes in native code and "app not responding" stops as `crash` Events, with the same
fields.

Every Event also says which app and device it comes from:

- the app's name, `sage-sample`;
- a random **Install id**, made at the first start of a build that sends Telemetry;
- a random id for this run of the app;
- the app's version, version code and branch (or the start of its commit id), and whether it is a release or a development build;
- Android, desktop or web, and the operating system. In the browser that is whatever the browser calls it, such as
  `Linux x86_64`. Android and the desktop add its version and the processor type, and Android the device's model name.
  What the platform doesn't tell the app is sent as `unknown`;
- the version of this list of fields, now `1`, and the name of the code library that sends it.

## What is never sent

- What you type: searches, user names and passwords.
- Which items you open or mark as favorites, and who is signed in.
- Error messages.

There is one exception, for crashes. A piece of an error message that looks exactly like a line of code, or a single
word used as an error's name, can't always be told apart from the real thing and may be included.

Like any request, sending Telemetry shows your network address to the server that receives it, and in the browser also
what the browser adds to every request, such as its name and version. The app itself adds only the build's write token, which
is the same for everyone. It puts no address or location in an Event.

## What stays on your device

- **Unsent Events** wait in a file in the app's own storage, usually for up to a minute. In the
  browser they are only in memory and are sent every few seconds, so closing the tab loses the last ones.
- **Crash reports**, with the full error message, are kept in the app's own storage on Android and the desktop: the last
  20, in every build. They are never sent as they are; only the fields above are.
- **Neither is in Android's backup of the app**, so they don't reach your backup or a new device.
- **The Install id and your choice** are kept with the app's settings. To get a new Install id, clear the app's data on
  Android, delete the app's settings on the desktop, or clear the site's data in the browser. Android can include the
  settings in a backup of the app, and restoring that on another device gives it the same Install id and choice.

## The browser app's server

The browser app gets its content from the server that hosts it, and signs in there. That is how the app works and not
Telemetry. The server itself sends none.
