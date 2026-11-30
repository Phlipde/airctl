# Phase 0 – Technische Bestandsaufnahme (Stand 2026-11-30)

Grundlage: `docs/prd/11-roadmap-tests-fragen.md`. Nur Code und Doku gelesen, keine Gerätebefehle gesendet.

| Datei | Inhalt |
|---|---|
| `funktionen.md` | F-001–F-026 gegen Code, GAIA-Befehl, Protokollstatus, Unit-Test; Extras und Fehlendes |
| `ist-zustand.md` | Screens, Persistenz, Android, Dienst, RFCOMM, Abfrage vs. Push, Lücken zum Zustandsmodell |
| `fragen.md` | PRD §11 – 15 offene Fragen mit Stand und nächstem Test |
| `regressionstests.md` | Unit- und Gerätetest je Hardwarefunktion |
| `lesetest.md` | Ergebnis Lesetest am S25 (2026-11-30) |

## Checkliste

- [x] Projektstruktur, Navigation, Screens erfasst
- [x] Funktionsinventur F-001–F-026
- [x] Protokoll, RFCOMM-Lebenszyklus, Fehlerpfade
- [x] Abfragen vs. passive Meldungen
- [x] Akkuhistorie und Persistenz
- [x] Hintergrunddienst und Benachrichtigungen
- [x] Firmware-/Geräteversionen: FW L/R 277, Case 60; Galaxy S25, Android 17, One UI 9.0
- [x] Regressionstestfälle definiert (Lücken als „neu“ markiert)
- [x] Offene Fragen 3, 8, 9, 15 (Nutzer-Erfahrung), 12 (Herstellertext)

**Exit-Kriterium** (keine Bestandsfunktion ohne Implementierung, Abhängigkeit oder Testfall): erfüllt. Tests für Verbindung, Polling und Dienst folgen mit der Zustandsmaschine in Phase 1 (siehe `regressionstests.md`).

## Wichtigste Befunde

1. Alle 26 PRD-Funktionen existieren ganz oder teilweise; keine fehlt komplett.
2. 14 eigene Funktionen fehlen in der PRD-Liste (u. a. ANC Auto, Trageerkennung, Kachel, Widget, Gerätewechsel) – beim Umbau mitnehmen.
3. Verstöße gegen PRD-Entscheidungen: Modus heißt „Aus“ mit Power-Knopf; Debug ist Haupttab; Schreiben ist optimistisch ohne „Wird angewendet“; Case-Akku ohne Zeitstempel.
4. Optimiertes Laden: Text jetzt nach Herstellerbeschreibung (80 % im Alltag, voll nach Tiefentladung).
5. Ohne Unit-Test: Verbinden/Trennen/Wiederverbinden, Akkuschonend-Polling, Dienst, Benachrichtigung (an Android gebunden → Phase 1).
