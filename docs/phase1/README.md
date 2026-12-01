# Phase 1 – UX-Fundament (Stand 2026-12-01)

Checkliste aus `docs/prd/11-roadmap-tests-fragen.md`.

- [x] Vier Bottom-Tabs (`ui/Tabs.kt`, `MainActivity`) – am S25 geprüft
- [x] Übersicht: Verbindung → Akku → Geräuschsteuerung → Multipoint-Karte
- [x] Multipoint-Bottom-Sheet (`ui/MultipointSheet.kt`): halbe Höhe, hochziehbar, aktive + gekoppelte Geräte, „Verbinden“, „Alle Geräte verwalten“ → Mehr; am S25 geprüft
- [x] Audio: Modi, Presets, Gesten
- [x] Akku: Status, Verlauf, optimiertes Laden
- [x] Mehr: Geräte, Pflege, Hintergrund, Geräteinfo; Debug-Konsole als Unterseite (Zurück → Mehr)
- [x] „0 %“ statt „Aus“ (eigenes Segment, kein Power-Knopf) – am S25 geprüft
- [x] ANC-Bereich mit fester Höhe (Moduswechsel verschiebt nichts)
- [x] Verbindungs-Zustandsmaschine (`transport/Link.kt`, `LinkTest`) – am S25 geprüft
- [x] Persistente Fehlerdarstellung: Statuszeile unter dem Gerätenamen (`LinkState.label`), bleibt nach „OK“ stehen; Fehlerkarte mit „Erneut versuchen“; „Verbunden“/„Wird angewendet …“ am S25 geprüft; „Erneut versuchen“ ungetestet
- [x] Case-Zeitstempel: „aktuell“ nur mit Bud im Case oder Deckel-Meldung, sonst „zuletzt vor …“ (gespeichert), nie 0 %; Verlauf speichert Case nur live (`CaseReading`, `CaseReadingTest`); am S25: beide draußen → „nicht verfügbar“, nach Deckel-Frame „zuletzt gerade eben“ → „vor 3 Min.“; „aktuell“ mit Bud im Case am S25 bestätigt (2026-12-01)
- [x] Empty State Akkuverlauf: „noch zu wenig Daten“ bzw. „in diesem Zeitraum keine Messwerte, letzter Wert …“
- [x] „Wird angewendet“: Einstellungen mit bekanntem GET (`Setters.readBack`) erst nach dem Zurücklesen angezeigt, 3 s ohne Antwort → „nicht bestätigt“; ohne GET (Case-Farbe) weiter optimistisch; am S25: ANC-Wechsel zeigt „Wird angewendet …“, dann bestätigt
