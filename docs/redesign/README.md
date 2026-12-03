# Redesign – Arbeitsunterlagen

Ziel: Alles Tägliche auf eine Startseite, alles andere hinter das Zahnrad (Spezifikation: `00-original.md`, unverändert).

## Zweig-Strategie

- Zweig `redesign` im selben Repo. `main` bleibt die alte App (v0.2.0).
- App-ID `app.airctl.redesign` (in `app/build.gradle.kts`): beide Apps lassen sich nebeneinander installieren.
- Zurück zur alten App: `main` nutzen.
- Übernehmen: `redesign` in `main` mergen und die App-ID auf `app.airctl` zurücksetzen.
- Auf `redesign` kein `vX.Y.Z`-Tag (sonst baut die Pipeline ein Release).

## Dokumente

| Datei | Inhalt |
|---|---|
| `00-original.md` | Spezifikation, wörtlich |
| `machbarkeit.md` | Urteil je Punkt der Spezifikation mit Beleg |
| `01-startseite.md` | Startseite verbunden + getrennt |
| `02-einstellungen.md` | Zahnrad-Bereich |
| `03-klang-und-geraete.md` | Klang-Karte, Equalizer, Geräte-Karte |
| `04-earbuds-finden.md` | Zuletzt gesehen, Ton abspielen |
| `05-technik-und-design.md` | Expressive, Kontrast, Technik, Release |
| `ENTSCHEIDUNGEN.md` | alle Entscheidungen mit Grund, offene Fragen |
| `S25-TEST.md` | Testliste fürs Handy |

## Schritte (Reihenfolge)

Abgehakt wird nur hier. Die Listen in `01`–`05` sind die Planung; Abweichungen stehen in `ENTSCHEIDUNGEN.md`.

- [x] 1. Technik: Slider-Drosselung prüfen, Wartezustand statt optimistisch (`05`)
- [x] 2. Navigation: Bottom-Nav raus, Startseite + Einstellungen (`01`, `02`)
- [x] 3. Startseite verbunden: Kopf, Hero/Akku, Geräuschsteuerung inline, Klang, Geräte (`01`, `03`)
- [x] 4. Startseite getrennt + Verbinden-/Fehlerzustände (`01`)
- [x] 5. Einstellungen: Touch, Akku & Analyse, Diagnose (`02`)
- [x] 6. Expressive-Feinschliff: Formen, Bewegung, Haptik, Kontrast (`05`)
- [x] 7. Earbuds finden: Zuletzt gesehen, dann Ton (`04`)
- [x] 8. Extras: Geräte-Umbenennen (`02`, `03`)
- [ ] Verschoben: Befehl noch einmal senden, Hinweis auf installierte Libratone-App, Einführung (Entscheidungen 32, 33)
- [ ] 9. S25-Test aller Punkte mit Status „erst nach S25-Test“

Regeln: Code-Texte nur über `strings_<thema>.xml` (EN + DE); Steuerungen nur an einer Stelle; Protokoll-Aussagen vor Einbau in `docs/PROTOCOL.md` bestätigen.
