## 4.6 Globale Dialoge und Overlays

### DLG-01: Verbindung fehlgeschlagen

```text
┌────────────────────────────────────┐
│ Verbindung fehlgeschlagen          │
├────────────────────────────────────┤
│ Die Verbindung zu den Ohrhörern    │
│ konnte nicht hergestellt werden.  │
│                                    │
│ Möglicherweise verwendet die      │
│ offizielle Libratone-App noch     │
│ die Bluetooth-Verbindung.          │
│                                    │
│ 1. Offizielle App vollständig     │
│    schließen.                     │
│ 2. Ohrhörer aus dem Case nehmen.  │
│ 3. Erneut verbinden.              │
│                                    │
│ Technische Details anzeigen  ⌄    │
│                                    │
│ [Schließen]       [Erneut versuchen]│
└────────────────────────────────────┘
```

Der Dialog bleibt sichtbar, bis der Nutzer ihn schließt oder der Fehler nachweislich behoben ist. Er darf nicht nach einer Sekunde verschwinden.

### DLG-02: Hardware-Aktion fehlgeschlagen

- Benenne die fehlgeschlagene Aktion.
- Zeige den zuletzt bestätigten Zustand.
- Biete Wiederholen nur an, wenn sicher und sinnvoll.
- Setze die UI nicht auf einen unbestätigten Zielzustand.

### DLG-03: Destruktive Aktion bestätigen

Für Entfernen, Zurücksetzen oder Daten löschen:
- Was wird gelöscht/entfernt?
- Was bleibt erhalten?
- Ist die Aktion rückgängig zu machen?
- Primäre Aktion nicht destruktiv gestalten.

---

# 5. Material-3-Designsystem

## 5.1 Visuelle Richtung

- Material 3 als verbindliche Designgrundlage.
- Dunkles Farbschema als primärer Startzustand, da es an die bestehende Designsprache anknüpft.
- Bestehende blaue Akzentfarbe als Ausgangspunkt; finalen Farbwert aus dem vorhandenen Theme übernehmen.
- Ruhige Oberflächen und klare Informationshierarchie.
- Keine unnötig großen Karten oder dekorativen Elemente.
- Produktbilder ohne unpassende helle Rechtecke; Assets transparent oder auf bewusst gestalteter Oberfläche.
- Keine Farbe als einziges Statussignal.

## 5.2 Farbrollen

| Bedeutung | Material-3-Rolle / Regel |
|---|---|
| Primäre Aktion / aktive Auswahl | `primary` / `onPrimary` |
| Hintergrund | `background` bzw. aktuelle Material-3-Surface-Rollen |
| Karten / erhöhte Bereiche | `surfaceContainer*` |
| Erfolgreich / verbunden | semantische Success-Farbe plus Icon/Text |
| Warnung / möglicherweise veraltet | semantische Warning-Farbe plus Text |
| Fehler | `error` / `onError` |
| Inaktiv / unbekannt | `onSurfaceVariant` oder neutrale Rolle |
| Sekundäre Information | `onSurfaceVariant` |

Konkrete Hex-Werte werden erst nach Prüfung des bestehenden Themes festgelegt. Die Semantik ist wichtiger als ein willkürlicher Farbwert.

## 5.3 Typografie

- Seitentitel: Material-3-Headline-/Title-Stile.
- Abschnittstitel: `titleMedium` oder `titleSmall`.
- Primäre Akkuwerte: gut lesbare numerische Darstellung, z. B. `headlineMedium`.
- Labels: `labelLarge`/`labelMedium`.
- Erklärtexte: `bodyMedium`/`bodySmall`.
- Technische Logs: Monospace und auswählbarer Text.
- System-Schriftgrößen und Display-Scaling müssen berücksichtigt werden.

## 5.4 Abstände, Formen und Größen

- Einheitliches 4-dp-Raster als Basis.
- Standard-Innenabstand von Karten konsistent halten.
- Kartenradien aus Material-3-Shape-System ableiten.
- Touch-Ziele mindestens in der Android-/Material-Empfehlung von ca. 48 dp halten.
- Keine zu dichten Statuszeilen.
- Listenzeilen mit ausreichend vertikaler Touch-Fläche.
- Inhalte müssen bei schmalen Displays und großer Schrift umbrechen können, ohne Aktionen zu verdecken.

## 5.5 Komponentenbibliothek

Wiederverwendbare Compose-Komponenten:

| Komponente | Aufgabe |
|---|---|
| `DeviceHeader` | AIR+ 3 Name, Verbindungsstatus, Overflow |
| `ConnectionStatus` | Einheitliche Zustandsdarstellung |
| `ConnectionActionButton` | Verbinden/Trennen mit Loading-/Disabled-Status |
| `BatteryOverviewCard` | Drei Komponenten kompakt |
| `BatteryComponentIndicator` | Einzelner Akkuwert inkl. Freshness |
| `LastUpdatedLabel` | Zeitpunkt und Aktualitätsstatus |
| `ModeSelector` | Vier Klangmodi |
| `IntensityControl` | Stabiler ANC-Intensitätsbereich |
| `SoundPresetSelector` | Vorhandene Presets |
| `GestureAssignmentRow` | Gestenzuordnung |
| `MultipointDeviceRow` | Gerät, Alias, Status, Aktion |
| `MultipointQuickAccessCard` | Kompakter Multipoint-Einstieg auf dem Dashboard |
| `MultipointBottomSheet` | Ausziehbare Schnellübersicht aktiver und gekoppelter Geräte |
| `EarbudStatusCard` | Dynamischer Status und Akku je Ohrhörer |
| `CaseStatusCard` | Case-Akku mit Erreichbarkeit und Datenaktualität |
| `SettingRow` | Einstellung mit Wert/Navigation |
| `ExpandableCard` | Kompakt-/Detailansicht |
| `EmptyState` | Keine Daten / noch nicht genügend Daten |
| `ErrorStateCard` | Persistenter Fehler |
| `DiagnosticInfoCard` | Technische Informationen |
| `FreshnessChip` | Live/Cached/Stale etc. |

## 5.6 Interaktionsregeln

- Standardmäßig Material-3-Controls verwenden.
- Switches nur für sofortige boolesche Einstellungen.
- Radio-/Segment-Auswahl für gegenseitig ausschließende Modi.
- Slider mit sichtbarem Wert und verständlicher Beschriftung.
- Bottom Sheets für kurze Auswahlvorgänge und progressive Schnellzugriffe; das Multipoint-Sheet muss ausziehbar sein.
- Komplexe oder lange Verwaltungsabläufe bleiben auf einer vollständigen Seite.
- Dialoge für kritische Bestätigungen und Fehler.
- Snackbar nur für kurze, nicht kritische Rückmeldungen.
- Keine Aktion als abgeschlossen darstellen, bevor das Repository den Erfolg meldet.
- Während eines Schreibvorgangs Mehrfach-Taps verhindern oder sauber serialisieren.
- Animationen kurz, zurückhaltend und optional reduzierbar.
- Bei System-„Animationen entfernen“ keine notwendige Information nur über Animation vermitteln.

## 5.7 Barrierefreiheit

- Content Descriptions für Icons und nicht-textuelle Statusanzeigen.
- TalkBack-Reihenfolge sinnvoll und stabil.
- Status immer mit Text/Label und nicht nur Farbe vermitteln.
- Große Schrift und Display Scaling testen.
- Kontrast für Text, Slider, Chips und Disabled-States prüfen.
- Touch-Ziele ausreichend groß.
- Keine Information ausschließlich durch eine Grafik oder einen Farbverlauf vermitteln.

---

