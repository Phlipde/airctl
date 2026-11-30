# 7. Technische Machbarkeit und Architektur

## 7.1 Architekturvorschlag

Die UI darf Bluetooth-Kommandos nicht direkt aus Composables ausführen.

```text
app/
├── navigation/
│   ├── AppNavigation
│   ├── BottomNavigation
│   └── Routes
│
├── features/
│   ├── overview/
│   ├── audio/
│   │   ├── mode/
│   │   ├── presets/
│   │   └── touch/
│   ├── battery/
│   │   ├── status/
│   │   ├── history/
│   │   ├── analytics/
│   │   └── charging/
│   ├── devices/
│   │   ├── multipoint/
│   │   └── aliases/
│   ├── settings/
│   │   ├── background/
│   │   ├── notifications/
│   │   └── appearance/
│   └── diagnostics/
│       ├── firmware/
│       ├── connection/
│       └── logs/
│
├── bluetooth/
│   ├── connection/
│   ├── protocol/
│   ├── capability/
│   └── repository/
│
├── services/
│   ├── background/
│   └── notifications/
│
├── data/
│   ├── local/
│   ├── preferences/
│   └── migrations/
│
└── core/
    ├── model/
    ├── ui/
    └── util/
```

## 7.2 Architekturregeln

- Bluetooth-Kommunikation liegt hinter Services/Repositories.
- ViewModels besitzen UI-Zustände und koordinieren Nutzeraktionen.
- Compose-Screens rendern Zustände und leiten Nutzeraktionen weiter.
- Hintergrunddienst und UI verwenden dieselbe Datenquelle.
- Lokale Aliase/Icons werden getrennt von Hardwaredaten gespeichert.
- Akkuhistorie erhält ein versioniertes Persistenzschema.
- Fehler und Zustandswechsel werden strukturiert protokolliert.
- Navigation ist unabhängig von Bluetooth-Implementierungsdetails.
- Schreibbefehle werden serialisiert, sofern das Protokoll keine parallelen Kommandos sicher unterstützt.
- Capability-Prüfung entscheidet, welche Hardwarefunktionen sichtbar/bedienbar sind.

## 7.3 Konzeptionelle Datenmodelle

```kotlin
data class BatterySnapshot(
    val leftPercent: Int?,
    val rightPercent: Int?,
    val casePercent: Int?,
    val leftWearStatus: WearStatus?,
    val rightWearStatus: WearStatus?,
    val leftChargingStatus: ChargingStatus?,
    val rightChargingStatus: ChargingStatus?,
    val caseChargingStatus: ChargingStatus?,
    val timestamp: Instant,
    val leftFreshness: DataFreshness,
    val rightFreshness: DataFreshness,
    val caseFreshness: DataFreshness
)

enum class DataFreshness {
    LIVE, CACHED, STALE, UNAVAILABLE, UNKNOWN
}

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CHECKING,
    CONNECTED,
    CONNECTION_ERROR
}

enum class CommandState {
    IDLE, PENDING, SUCCEEDED, FAILED, TIMED_OUT
}

data class DeviceAlias(
    val deviceId: String,
    val alias: String,
    val deviceType: DeviceType,
    val iconKey: String?
)

data class DeviceCapability(
    val supportsTransparency: Boolean,
    val supportsAnc: Boolean,
    val supportsSportMode: Boolean,
    val supportsAncIntensity: Boolean,
    val supportsTouchConfiguration: Boolean,
    val supportsCaseLedMapping: Boolean,
    val supportsOptimizedCharging: Boolean,
    val supportsFirmwareRead: Boolean
)
```

Die Modelle sind konzeptionell. Vorhandene Klassen, Statuswerte und Protokolltypen sollen zuerst geprüft und möglichst wiederverwendet werden. Die Capability-Felder müssen aus realen Protokolltests stammen; keine Capability standardmäßig auf `true` setzen.

## 7.4 Bluetooth-/Protokollschicht

Vor dem Umbau dokumentieren:
- Verbindungsaufbau und Trennung.
- RFCOMM-Socket-Lifecycle.
- Kommando-/Antwortformat.
- Timeout- und Retry-Verhalten.
- Abhängigkeit von der offiziellen Libratone-App.
- Welche Werte aktiv abgefragt werden können.
- Welche Werte passiv gemeldet werden.
- Ob Case-Werte in verschiedenen Trage-/Ladezuständen erreichbar sind.
- Ob Kommandos bestätigt werden oder nur ein lokaler Schreibversuch erfolgt.

**Regel:** Kein UI-Refactoring darf bestehende Protokollsequenzen verändern, bevor Regressionstests für die jeweilige Funktion vorhanden sind.

## 7.5 Technische Machbarkeit zusätzlicher Ideen

| Idee | Machbarkeit | Entscheidung |
|---|---|---|
| Geräte-Aliase | Lokal in App speicherbar [U] | Phase 2 |
| Geräte-Icons | Lokal [U] | Phase 2 |
| Case-LED-Farbzuordnung | Bestand dokumentiert [B]; Semantik prüfen | Erhalten |
| Multipoint-Status | Bestand dokumentiert [B] | Erhalten |
| Multipoint-Priorisierung | Firmware-/Android-Protokollabhängig [P] | Nicht versprechen |
| Akku-Restlaufzeit | Benötigt valide Entladehistorie [D] | Später |
| Akku-Degradationsanalyse | Langfristige Daten und stabile Vergleichsbedingungen [D] | Später |
| Ladebenachrichtigung | Benötigt zuverlässige Ladeereignisse [P]/[A] | Nur bei bestätigter Telemetrie |
| Home-Screen-Widget | Android-seitig möglich [A]; Hintergrunddatenversorgung prüfen | Phase 3 |
| Quick-Settings-Kachel | Android-seitig möglich [A]; Hardwaresteuerung/Permissions prüfen | Phase 3 |
| Tasker-Intents | Lokale Schnittstelle möglich [U]/[A] | Phase 4 |
| Home Assistant | Zusätzliche Integration und Sicherheitskonzept [U]/[A] | Phase 4 |
| Earbuds-Suchton | Firmware-Kommando erforderlich [P] | Nicht vor Protokollnachweis |
| GPS-Standort | Datenschutz- und Zuverlässigkeitsnachteile | Nicht priorisieren |
| Globaler EQ für andere Apps | Nicht ohne Weiteres über normale Android-App möglich; Firmware-/Audioeffekt prüfen [P]/[A] | Keine Zusage |
| Eigene Presets | Lokale Speicherung möglich; tatsächliche Klangparameter müssen steuerbar sein [U]/[P] | Schrittweise prüfen |

## 7.6 Equalizer – besondere Einschränkung

Ein appübergreifender Equalizer ist nicht automatisch möglich, nur weil die Companion-App die Ohrhörer steuert. Vor einer Umsetzung müssen geprüft werden:
1. Gibt es ein unterstütztes Firmware-Kommando für EQ-Parameter?
2. Gibt es einen geeigneten Android-Audioeffekt für den konkreten Wiedergabepfad?
3. Ist eine app-interne Audiowiedergabe als klar begrenzte Alternative sinnvoll?

Bis zum Nachweis darf die App keinen globalen 5-Band-EQ versprechen.

---

# 8. Nicht-funktionale Anforderungen

## 8.1 Zuverlässigkeit
- Keine parallelen widersprüchlichen Verbindungsaktionen.
- UI-Zustand bleibt nach Rotation/Prozessneustart konsistent, soweit sinnvoll.
- Fehlerzustände werden nachvollziehbar gespeichert.
- Hintergrunddienst darf nicht als aktiv dargestellt werden, wenn er tatsächlich beendet ist.

## 8.2 Performance
- Root-Screens sollen ohne unnötige blockierende Bluetooth-Abfragen rendern.
- Letzte bekannte Daten dürfen sofort angezeigt werden, aber klar als Cache.
- Messdatenabfragen werden asynchron ausgeführt.
- Charts sollen nur bei ausreichenden Datenpunkten gerendert werden.

## 8.3 Datenschutz und Sicherheit
- Kernsteuerung bleibt lokal, soweit die vorhandene Architektur dies ermöglicht.
- Diagnoseexport zeigt vor dem Teilen eine Vorschau.
- Logs enthalten nur notwendige Daten.
- Keine ungeschützten Netzwerk-Webhooks für Automatisierungen.
- Externe Aktionen benötigen klar dokumentierte Berechtigungen.

## 8.4 Kompatibilität
- Android-Versionen und Bluetooth-Berechtigungsmodelle anhand des bestehenden `minSdk`/`targetSdk` prüfen.
- Bluetooth-Berechtigungen versionsabhängig behandeln.
- Benachrichtigungsberechtigung und Notification Channels prüfen.
- Hintergrundlimits und herstellerspezifische Energiesparmechanismen dokumentieren.
- Verschiedene Displaygrößen, Schriftgrößen und Dark-/Light-Theme-Kontraste testen.

---

