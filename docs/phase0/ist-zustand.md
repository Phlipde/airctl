# Phase 0 – Ist-Zustand der App

## Screens

- `MainActivity`: `PrimaryTabRow` mit 2 Tabs „Steuerung“ und „Debug“; darüber `StatusHeader` (Fehlerkarte, Rechte, Verbinden/Trennen). Keine Bottom-Navigation, kein Nav-Graph.
- `ControlScreen` (eine `LazyColumn`), Reihenfolge: Akku → Akku-Statistik → ANC → EQ → Gesten* → Optimiertes Laden* → Pflege (Trageerkennung, Gitter) → Geräte → Hintergrund → Firmware-Zeile. (* nur wenn gelesen)
- `ConsoleScreen`: Lesen/Schreiben-Knöpfe, Roh senden, Log, Teilen.
- `AncLevelActivity`: Bottom Sheet bei Kachel-Langdruck. `AncTileService`, `BatteryWidget`.

PRD-Startseite verlangt Verbindung → Akku → ANC → Multipoint; heute steht die Akku-Statistik zwischen Akku und ANC.

## Persistenz

- SharedPreferences `airctl` (`AirApp.kt`, `Prefs`): `address`, `background`, `show_notification`, `battery_saver`, `earbud_color`, Widget-Snapshot `w_*`.
- `files/battery.csv`: eine Zeile je Änderung, 30 Tage, verdichtet ab 256 KB.
- Debug: `files/recording.txt` (Frames der letzten Verbindung).
- Keine Datenbank, `allowBackup=false`.

## Android

minSdk 31, targetSdk 37. Rechte: `BLUETOOTH_CONNECT`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE`, `POST_NOTIFICATIONS`. Kein Scan, kein Standort.

## Hintergrunddienst und Benachrichtigung

- `EarbudsService`: Vordergrunddienst (connectedDevice), `START_STICKY`. Start: App-Start bei Option „Hintergrund“, Schalter, `LinkReceiver` bei ACL_CONNECTED; Stopp bei ACL_DISCONNECTED.
- Benachrichtigung immer da (Android-Pflicht): Kanal `background` (MIN) oder `battery` (LOW) mit L/R/C, ⚡, Modus, Aktion „Modus wechseln“.

## RFCOMM-Lebenszyklus

- `RfcommTransport`: UUID `1101`, dann `eb07…`. Eine Verbindung für die ganze App (`AirApp.earbuds`).
- Wiederverbinden: nach Abbruch (2/5/10 s), `onLinkUp` (2/5/10 s), `ensureConnected` (0,3/3/8/15 s); `onLinkDown` bricht ab; Trennen durch Nutzer unterdrückt es.
- Fehler beim manuellen Verbinden → Fehlerkarte mit Hinweisen (Hersteller-App stoppen, Buds aus Case). Fehler beim Auto-Verbinden nur im Log.
- Fehlgeschlagenes Senden → `disconnect(byUser=false)`.

## Abfrage und Push

- Earbuds senden nach Verbinden selbst: `0x01A0`, `0x0301`, `0x0304`, `0x030A`, Akku.
- Push danach: Akku `0x0303`, ANC `0x03F7`, Tragen `0x03D3`, Deckel `0x03D4`, Geräteliste `0x0344`, Wechsel `0x0346`.
- App liest beim Verbinden: `0x0184`, `0x0305`, `0x01A1`, `0x01A6`, `0x033B`, `0x0344 001F`, `0x0362`, `0x0188`, `0x035F`, `0x0302`.
- Optional `0x0303` alle 60 s (Akkuschonend aus).
- Schreiben: optimistisch (Earbuds antworten leer); Ausnahme `switchDevice` (wartet bis 60 s), `removeDevice` liest nach 1,5 s neu.

## Lücken gegen PRD-Zustandsmodell

- Kein „Wird angewendet“: Schreibbefehle sind optimistisch, kein Zurücklesen → widerspricht PRD 1.1/3 und 3.3.
- Keine Zeitstempel je Komponente (Live/Cache/veraltet).
- Verbindungszustand: `connected`/`busy` + Fehlertext, keine explizite Zustandsmaschine (`CHECKING` fehlt).
