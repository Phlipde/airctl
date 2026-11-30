# Phase 0 – Funktionsinventur F-001–F-026

Stand 2026-11-30, aus Code + `docs/PROTOCOL.md`. Abkürzungen: EB = `Earbuds.kt`, ES = `protocol/EarbudState.kt`, CS = `ui/ControlScreen.kt`.
Tests: EST = `EarbudStateTest`, GT = `GaiaTest`, BHT = `BatteryHistoryTest`. Zeilennummern mit ~ sind ungefähr.

| ID | Funktion | Bei uns | Wo | GAIA | PROTOCOL.md | Unit-Test |
|---|---|---|---|---|---|---|
| F-001 | Verbinden | ja | `ui/StatusHeader.kt:56`, EB:171 `connect`, EB:176 `connectOnce`, Auto: EB:94 `refresh`, EB:128 `onLinkUp`, EB:137 `ensureConnected` | RFCOMM, Lesen beim Start EB:243 | Kanal 1 bestätigt | keiner |
| F-002 | Trennen | ja | `StatusHeader.kt:54`, EB:364 `disconnect(byUser)` | – | – | keiner |
| F-003/004 | Akku L/R | ja | CS:158 `BatteryCard`, ES:113 `Battery.of` | `0x0303` (+4 B Unixzeit) | bestätigt | EST `battery`, GT `encodesBatteryRequest…`, `parsesBatteryResponseSplit…` |
| F-005 | Akku Case | ja | wie oben, 3. Byte; **kein Zeitstempel/„zuletzt bekannt“** | `0x0303` | bestätigt; Lade-Flag Case erst ab FW 213 (aus Code) | EST `battery` |
| F-006 | Trage-/Ladestatus | teils | ⚡ CS:158 + Widget; „im Ohr/im Case/draußen“ ES:118; Deckel ES:49 | `0x0304`, `0x03D3`, `0x030A`, `0x03D4` | Bits aus Code + bestätigt; Deckel bestätigt | EST `wearStateFrom…`, `heroImageFollowsWearState` |
| F-007/008 | Verlauf 24 h / 7 Tage | ja (+6 h) | `ui/BatteryStatsCard.kt:58` `RANGES`, `BatteryHistory.kt` (CSV) | gespeist aus `0x0303` | – | BHT (5 Tests) |
| F-009 | Statusabfrage | teils | ein Schalter „Akkuschonend abfragen“ (`BatteryStatsCard.kt`), EB:153; aus = `0x0303` alle 60 s fest | `0x0303` | bestätigt | keiner |
| F-010–012 | Transparenz / ANC / Sport | ja | CS:236 `AncControls`, EB:267 `setAnc` | `0x0120` `01/03/06 00 00 LL 64`, Lesen `0x01A0`, Push `0x03F7` | bestätigt | EST `ancFrom…`, `settersMatchCapture`; GT `encodesAncSet` |
| F-013 | 0 % Geräuschred. | teils | EB:273 `setOff` = ANC Stärke 0; **UI heißt „Aus“ + Power-Knopf** (PRD verbietet beides) | `0x0120 03 00 00 00 64` | „kein Aus-Modus“ bestätigt | EST `offIsAncAtZero` |
| F-014 | ANC-Regler | ja | CS:~278, 1..100, sendet beim Loslassen | `0x0120` Byte 4 | LL 0–100 bestätigt | nur Stufe 100 |
| F-015 | Klang-Presets | ja | CS:291 `EqCard`, EB:293 `setEq` | `0x0104`, `0x0184`, Liste `0x0305`; IDs 00/09/0A | bestätigt; 0D unzuverlässig | EST `eqAndFirmware…`, `customEq`; GT `roundTripsEveryPreset` |
| F-016/017 | Gesten L/R | ja | CS:334 `GestureCard`, EB:305; nur Doppel-/Dreifachtipp | `0x0121`, `0x01A1`, Fähigkeiten `0x033B` | bestätigt; Aktionen außer 02/04/05/06/14 aus Code | EST `gestures`, `gestureCapabilities`; GT `decodesGestureList` |
| F-018 | Optimiertes Laden | teils | CS:96, EB:355; **Text „bis ca. 80 %“ ohne Beleg** | `0x0126`, `0x01A6` | Ein/Aus bestätigt, 80 % nicht | EST `eqAndFirmware…`, `settersMatchCapture` |
| F-019 | Multipoint/Geräte | ja | CS:362 `DevicesCard`, EB:310 `switchDevice`, EB:341 `removeDevice`, EB:353 `setMultipoint` | `0x0344`, `0x0346`, `0x0345`, `0x0361/62`, `0x0343` | bestätigt (`0x0343` nur Mitschnitt) | EST `deviceList`, `switchDeviceSetter`, …; Multipoint-Setter: keiner |
| F-020 | Case-LED-Farbe | ja | CS:356 `ledColors`, EB:328 `setDeviceColor` | `0x0351` | bestätigt | EST `colorAndRemoveSetters` |
| F-021 | Hintergrunddienst | ja | `EarbudsService.kt`, `LinkReceiver.kt`, Schalter CS:111 | – | – | keiner |
| F-022 | Benachrichtigungsoptionen | teils | ein Schalter „Akku in der Benachrichtigung“ + Link zu Android-Kanaleinstellungen | – | – | keiner |
| F-023 | Firmware-Info | teils | eine Zeile CS:143, ES:59 (3× u16) | `0x0301` | Bedeutung „teils offen“ | EST `eqAndFirmware…` |
| F-024 | Debug | ja | **Haupttab** `MainActivity.kt:72`, `ui/ConsoleScreen.kt`; Sperrliste `Gaia.BLOCKED` | alle (roh) | – | GT `blocksDangerousCommands` |
| F-025 | Statusbenachrichtigung | ja | `EarbudsService.kt:57`, Aktion „Modus wechseln“ | – | – | keiner |
| F-026 | RFCOMM-Fehlerhinweis | teils | Fehlerkarte `StatusHeader.kt:27`, Texte EB:196 | – | Konflikt mit Hersteller-App: Vermutung | keiner |

## Bei uns vorhanden, im PRD nicht gelistet

ANC „Auto“ `07` · eigener EQ (nur wenn Earbuds `0D` melden) · Trageerkennung `0x0108/0x0188` · Gitter-Zähler + Erinnerung `0x035F` (Reset `0x035E` ungetestet) · Case-Deckel · Earbud-Farbe aus Seriennummer + Produktbilder (nur lokal) · Gerät entfernen `0x0343` · Gerätewechsel `0x0345` · Multipoint-Schalter · Schnelleinstellungs-Kachel + Bottom Sheet (`AncLevelActivity`) · Widget · Akku-Statistik (Verbrauch, letzte Entladung, Laufzeit, Ablesen im Diagramm) · 6-h-Bereich · Aufzeichnung + `ReplayTransport`.

→ Die PRD-Regressionsliste muss um diese Punkte ergänzt werden, sonst gehen sie beim Umbau verloren (Grundsatz 1.1/1).

## Im PRD, bei uns nicht vorhanden

Weitere Gesten (Einfachtipp, Halten), Polling-Intervall-Wahl, Akkuwarnungen, Verbindungsfehler-Benachrichtigung, Alias, Geräte-Icons, App-Einstellungen/Theme, Diagnose-Export, Verbindungsdetail-Screen, Bottom-Navigation, Suchton, 30-Tage-Verlauf (Daten werden 30 Tage gespeichert).
