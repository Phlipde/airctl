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

## Phase 3 – Funktionen (fertig, am S25 vom Nutzer getestet 2026-11-29: alles klappt)
Reihenfolge laut Nutzer: Vorschlag (Akku → ANC → EQ → Tippen → Opt. Laden → Geräte).
- `protocol/EarbudState.kt`: Zustand aus Responses/Notifications (Akku, ANC, EQ, Gesten, Opt. Laden, Geräteliste, Firmware) + `Setters`, 7 Tests
- `ui/ControlScreen.kt` (Tab „Steuerung“), `ui/StatusHeader.kt` (Fehler, Berechtigung, Verbinden – für beide Tabs), Debug-Konsole als Tab „Debug“
- Verbindet beim Start einmal automatisch; danach liest die App EQ, EQ-Liste, Gesten, Opt. Laden, Geräteliste (Akku/ANC/Firmware schicken die Earbuds selbst)
- Schreibbefehle aktualisieren die Anzeige sofort (die Earbuds bestätigen nur mit leerer Response)
- Bewusst weggelassen: Gerät wechseln/entfernen (Mechanismus offen bzw. gesperrt), nicht bestätigte Gesten-Aktionen, automatisches Wiederverbinden

## Phase 4 + offene Punkte (fertig, 2026-11-29, per adb am S25 getestet)
- Tipp-Aktionen vollständig (IDs aus App-Enum, je Taste gefiltert über Fähigkeiten-Maske `0x033B`); Gerätewechsel `0x0345` („Verbinden“ bei nicht verbundenen Geräten – nicht getestet, um die Audioverbindung nicht umzuhängen)
- Verbindung app-weit (`Earbuds`, `AirApp`), automatisches Wiederverbinden nach Abbruch und wenn die Earbuds den Case verlassen (`LinkReceiver`, ACL-Broadcasts)
- Akku-Benachrichtigung: Foreground-Service `EarbudsService` (Schalter in der App, Standard aus), Aktion „Modus wechseln“
- Schnelleinstellungs-Kachel `AncTileService`: Transparenz → ANC → Sport; ohne Verbindung öffnet sie die App
- Widget `BatteryWidget`: Modus + Akku, behält letzte Werte
- Produktbilder nur lokal: `app/src/vendor/res` (gitignored), aus dem Original-APK extrahiert; ohne Ordner nur Text
- Getestet per adb: Auto-Connect, Akku + Bilder, ANC/Stärke/Sport, EQ, Geste ändern+zurück, Opt. Laden an+aus, Service + Benachrichtigungstext, Kachel-Zyklus. Nicht getestet: Widget auf dem Startbildschirm (muss der Nutzer platzieren), Gerätewechsel, Wiederverbinden nach Case

## Runde 2 nach Nutzer-Feedback (2026-11-29)
- Tragezustand je Earbud (im Ohr / im Case / draußen) in App und Widget
- Schalter getrennt: „Hintergrund“ (Dienst) und „Akku in Benachrichtigung“ (Standard aus → stummer Kanal; Android hebt ihn auf LOW, ganz ausblenden über Kanal-Einstellungen, Knopf in der App)
- Kachel lange drücken → `AncLevelActivity` (Modus + ANC-Stärke)
- Widget 4×2: Modus, EQ, je Earbud Bild/Prozent/Zustand, Case, „Getrennt · HH:MM“ mit letzten Werten
- Bluetooth-Einstellungen von Android mit Akku/Bildern: nicht möglich ohne Systemrechte (`BLUETOOTH_PRIVILEGED`, Metadaten nur für System-Apps)

## Runde 3 nach Nutzer-Feedback (2026-11-30)
- „Aus“-Knopf (Power-Symbol in der Titelzeile „Klangmodus“, App und Kachel-Fenster): Earbuds haben keinen Aus-Modus, `00` wird quittiert, aber ignoriert → Aus = ANC mit Stärke 0; Wiedereinschalten stellt den vorigen Modus her. Am S25 getestet (Aus ↔ Transparenz).
- Kachel-Fenster als Bottom Sheet (Titel, Akku, Klangmodus, „Mehr in der App“/„Fertig“); am S25 angesehen
- Widget passt sich der Größe an: klein (Status + L/R/C), schmal-hoch (Zeilen je Earbud), flach (ohne Bilder), 4×2 wie bisher, groß (+ Hauptverbindung, Musik, opt. Laden, Firmware, Stand). Verkleinern/Vergrößern **nicht getestet** (nur Nutzer).

## Runde 4 (2026-11-30)
- Mehrere Geräte: Multipoint-Schalter (lesen und setzen am S25 bestätigt), Gerätewechsel `0x0345` am S25 bestätigt (Pixel 6a verbunden, Laptop dafür getrennt), Anzeige „verbindet …“ bis das Ziel `03` meldet, sonst nach 60 s Fehlermeldung (Windows-Laptop nimmt eingehende Verbindung nicht an)
- Akku-Verlauf: jede Änderung landet in `files/battery.csv` (30 Tage), Karte „Akku-Verlauf“ mit Diagramm 24 h / 7 Tage und Verbrauch %/h + Restlaufzeit
- Schalter „Akkuschonend abfragen“ (Standard an = nur gemeldete Werte; aus = zusätzlich jede Minute `0x0303`)

- Geräte antippen → Menü: Farbe am Case (5 Farben, belegte Farbe wird getauscht; am S25 getestet) und „Entfernen …“ mit Rückfrage (`0x0343`, auf Nutzerwunsch freigegeben, nicht am Gerät ausgeführt)

- Eigener EQ (`0D` + Bass/Höhen −3…+3) in der Karte „Klang“ eingebaut; **noch nicht am Gerät getestet** (S25 war beim Build nicht per adb verbunden)

- Karte „Tragen & Pflege“: Trageerkennung (`0x0188`/`0x0108`) und Erinnerung Mikrofongitter (`0x035F`, ab 240 h, Zurücksetzen `0x035E` mit Rückfrage)
- Earbud-Farbe aus Seriennummer (`0x0302`, Stelle 10: 4 grün, 5 weiß, 6 schwarz, 7 pink) → Bilder in passender Farbe (App + Widget)
- Zustandsbild nach den Regeln der offiziellen App (Akku-Karte, Kachel-Fenster, Benachrichtigung): beide draußen, links/rechts im offenen bzw. geschlossenen Case, beide im Case (offen/zu), Seite fehlt, getrennt = Case zu. Einzelbilder L/R/Case im Widget. Alle 12 Bildtypen × 4 Farben nur lokal in `app/src/vendor` (gitignored)
- **Alles davon noch nicht am Gerät getestet** (S25 nicht per adb verbunden); ANC „Auto“ (`07`) wartet auf Test mit Zustimmung

- App-Icon (adaptiv): lokal Bild „beide im offenen Case“ auf hellem Verlauf, im Repo Ersatz mit Kopfhörer-Symbol; themed Icon = Symbol. `src/vendor` hängt dafür an den Build-Typen statt an `main`

## Gerätetest S25 (2026-11-30, 14:30)
- Bestätigt: Zustandsbild + schwarze Bilder (Akku-Karte, Widget), App-Icon mit Produktbild, Gitter-Zähler lesen (139 h), Trageerkennung lesen **und** setzen (aus → `00`, wieder an → `01`), Case-Zustand `0x030A` `28 01`
- Eigener EQ: einmal übernommen (Bass −2 → −1), danach von den Earbuds selbst auf „Natürlich 0/0“ zurückgesetzt; seitdem wird `0D` quittiert, aber ignoriert → als unzuverlässig dokumentiert, Option bleibt nur sichtbar, wenn die Earbuds `0D` melden. Zustand jetzt: Natürlich
- Deckel-Notification `0x03D4` `28 00` (zu) gesehen → bestätigt
- ANC „Auto“ `07`: angenommen und zurückgemeldet (bleibt stehen); Wirkung nicht gehört. Jetzt als vierter Knopf „Auto“ im Klangmodus (und im Kachel-Zyklus); „Transparenz“-Knopf etwas breiter, damit er nicht abgeschnitten wird. Am S25 gesetzt und zurückgelesen, danach zurück auf Transparenz
- Nicht getestet: Gitter-Zähler zurücksetzen (würde echten Zählerstand löschen)

## Akku-Verlauf verfeinert (2026-11-30)
- Verbrauch per Ausgleichsgerade über alle Messpunkte statt nur Anfang/Ende; jeder Stand zählt einmal (Wiederholungen durch den anderen Earbud fallen weg); Anstiege bis 2 % gelten als Messrauschen; volle Phase (100 %) wird übersprungen, weil der Earbud dabei im Case liegen kann
- Ist die aktuelle Entladung zu kurz oder lädt der Earbud, zeigt die Karte die letzte abgeschlossene (Zeitraum, von → bis, %/h, Laufzeit bei voller Ladung). Der Pegel steigt oft eine Sekunde vor dem „lädt“-Flag – das zählt schon als Laden
- Diagramm: Bereich 6 h / 24 h / 7 Tage, %- und Zeitachse, Ladephasen schattiert, Antippen/Wischen zeigt Werte zum Zeitpunkt
- S25-Daten: links 96 → 7 % in 2,2 h = 34,6 %/h (voll ca. 2,9 h), rechts im selben Zeitraum fast nichts – links war das primäre Gerät

## Testen ohne Handy (2026-11-30)
- Debug-Build am Handy schreibt jede Verbindung nach `files/recording.txt` (alle empfangenen Frames); geholt nach `app/src/vendor/assets/recording.txt` (gitignored, 29 Frames: Akku, ANC, EQ, Gesten, Geräteliste, Seriennummer, Case …)
- Debug-Build im Emulator (`Build.HARDWARE == "ranchu"`): Gerät „AIR+ 3 (Aufnahme)“, `ReplayTransport` antwortet mit den aufgezeichneten Frames, SETs im 0x01xx-Block werden beim Zurücklesen gespiegelt
- Emulator + System-Image noch nicht installiert (Download vom Nutzer abgelehnt)

## Als Nächstes (Reihenfolge laut Nutzer)
3. Gerätewechsel ausbauen/testen
1. Feedback zu Runde 3 und 4
2. EQ mit Stufen (eigener Equalizer) – ganz hinten

## Nächstes: Phase 5 (Plan)
Struktur und Verständlichkeit aus dem UX-Review 2026-12-02: „Mehr“ als Index mit Unterseiten, Status bei Optimiertem Laden, Akku-Kurzfassung, Bestätigung nach Änderungen, einheitliche Begriffe. Checkliste `docs/phase5/README.md`, Abgleich `docs/ux-review/`.

## Brauche vom Nutzer
- Now Bar (2026-12-02): Mehr → App-Einstellungen → Hintergrund an + „Akku in der Benachrichtigung“ an, Earbuds verbunden → Sperrbildschirm: Pille unten in der Now Bar mit niedrigstem Bud-Stand, Statusleiste: Chip. Erscheint nichts: Entwickleroptionen → „Live-Benachrichtigungen für alle Apps“ einschalten (Samsung lässt sonst nur freigegebene Apps zu).
- UI-Runde 2026-12-02 (Nutzerwünsche am S25): Übersicht scrollt mit fester Bildhöhe, Klang + Multipoint als zwei Zeilen einer Karte, Multipoint wieder als Sheet (Gruppen bleiben während des Wechsels stehen), Tabs ohne Überblendung, Statuszeile nur auf der Übersicht, Klang ohne Kasten mit größerem Kreis und Text über den Knöpfen, keine „i“-Ausklapptexte mehr (Hinweise stehen direkt da), Fehler als Info (Knopf rechts, verschwindet nach 8 s, außer „Erneut versuchen“), Tragen & Pflege in 3 Abschnitte (+ Optimiertes Laden), Akkuschonend abfragen unter App-Einstellungen; prüfen: App-Start verbindet nur einmal (kein „Versuch 2“), Seite springt nicht.
- Widget neu (2026-12-02): Reihenfolge Links · Case · Rechts mit Pegelbalken wie Übersicht, Status als Pille, Details auf eigener Fläche; prüfen in 4×2 (Bilder + Status), 4×3 (Details), 4×1 (flach), 1–2 Spalten (Zeile bzw. Liste mit Balken), hell + dunkel; getrennt = Werte/Balken grau; Akku ≤ 15 % ohne Laden = roter Balken.
- Multipoint-Rückmeldung (2026-12-02): Übersicht + Audio → anderes Gerät „Verbinden“: Zeilen bleiben an ihrem Platz, Namen einzeilig mit „…“, Hinweiszeile „Verbinde mit X … dafür trennen die Earbuds ein anderes Gerät“ (bei 2 verbundenen), „Verbinden“-Knöpfe währenddessen ausgeblendet; TalkBack sagt Statuswechsel an.
- Akkuverlauf sichern (2026-12-02): Mehr → Einstellungen sichern → „Akkuverlauf mitsichern“ anhaken → Exportieren; Datei enthält `history.battery=`/`history.discharge=`-Zeilen; Importieren zeigt „Akkuverlauf (N Messwerte, M Entladungen)“, Diagramm danach unverändert (keine Doppelungen).
- Eigener Klang (2026-12-02): Audio → „Eigener“ wählen, an den Bögen links (Bass) / rechts (Höhen) ziehen; prüfen: Knopf rastet in 7 Stufen, Kurvenenden auf Knopfhöhe, Seite scrollt in der Kreismitte weiter, nach Loslassen hörbar anders? Bleibt „Eigener“ oder springt auf „Natürlich“ (= Earbuds ignorieren es)? Danach zurück auf das alte Preset.
- BLE-Akku (2026-12-02, Format nur aus Code): App öffnen (Berechtigung „Geräte in der Nähe“ ggf. bestätigen), dann
  1. beide Buds im Case, Deckel öffnen → Case-Wert „aktuell“, Bild offenes Case
  2. einen Bud herausnehmen → Bild/Status folgen
  3. mit Verbindung vergleichen: Werte gleich wie über die Steuerverbindung?
  4. Deckel schließen → nach ca. 15 s fallen die Werte ohne Verbindung weg
  5. danach Mehr → Geräteinfo → 7× Firmware → Debug → „Log teilen“ (enthält „BLE-Scan gestartet“ und die Rohdaten `BLE <MAC>: …`)
- Bedienungshilfen am S25 (Code-Prüfung 2026-12-02 erledigt: Akkuwerte als eine TalkBack-Einheit, Akkubalken stumm, Multipoint-Karte mit Rolle/Aktion): TalkBack einmal durch alle Tabs; Schrift auf 200 % (Einstellungen → Anzeige → Schriftgröße) und prüfen, ob ANC-Knöpfe, Akkuzeile L·Case·R, Mehr-Liste und Sheets lesbar bleiben
- Berechtigungsseite: `adb shell pm revoke app.airctl android.permission.BLUETOOTH_CONNECT`, zweimal ablehnen → „App-Einstellungen öffnen“, dort erlauben, zurück
- Rückmeldung zu Widget-Größen, Aus-Knopf, Kachel-Fenster
- Am S25 testen (Englisch/Deutsch, 2026-12-02): Sprache unter Einstellungen → Apps → AIR+ Control → Sprache auf Englisch, dann alle 4 Tabs, ANC-Sheet, Klang-Sheet, Gesten-Sheet, Multipoint- und Geräte-Sheet, Regel hinzufügen, Export/Import-Vorschau ansehen; Kachel (Langdruck-Fenster), Widget, Benachrichtigung; danach zurück auf Deutsch und kurz gegenprüfen, ob alle Texte wie vorher lauten. Im Emulator geprüft: Übersicht, Audio, Akku, Mehr (oberer Teil) auf Englisch.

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
