# Phase 1 – UX-Fundament (Stand 2026-12-01)

Checkliste aus `docs/prd/11-roadmap-tests-fragen.md`.

- [x] Vier Bottom-Tabs (`ui/Tabs.kt`, `MainActivity`) – am S25 geprüft
- [x] Übersicht: Verbindung → Akku → Geräuschsteuerung → Multipoint-Karte
- [x] Multipoint-Bottom-Sheet (`ui/MultipointSheet.kt`): halbe Höhe, hochziehbar, aktive + gekoppelte Geräte, „Verbinden“, „Alle Geräte verwalten“ → Mehr; im Emulator geprüft, **S25-Test offen**
- [x] Audio: Modi, Presets, Gesten
- [x] Akku: Status, Verlauf, optimiertes Laden
- [x] Mehr: Geräte, Pflege, Hintergrund, Geräteinfo; Debug-Konsole als Unterseite (Zurück → Mehr)
- [x] „0 %“ statt „Aus“ (eigenes Segment, kein Power-Knopf) – am S25 geprüft
- [x] ANC-Bereich mit fester Höhe (Moduswechsel verschiebt nichts)
- [x] Verbindungs-Zustandsmaschine (`transport/Link.kt`, `LinkTest`) – am S25 geprüft
- [x] Persistente Fehlerdarstellung: Statuszeile unter dem Gerätenamen (`LinkState.label`), bleibt nach „OK“ stehen; Fehlerkarte mit „Erneut versuchen“; „Verbunden“ im Emulator geprüft, **S25-Test offen**
- [x] Case-Zeitstempel: „aktuell“ nur mit Bud im Case oder Deckel-Meldung, sonst „zuletzt vor …“ (gespeichert), nie 0 %; Verlauf speichert Case nur live (`CaseReading`, `CaseReadingTest`); **Gerätetest offen** (Bud ins Case → „aktuell“, beide raus → „zuletzt gerade eben“)
- [x] Empty State Akkuverlauf: „noch zu wenig Daten“ bzw. „in diesem Zeitraum keine Messwerte, letzter Wert …“
- [x] „Wird angewendet“: Einstellungen mit bekanntem GET (`Setters.readBack`) erst nach dem Zurücklesen angezeigt, 3 s ohne Antwort → „nicht bestätigt“; ohne GET (Case-Farbe) weiter optimistisch; ANC-Wechsel im Emulator bestätigt, **S25-Test offen**
