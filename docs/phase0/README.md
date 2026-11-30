# Phase 0 – Technische Bestandsaufnahme (Stand 2026-11-30)

Grundlage: `docs/prd/11-roadmap-tests-fragen.md`. Nur Code und Doku gelesen, keine Gerätebefehle gesendet.

| Datei | Inhalt |
|---|---|
| `funktionen.md` | F-001–F-026 gegen Code, GAIA-Befehl, Protokollstatus, Unit-Test; Extras und Fehlendes |
| `ist-zustand.md` | Screens, Persistenz, Android, Dienst, RFCOMM, Abfrage vs. Push, Lücken zum Zustandsmodell |
| `fragen.md` | PRD §11 – 15 offene Fragen mit Stand und nächstem Test |
| `regressionstests.md` | Unit- und Gerätetest je Hardwarefunktion |

## Checkliste

- [x] Projektstruktur, Navigation, Screens erfasst
- [x] Funktionsinventur F-001–F-026
- [x] Protokoll, RFCOMM-Lebenszyklus, Fehlerpfade
- [x] Abfragen vs. passive Meldungen
- [x] Akkuhistorie und Persistenz
- [x] Hintergrunddienst und Benachrichtigungen
- [x] Firmware-/Geräteversionen: FW L/R 277, Case 60; Galaxy S25, Android 17, One UI 9.0
- [x] Regressionstestfälle definiert (Lücken als „neu“ markiert)
- [x] Offene Fragen 3, 8, 9, 15 (Nutzer-Erfahrung) · [ ] 12 wartet auf Herstellertext

**Exit-Kriterium** (keine Bestandsfunktion ohne Implementierung, Abhängigkeit oder Testfall): erfüllt bis auf die „neu“-Tests in `regressionstests.md` und Frage 12 in `fragen.md`.

## Wichtigste Befunde

1. Alle 26 PRD-Funktionen existieren ganz oder teilweise; keine fehlt komplett.
2. 14 eigene Funktionen fehlen in der PRD-Liste (u. a. ANC Auto, Trageerkennung, Kachel, Widget, Gerätewechsel) – beim Umbau mitnehmen.
3. Verstöße gegen PRD-Entscheidungen: Modus heißt „Aus“ mit Power-Knopf; Debug ist Haupttab; Schreiben ist optimistisch ohne „Wird angewendet“; Case-Akku ohne Zeitstempel.
4. Text „bis ca. 80 %“ beim optimierten Laden hat keinen Beleg.
5. Ohne Unit-Test: Verbinden/Trennen/Wiederverbinden, Akkuschonend-Polling, Dienst, Benachrichtigung, `setMultipoint`.
