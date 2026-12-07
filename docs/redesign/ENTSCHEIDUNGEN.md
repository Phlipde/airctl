# Entscheidungen zum Redesign

Jede Entscheidung mit Grund und Weg zurück. „Nutzer“ = von dir entschieden, alles andere habe ich entschieden.
Was technisch geht und was nicht, steht mit Belegen in [machbarkeit.md](machbarkeit.md).

## Alte Version und Branch

| Nr. | Entscheidung | Grund | Zurück |
|---|---|---|---|
| 1 | Ein Repo, zwei Branches: `main` = alte App (v0.2.0), `redesign` = neue App | Ein zweites Repo müsste man doppelt pflegen | Redesign gefällt nicht: auf `main` weiterarbeiten, Branch liegen lassen |
| 2 | Redesign ist eine eigene App (`app.airctl.redesign`, orangefarbenes Symbol) neben der alten – **Nutzer** | Direkt vergleichen, nichts geht verloren | Beim Übernehmen in `app/build.gradle.kts` wieder `app.airctl` eintragen; Namen und Symbolfarbe ebenso |
| 3 | Kein Release-Tag auf `redesign` | Ein Tag `vX.Y.Z` würde ein offizielles Release bauen | – |
| 4 | Arbeitsordner `.claude/worktrees/redesign` | Der Hauptordner mit der alten App bleibt unberührt, auch wenn dort eine andere Sitzung arbeitet | `git worktree remove` |

Einzelne Teile übernehmen: `git checkout redesign -- <Datei>` auf `main`, oder den passenden Commit per `git cherry-pick`.

## Aufbau

| Nr. | Entscheidung | Grund |
|---|---|---|
| 5 | Eine Startseite, alles andere hinter dem Zahnrad | Vorgabe im Plan. Ersetzt die vier Tabs und frühere Entscheidungen dazu (Multipoint-Sheet, Kopfzeile nur auf der Übersicht) |
| 6 | Equalizer-Seite: Kreis mit Wellen und Bogenreglern aus v0.2 – **Nutzer**; auf der Startseite bleibt die kleine Kurve | Dein Wunsch. Die zwei Regler, die zwischendurch dort standen, sind weg |
| 7 | Presets nur auf der Startseite, Regler nur auf der Equalizer-Seite | Jede Steuerung an einer Stelle |
| 8 | Seiten gleiten kurz zur Seite (200 ms) | Beim Wechsel der alten Tabs störte dich die Überblendung. Hier zeigt die Richtung vor oder zurück, wie schon bei den Unterseiten von „Mehr“ |
| 9 | Keine Text-Popouts hinter „i“ | Dein früherer Wunsch, gilt weiter |
| 10 | „Trennen“ steht ganz unten in den Einstellungen | Plan: weg vom Kopfbereich |
| 34 | Auswahl als runde Symbole mit Text darunter (Geräusche) oder als schmale Balken (Klang, Links/Rechts, Zeitraum) statt M3E-Knopfblock – **Nutzer**, Vorlagen: Nothing und Sony | Der Knopfblock gefiel nicht, die Symbole schon |
| 35 | „Verbinden“ steht unten am Bildschirmrand – **Nutzer** | Mit dem Daumen erreichbar |
| 36 | Symbole bei den Touch-Gesten – **Nutzer**; einzelne Dateien von fonts.google.com/icons (Apache 2.0) statt der Compose-Bibliothek | Nur zehn kleine Dateien, keine neue Abhängigkeit. Beim Wechsel zwischen zwei Modi steht das Symbol des zuerst genannten |
| 37 | Beim Öffnen verbindet sich die App nur selbst, wenn das Handy schon Ton an die Earbuds schickt; sonst Knopf „Verbinden“ und Hinweis „Kein Ton von diesem Handy“ | S25-Test: Öffnet die App die Verbindung zuerst, fehlt der Ton. Aufbauen darf ihn nur Android |
| 38 | Touch-Seite zeigt beide Earbuds groß, der nicht gewählte ist grau – **Nutzer** | – |
| 39 | Kein aufklappender Text beim Gerätewechsel; Klangbeschreibung unter dem Titel – **Nutzer** | – |
| 40 | Startseite: Bild beginnt größer und schrumpft beim Scrollen, danach scrollt der Kopf mit; die Auswahl gleitet als Oval zum nächsten Knopf – **Nutzer** | – |
| 11 | Diagnose nur nach 7× Tippen auf die **Version** (früher: auf die Firmware) | Plan |

## Verhalten

| Nr. | Entscheidung | Grund |
|---|---|---|
| 12 | Eine Änderung erscheint sofort; lehnen die Earbuds sie ab, springt sie zurück und ein Hinweis kommt | Der Plan will sofortiges Umschalten. Die Earbuds bestätigen aber auch Werte, die sie ignorieren, deshalb liest die App weiter nach |
| 13 | ANC-Regler nur im Modus ANC | Die Hersteller-App zeigt ihn auch nur dort; in anderen Moden melden die Earbuds eigene Werte |
| 14 | Sport und Auto werden vorsichtig beschrieben | Libratone erklärt Sport für die AIR+ 3 nicht (nur für ein anderes Modell). „Auto“ bietet die Hersteller-App für die AIR+ 3 gar nicht an. Die Wirkung ist nicht geprüft |
| 15 | Fest belegte Gesten werden nicht aufgelistet | In den Texten der Hersteller-App stehen nur Doppel- und Dreifachtippen, beide einstellbar |
| 16 | „Aus“ nur bei Gesten, die es erlauben | Die Earbuds lassen „Aus“ nur beim Dreifachtippen zu |
| 17 | Nach einer Gesten-Änderung kommt „Rückgängig“ | Plan. Früher verworfen war eine reine Bestätigungsmeldung, das hier ist eine Funktion |
| 18 | Kein „Wechseln“ für schon verbundene Geräte, keine Frage, welches Gerät getrennt wird | Dafür ist kein Befehl bekannt. `0x0343` würde das Gerät entkoppeln |
| 19 | Umbenennen nur in der App, für Geräte und die Earbuds selbst | Echtes Umbenennen ist gesperrt (feste Regel) |
| 20 | Unlesbare Gerätenamen: kein eigener Hinweis, Umbenennen über „Geräte verwalten“ | Ein zusätzlicher Knopf je Zeile macht die Startseite voll |
| 21 | Verbindungsfehler stehen auf der Startseite am Knopf, nicht mehr als schwebende Meldung | Plan: klarer Fehlerzustand mit konkretem Tipp |

## Neue Funktionen

| Nr. | Entscheidung | Grund |
|---|---|---|
| 22 | Ton zum Finden: eigener Ton über die normale Bluetooth-Wiedergabe, nur auf einem Kanal | Einen Hersteller-Befehl dafür habe ich in der Hersteller-App nicht gefunden |
| 23 | Zuletzt gesehen: Schalter, standardmäßig aus, nur auf dem Handy gespeichert, Knopf öffnet die Karten-App – **Nutzer** | Datenschutz; ohne Schalter merkt sich die App nur die Uhrzeit |
| 24 | Heiß-Kalt-Suche nicht gebaut | Die Steuerverbindung läuft über RFCOMM; BLE-Signale kommen vermutlich nur bei offenem Case |
| 25 | Nicht gebaut: eigene Absturzberichte, Datenbank, eingebaute Karte, neues Widget-Framework | Vorhandenes reicht, jede Bibliothek macht die App größer |
| 26 | Nicht gebaut: Profile pro Gerät, Automationen nach WLAN, Ort oder Uhrzeit | Im Plan erst für später; Regeln bei Verbindung und Akkustand gibt es schon |
| 27 | Der Ton spielt nur, wenn kein Earbud im Ohr und der gesuchte nicht im Case ist; bei ausgeschalteter Trageerkennung gar nicht | Schutz fürs Gehör |
| 28 | Medienlautstärke 60 %, langsam lauter, Ende nach 20 s, danach alte Lautstärke | Hörbar, ohne dass etwas laut stehen bleibt. Wird die App mitten im Ton beendet, bleibt die Lautstärke bei 60 % |
| 29 | Uhrzeit des letzten Trennens wird immer gespeichert, der Ort nur mit Schalter | Die Uhrzeit verrät keinen Ort |
| 30 | Ort wird nicht auf ein neues Handy übertragen und steht nicht in Exporten oder Protokollen | Bleibt wirklich nur auf diesem Handy |
| 31 | Mit Schalter kann ein Wiederverbinden bis zu 7 s später kommen | Android stellt die nächste Bluetooth-Meldung zurück, bis der Ort gefunden ist |
| 32 | Gebaut (2026-12-07, Nutzerwunsch): nicht übernommener oder unbeantworteter Befehl wird einmal neu gesendet, erst danach „nicht übernommen“ | Reihenfolge: zurücklesen, nach 1 s nochmal lesen, einmal neu senden, lesen |
| 33 | Libratone-Hinweis gebaut (2026-12-07): bei gescheiterter Verbindung Knopf „Libratone-App beenden“ (App-Info, `<queries>` im Manifest); mehrseitige Einführung weiter verschoben | Die Berechtigungsseite erklärt den Start |

## Übernahme und Design-Kritik (2026-12-04)

| Nr. | Entscheidung | Grund |
|---|---|---|
| 41 | Redesign ist die neue `main`-Version – **Nutzer**. App-ID und Symbol wieder wie vorher (ersetzt 1–3) | Alte App bleibt als Tag `v0.2.0` |
| 42 | Keine Klangkurve mehr auf der Startseite | Equalizer wird selten genutzt; die Kurve gibt es auf der Equalizer-Seite |
| 43 | Tippen auf ANC lässt die gespeicherte Stärke, Regeln und Import setzen sie nach dem Moduswechsel noch einmal | Die Earbuds ignorieren die Stärke beim Moduswechsel |

## Offene Fragen an dich

1. Was macht der Sport-Modus hörbar anders als ANC? Dann schreibe ich einen richtigen Erklärtext.
2. Hörst du bei „Auto“ einen Unterschied? Wenn nicht, kann der Knopf weg.
