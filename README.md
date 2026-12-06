# AIR+ Control

An unofficial Android app for **Libratone AIR+ 3** earbuds. It replaces the official app for everyday use: no
account, no internet permission, everything stays on the phone.

**Not affiliated with, endorsed by or supported by Libratone.** "Libratone" and "AIR+" are trademarks of their
owner and are only used to say which earbuds this app works with.

## Features

- Noise control: ANC with strength, transparency, sport and auto mode
- Sound: presets and a bass/treble dial (custom EQ is experimental on the AIR+ 3)
- Touch controls for both earbuds
- Multipoint: see the paired devices, switch the active one, names, types and case LED colours
- Battery: earbuds and case, history chart, discharge rate and battery ageing over time
- Find my earbuds (tone on one earbud) and where they were last seen
- Home-screen widget, quick-settings tile, optional notification with battery levels
- Wear detection, optimised charging, microphone mesh cleaning reminder
- Rules (for example: set a mode on connect, or when the battery drops below a level)
- Export and import of all settings, optionally with the battery history
- English and German

What it does not do, on purpose: firmware updates, factory reset, renaming or unpairing the earbuds.

## Install

1. Download `airctl-<version>.apk` from the [latest release](https://github.com/Phlipde/airctl/releases/latest).
2. Open it on the phone and allow installing from this source when Android asks.
3. Pair the earbuds in Android's Bluetooth settings first, then open the app.

Requires Android 12 or newer. Optionally, check the download against `airctl-<version>.apk.sha256`.

**Close the official Libratone app** (or force-stop it) while using this one: the earbuds accept only one control
connection at a time.

### Permissions

| Permission | Why |
|---|---|
| Nearby devices (Bluetooth connect/scan) | Talk to the earbuds; the scan reads battery levels from their broadcasts, never your location |
| Notifications | Optional battery notification and the background connection |
| Location (optional) | Only for "last seen": where the earbuds disconnected |

The app has no internet permission.

## Feedback

Bugs and ideas: [open an issue](https://github.com/Phlipde/airctl/issues). Please include the app version, your
phone and Android version and the earbud firmware (Settings › About in the app).

## For developers

Kotlin, Jetpack Compose, Material 3 Expressive. Build with JDK 21 and an Android SDK with platform 37.1:

```
./gradlew assembleDebug testDebugUnitTest
```

- Protocol notes (own reverse engineering, each statement with its status): [docs/PROTOCOL.md](docs/PROTOCOL.md)
- Progress and open tests: [docs/PROGRESS.md](docs/PROGRESS.md)
- Releases and signing: [docs/RELEASE.md](docs/RELEASE.md)

The official app's code is not part of this repository. Manufacturer pictures are only used in local builds and
are never committed; public builds show a generic icon.

## License

[GPL-3.0](LICENSE). You may use, change and share this app; if you distribute a changed version, its source code
must be available under the same license.
