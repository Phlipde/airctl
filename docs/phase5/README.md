# Phase 5 – Struktur und Verständlichkeit (Plan, 2026-12-02)

Quelle: UX-Review `docs/ux-review/` (übernommene Punkte aus `02-abgleich.md`). Ziel: vorhandene Funktionen leichter finden und verstehen, **keine neuen Earbud-Befehle**. Alle Texte gleich in `strings_*.xml` (Englisch + Deutsch, `check_strings.py`).

Exit-Kriterium: Build + Unit-Tests grün; Nutzer hat die Punkte am S25 geprüft (Emulator nur, wenn nötig).

Reihenfolge nach Nutzen/Aufwand: 1 → 2 → 3 → 4 → 5.

## 1. „Mehr“ als Index mit Unterseiten (PRD SCR-MORE-01, MUST)

Heute: sieben Karten untereinander in `MoreTab` (`ui/Tabs.kt`).

- [x] Startseite „Mehr“ = zwei Gruppen mit `ListItem` + Chevron (`ui/MoreTab.kt`, 2026-12-02):
  - **Earbuds:** Geräte (`DevicesCard`), Tragen & Pflege (`CareCard`), Automatik (`RulesCard`)
  - **App:** App-Einstellungen (Darstellung + Hintergrund & Benachrichtigung), Einstellungen sichern (`ConfigCard`), Geräteinfo & Diagnose (Firmware, Diagnosebericht, Debug-Zugang über 7× Tippen)
  - Abweichung vom Plan: Darstellung und Hintergrund auf einer Seite „App-Einstellungen“ (wie PRD), weil Darstellung nur einen Schalter hat
- [x] Je Eintrag Kurzstand: „2/2 verbunden“, „Trageerkennung: an“, „1 Regel“, „Hintergrundverbindung: an“, „Firmware: 277“
- [x] Unterseite mit Zurück-Pfeil und Titel; System-Zurück schließt erst die Unterseite (`BackHandler` in `MainActivity`); Karten mit gleichem Titel wie die Seite zeigen ihn nicht doppelt
- [x] Navigation ohne Bibliothek: `morePage` per `rememberSaveable` in `MainActivity`; Tab-Tipp öffnet die Startseite
- [x] „Geräte verwalten“ im Multipoint-Sheet öffnet direkt Mehr → Geräte
- [x] DESIGN.md ergänzt
- [ ] TalkBack und Gerätetest am S25 (Nutzer, siehe unten)

## 2. Optimiertes Laden mit Status

- [x] Statuszeile unter dem Schalter, immer sichtbar (`SettingRow(status = …)`): „An – die Earbuds laden bis etwa 80 %, voll erst nach sehr leerem Akku.“ / „Aus – die Earbuds laden jedes Mal bis 100 %.“; Zeile heißt jetzt „Nur bis 80 % laden“ (2026-12-02)
- [x] Wortlaut nach `PROTOCOL.md`: Angabe der Hersteller-App, nicht gemessen; Case dort nicht erwähnt – so steht es im „i“-Text
- [ ] Am S25 ansehen und einmal umschalten (Nutzer)

## 3. Kurzfassung über dem Akku-Verlauf

- [x] Befund: Restzeit je Seite gab es schon („reicht noch ca. 3 h (2,5–4 h), eine volle Ladung hält ca. …“, Spanne aus dem Fehler der Ausgleichsgeraden = Schätzung sichtbar), nur klein unter dem Diagramm und weg, wenn der gewählte Zeitraum leer war
- [x] Kurzfassung jetzt über dem Diagramm, `bodyMedium`, unabhängig vom Zeitraum (rechnet immer über 30 Tage) (2026-12-02)
- [x] Ohne genug Daten: vorhandene Texte („zuletzt geladen …“, „noch keine Entladephase …“) statt Raten; Rechnung schon getestet (`BatteryHistoryTest`)
- [ ] Nicht gemacht: eigene Zeile „zuletzt voll geladen“ – erscheint schon, wenn keine Entladung messbar ist; sonst ist die Restzeit wichtiger
- [ ] Am S25 ansehen (Nutzer)

## 4. Kurze Bestätigung nach Änderungen

- [ ] Nach erfolgreichem Zurücklesen kurze Snackbar („Übernommen“), nur bei Änderungen aus Sheets/Slider/Regeln, nicht bei jedem Knopf (sonst zu laut) – vorher mit Nutzer abstimmen
- [ ] Fehlerfall bleibt die schwebende Fehlerkarte
- [ ] „Nicht unterstützt“: Funktionen, die die Earbuds nicht melden, bleiben ausgeblendet (heute schon so) – nur prüfen

## 5. Begriffe vereinheitlichen

- [ ] Ein Begriff je Sache in beiden Sprachen: Kachel „Klangmodus“, Karte „Geräuschsteuerung“, Benachrichtigung „Modus wechseln“ → auf einen Namen einigen (Vorschlag: „Geräuschsteuerung“ / „Noise control“)
- [ ] Liste der Fachbegriffe (Multipoint, Trageerkennung, Optimiertes Laden, Akku-Alterung) je mit einem erklärenden Satz prüfen; fehlende „i“-Texte ergänzen

## Vom Nutzer am S25 zu testen (nach Umsetzung)

- Mehr: jeden Eintrag öffnen, Zurück per Pfeil und per System-Geste, Gerät drehen
- Aus der Übersicht „Geräte verwalten“ → landet auf Mehr → Geräte
- Akku-Tab: Kurzfassung plausibel? Nach dem Laden „zuletzt voll“ aktuell?
- Optimiertes Laden umschalten: Status-Zeile folgt (danach Ausgangszustand wiederherstellen)
- Alles einmal auf Englisch (Einstellungen → Apps → AIR+ Control → Sprache)
