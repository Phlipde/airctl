# Phase 0 – Offene technische Fragen (PRD §11)

| # | Frage | Stand | Beleg / nächster Test |
|---|---|---|---|
| 1 | Kommandos für alle Funktionen | weitgehend beantwortet | `PROTOCOL.md` „Befehle“; nicht unterstützt: `0x0199`, `0x0119`, `0x019A`, `0x0358`, `0x0352` |
| 2 | Abfrage vs. Push | beantwortet | `ist-zustand.md` → „Abfrage und Push“ |
| 3 | Case-Akku bei Ohrhörern im Ohr | offen | Test: Buds im Ohr, Case laden/entladen, beobachten ob `0x0303` Byte 3 sich ändert |
| 4 | Gültigkeit „zuletzt bekannt“ (Case) | offen, Produktentscheidung | braucht Ergebnis von 3; Code hat keine Zeitstempel je Komponente |
| 5 | Multipoint-Priorisierung | kein Befehl bekannt | nur `0x0345` (wechseln), `0x0361` (an/aus); PRD-Regel: nicht anzeigen |
| 6 | Suchton | kein Befehl bekannt | nicht bauen |
| 7 | Unterstützte Gesten/Aktionen | beantwortet | `0x033B` Maske je Taste; nur Doppel-/Dreifachtipp; `01 Aus` nur bei Dreifachtipp |
| 8 | Dienst erkennt Verbindung zuverlässig | teils | ACL-Broadcasts in `LinkReceiver`; Wiederverbinden nach Case am S25 testen |
| 9 | Socket-Konflikt Hersteller-App | teils (Vermutung) | Test: Hersteller-App offen → unsere App verbinden, Fehlerbild notieren |
| 10 | Persistenz | beantwortet | Prefs + `files/battery.csv`, keine Datenbank |
| 11 | Android-Versionen/Rechte | beantwortet | minSdk 31, targetSdk 37; `BLUETOOTH_CONNECT`, FGS connectedDevice, `POST_NOTIFICATIONS` |
| 12 | Semantik 80 %-Limit | offen | nur Ein/Aus `0x0126` belegt; Test: Schutz an, über Nacht laden, Endwert notieren. Bis dahin Text „bis ca. 80 %“ entschärfen |
| 13 | Parameter der Presets | offen, nicht lösbar ohne Messung | nur IDs bekannt; `0x0122` bleibt gesperrt |
| 14 | Firmware L/R/Case | teils | `0x0301` als 3× u16 (277/277/60); Offsets in `PROTOCOL.md` nachtragen |
| 15 | Was überlebt Neustart im Gerät | teils | Earbuds melden Zustand nach Verbinden → App liest immer vom Gerät; eigener EQ wird vom Gerät zurückgesetzt. Test: jede Einstellung setzen, Buds ins Case, neu verbinden, zurücklesen |

Hardware-Tests (3, 8, 9, 12, 15) nur lesend bzw. mit Zurücksetzen danach; Hersteller-App gestoppt (außer Test 9).
