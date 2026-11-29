## Stand
Phase 1 (Protokoll) abgeschlossen: GAIA v3 über RFCOMM Kanal 1, Vendor 0x034B. Im Mitschnitt **bestätigt**: Rahmenformat, Akku, ANC-Modus + Stärke, EQ-Presets, Tipp-Belegung, Optimiertes Laden, Multipoint-Liste (lesend). Details in `docs/PROTOCOL.md`.

Mitschnitt-Weg: Samsung S25 liefert kein Snoop-Log ohne Root (Bugreport, dumpsys-btsnooz ohne ACL, SysDump alles erfolglos). Funktioniert hat ein **Pixel 7a**: Snoop „Aktiviert“ → `adb bugreport` → `FS/data/misc/bluetooth/logs/btsnoop_hci.log` → `research/scripts/snoop_gaia.py`. Bildschirmvideo-Zeitstempel im Dateinamen = **Ende** der Aufnahme.

## Erledigt (mit Commit-Hash)
- Phase 0: Android-Projekt (Gradle 9.9.3, AGP 9.5.3, Kotlin 2.4.21, Compose-BOM 2026.11.01, Material 3), `assembleDebug` + `test` grün – c82fb70
- graphify-Graphen (Hersteller-Code + Repo) – 6b62884
- Phase 1: PROTOCOL.md (Transport, Rahmen, v2→v3-Umrechnung, Akku-Format, Befehlsliste inkl. Sperrliste), `research/scripts/gaia_frame.py` (Encoder/Decoder mit Self-Check) – siehe `git log`

## Phase 2 – Debug-Konsole (fertig, am S25 getestet 2026-11-29: Verbinden, alle Lese- und Schreib-Presets OK)
- `protocol/Gaia.kt` (Encoder, Stream-Parser, Sperrliste), `protocol/Commands.kt` (Preset-Befehle, Decoder), 8 Unit-Tests mit Mitschnitt-Bytes
- `transport/RfcommTransport.kt`: RFCOMM, probiert SPP-UUID `1101`, dann GAIA-v3-UUID `eb07`
- `ui/ConsoleScreen.kt` + `ConsoleViewModel.kt`: Gerätewahl (gekoppelte Geräte, AIR+ 3 automatisch), Verbinden/Trennen, Lese-Buttons, Schreib-Buttons hinter Schalter, Roh-Eingabe „Befehl [Payload]“, Log mit Hex + Klartext, Teilen
- Fehlermeldungen: Berechtigung, Bluetooth aus, nicht gekoppelt, Verbindung fehlgeschlagen (Hinweis: Libratone-App stoppen)
- Gesperrte Befehle (Reset, DFU, TWS, Gerät entfernen, Umbenennen) werden auch roh nicht gesendet

## Phase 3 – Funktionen (gebaut, Hardware-Test ausstehend)
Reihenfolge laut Nutzer: Vorschlag (Akku → ANC → EQ → Tippen → Opt. Laden → Geräte).
- `protocol/EarbudState.kt`: Zustand aus Responses/Notifications (Akku, ANC, EQ, Gesten, Opt. Laden, Geräteliste, Firmware) + `Setters`, 7 Tests
- `ui/ControlScreen.kt` (Tab „Steuerung“), `ui/StatusHeader.kt` (Fehler, Berechtigung, Verbinden – für beide Tabs), Debug-Konsole als Tab „Debug“
- Verbindet beim Start einmal automatisch; danach liest die App EQ, EQ-Liste, Gesten, Opt. Laden, Geräteliste (Akku/ANC/Firmware schicken die Earbuds selbst)
- Schreibbefehle aktualisieren die Anzeige sofort (die Earbuds bestätigen nur mit leerer Response)
- Bewusst weggelassen: Gerät wechseln/entfernen (Mechanismus offen bzw. gesperrt), nicht bestätigte Gesten-Aktionen, automatisches Wiederverbinden

## Als Nächstes
1. Hardware-Test der Steuerung durch den Nutzer.
2. Offene Punkte aus PROTOCOL.md (fehlende Gesten-Aktions-IDs, Geräteschalter-Mechanismus, `0x03D3`) per Konsole klären.
3. Phase 4 nur nach Absprache (Kachel, Widget, Akku-Benachrichtigung).

## Brauche vom Nutzer
- Test der Steuerung am S25, Rückmeldung was geht/nicht geht.
- Ziel der App für Phase 4 (Kachel, Widget, Benachrichtigung …).
- Hinweis: Im Mitschnitt wurde ein Gerät aus der Earbud-Geräteliste gelöscht (`0x0343`) – war das gewollt?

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
