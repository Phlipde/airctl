# 12. Bild- und Designreferenzen

Die folgenden Links sind Bildersuchen zur visuellen Inspiration. Sie zeigen keine bereits implementierten AIR+ 3 Screens und sind keine verbindlichen Designvorlagen.

## Dashboard und Akku
- [Android Material 3 Dark Dashboard](https://www.google.com/search?tbm=isch&q=Android+Material+3+dark+dashboard+UI)
- [Earbuds battery dashboard UI](https://www.google.com/search?tbm=isch&q=earbuds+battery+dashboard+mobile+app+UI)
- [Battery status cards Material 3](https://www.google.com/search?tbm=isch&q=Material+3+battery+status+cards+Android)

## Navigation und Einstellungen
- [Material 3 bottom navigation](https://www.google.com/search?tbm=isch&q=Material+3+bottom+navigation+dark+Android)
- [Android settings list Material 3](https://www.google.com/search?tbm=isch&q=Android+Material+3+settings+list+dark)
- [Material 3 device management UI](https://www.google.com/search?tbm=isch&q=Material+3+connected+devices+settings+UI)

## Audio und Touch
- [Headphone ANC control UI](https://www.google.com/search?tbm=isch&q=headphones+ANC+control+mobile+app+UI)
- [Equalizer preset selector mobile UI](https://www.google.com/search?tbm=isch&q=equalizer+preset+selector+mobile+app+UI)
- [Touch gesture configuration UI](https://www.google.com/search?tbm=isch&q=earbuds+touch+control+settings+app+UI)

## Dialoge und Diagnose
- [Material 3 modal bottom sheet](https://www.google.com/search?tbm=isch&q=Material+3+modal+bottom+sheet+dark)
- [Material 3 error state mobile UI](https://www.google.com/search?tbm=isch&q=Material+3+error+state+mobile+UI)
- [Android debug log viewer UI](https://www.google.com/search?tbm=isch&q=Android+log+viewer+mobile+app+UI)

## Widgets und Quick Settings
- [Android battery widget](https://www.google.com/search?tbm=isch&q=Android+Material+You+battery+widget+dark)
- [Android Quick Settings tiles](https://www.google.com/search?tbm=isch&q=Android+quick+settings+tile+custom+app+design)

---

# 13. Verbindliche Produktentscheidungen

| Bereich | Entscheidung |
|---|---|
| Hauptnavigation | Vier Tabs: Übersicht, Audio, Akku, Mehr |
| Dashboard | Startseite in der Reihenfolge Verbindung → dynamischer Ohrhörer-/Case-Status → ANC → Multipoint-Schnellzugriff |
| Multipoint-Schnellzugriff | Ausziehbares Bottom Sheet auf der Übersicht; vollständige Verwaltung auf eigener Seite |
| Audio | Eigener Bereich für Modi, Presets und Touch |
| Akku | Eigener Bereich für Status, Verlauf und Laden |
| Diagnose | Unter Mehr → Geräteinfo & Diagnose |
| 0-%-Modus | Als „0 % Geräuschreduzierung“, nicht als „Aus“ |
| Verbindung | Explizite Zustandsmaschine; kein Button-Flackern |
| Fehler | Persistente und verständliche Fehlerzustände |
| Akkuwerte | Live/Cache/Veraltet/Nicht verfügbar sichtbar unterscheiden |
| Case-Akku | Zeitstempel bzw. „Zuletzt bekannter Wert“ |
| Multipoint | Bestehende Verwaltung erhalten; Priorisierung nicht versprechen |
| Touch | Alle bestehenden Zuweisungen erhalten; nur unterstützte Optionen anbieten |
| 80-%-Ladelimit | Bestehende Funktion erhalten und Semantik verifizieren |
| Design | Material 3, Dark Theme als Ausgangspunkt, kompakte Cards |
| Widgets | Nach dem UX-Fundament |
| Automatisierung | Spätere Ausbaustufe |
| Nicht verifizierte Hardwarefunktionen | Erst nach Protokollprüfung implementieren |

## Empfohlene Implementierungsreihenfolge

1. Quellcode- und Hardware-Bestandsaufnahme.
2. Regressionstests für jede dokumentierte Bestandsfunktion.
3. Gemeinsames Daten- und Zustandsmodell.
4. Vier-Tab-Navigation und Root-Screens.
5. Audio-/Akku-Detailseiten.
6. Geräteverwaltung, Hintergrundbetrieb und Diagnose.
7. Fehlerbehandlung, Freshness und Persistenz vervollständigen.
8. Komfortfunktionen und datenabhängige Erweiterungen.
9. Android-Integrationen und Automatisierung nur nach Machbarkeitsnachweis.

**Abschließende Leitentscheidung:** Das Redesign soll die vorhandene Hardware-Tiefe der Libratone AIR+ 3 App in eine deutlich klarere, zuverlässigere und erweiterbare Nutzererfahrung überführen. Die bestehende Funktionalität ist der Maßstab für die Regression; neue Hardware-Fähigkeiten bleiben bis zum erfolgreichen Realgerätetest ausdrücklich ungeprüft.
