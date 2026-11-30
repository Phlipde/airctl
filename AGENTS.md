# AIR+ Control – Projektnotizen für Agenten

Android-App (Kotlin, Compose, Material 3) zur Steuerung von Libratone AIR+ 3 ohne Hersteller-App. Paket `app.airctl`.
Protokoll: `docs/PROTOCOL.md` (jede Aussage mit Status). Fortschritt/Plan: `docs/PROGRESS.md`.

### Architecture

- `protocol/` -- reines Kotlin, testbar: `Gaia.kt` (Frames, `BLOCKED`), `EarbudState.kt` (Parser `apply`, `Codes`, `Setters`), `Commands.kt` (Debug-Presets, `Decoder`)
- `Earbuds.kt` -- eine RFCOMM-Verbindung für die ganze App (Activity, Service, Kachel, Widget); `UiState` als StateFlow
- `AirApp.kt` -- Collector: Widget-Update, Akku-Verlauf (`files/battery.csv`), Earbud-Farbe in Prefs; `vendorImage()` Helfer
- UI: `ui/ControlScreen.kt` (Karten), `ui/BatteryStatsCard.kt`, `AncLevelActivity` (Kachel-Langdruck, Bottom Sheet), `BatteryWidget` (RemoteViews je Größe)
- `app/src/vendor/res` -- Herstellerbilder, **nur lokal, gitignored**; per `getIdentifier("vendor_air3_[farbe_]teil")` geladen, Fallback 0

### Commands

- `export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot"; ./gradlew -q assembleDebug testDebugUnitTest` -- Build + Unit-Tests (Git Bash)
- `adb install -r app/build/outputs/apk/debug/app-debug.apk` -- auf Galaxy S25 (adb-ID RFCY3005MWE)
- `adb shell uiautomator dump //sdcard/ui.xml; adb exec-out cat //sdcard/ui.xml` -- UI per adb lesen (doppelter Slash in Git Bash)
- `"$SDK/build-tools/*/aapt2.exe" dump xmltree <apk> --file res/...` -- prüfen, welche Ressource im APK gelandet ist
- `adb exec-out run-as app.airctl cat files/recording.txt > app/src/vendor/assets/recording.txt` -- Earbud-Frames der letzten Verbindung (Debug-Build am Handy) holen; im Emulator (Debug, `ranchu`) spielt `ReplayTransport` sie als Fake-Earbuds ab (gitignored, enthält Namen/MACs/Seriennummer)
- `"/c/Program Files/kdenlive/bin/ffmpeg.exe"` -- Bilder/WebP ansehen, Kontaktbögen, Icon-Vorschau (kein PIL installiert)

### Gotchas

- Test-Frames: Response-Feld = `feature<<9 | 2<<7 | cmd`; z. B. Response auf `0x0184` ist `31 04`, auf `0x0188` `31 08` (nicht `31 84`)
- Earbuds quittieren auch unbekannte Werte mit OK (z. B. ANC-Modus `00`) -- immer zurücklesen (`0x01A0`/`0x03F7`) bevor „bestätigt“
- Debug-Konsole „Roh senden“ braucht Leerzeichen zwischen Befehl und Payload (`0120 0000000064`)
- Gerätewechsel `0x0345`: nur 2 Geräte gleichzeitig; Windows-Laptop nimmt eingehende Verbindung nicht an → Fehler nach 60 s
- RFCOMM-Steuerverbindung bricht gelegentlich ab, ACL bleibt; automatische Wiederverbindung fängt das ab
- Gradle-Build kann >10 min hängen → mit `timeout` oder im Hintergrund starten
- PowerShell zerstört Binärausgaben (`screencap`) → Git Bash nutzen
- Ressourcen in einem Source-Set dürfen sich nicht doppeln → `src/vendor/res` hängt an `debug`/`release`, damit es `main` überschreiben kann (App-Icon)

### Patterns

- Neue Funktion: Parser in `EarbudState.apply` + `Setters` + Unit-Test mit echtem Frame aus Log/Mitschnitt; Schreibbefehle via `Earbuds.write()` (optimistisch)
- Funktion erst in die normale UI, wenn in `PROTOCOL.md` bestätigt; Status-Spalte pflegen
- Gerätetest per adb, danach Testzustand zurücksetzen (Farbe, EQ, Modus)
- Herstellercode nur in `research/decompiled/` (gitignored) lesen, nie kopieren; Farbwerte/IDs als eigene Werte notieren

### Decisions

- „Aus“-Modus = ANC Stärke 0: Earbuds haben keinen Aus-Modus (`00` wird ignoriert)
- `0x0343` (Gerät entfernen) und `0x0351` (Farbe) auf Nutzerwunsch freigegeben (2026-11-30), Entfernen nur mit Rückfrage, nicht für aktives Gerät
- `0x0122` (DEVICE_TEST, „Custom EQ“-Debugseite) bleibt gesperrt; eigener EQ läuft über `0x0104 0D bass treble`
- Keine Firmware-Updates, kein Werksreset, kein Umbenennen
- App-Icon: Produktbild nur lokal, im Repo Kopfhörer-Symbol als Ersatz

## Session Log

- 2026-11-30: [Decisions] Aus-Knopf, Kachel-Bottom-Sheet, größenabhängiges Widget, Multipoint + Gerätewechsel bestätigt, Akku-Verlauf, Farben/Entfernen
- 2026-11-30: [Architecture] Offene Funktionen der Hersteller-App abgeglichen (Tabelle in PROTOCOL.md): Trageerkennung, Gitter-Zähler, Case-Deckel, Farbe aus Seriennummer
- 2026-11-30: [Gotchas] Eigener EQ, Trageerkennung, Gitter, Zustandsbilder, App-Icon noch nicht am S25 getestet (Handy nicht verbunden); ANC „Auto“ `07` wartet auf Test
- 2026-11-30: [Architecture] Aufzeichnung + `ReplayTransport` für Emulator-Tests ohne Handy; Emulator selbst noch nicht installiert (Nutzer: kein Download)
