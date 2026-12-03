# 03 – Klang und Geräte

Betrifft: `ui/EqCard.kt`, `ui/PresetRow.kt`, `ui/SoundDial.kt`, `ui/AudioCards.kt`, `ui/MultipointPanel.kt`, `ui/DeviceCards.kt`, `ui/DeviceSheet.kt`, `EarbudsDevices.kt`, `protocol/DeviceMeta.kt`.

## Klang-Karte (Startseite)
- [ ] Titel „Klang“ + Textknopf „Equalizer ›“ (`ui/EqCard.kt`)
- [ ] Mini-Kurve Bass · Mitten · Höhen, animiert mit Preset (Kurve existiert in `EqCard.kt`)
- [ ] Preset-Raster 4er, 44 dp: Natürlich · Bass · Vocals · Eigene (`ui/PresetRow.kt`)
- [ ] Beschreibung + Werte unter den Knöpfen („Bass −1 / Höhen +2“); Werte aus Preset-Tabelle, Quelle in `PROTOCOL.md` EQ prüfen
- [ ] Ein Name pro Preset überall (`ui/Labels.kt`)

## Equalizer-Detailseite
- [ ] „Eigene“ = zwei Regler Bass/Höhen mit Wertanzeige (`ui/SoundDial.kt` Bogenregler bleiben, Hinweis „experimentell“ bleibt; Entscheidung 2026-12-02)
- [ ] Kurve mit beschrifteter Achse statt Dekolinie
- [ ] Zurücklesen zeigt, ob übernommen

## Geräte-Karte (Multipoint, einziger Ort)
- [ ] Untertitel „2 aktiv · 4 gekoppelt“ (`ui/MultipointPanel.kt`, `strings_*`)
- [ ] Aktives Gerät `primaryContainer`: „Dieses Gerät · spielt ab“
- [ ] Gekoppelt, nicht verbunden: Knopf „Verbinden“ (tonal) (`0x0345`, existiert)
- [ ] Farbpunkt = LED-Farbe am Case (`0x0351`), mit Erklärtext „LED-Farbe am Case“
- [ ] Link „Alle Geräte verwalten“ -> Geräteseite: Umbenennen (nur lokaler Alias), Gerätetyp, Entkoppeln (`0x0343` mit Rückfrage, nicht fürs aktive Gerät; `ui/DeviceSheet.kt`)
- [ ] Rohe Namen (z. B. `Z00437YV_VC7D76WT7P_iPad`) beim ersten Auftauchen zum Umbenennen anbieten (Alias in `protocol/DeviceMeta.kt`)
- [ ] Altes „Devices“-Block im Audio-Tab entfernen (`ui/AudioCards.kt`)

## Erst nach S25-Test
- „Wechseln“ bei bereits verbundenem Gerät: gestrichen bis `0x0345`-Verhalten dort getestet ist
