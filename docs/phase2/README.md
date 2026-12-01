# Phase 2 – Konfiguration und Komfort (Stand 2026-12-01)

Checkliste aus `docs/prd/11-roadmap-tests-fragen.md`. Exit-Kriterium: Einstellungen bleiben nach Neustart konsistent; Import/Export ist versioniert und getestet.

- [x] Touch-Konfigurator (`ui/TouchCard.kt`): je Earbud ein Abschnitt, Zeile öffnet Bottom Sheet nur mit unterstützten Aktionen (`0x033B`), „Übernehmen“; während der Übertragung gesperrt, Anzeige erst nach Zurücklesen
- [x] Alias-Namen lokal (`protocol/DeviceMeta.kt`, Prefs `device_meta`, `DeviceMetaTest`); Bluetooth-Name bleibt sichtbar, wird nie an die Earbuds gesendet
- [x] Geräte-Icons (Telefon, Tablet, Laptop, Desktop, Sonstiges; Material-Icons `ic_dev_*`), nur lokal
- [x] Case-LED-Farbe im Gerätedetail-Sheet (`ui/DeviceSheet.kt`) mit Erklärung (eindeutig je Gerät, Tausch); keine neue Bedeutung erfunden
- [x] Gerät entfernen im Detail-Sheet, mit Rückfrage, nicht für das aktive Gerät
- [ ] Kompakte/erweiterte Kartenoptionen – geprüft, **nicht umgesetzt**: vier Tabs mit je 2–4 Karten brauchen keine Varianten
- [ ] Favoriten/Schnellzugriffe – **nicht umgesetzt**: Kachel, Widget und Kachel-Bottom-Sheet decken den Schnellzugriff ab, kein echter Mehrwert
- [x] Konfiguration exportieren/importieren (`protocol/AppConfig.kt`, Format `airctl-config 1`, `AppConfigTest`): Vorschau vor dem Übernehmen; Earbud-Werte nur, wenn verbunden und von diesen Earbuds angeboten; eigener EQ ausgenommen
- [x] Diagnosebericht mit Vorschau (`protocol/Diagnostics.kt`, `DiagnosticsTest`): App/Android/Telefon, Earbud-Zustand, letzte 60 Log-Zeilen, MACs gekürzt; Teilen nur auf Knopfdruck
- [~] Große Schrift: Emulator mit 150 % geprüft (Mehr-Tab, Geräteliste, Detail-Sheet) – Layout bricht nicht; Screenreader-Texte ergänzt (Gerätezeile: Typ, Case-Farbe als Name, „›“ ausgeblendet; Diagramm: Start- und Endwert je Earbud); TalkBack am Gerät und 200 % noch offen

Emulator geprüft: Touch-Karte + Aktions-Sheet, Geräteliste, Detail-Sheet (Alias „iPad“ + Typ Tablet gespeichert, in der Liste sichtbar). „Übernehmen“ einer Geste im Emulator nicht prüfbar (Aufnahme spiegelt nur die eine gesendete Geste). S25-Test 2026-12-01: Touch „Doppeltippen links“ → Lautstärke + bestätigt und zurück auf Play/Pause; iPad-Farbe Pink → Gelb → Pink; Alias „iPad“ + Typ Tablet gesetzt (bleibt, nur lokal); Diagnose-Vorschau – Rohframes mit Seriennummer/Geräteliste (`61 02`, `61 44` …) waren lesbar → werden jetzt ausgeblendet (`DiagnosticsTest`). Export/Import am Gerät ungetestet (nur Unit-Test). Auffällig: Akku links kurz „draußen · lädt“ (Earbud-Zwischenstand, nicht reproduziert).
