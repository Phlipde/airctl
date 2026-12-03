# 01 – Startseite

Betrifft: `MainActivity.kt` (Scaffold, 4 Tabs), `ui/Tabs.kt` (Übersicht), `ui/StatusHeader.kt`, `ui/BatteryCards.kt`, `ui/AncSheet.kt`, `ui/PermissionScreen.kt`, `transport/Link.kt`.

## Navigation
- [ ] Bottom-Navigation entfernen, eine scrollbare Startseite (`MainActivity.kt`)
- [ ] Zahnrad im Kopf öffnet Einstellungen (`ui/MoreTab.kt` wird Einstellungen, siehe `02`)
- [ ] „Trennen“ ins Überlaufmenü/Einstellungen (`ui/StatusHeader.kt`)
- [ ] Tab „Audio“ und „Akku“ auflösen: Klang -> `03`, Akku-Verlauf -> `02`

## Verbunden
- [ ] Kopf: Gerätename (nur lokaler Alias, siehe `03`), Statuszeile „Verbunden · n Geräte“, Zahnrad 48 dp mit `contentDescription` (`ui/StatusHeader.kt`)
- [ ] Hero: Produktbild zeigt nur echten Zustand (Case offen/zu, im Ohr/draußen), kein Springen (`ui/BatteryCards.kt` `HeroImage`)
- [ ] Akku-Raster L / Case / R: Wert 30 sp + „%“, Balken 6 dp, Statuszeile mit Icon (`BatteryRow`)
- [ ] Neue Statustexte: Case „vor 5 Min.“, 100 % „Voll“, Laden „Lädt im Case“, „Im Ohr“, „Außerhalb des Case“ (`ui/Labels.kt`, `strings_battery.xml`, EN + DE; Zeitstempel aus `protocol/CaseReading.kt`)
- [ ] Geräuschsteuerung als Connected Button Group: Transparenz · ANC · Auto · Sport, je Icon + Label, >= 64 dp, feste Breite, aktiver Knopf morpht zur Pille (`ui/Tabs.kt`, `ui/Theme.kt`)
- [ ] ANC-Stärke inline: Slider klappt unter der Gruppe auf, Anzeige „Stärke 70 %“, kein Bottom-Sheet (`ui/AncSheet.kt` -> in die Karte)
- [ ] Slider nur zeigen, wo er wirkt (nur im Modus ANC, wie in der Hersteller-App)
- [ ] Ein Erklärsatz je Modus; Sport: Hersteller beschreibt ihn für AIR+ 3 nicht
- [ ] Klang-Karte und Geräte-Karte einbinden (`03`)

## Getrennt
- [ ] Statuszeile grau „Nicht verbunden“, Hero ~55 % Deckkraft
- [ ] Großer Verbinden-Knopf 64 dp + Hinweis „Öffne das Case in der Nähe deines Handys.“
- [ ] Karte „Zuletzt gesehen“: Uhrzeit immer, Ort nur mit Schalter (`04`)
- [ ] Karte „Letzter bekannter Akkustand“ klein, grau (Daten: `files/battery.csv`, `AirApp.kt`)
- [ ] Steuer-Karten ausblenden statt ausgrauen

## Zustände
- [ ] Verbinde…: Knopf morpht zu `LoadingIndicator` + „Verbinde…“ (`transport/Link.kt` Connecting)
- [ ] Fehler: klarer Zustand, „Erneut versuchen“, konkreter Tipp (Case öffnen, Bluetooth an?) (`ErrorOverlay` in `MainActivity.kt`, `err_`-Texte)
- [ ] Timeout -> Fehlerzustand (Prüfung existiert: 8-s-Check in `Link.kt`; Zeit anpassen)
- [ ] Bluetooth aus: Hinweiskarte + Einschalten-Knopf
- [ ] Berechtigung fehlt: Hinweiskarte + Erklärung (`ui/PermissionScreen.kt` existiert, in Karte umbauen)
