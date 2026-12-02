# AIR+ Control

Android app (Kotlin, Jetpack Compose, Material 3) to control Libratone AIR+ 3 earbuds without the official app:
noise control, sound, touch controls, multipoint, battery with history, widget and quick-settings tile.

- Protocol notes: [docs/PROTOCOL.md](docs/PROTOCOL.md)
- Progress and open tests: [docs/PROGRESS.md](docs/PROGRESS.md)
- Releases and signing: [docs/RELEASE.md](docs/RELEASE.md)

Build (JDK 21, Android SDK with platform 37.1):

```
./gradlew assembleDebug testDebugUnitTest
```

Not affiliated with Libratone. No firmware updates, no factory reset. The official app's code is not part of this
repository; manufacturer pictures are only used in local builds and never committed.
