# Phase 1 – UX-Fundament (Stand 2026-12-01)

Checkliste aus `docs/prd/11-roadmap-tests-fragen.md`.

- [x] Vier Bottom-Tabs (`ui/Tabs.kt`, `MainActivity`) – am S25 geprüft
- [x] Übersicht: Verbindung → Akku → Geräuschsteuerung → Multipoint-Karte
- [ ] Multipoint-Bottom-Sheet (Karte öffnet vorerst den Tab „Mehr“)
- [x] Audio: Modi, Presets, Gesten
- [x] Akku: Status, Verlauf, optimiertes Laden
- [x] Mehr: Geräte, Pflege, Hintergrund, Geräteinfo; Debug-Konsole als Unterseite (Zurück → Mehr)
- [x] „0 %“ statt „Aus“ (eigenes Segment, kein Power-Knopf) – am S25 geprüft
- [x] ANC-Bereich mit fester Höhe (Moduswechsel verschiebt nichts)
- [x] Verbindungs-Zustandsmaschine (`transport/Link.kt`, `LinkTest`) – am S25 geprüft
- [ ] Persistente Fehlerdarstellung (Fehlerkarte bleibt, aber Zustände noch nicht im UI)
- [ ] Freshness / Case-Zeitstempel (Case-Wert aktualisiert sich nur mit Buds im Case)
- [ ] Empty State für fehlenden Akkuverlauf
- [ ] „Wird angewendet“ + Zurücklesen statt optimistischer Anzeige
