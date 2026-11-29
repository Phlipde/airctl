## Stand
Phase 0 (Setup) abgeschlossen. Phase 1 vorbereitet: APK gezogen und dekompiliert, Analyse noch nicht begonnen.

## Erledigt (mit Commit-Hash)
- Phase 0: Android-Projekt (Gradle 9.9.3, AGP 9.5.3, Kotlin 2.4.21, Compose-BOM 2026.11.01, Material 3), `assembleDebug` + `test` grün – siehe `git log` (erster Commit)

## Als Nächstes
- Phase 1: Transport klären. Die App enthält Steuer-Bibliotheken für drei Chip-Hersteller:
  `com.airoha.liblinker` (Airoha, SPP + GATT), `com.qualcomm.qti.gaiaclient` (Qualcomm GAIA), `com.renye.actsbluetoothota` (Actions).
  Herausfinden, welcher Pfad für AIR+ 3 genommen wird (Modell-/Produkt-ID → Chip-Zuordnung in `com.libratone.v3`).

- graphify-Graph der Herstellerpakete (lokal, gitignored): `research/decompiled/graph-src/graphify-out/` (graph.json, GRAPH_REPORT.md).
  Abfrage: `graphify query "<frage>" --graph research/decompiled/graph-src/graphify-out/graph.json`.
  Auffällige Hubs: `RacePacket` (Airoha RACE), `AirPlusDetailG2Fragment`, `AncV4DetailFragment`, `GaiaPacket`.
- graphify-Graph des eigenen Repos: `graphify-out/` (gitignored, neu bauen mit `graphify update .`)

## Brauche vom Nutzer
- Genaue Modellbezeichnung der Earbuds in den Bluetooth-Einstellungen
- Später: HCI-Snoop-Log + `actions.md` (Anleitung folgt in Phase 1)

## Offene Fragen / Vermutungen
- Chip des AIR+ 3: Airoha oder Qualcomm? (Vermutung, offen)

## Umgebung (dieser PC)
- JDK: `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot` (JAVA_HOME vor dem Build setzen)
- Android SDK: `%USERPROFILE%\Documents\Projects\android-sdk` (in `local.properties`; liegt bewusst außerhalb von AppData, weil die Claude-Sandbox dort nur virtuell schreibt)
- jadx 1.5.7 (nur in der Claude-Sandbox unter `%LOCALAPPDATA%\jadx`), Ausgabe in `research/decompiled/`
- Handy: Samsung Galaxy S25 (SM-S931B), Android 17 / API 37 → minSdk 31, targetSdk 37, compileSdk 37.1
- Offizielle App: `com.libratone` 8.3.1 (versionCode 831)

## APK
`app/build/outputs/apk/debug/app-debug.apk`
Bauen: `$env:JAVA_HOME='C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'; .\gradlew.bat assembleDebug`
