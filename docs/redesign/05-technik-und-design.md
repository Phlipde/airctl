# 05 – Technik und Design

Betrifft: `ui/Theme.kt`, `Earbuds.kt`, `EarbudsSettings.kt`, `transport/Link.kt`, `ui/*`, `.github/workflows/ci.yml`, `app/build.gradle.kts`.

## Material 3 Expressive
- [ ] `MaterialExpressiveTheme` + `MotionScheme.expressive()` prüfen (Theme nutzt Expressive schon, `ui/Theme.kt`); `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`
- [ ] Dynamic Color bleibt; Standardschema Blau, MaterialKolor-Schalter bleibt
- [ ] Emphasized-Typo für Gerätename + Akkuwerte
- [ ] `ButtonGroup` mit `ToggleButton`, verbundene Formen (siehe `01`)
- [ ] Expressive-Slider (dicker Track, Stop-Indikator)
- [ ] Shape-Morphing: aktiver Modus, Verbinden-Knopf
- [ ] Haptik `SegmentTick`/`Confirm` beim Moduswechsel
- [ ] Predictive Back, Edge-to-Edge prüfen
- [ ] Bewegung 100–300 ms, nichts pulsiert (Projektregel)

## Kontrast und Größen
- [ ] Touch-Ziele >= 48 dp
- [ ] Kein Text unter 12 sp
- [ ] Sekundärtext `onSurfaceVariant`, >= 4,5:1
- [ ] `contentDescription` für alle Icon-Knöpfe

## Kommunikation mit den Earbuds
- [ ] Slider sendet nur beim Loslassen: existiert (`ui/AncSheet.kt`); beim Inline-Umbau beibehalten
- [ ] Gewählter Wert erscheint sofort als „wartet“, Zurücklesen bestätigt, sonst springt er zurück mit Hinweis (kein abgedunkelter Bildschirm) (`Earbuds.write`, `Setters.readBack`)
- [ ] Befehl: Timeout + 1x Wiederholung, dann Fehler (`Earbuds.kt`)
- [ ] Zurücklesen nicht blockierend

## Release und Betrieb
- [x] App-ID `app.airctl.redesign` beibehalten bis zur Übernahme
- [ ] versionCode aus Workflow-Lauf: existiert (`app/build.gradle.kts`)
- [ ] Releases über GitHub: existiert; kein Tag auf `redesign`
- [ ] Texte vollständig DE/EN: `py -I research/scripts/check_strings.py` vor jedem Commit mit Textänderung
- [ ] Neue Zeichenketten nur in `strings_<thema>.xml`

## Extras
- [ ] Schnelleinstellungs-Kachel, Widget, Niedrig-Akku-Hinweis: existieren (`AncTileService.kt`, `BatteryWidget.kt`, `protocol/LowBattery.kt`); nur Optik an neues Design anpassen
