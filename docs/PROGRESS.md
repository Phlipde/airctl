## Stand
Phase 1 (Protokoll) zum großen Teil **aus Code** geklärt: AIR+ 3 = Qualcomm GAIA v3 über RFCOMM (SPP-UUID), Vendor Libratone 0x034B, Rahmenformat und Befehlsliste in `docs/PROTOCOL.md`. Noch nichts **bestätigt** – dafür fehlt der HCI-Mitschnitt.

## Erledigt (mit Commit-Hash)
- Phase 0: Android-Projekt (Gradle 9.9.3, AGP 9.5.3, Kotlin 2.4.21, Compose-BOM 2026.11.01, Material 3), `assembleDebug` + `test` grün – c82fb70
- graphify-Graphen (Hersteller-Code + Repo) – 6b62884
- Phase 1: PROTOCOL.md (Transport, Rahmen, v2→v3-Umrechnung, Akku-Format, Befehlsliste inkl. Sperrliste), `research/scripts/gaia_frame.py` (Encoder/Decoder mit Self-Check) – siehe `git log`

## Als Nächstes
1. HCI-Snoop-Log vom Nutzer auswerten (tshark/Python, `gaia_frame.py --decode`), Aussagen in PROTOCOL.md auf **bestätigt** heben.
2. Payload-Formate für ANC (`0x0197`/`0x01A0`), EQ (`0x0184`), Gesten (`0x01A1`) im Code nachlesen (`BTService.parseSound`, `parseGAIAPacketCommon`), mit Mitschnitt abgleichen.
3. Phase 2: Debug-Konsole (RFCOMM-Transport, `protocol/` mit Unit-Tests aus den Beispiel-Rahmen).

## Brauche vom Nutzer
- HCI-Snoop-Log (Modus „Aktiviert“, nicht gefiltert) + `research/input/actions.md` (Anleitung im Chat). Bugreport zieht Claude per adb.
- (erledigt) Modell: „Libratone AIR+ 3“, GAIA-v3-UUID `eb07` gemeldet, kein SPP `1101`

## Offene Fragen / Vermutungen
- Kein Handshake gefunden (Vermutung) – Mitschnitt zeigt es.
- Ob die App beim AIR+ 3 RFCOMM oder BLE nimmt, hängt vom Zustand ab. Gerät meldet kein SPP `1101` → evtl. nutzt die App in der Praxis BLE. Mitschnitt auf RFCOMM **und** ATT prüfen. Unsere App: RFCOMM mit `eb07`-UUID zuerst probieren.
- Antwort-Payload beginnt evtl. direkt mit Daten (die App fügt selbst ein Status-Byte 0x00 ein) – prüfen.

## Werkzeuge
- graphify-Graph der Herstellerpakete (lokal, gitignored): `research/decompiled/graph-src/graphify-out/`.
  Abfrage: `graphify query "<frage>" --graph research/decompiled/graph-src/graphify-out/graph.json`
- graphify-Graph des eigenen Repos: `graphify-out/` (gitignored, neu bauen mit `graphify update .`)
- `py -I research/scripts/gaia_frame.py 0x0303` (kodieren) · `--decode "<hex>"` · ohne Argument: Self-Check

## Umgebung (dieser PC)
- JDK: `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot` (JAVA_HOME vor dem Build setzen)
- Android SDK: `%USERPROFILE%\Documents\Projects\android-sdk` (in `local.properties`; liegt bewusst außerhalb von AppData, weil die Claude-Sandbox dort nur virtuell schreibt)
- jadx 1.5.7 (nur in der Claude-Sandbox unter `%LOCALAPPDATA%\jadx`), Ausgabe in `research/decompiled/`
- graphify 0.9.123 (pipx, `%USERPROFILE%\.local\bin`, nicht im PATH)
- Handy: Samsung Galaxy S25 (SM-S931B), Android 17 / API 37 → minSdk 31, targetSdk 37, compileSdk 37.1
- Offizielle App: `com.libratone` 8.3.1 (versionCode 831)

## APK
`app/build/outputs/apk/debug/app-debug.apk`
Bauen: `$env:JAVA_HOME='C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'; .\gradlew.bat assembleDebug`
