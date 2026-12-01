# Phase 3 – Daten- und Android-Erweiterungen (Stand 2026-12-01)

Checkliste aus `docs/prd/11-roadmap-tests-fragen.md`. Exit-Kriterium: Jede datenabhängige Funktion weist eine belastbare Mindestdatenbasis nach; Android-Funktionen funktionieren unter den unterstützten OS-Versionen.

- [x] Akkuverbrauchsanalyse nach Datenvalidierung – gab es schon (`BatteryHistory.discharge`): Ausgleichsgerade, ±2 % Rauschen, Lücken > 45 min trennen; **Mindestdatenbasis: 30 min und 3 % Abfall**, sonst keine Angabe
- [x] Restlaufzeitprognose mit Unsicherheit: Spanne aus Standardfehler der Steigung, mindestens 1 %-Stufe über die beobachtete Dauer, ±2 Fehler (`Discharge.remaining`, `BatteryHistoryTest`); Anzeige „reicht noch ca. 3,5 h (2,9 h – 4,4 h)“, obere Grenze „offen“, wenn die Daten keine sichere Entladung belegen
- [x] 30-Tage-Akkuverlauf: Zeitraum „30 Tage“ im Diagramm (gespeichert wurden schon 30 Tage); Achse nur montags beschriftet
- [x] Home-Screen-Widget – gab es schon (`BatteryWidget`, größenabhängig)
- [x] Quick-Settings-Kachel – gab es schon (`AncTileService`, Langdruck → `AncLevelActivity`)
- [x] Erweiterte Benachrichtigungen: Akku in der Benachrichtigung + „Modus wechseln“ gab es; neu: Warnung „Earbud-Akku fast leer“ bei ≤ 15 % einmal je Entladung (`LowBattery`, `LowBatteryTest`), eigener Kanal, in den Android-Einstellungen abschaltbar
- [ ] Eigene Audio-Profile – **nicht umgesetzt**: PRD stuft sie als LATER/[P] ein; die Earbuds speichern nur Modus, Preset und Gesten, ein Profil wäre nur eine App-Sammlung dieser Werte

S25 2026-12-01: 30-Tage-Ansicht mit Montags-Datum geprüft; laufende Entladung rechts erst 15 min alt → Spanne noch nicht sichtbar (Mindestdatenbasis greift, letzte Entladung 29,1 %/h angezeigt). Spanne und Warnung ≤ 15 % am Gerät ungetestet (nur Unit-Tests).
