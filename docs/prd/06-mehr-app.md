### SCR-MORE-07: Hintergrundbetrieb

**Priorität:** MUST

```text
┌────────────────────────────────────┐
│ ‹ Hintergrundbetrieb              │
├────────────────────────────────────┤
│ Hintergrunddienst                 │
│ [Ein/Aus]                          │
│                                    │
│ Statusabfrage                      │
│ [Akkuschonend / Regelmäßig]        │
│                                    │
│ Letzte erfolgreiche Aktualisierung│
│ vor 2 Minuten                      │
│                                    │
│ Android-Berechtigungen             │
│ Status prüfen  ›                   │
│                                    │
│ Erklärung anzeigen  ⌄              │
└────────────────────────────────────┘
```

**Anforderungen:**
- Bestehenden Hintergrunddienst nicht durch eine neue UI-Architektur versehentlich entfernen.
- Android-Berechtigungs- und Energiesparhinweise kontextuell erklären.
- Polling-Optionen und Intervalle aus dem Bestand übernehmen; keine nicht existierenden Auswahlwerte erfinden.
- „Dienst aktiv“ und „Bluetooth-Daten aktuell“ sind zwei unterschiedliche Zustände.

### SCR-MORE-08: Benachrichtigungen

**Priorität:** MUST

```text
┌────────────────────────────────────┐
│ ‹ Benachrichtigungen               │
├────────────────────────────────────┤
│ Statusbenachrichtigung             │
│ Modus und Akkustände anzeigen [Ein]│
│                                    │
│ Akkuwarnungen                      │
│ [Ein/Aus]                          │
│                                    │
│ Verbindungsprobleme                │
│ [Ein/Aus]                          │
│                                    │
│ Ladebenachrichtigungen             │
│ Nicht verfügbar / [Ein/Aus]        │
│                                    │
│ Android-Benachrichtigungen prüfen ›│
└────────────────────────────────────┘
```

**Anforderungen:**
- Persistente Statusbenachrichtigung mit Klangmodus und drei Akkuwerten beibehalten, sofern die Bestandsfunktion dies unterstützt.
- Benachrichtigungen sind optional und sollen nicht dupliziert werden.
- Ladebenachrichtigungen nur anbieten, wenn ein verlässliches Ladeereignis erkannt werden kann.
- Android-Benachrichtigungskanäle und Nutzerberechtigungen berücksichtigen [A].

### SCR-MORE-09: App-Einstellungen

**Priorität:** SHOULD

```text
┌────────────────────────────────────┐
│ ‹ App-Einstellungen                │
├────────────────────────────────────┤
│ Darstellung                  ›     │
│ Verhalten                     ›    │
│ Datenverwaltung               ›    │
│ Datenschutz                   ›    │
│                                    │
│ App-Version                         │
│ [Versionsnummer]                    │
└────────────────────────────────────┘
```

### SCR-MORE-10: Darstellung

```text
┌────────────────────────────────────┐
│ ‹ Darstellung                      │
├────────────────────────────────────┤
│ Farbschema                         │
│ ● Dunkel  ○ System  ○ Hell         │
│                                    │
│ Dynamische Farben                  │
│ [Ein/Aus]                          │
│                                    │
│ Kompakte Karten                    │
│ [Ein/Aus]                          │
└────────────────────────────────────┘
```

Dark Theme ist Ausgangspunkt und muss konsistent bleiben. Hell/System-Modus ist eine App-Erweiterung und darf nicht vor einer vollständigen Kontrastprüfung ausgeliefert werden.

### SCR-MORE-11: Verhalten

```text
┌────────────────────────────────────┐
│ ‹ Verhalten                        │
├────────────────────────────────────┤
│ Startbereich                       │
│ [Übersicht v]                      │
│                                    │
│ Bestätigungen                      │
│ [Nachfragen vor Trennen]           │
│                                    │
│ Diagnoseinformationen              │
│ [Technische Details einklappbar]   │
└────────────────────────────────────┘
```

Nur tatsächlich implementierte Optionen anzeigen. Einstellungen wie Startbereich oder Trennbestätigung sind [U].

### SCR-MORE-12: Datenverwaltung

```text
┌────────────────────────────────────┐
│ ‹ Datenverwaltung                  │
├────────────────────────────────────┤
│ Akkuverlauf                        │
│ Lokal gespeicherte Messpunkte      │
│                                    │
│ [Daten exportieren]                │
│ [Daten löschen]                    │
│                                    │
│ Konfiguration                      │
│ [Konfiguration exportieren]        │
│ [Konfiguration importieren]        │
└────────────────────────────────────┘
```

Export/Import und Datenlöschung sind [U]. Vor Löschung Umfang, lokale Speicherung und Wiederherstellbarkeit erklären. Exportformat und Schema versionieren.

### SCR-MORE-13: Datenschutz

```text
┌────────────────────────────────────┐
│ ‹ Datenschutz                      │
├────────────────────────────────────┤
│ Lokale Datenspeicherung            │
│ Erklärung                          │
│                                    │
│ Diagnosebericht                    │
│ Welche Daten enthalten sind  ›    │
│                                    │
│ [Lokale Daten löschen]             │
└────────────────────────────────────┘
```

Keine Cloud-Übertragung voraussetzen. Vor Export/Teilen transparent zeigen, welche Gerätekennungen, Zeitstempel oder Logs enthalten sind.

