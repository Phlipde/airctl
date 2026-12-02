# Abgleich mit der App (Stand `b48dfad`, 2026-12-02)

## Schon vorhanden

| Vorschlag | Stand in der App |
|---|---|
| Widgets | `BatteryWidget` (größenabhängig, Akku + Modus) |
| Quick Settings | `AncTileService`, Langdruck öffnet `AncLevelActivity` |
| Schnellzugriff Modus | Kachel, Widget, Benachrichtigung mit „Modus wechseln“ |
| Benachrichtigung bei niedrigem Akku | `LowBattery` (einmal je Entladung, ≤ 15 %) |
| Automatische Regeln | `AutoRule`: „Beim Verbinden“, „Akku ≤ X %“ → Modus/Klang |
| Akku-Alterung / Gesundheit | `AgingCard` + `DischargeLog`, Trend erst bei genug Daten, sonst „noch zu wenig“ |
| Rückmeldung bei Änderungen | „Wird angewendet …“, Zurücklesen, Wiederholung nach 1 s, sonst „nicht übernommen“ (PRD 6.2) |
| Verbindungszustände | Getrennt, Verbinde (Versuch n), Prüfe Earbuds, Verbunden, Fehlgeschlagen, Bluetooth aus, keine AIR+ 3 gekoppelt, keine Berechtigung |
| Erklärungen zu Fachbegriffen | `SettingRow` mit aufklappbarem „i“ (u. a. Optimiertes Laden, Trageerkennung) |
| Technisches aus der Übersicht | Firmware aus dem Kopf entfernt (2026-12-01), steht unter „Mehr“ |
| Geräte umbenennen, Farbe, entfernen, wechseln | `DeviceSheet`, `0x0343`/`0x0345`/`0x0351` |
| Export/Import, Diagnosebericht | `ConfigCard`, `Diagnostics` (blendet MACs/Seriennummer aus) |

## Nicht machbar oder bewusst verworfen

| Vorschlag | Grund |
|---|---|
| Multipoint-/Gerätepriorität | Kein Befehl in der Hersteller-App (Phase 4) |
| Mikrofon-, Lautsprecher-, Touch-Test | Kein Befehl bekannt |
| Ladezyklen | Earbuds melden keine |
| Firmware-Prüfung | Firmware-Updates ausgeschlossen (Entscheidung) |
| Favoriten, anpassbares Dashboard | Phase 2 geprüft: vier Tabs mit 2–4 Karten brauchen das nicht; Kachel/Widget decken Schnellzugriff ab |
| Eigene Audio-Profile | PRD LATER; Earbuds speichern nur Modus, Preset, Gesten |
| Regeln „Earbuds rein → ANC“, „Anruf → Transparenz“, „Case → trennen“ | Nur bei laufender App möglich, neue Automatik, vom Nutzer bisher nicht gewählt; Pausieren beim Herausnehmen macht die Trageerkennung der Earbuds selbst |
| Gerät hinzufügen | Koppeln läuft über Android-Bluetooth; Kopplungsbefehle gesperrt |
| Weitere Verbindungszustände („instabil“) | Kein Signal dafür; Abbrüche fängt die automatische Wiederverbindung ab |

## Übernommen (→ `docs/phase5/README.md`)

1. „Mehr“ als Kategorienliste mit Unterseiten – steht so schon im PRD (SCR-MORE-01, MUST), bisher nicht umgesetzt
2. Optimiertes Laden mit sichtbarem Status statt nur im „i“
3. Kurzfassung über dem Akku-Verlauf (letzte volle Ladung, Restzeit als Schätzung)
4. Kurze Bestätigung, wenn eine Änderung übernommen wurde
5. Begriffe vereinheitlichen (z. B. „Klangmodus“ in Kachel vs. „Geräuschsteuerung“ in der App)
