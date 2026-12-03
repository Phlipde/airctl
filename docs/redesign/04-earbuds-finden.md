# 04 – Earbuds finden

Betrifft: neue Dateien `FindLast.kt` (Ort + Zeit), `FindTone.kt` (Ton), `ui/FindCard.kt`; `LinkReceiver.kt`, `AirApp.kt`, `protocol/AppConfig.kt`, Manifest.

Gestrichen: Karte/Verlauf eingebettet, Heiß-Kalt, Ort je Earbud-Seite, CompanionDeviceManager, FusedLocation, MapLibre/osmdroid.

## Zuletzt gesehen (Schalter, Standard aus)
- [ ] Schalter in Einstellungen › Tragen & Pflege › Earbuds finden, Standard aus, mit Datenschutz-Hinweis: Ort + Zeit nur auf dem Handy
- [ ] Beim Trennen (`LinkReceiver.kt` ACL-getrennt) einmal Standort per Android-`LocationManager` holen, Zeit + Lat/Lng + Genauigkeit speichern (Datei in `files/`, wie `battery.csv`, kein Room)
- [ ] Berechtigung nur bei Einschalten anfordern, mit Erklärung; Hintergrund-Standort nur wenn nötig (S25-Test)
- [ ] Karte „Zuletzt gesehen“ auf Startseite (getrennt): Zeit, Ort, Knopf „Auf Karte öffnen“ (`geo:`-Intent, öffnet Karten-App)
- [ ] Export/Import und Diagnosebericht: Ortsdaten nicht mitnehmen (`protocol/AppConfig.kt`, `Diagnostics.kt`)

## Ton abspielen (eigener Ton)
- [ ] `AudioTrack` 48 kHz Stereo, 2,8 kHz, 150 ms an / 150 ms aus, `USAGE_MEDIA`, nur linker oder rechter Kanal (Seite wählbar)
- [ ] Vorher Lautstärke merken, hochsetzen, danach zurücksetzen
- [ ] Sperre, wenn Earbud „Im Ohr“ meldet + Warndialog (Gehör)
- [ ] Sperre, wenn die Audio-Route nicht die Earbuds ist (`AudioManager` Geräteliste)
- [ ] Audio-Fokus anfordern; Hinweis, dass das Handy aktive Multipoint-Quelle sein muss
- [ ] UI: Illustration L/R mit je Play-Knopf (wird Stop) in Tragen & Pflege
- [ ] Erst nach S25-Test freigeben (Wirkung auf einem Kanal, Lautstärke-Wiederherstellung)
