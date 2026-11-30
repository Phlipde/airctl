# Phase 0 – Offene technische Fragen (PRD §11)

| # | Frage | Stand | Beleg / nächster Test |
|---|---|---|---|
| 1 | Kommandos für alle Funktionen | weitgehend beantwortet | `PROTOCOL.md` „Befehle“; nicht unterstützt: `0x0199`, `0x0119`, `0x019A`, `0x0358`, `0x0352` |
| 2 | Abfrage vs. Push | beantwortet | `ist-zustand.md` → „Abfrage und Push“ |
| 3 | Case-Akku bei Ohrhörern im Ohr | beantwortet (Nutzer 2026-11-30) | **nein**: Case-Wert aktualisiert sich nur, wenn Buds im Case sind → UI muss „zuletzt bekannt“ + Zeit zeigen |
| 4 | Gültigkeit „zuletzt bekannt“ (Case) | Produktentscheidung offen | aus 3: Wert veraltet sobald Buds draußen; Zeitstempel je Komponente nötig (fehlt im Code) |
| 5 | Multipoint-Priorisierung | kein Befehl bekannt | nur `0x0345` (wechseln), `0x0361` (an/aus); PRD-Regel: nicht anzeigen |
| 6 | Suchton | kein Befehl bekannt | nicht bauen |
| 7 | Unterstützte Gesten/Aktionen | beantwortet | `0x033B` Maske je Taste; nur Doppel-/Dreifachtipp; `01 Aus` nur bei Dreifachtipp |
| 8 | Dienst erkennt Verbindung zuverlässig | beantwortet (Nutzer) | **ja, im Alltag**: nach Case raus verbindet die App von selbst (ACL-Broadcasts in `LinkReceiver`) |
| 9 | Socket-Konflikt Hersteller-App | beantwortet (Nutzer) | Wer zuerst verbunden ist, behält RFCOMM; die später gestartete App bekommt einen Fehler (unsere zeigt einen Hinweis) |
| 10 | Persistenz | beantwortet | Prefs + `files/battery.csv`, keine Datenbank |
| 11 | Android-Versionen/Rechte | beantwortet | minSdk 31, targetSdk 37; `BLUETOOTH_CONNECT`, FGS connectedDevice, `POST_NOTIFICATIONS` |
| 12 | Semantik 80 %-Limit | offen – Nutzer schickt am 2026-12-01 den Text aus der Hersteller-App | nur Ein/Aus `0x0126` belegt; danach ggf. Test: Schutz an, über Nacht laden, Endwert notieren. Bis dahin Text „bis ca. 80 %“ entschärfen |
| 13 | Parameter der Presets | offen, nicht lösbar ohne Messung | nur IDs bekannt; `0x0122` bleibt gesperrt |
| 14 | Firmware L/R/Case | teils | `0x0301` als 3× u16 (277/277/60); Offsets in `PROTOCOL.md` nachtragen |
| 15 | Was überlebt Neustart im Gerät | beantwortet (Nutzer) | Earbuds speichern die Einstellungen selbst; App liest nach Verbinden immer vom Gerät. Ausnahme: eigener EQ (`0D`) wird zurückgesetzt |

Hardware-Test nur noch für 12 (falls der Herstellertext nicht reicht): nur lesend bzw. mit Zurücksetzen danach; Hersteller-App gestoppt.
