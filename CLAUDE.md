# AIR+ Control – Projektnotizen für Agenten

Android-App (Kotlin, Compose, Material 3) zur Steuerung von Libratone AIR+ 3 ohne Hersteller-App. Paket `app.airctl`.
Protokoll: `docs/PROTOCOL.md` (jede Aussage mit Status). Fortschritt/Plan: `docs/PROGRESS.md`, Phasen-Checklisten `docs/phase0/` … `docs/phase5/` (Phase 5 = Plan aus UX-Review `docs/ux-review/`). Redesign-Ziel (4 Tabs, Phasen 0–4): `docs/prd/` (Index: README.md); Regeln unter Decisions gehen vor, „[P]“-Funktionen erst nach Bestätigung in PROTOCOL.md.

### Architecture

- `protocol/` -- reines Kotlin, testbar: `Gaia.kt` (Frames, `BLOCKED`), `EarbudState.kt` (Parser `apply`, `Codes`, `Setters`), `Commands.kt` (Debug-Presets, `Decoder`)
- `Earbuds.kt` -- eine RFCOMM-Verbindung für die ganze App (Activity, Service, Kachel, Widget): Verbinden, Pakete, `write` mit Zurücklesen, Log; `UiState.kt` (StateFlow-Zustand); Einstellungen als Erweiterungsfunktionen in `EarbudsSettings.kt` (ANC, EQ, Gesten, App-Schalter) und `EarbudsDevices.kt` (Geräte, Regeln, Export/Import) -- in `ui/` brauchen sie `import app.airctl.setAnc` usw.
- `AirApp.kt` -- Collector: Widget-Update, Akku-Verlauf (`files/battery.csv`), Earbud-Farbe in Prefs; `vendorImage()` Helfer
- `transport/Link.kt` -- Verbindungs-Zustandsmaschine ohne Android (Disconnected/Connecting/Checking/Connected/Failed, Retries, 8-s-Prüfung), getestet in `LinkTest`
- UI: `MainActivity` (Navigation über `ui/Page.kt` `Page`-Enum mit `parent`), `ui/Home.kt` (Startseite: Akku, `NoiseCard`, `SoundCard`, `HomeDevices`; getrennt: Verbinden + zuletzt gesehen), `ui/SettingsPages.kt` (Zahnrad-Liste + alle Unterseiten), `ui/ErrorOverlay.kt`, `FindTone.kt` (Ton auf einem Earbud), `LastSeen.kt` (Zeit/Ort beim Trennen); Plan und Entscheidungen in `docs/redesign/`
- Texte: `res/values*/strings_<thema>.xml` (Englisch Standard, Deutsch `values-de`); Codes → Text nur in `ui/Labels.kt` (`Resources`-Erweiterungen), `protocol/` bleibt Android-frei
- BLE-Werbung: `protocol/BleAdvert.kt` (Parser, getestet) + `transport/BleScanner.kt` (Scan nur bei sichtbarer App); `UiState.shown`/`live` = Steuerverbindung, sonst Werbung
- Design: `PRODUCT.md` + `DESIGN.md` (+ `.impeccable/design.json`, Kritiken in `.impeccable/critique/`) über `/impeccable`; `ui/Theme.kt` `AirTheme` = Material 3 Expressive + Dynamic Color bzw. MaterialKolor (Earbud-Farbe)
- Akkudiagramm: `ui/BatteryChart.kt` (Vico 3.4.0, eigener Stufen-Interpolator + Lade-`Decoration`), Daten in `ChartData.kt` (getestet); `ui/SettingRow.kt` = Einzeiler mit aufklappbarer Erklärung
- `app/src/vendor/res` -- Herstellerbilder, **nur lokal, gitignored**; per `getIdentifier("vendor_air3_[farbe_]teil")` geladen, Fallback 0

### Commands

- `export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot"; ./gradlew -q assembleDebug testDebugUnitTest` -- Build + Unit-Tests (Git Bash)
- `adb -s <serial> install -r --user 0 app/build/outputs/apk/debug/app-debug.apk` -- auf Galaxy S25; immer `--user 0`, sonst landet die App auch im Dual-App-Profil (Nutzerwunsch 2026-12-02). Starten: `am start -n app.airctl/app.airctl.MainActivity`, `run-as app.airctl`; vorher die alte App `app.airctl` stoppen (nur eine kann verbunden sein)
- `git tag vX.Y.Z && git push origin vX.Y.Z` -- Release: GitHub Actions baut signierte R8-APK + Release (Repo `Phlipde/airctl`, privat; Schlüssel außerhalb des Repos, siehe `docs/RELEASE.md`); nie lokal gebaute Release-APK weitergeben (enthält Herstellerbilder)
- `adb shell uiautomator dump //sdcard/ui.xml; adb exec-out cat //sdcard/ui.xml` -- UI per adb lesen (doppelter Slash in Git Bash)
- `"$SDK/build-tools/*/aapt2.exe" dump xmltree <apk> --file res/...` -- prüfen, welche Ressource im APK gelandet ist
- `adb exec-out run-as app.airctl cat files/recording.txt > app/src/vendor/assets/recording.txt` -- Earbud-Frames der letzten Verbindung (Debug-Build am Handy) holen; im Emulator (Debug, `ranchu`) spielt `ReplayTransport` sie als Fake-Earbuds ab (gitignored, enthält Namen/MACs/Seriennummer)
- `"/c/Program Files/kdenlive/bin/ffmpeg.exe"` -- Bilder/WebP ansehen, Kontaktbögen, Icon-Vorschau (kein PIL installiert)
- `SDK=~/Documents/Projects/android-sdk; "$SDK/emulator/emulator.exe" -avd airctl_test -no-snapshot-save -no-boot-anim &` -- Emulator starten (AVD `airctl_test`, API 37 google_apis x86_64, WHPX, Boot ~55 s)
- `until [ "$(adb -s emulator-5554 shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 5; done` -- warten bis gebootet; danach `adb -s emulator-5554 install -r <apk>` + `shell am start -n app.airctl/app.airctl.MainActivity`; beenden: `adb -s emulator-5554 emu kill`
- `curl -s https://repo1.maven.org/maven2/<group/path>/<artifact>/maven-metadata.xml` -- aktuelle Bibliotheksversion; API per `-sources.jar` (Maven) bzw. `javap` auf `classes.jar` im Gradle-Cache-AAR prüfen statt raten

### Gotchas

- Test-Frames: Response-Feld = `feature<<9 | 2<<7 | cmd`; z. B. Response auf `0x0184` ist `31 04`, auf `0x0188` `31 08` (nicht `31 84`)
- Earbuds quittieren auch unbekannte Werte mit OK (z. B. ANC-Modus `00`) -- immer zurücklesen (`0x01A0`/`0x03F7`) bevor „bestätigt“
- Debug-Konsole „Roh senden“ braucht Leerzeichen zwischen Befehl und Payload (`0120 0000000064`)
- Gerätewechsel `0x0345`: nur 2 Geräte gleichzeitig; Windows-Laptop nimmt eingehende Verbindung nicht an → Fehler nach 60 s
- RFCOMM-Steuerverbindung bricht gelegentlich ab, ACL bleibt; automatische Wiederverbindung fängt das ab
- Gradle-Build kann >10 min hängen → mit `timeout` oder im Hintergrund starten
- PowerShell zerstört Binärausgaben (`screencap`) → Git Bash nutzen
- SET/GET-Paar per Bit 7 (`0x0120`↔`0x01A0`) gilt nur im `0x01xx`-Block; bei `0x03xx` gemischt (`0x0361` SET, `0x0362` GET), `0x0105` ist SET (gesperrt), EQ-Liste = `GET 0x0305`
- Akku: Pegel steigt oft 1 s vor dem „lädt“-Flag (7 → 18 → 18⚡); Werte springen mehrere % in Sekunden → Verbrauch per Ausgleichsgerade, ±2 % Rauschen
- adb-UI-Tests: Layout verschiebt sich (Snackbar, nachgeladene Listen) → vor jedem Tap `uiautomator dump` und Bounds lesen; `KEYCODE_BACK` verlässt die App; Bildschirm sperrt → `adb shell svc power stayon usb` (danach `false`)
- Gemischte CRLF/LF-Dateien: mehrzeilige sed/perl/python-Ersetzungen mit `\n` im Kotlin-String gehen schief → Edit-Tool nutzen
- Ressourcen in einem Source-Set dürfen sich nicht doppeln → `src/vendor/res` hängt an `debug`/`release`, damit es `main` überschreiben kann (App-Icon)
- Emulator: immer `adb -s <serial>` (Handy evtl. parallel); `sdkmanager.bat` in Git Bash trennt Paketnamen am `;` → `--package_file=<datei>`; „System UI reagiert nicht“ nach Boot → Warten, App neu starten; Aufnahme spielt Multipoint-Zurücklesen (`0x0362`) nicht ab; Emulator belegt fast alle 7,9 GB RAM → vor Gradle-Build stoppen (`emu kill`), sonst hängt der Build (Daemon/`packageDebug`)
- Case-Akku: Earbuds melden alten Case-Wert weiter, solange beide Buds draußen sind → nur „aktuell“ mit Bud im Case oder bei Deckel-Frame `0x030A`/`0x03D4` (`EarbudState.caseLive`, `CaseReading`)
- Coroutine-Tests ohne coroutines-test: Zustands-Collector in `runBlocking` endet nie → `coroutineContext.cancelChildren()` am Ende; StateFlow verschluckt Zwischenzustände (Checking) → nicht auf jeden Zwischenschritt asserten
- RFCOMM aus der App öffnet die Bluetooth-Verbindung ohne Ton (A2DP kommt nicht nach, S25 2026-12-04) → Auto-Verbinden beim Start nur bei verbundenem A2DP
- Kurze UI-Zustände (< 0,5 s, z. B. „Wird angewendet“) erwischt `uiautomator dump` nicht → Endzustand prüfen
- Python per Bash-Heredoc: Skript in Datei schreiben statt inline; `\r` im Heredoc-Python-String wird echtes CR
- Earbuds senden gelegentlich einen Akku-Frame `00 64 00` (ein Bud 0 %, Case 0 %) zwischen echten Werten → verworfen (Parser `0x0303` + `ChartData`); Trage-Status hinkt dem „lädt“-Flag Sekunden hinterher („draußen · lädt“)
- Vico kennt keine Lücken in einer Serie und keine x-Bereich-Bänder → je Linienstück eine Serie (eindeutiger `key`), Laden als eigene `Decoration`; Expressive-APIs brauchen `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`
- adb-Tap per Text trifft oft das Falsche (Kartentitel statt Knopf) → vorher `uiautomator dump` und Bounds lesen

- Compose: `stringResource` nicht in `semantics {}`-Lambdas (kein @Composable-Kontext) → vorher in `val` holen; `firmwareShort` usw. sind Erweiterungen → `import app.airctl.protocol.firmwareShort`
- Kotlin-KDoc: `*/` im Kommentartext (z. B. `values*/`) beendet den Kommentar → Pfade anders schreiben
- `adb shell "…; screencap -p /sdcard/x"` in Git Bash: Pfad wird zu `C:/…` umgeschrieben → `//sdcard`; überlasteter Emulator braucht für `exec-out screencap` > 15 s → kurzlebige Zustände (BLE-Werbung 15 s) per `adb shell "aktion; sleep 0.7; screencap -p //sdcard/s.png"` am Gerät festhalten
- Emulator-Wiedergabe (`demo`): Berechtigung gilt immer als erteilt (Berechtigungsseite nur am Handy testbar), kein BLE-Scan, Schreibbefehle ohne Zurücklesen → Preset-/ANC-Wechsel dort nicht prüfbar
- Startseite scrollt, Bild mit fester Höhe: Teile, die mit der Verbindung kommen und gehen, dürfen nichts darüber verschieben
- `aapt`: einfacher Text mit `%` (ohne Format-Argumente) geht, mit Argumenten `%%`; Deutsch „48 %“, Englisch „48%“ → `Resources.percent()`

### Patterns

- Neue Funktion: Parser in `EarbudState.apply` + `Setters` + Unit-Test mit echtem Frame aus Log/Mitschnitt; Schreibbefehle via `Earbuds.write()`: mit bekanntem GET (`Setters.readBack`, neue SETs außerhalb 0x01xx dort eintragen) erst nach Zurücklesen angezeigt, sonst optimistisch
- Funktion erst in die normale UI, wenn in `PROTOCOL.md` bestätigt; Status-Spalte pflegen
- Gerätetest per adb, danach Testzustand zurücksetzen (Farbe, EQ, Modus)
- Testen ohne Handy: Debug-Build am Handy schreibt `files/recording.txt`; im Emulator (`ranchu`) spielt `ReplayTransport` sie ab (`src/vendor/assets`, gitignored)
- Herstellercode nur in `research/decompiled/` (gitignored) lesen, nie kopieren; Farbwerte/IDs als eigene Werte notieren

- Ausgabe-Texte nur über `strings_<thema>.xml` mit Themen-Präfix (`audio_`, `battery_`, `err_` …); Schlüssel-Abgleich `py -I research/scripts/check_strings.py` vor jedem Commit mit Textänderung
- Jede Steuerung nur an einer Stelle (Startseite: ANC, Presets, Gerät verbinden; Equalizer-Seite: Bass/Höhen; Einstellungen: der Rest)
- Bewegung 100–300 ms (`tween`), nichts pulsiert; Compose beachtet „Animationen entfernen“ selbst (`ANIMATOR_DURATION_SCALE`)
- BLE-UI im Emulator testen: `adb -s emulator-5554 shell am broadcast -a app.airctl.FAKE_ADVERT --es hex "'06 BC 00 00 00 00 B7 50 28'"` (nur Debug + Wiedergabe; MAC-Ende `00:00:00` = Demo-Gerät)
- Emulator nur auf Nutzerwunsch und mit Zeitlimit; sonst Testliste in `docs/PROGRESS.md` „Brauche vom Nutzer“

### Decisions

- Keine großen Dateien: Doku und Code nach Thema aufteilen (~200–250 Zeilen), bei Aufteilung Index-README
- Subagenten: Sonnet für einfache Aufgaben, Haiku für Routine (Suchen, Umbenennen, Doku-Abgleich); bei Unsicherheit Nutzer fragen
- „Aus“-Modus = ANC Stärke 0: Earbuds haben keinen Aus-Modus (`00` wird ignoriert)
- `0x0343` (Gerät entfernen) und `0x0351` (Farbe) auf Nutzerwunsch freigegeben (2026-11-30), Entfernen nur mit Rückfrage, nicht für aktives Gerät
- `0x0122` (DEVICE_TEST, „Custom EQ“-Debugseite) bleibt gesperrt; eigener EQ (`0x0104 0D bass treble`) geht bei AIR+ 3 (2026-12-06 zurückgelesen + hörbar; Hersteller-App schickt AIR+ 3 auch 3 Byte) → auf Nutzerwunsch (2026-12-02) trotzdem immer angeboten, mit Bogenreglern wie Hersteller-App (`ui/SoundDial.kt`); kein Hinweis „experimentell“ mehr, obwohl `0D` nicht in der Liste `0x0305` steht; Zurücklesen zeigt, ob übernommen
- ANC „Auto“ `07` als 4. Klangmodus (S25: angenommen + zurückgemeldet; Wirkung nicht gehört)
- Emulator `airctl_test` eingerichtet (2026-12-01, SDK unter `Projects/android-sdk`); Aufzeichnung bleibt lokal, enthält Namen/MACs/Seriennummer
- Anzeige (Redesign): Auswahl sofort zeigen (`UiState.wanted`), Zurücklesen bestätigt, sonst springt sie zurück + Hinweis „nicht übernommen“; ANC-Vergleich außerhalb Modus ANC nur über Modus (Transparenz meldet Stärke 0, Auto 100)
- Zielgruppe auch andere AIR+ 3-Besitzer, UI Englisch (Standard, `values/`) + Deutsch (`values-de/`), Texte in `strings_<thema>.xml`, Code→Text nur in `ui/Labels.kt` (protocol bleibt Android-frei); Schlüssel-Abgleich `py -I research/scripts/check_strings.py`; Debug-Konsole und Entwickler-Log bleiben Deutsch, Diagnosebericht fest Englisch (2026-12-02); Produktkontext für Design-Arbeit in `PRODUCT.md`
- Bibliotheken (2026-12-01): Vico für das Diagramm trotz Eigenbau-Teilen (Nutzerwunsch, Zoom/Marke); MaterialKolor als Schalter „Farben der Earbuds“ (Standard aus); FileKit (nur KMP-Nutzen) und Room (11 KB CSV) abgelehnt
- Diagnose und Debug-Konsole nur nach 7× Tippen auf die Version (Einstellungen › Über, `Prefs.DEV_MODE`); Erklärtexte immer sichtbar, kein „i“
- Nutzer sind fast nur Power-User (2026-12-02): „i“-Erklärung nur, wenn sie Nicht-Offensichtliches sagt (Android-Eigenheit, Quelle/Messung, Datenschutz, Rechenweg); keine Hinweise zu Einleuchtendem (ANC, Multipoint, Trageerkennung, Farben). `SettingRow(hint = null)` = ohne „i“
- Keine Firmware-Updates, kein Werksreset, kein Umbenennen
- App-Icon: Produktbild nur lokal, im Repo Kopfhörer-Symbol als Ersatz
- BLE-Werbung (2026-12-02, Nutzerwahl „voll bauen, später bestätigen“): `BLUETOOTH_SCAN` (`neverForLocation`), Scan nur bei sichtbarer App, gefiltert auf `0x034B` + MAC-Ende; liefert Akku/Case/Deckel ohne Verbindung (`UiState.shown`/`live`); Akkuwerte am S25 bestätigt (2026-12-04)

## Session Log

- 2026-11-30: [Decisions] Aus-Knopf, Kachel-Bottom-Sheet, größenabhängiges Widget, Multipoint + Gerätewechsel bestätigt, Akku-Verlauf, Farben/Entfernen
- 2026-11-30: [Architecture] Offene Funktionen der Hersteller-App abgeglichen (Tabelle in PROTOCOL.md): Trageerkennung, Gitter-Zähler, Case-Deckel, Farbe aus Seriennummer
- 2026-11-30: [Gotchas] S25-Test: Bilder, Icon, Gitter lesen, Trageerkennung lesen+setzen, Case-Deckel `0x03D4`, ANC `07` bestätigt; eigener EQ unzuverlässig; Gitter-Reset ungetestet (löscht echten Zähler)
- 2026-11-30: [Architecture] Aufzeichnung + `ReplayTransport` für Emulator-Tests ohne Handy; Emulator selbst noch nicht installiert (Nutzer: kein Download)
- 2026-11-30: [Patterns] Akku-Verlauf: `BatteryHistory.discharge` (Ausgleichsgerade, Stand einmal je Level, 100 %-Phase übersprungen) + `previousDischarge` (letzte fertige Entladung vor dem Laden); S25: links ~35 %/h als primärer Earbud
- 2026-12-01: [Commands] Emulator eingerichtet; Phase 1 fertig (Multipoint-Sheet, Statuszeile, Zurücklesen statt optimistisch)
- 2026-12-01: [Architecture] PRD in `docs/prd/` aufgeteilt; Phase 0 (Lesetest S25, Fragen) + Phase 1 (Tabs, `Link`, Case-Zeitstempel, Multipoint-Sheet, Statuszeile, Zurücklesen) umgesetzt; S25-Test der Phase-1-Punkte offen
- 2026-12-01: [Architecture] Phase 2–4: lokale Gerätedaten `protocol/DeviceMeta`, Export `protocol/AppConfig` (`airctl-config 1`), `protocol/Diagnostics` (blendet Frames mit Seriennummer/Geräteliste aus), `LowBattery`, `AutoRule` (Regeln mit sichtbarem Auslöser), `DischargeLog` (`files/discharges.csv`, unbegrenzt) für Akku-Alterung
- 2026-12-01: [Decisions] Kein Suchton-/Multipoint-Prioritäts-Befehl in der Hersteller-App → entfallen; Tasker/Home Assistant vom Nutzer nicht gewählt; eigene Audio-Profile LATER
- 2026-12-01: [Decisions] impeccable init/document/critique (28/40) → harden, distill, clarify, Material 3 Expressive, Vico-Diagramm, MaterialKolor; Design-Inspiration des Nutzers abgeglichen (Codec nicht verfügbar, Firmware-Update bleibt ausgeschlossen)
- 2026-12-02: [Architecture] Englisch/Deutsch (`strings_*.xml`, `Labels.kt`), `Earbuds.kt` in `UiState`/`EarbudsSettings`/`EarbudsDevices` geteilt, Mehr als Liste mit Unterseiten, Berechtigungsseite, Übersicht ohne Scrollen, Audio-Tab mit Klang-Karte + Multipoint
- 2026-12-02: [Decisions] UX-Review (`docs/ux-review/`) → Phase 5 (`docs/phase5/`); Bestätigungs-Snackbar verworfen; „i“-Hinweise nur für Nicht-Offensichtliches (Power-User)
- 2026-12-02: [Architecture] Hersteller-App liest Akku/Deckel per BLE-Werbung (Firma `0x034B`, Typ `04`/`06`, Flags LE) → nachgebaut, Format in `PROTOCOL.md` „BLE-Werbung“, S25-Bestätigung offen (Rohdaten im Log)
- 2026-12-03: [Architecture] Branch `redesign`: eigene App-ID `app.airctl.redesign`, eine Startseite statt vier Tabs, Earbuds finden, zuletzt gesehen; Entscheidungen in `docs/redesign/ENTSCHEIDUNGEN.md`; `main` = alte App
- 2026-12-04: [Decisions] Redesign ist in `main` übernommen (App-ID wieder `app.airctl`); alte 4-Tab-App = Tag `v0.2.0`
