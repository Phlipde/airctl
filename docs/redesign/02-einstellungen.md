# 02 – Einstellungen (Zahnrad)

Betrifft: `ui/MoreTab.kt`, `ui/TouchCard.kt`, `ui/BatteryStatsCard.kt`, `ui/AgingCard.kt`, `ui/BatteryChart.kt`, `ui/RulesCard.kt`, `ui/ConfigCard.kt`, `ui/ConsoleScreen.kt`, `protocol/Diagnostics.kt`.

## Gliederung
- [ ] Mehr-Liste zur Einstellungsseite umbauen: Touch · Tragen & Pflege · Automationen · Akku & Analyse · App · Backup · Über (`ui/MoreTab.kt`, `morePage` in `MainActivity.kt`)
- [ ] Tragen & Pflege: Trageerkennung (`0x0108`, existiert) + Earbuds finden (`04`); Fit-Test gestrichen
- [ ] App: Hintergrundverbindung, Benachrichtigungen (Niedrig-Akku existiert, `protocol/LowBattery.kt`), Widget/Kachel-Hinweis
- [ ] Backup: Export/Import bleibt (`ui/ConfigCard.kt`, `protocol/AppConfig.kt`)
- [ ] Über: Firmware (nur Version), Modell, App-Version; 7x Tippen -> Entwicklermodus (existiert, `Prefs.DEV_MODE`)

## Touch Controls
- [ ] Earbud-Bild oben, links/rechts per Wischen (`HorizontalPager`) (`ui/TouchCard.kt`)
- [ ] Liste je Seite: Doppel-, Dreifachtippen, Wert rechts
- [ ] Abschnitt „Fest belegt“ mit nicht änderbaren Gesten (welche es gibt: wird nachgeschlagen)
- [ ] Auswahl-Sheet gruppiert: Wiedergabe · Lautstärke · Modi · Sonstiges · Aus (Aktions-IDs: `docs/PROTOCOL.md` Tipp-Belegung, erlaubte Aktionen aus `GET 0x033B`)
- [ ] Sofort übernehmen + Snackbar „Rückgängig“ (PRD hatte Snackbar verworfen; hier neu entschieden, Entscheidung für `ENTSCHEIDUNGEN.md` vormerken)
- [ ] „Aus“ nur, wo die Maske es erlaubt: laut `PROTOCOL.md` nur Dreifachtippen (`GET 0x033B`), Doppeltippen nicht; „bei jeder Geste“ der Spezifikation daher angepasst
- [ ] Glyphe `⇄` durch Material-Icon ersetzen (`ui/Labels.kt`)

## Akku & Analyse
- [ ] Verlauf (6 h / 24 h / 7 T / 30 T), Alterung mit „Wie wird das berechnet?“ hierher (`ui/BatteryStatsCard.kt`, `ui/AgingCard.kt`; Rechenweg-Hinweis existiert)
- [ ] Lücken im Verlauf klar kennzeichnen „nur Messungen bei geöffneter App oder aktiver Verbindung“ (kein CompanionDeviceManager; `LinkReceiver` + `EarbudsService` liefern, was möglich ist)
- [ ] Größere Legende, lesbare Achsen (`ui/BatteryChart.kt`)

## Diagnose
- [ ] Nur im Entwicklermodus (existiert)
- [ ] Bericht bleibt (`protocol/Diagnostics.kt`); Log-Texte bleiben Deutsch (frühere Entscheidung)

## Hinweise
- [ ] Hinweis, wenn die offizielle Libratone-App installiert ist (`PackageManager`-Abfrage, Paketname klären; `<queries>` im Manifest)
- [ ] Onboarding: Kopplung + Berechtigungen erklärt (`ui/PermissionScreen.kt` ausbauen)
