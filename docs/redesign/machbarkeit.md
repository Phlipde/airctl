# Machbarkeit

Urteile: übernehmen / gibt es schon / angepasst / gestrichen / erst nach S25-Test. Belege: `docs/PROTOCOL.md`, `CLAUDE.md`, `docs/prd/12-entscheidungen.md`, Code unter `app/src/main/java/app/airctl`.

## 1 Informationsarchitektur
| Punkt | Urteil | Grund |
|---|---|---|
| Keine Bottom-Navigation | übernehmen | nur UI (`MainActivity.kt`) |
| Startseite: Kopf, Hero, Geräusch, Klang, Geräte | übernehmen | Bausteine in `ui/Tabs.kt`, `EqCard.kt`, `MultipointPanel.kt` |
| Touch Controls | gibt es schon | `ui/TouchCard.kt`, wandert in Einstellungen |
| Trageerkennung | gibt es schon | `0x0188`/`0x0108` bestätigt |
| Find my earbuds | angepasst | eigener Ton + Zuletzt gesehen, siehe 5 |
| Fit-Test | gestrichen | `0x019A` -> Fehler `01` (PROTOCOL.md) |
| Automationen | gibt es schon | `ui/RulesCard.kt`, `protocol/AutoRule.kt` |
| Akku & Analyse unter Einstellungen | übernehmen | Karten vorhanden |
| App: Hintergrund, Benachrichtigung, Widget/Kachel | gibt es schon | `EarbudsService.kt`, `LowBattery.kt`, `BatteryWidget.kt`, `AncTileService.kt` |
| Backup, Über, Diagnose im Entwicklermodus | gibt es schon | `AppConfig.kt`, `Prefs.DEV_MODE` (CLAUDE.md) |
| Tabs Battery/Audio/Devices/More entfernen | übernehmen | Inhalte wandern |
| Disconnect-Knopf ins Menü | übernehmen | nur UI |

## 2 Startseite verbunden
| Punkt | Urteil | Grund |
|---|---|---|
| Gerätename umbenennbar | angepasst | nur lokaler Alias; Umbenennen am Gerät bleibt ausgeschlossen (12-entscheidungen) |
| Statuszeile „Verbunden · 2 Geräte“ | übernehmen | Geräteliste `0x0344` bekannt |
| Zahnrad 48 dp | übernehmen | UI |
| Bild nur echter Zustand | übernehmen | `HeroImage`, Trage-/Deckeldaten vorhanden |
| Akku-Raster, Typogröße | übernehmen | `BatteryRow` |
| Status „vor 5 Min.“ | übernehmen | `CaseReading` hat Zeitstempel |
| „Voll“, „Lädt im Case“, „Im Ohr“, „Außerhalb“ | übernehmen | Flags bekannt (CLAUDE.md Akku-Gotchas) |
| Gruppe Transparenz/ANC/Auto/Sport | übernehmen | Modi `01`/`03`/`06`/`07` bestätigt; Auto ohne Hörprobe |
| Feste Breiten | übernehmen | UI |
| Stärke inline statt Sheet | übernehmen | `ui/AncSheet.kt` umbauen |
| Slider sendet nur beim Loslassen | gibt es schon | `ui/AncSheet.kt` |
| Slider nur wo wirksam (Auto/Sport) | übernehmen | nur Modus ANC: Hersteller-App blendet den Regler in anderen Modi aus (aus Code) |
| Erklärsatz je Modus | übernehmen | Sport-Text: für AIR+ 3 nicht beschrieben, vorsichtiger Text |
| Klang-Karte, Mini-Kurve, Preset-Raster | übernehmen | `EqCard.kt`, `PresetRow.kt` |
| Ein Name pro Preset | übernehmen | `Labels.kt` |
| EQ-Seite: Eigene = zwei Regler | gibt es schon | `ui/SoundDial.kt`; unzuverlässig bei AIR+ 3, „experimentell“ (Entscheidung 2026-12-02) |
| Beschriftete Kurvenachse | übernehmen | UI |
| „2 aktiv · 4 gekoppelt“ | übernehmen | `0x0344`/`0x0346` |
| Aktives Gerät hervorgehoben | übernehmen | Zustand `07` bekannt |
| „Wechseln“ bei verbundenem Gerät | gestrichen | `0x0345` dort ungetestet |
| „Verbinden“ bei gekoppeltem Gerät | gibt es schon | `0x0345` bestätigt 2026-11-30 |
| Farbpunkt mit Erklärung | übernehmen | Punkte = LED-Farbe am Case je Gerät (`0x0351`) |
| „Alle Geräte verwalten“, Gerätetyp | übernehmen | `ui/DeviceSheet.kt`; Typ lokal (`DeviceMeta`) |
| Entkoppeln | gibt es schon | `0x0343` freigegeben, mit Rückfrage |
| Rohe Namen zum Umbenennen anbieten | angepasst | lokaler Alias |
| Frage, welches Gerät bei 3. Gerät getrennt wird | gestrichen | `0x0345` nimmt nur Ziel-MAC; `0x0343` würde entkoppeln |

## 3 Startseite getrennt
| Punkt | Urteil | Grund |
|---|---|---|
| Statuszeile grau, Hero gedimmt | übernehmen | UI |
| Großer Verbinden-Knopf + Hinweis | übernehmen | `Link.kt` |
| Karte „Zuletzt gesehen“ mit Mini-Karte | angepasst | Knopf öffnet Karten-App, keine eingebettete Karte; „Verlauf“ gestrichen |
| Karte „Letzter Akkustand“ | übernehmen | `battery.csv`, `UiState.shown` |
| Steuer-Karten ausblenden | übernehmen | UI |
| Verbinde… mit `LoadingIndicator` | gibt es schon | Indikator bereits genutzt (Spec); Knopf-Morph übernehmen |
| Fehlerzustand + Tipp | übernehmen | `ErrorOverlay`, `Link.kt` Failed |
| Timeout ~15 s | angepasst | Prüfung heute 8 s (`Link.kt`) |
| Bluetooth aus / Berechtigung fehlt | gibt es schon | `ui/PermissionScreen.kt`; Karte statt Seite |

## 4 Einstellungen
| Punkt | Urteil | Grund |
|---|---|---|
| Touch: Pager, Liste | übernehmen | `TouchCard.kt` |
| „Fest belegt“ zeigen | gestrichen | keine festen Gesten in den Hersteller-Texten gefunden, nur Doppel- und Dreifachtippen |
| Sheet gruppiert | übernehmen | Aktions-IDs in PROTOCOL.md |
| Sofort übernehmen + „Rückgängig“ | übernehmen | Gegen PRD (Snackbar verworfen) neu entschieden |
| „Aus“ überall | angepasst | nur Dreifachtippen erlaubt (Maske `0x001B20FC`/`FE`) |
| `⇄` ersetzen | übernehmen | UI |
| Akkuverlauf, Alterung | gibt es schon | `BatteryStatsCard.kt`, `AgingCard.kt` |
| Lücken: CompanionDeviceManager | gestrichen | `LinkReceiver` (ACL) leistet das; sonst Kennzeichnung „nur bei Verbindung“ |
| Größere Legende, Achsen | übernehmen | `BatteryChart.kt` |
| Diagnose nur Entwicklermodus | gibt es schon | `Prefs.DEV_MODE` |
| Log-Texte Englisch | gestrichen | Entwickler-Log bleibt Deutsch |

## 5 Find my earbuds
| Punkt | Urteil | Grund |
|---|---|---|
| Zuletzt gesehen | angepasst | Schalter, Standard aus, Daten nur lokal (Nutzerentscheidung) |
| CompanionDeviceManager Presence | gestrichen | `LinkReceiver` |
| FusedLocationProviderClient | gestrichen | Android-`LocationManager` reicht |
| Room | gestrichen | Datei wie `battery.csv` |
| Ort je Earbud-Seite | gestrichen | ACL-Trennung betrifft beide |
| MapLibre / osmdroid, Verlauf | gestrichen | Knopf öffnet Karten-App |
| Hintergrund-Standort | erst nach S25-Test | nötig? Systemdialog-Verhalten prüfen |
| Ton pro Seite (AudioTrack) | angepasst | eigener Ton über A2DP, ein Kanal, Sperren (nicht im Ohr, Route = Earbuds, Lautstärke zurück); erst nach S25-Test |
| Audio-Fokus / Multipoint-Quelle | angepasst | Hinweis, kein Eingriff |
| Heiß-Kalt-Suche | gestrichen | Steuerverbindung RFCOMM; BLE-Werbung nur bei offenem Case, am S25 unbestätigt (PROTOCOL.md) |
| nRF-Connect-Prüfung | gestrichen | beantwortet: RFCOMM |
| UI L/R mit Play-Knopf | übernehmen | Teil des Ton-Features |

## 6 Material 3 Expressive
| Punkt | Urteil | Grund |
|---|---|---|
| Expressive-Theme, MotionScheme | gibt es schon | `ui/Theme.kt` (CLAUDE.md) |
| Dynamic Color | gibt es schon | `AirTheme` |
| Standard Blau-Schema | angepasst | Dynamic Color bzw. Earbud-Farbe bleibt Standard |
| Emphasized-Typo | übernehmen | UI |
| ButtonGroup/ToggleButton | übernehmen | `@OptIn` nötig |
| `LoadingIndicator` | gibt es schon | Spec bestätigt |
| Expressive-Slider | übernehmen | API prüfen |
| Shape-Morphing | übernehmen | UI |
| Haptik | übernehmen | `HapticFeedbackType` |
| Predictive Back, Edge-to-Edge | übernehmen | prüfen |
| Touch >= 48 dp, Text >= 12 sp | übernehmen | UI |
| `onSurfaceVariant`, `contentDescription` | übernehmen | UI |

## 7 Technische Fixes
| Punkt | Urteil | Grund |
|---|---|---|
| Slider drosseln | gibt es schon | sendet nur beim Loslassen |
| Optimistische UI | angepasst | Auswahl sofort „wartet“, Zurücklesen bestätigt, sonst zurück mit Hinweis (Earbuds quittieren ignorierte Werte) |
| Queue mit Timeout + Retry | übernehmen | `Earbuds.kt` |
| Zurücklesen nicht blockierend | übernehmen | `Setters.readBack` |
| `EarbudsRepository`-Interface | gestrichen | nicht nötig; `ControlTransport` trennt schon |
| Fake-Gerät | gibt es schon | `transport/ReplayTransport.kt` |
| `StateFlow<EarbudsState>` | gibt es schon | `UiState.kt` |
| CompanionDeviceManager statt Service | gestrichen | `LinkReceiver` + `EarbudsService` |
| versionCode automatisch | gibt es schon | Workflow-Laufnummer |
| GitHub-Releases | gibt es schon | `docs/RELEASE.md` |
| ACRA | gestrichen | nicht nötig |
| Hinweis offizielle App | übernehmen | Paketname klären |
| DE/EN vollständig | gibt es schon | `strings_*.xml`, `check_strings.py` |

## 8 Neue Features
| Punkt | Urteil | Grund |
|---|---|---|
| Schnelleinstellungs-Kachel | gibt es schon | `AncTileService.kt` |
| Widget (Glance) | gibt es schon | `BatteryWidget.kt` (RemoteViews); Glance nicht nötig |
| Niedrig-Akku-Hinweis pro Earbud | gibt es schon | `protocol/LowBattery.kt` |
| Find my earbuds | angepasst | siehe 5 |
| Profile pro Gerät | gestrichen | später |
| Automationen WLAN/Ort/Zeit | gestrichen | später (Regeln mit Auslöser existieren) |
| Onboarding | übernehmen | `PermissionScreen.kt` ausbauen |

## 9 Reihenfolge
Übernommen mit Änderung: Schritt 1 entfällt zum Großteil (Interface, Drosselung vorhanden); Schritt 7 nur Zuletzt gesehen + Ton; Schritt 8 nur Onboarding/Hinweis. Siehe `README.md`.

## 10 Offene Fragen
| Frage | Antwort |
|---|---|
| Sport-Modus | Hersteller beschreibt ihn nur für ein anderes Modell (Modus `06`, Gesten `10`/`14` schalten dorthin) |
| ANC-Stärke in Auto/Sport | nein, nur im Modus ANC (aus Code) |
| Farbpunkte = LED-Farben? | ja: LED-Farbe am Case je Gerät (`0x0351`, PROTOCOL.md) |
| Fest belegte Gesten | keine gefunden |
| BLE oder RFCOMM | RFCOMM (PROTOCOL.md Transport) |
| Firmware-Update-Funktion | nur Versionsnummer; Update bleibt ausgeschlossen |
