### SCR-MORE-14: Geräteinfo & Diagnose

**Priorität:** MUST  
**Bestandsfunktion:** [B] Firmware-/Debug-Informationen.

```text
┌────────────────────────────────────┐
│ ‹ Geräteinfo & Diagnose            │
├────────────────────────────────────┤
│ FIRMWARE                           │
│ Firmware-Informationen       ›    │
│                                    │
│ VERBINDUNG                         │
│ Verbindungsdiagnose          ›    │
│                                    │
│ PROTOKOLL                          │
│ RFCOMM-Logs                  ›    │
│ Debug-Konsole                ›    │
│                                    │
│ [Diagnosebericht exportieren]      │
└────────────────────────────────────┘
```

Diagnose ist weiterhin vollständig zugänglich, aber standardmäßig kompakt. Technische Details werden nicht auf dem Dashboard angezeigt.

### SCR-MORE-15: Firmware-Informationen

```text
┌────────────────────────────────────┐
│ ‹ Firmware                         │
├────────────────────────────────────┤
│ Linker Ohrhörer                    │
│ Version: [aus Gerät auslesen]      │
│                                    │
│ Rechter Ohrhörer                   │
│ Version: [aus Gerät auslesen]      │
│                                    │
│ Ladecase                           │
│ Version: [falls verfügbar]        │
│                                    │
│ Aktualisiert: [Zeitpunkt]          │
└────────────────────────────────────┘
```

Nur tatsächlich auslesbare Komponenten anzeigen. Kein Firmware-Update-Workflow wird angenommen.

### SCR-MORE-16: Verbindungsdiagnose

```text
┌────────────────────────────────────┐
│ ‹ Verbindungsdiagnose              │
├────────────────────────────────────┤
│ Bluetooth verfügbar       Ja/Nein  │
│ Gerät erreichbar          Ja/Nein  │
│ RFCOMM                    Status   │
│ Hintergrunddienst         Status   │
│ Letzter Fehler            Zeit     │
│                                    │
│ [Erneut prüfen]                    │
│ [Logs öffnen]                      │
└────────────────────────────────────┘
```

Diagnoseprüfungen müssen read-only sein, sofern keine explizite Aktion gewählt wurde.

### SCR-MORE-17: Debug-Konsole

```text
┌────────────────────────────────────┐
│ ‹ Debug-Konsole                    │
├────────────────────────────────────┤
│ Filter: [Alle v]                  │
│                                    │
│ 14:32:10  Bluetooth connected      │
│ 14:32:11  RFCOMM socket opened     │
│ 14:32:12  Battery read …           │
│                                    │
│ [Kopieren] [Exportieren]           │
│ [Protokoll löschen]               │
└────────────────────────────────────┘
```

Logs mit Zeitstempel und Severity. Sensible Kennungen vor dem Teilen nach Möglichkeit redigieren.

### SCR-MORE-18: RFCOMM-Logs

```text
┌────────────────────────────────────┐
│ ‹ RFCOMM-Logs                      │
├────────────────────────────────────┤
│ Letzter Fehler                     │
│ read failed, socket might closed   │
│ or timeout, read ret: -1           │
│                                    │
│ Zeitpunkt: [Zeitstempel]           │
│                                    │
│ [Technische Details kopieren]      │
│ [Diagnosebericht exportieren]      │
└────────────────────────────────────┘
```

### SCR-MORE-19: Diagnosebericht exportieren

**Priorität:** SHOULD

```text
┌────────────────────────────────────┐
│ Diagnosebericht                    │
├────────────────────────────────────┤
│ Enthalten:                         │
│ ✓ App-/Android-Version             │
│ ✓ Verbindungszustände              │
│ ✓ Relevante Fehler                 │
│ ✓ Zeitstempel                      │
│                                    │
│ [Vorschau]                         │
│ [Teilen]                           │
└────────────────────────────────────┘
```

Vor dem Teilen eine Vorschau anbieten. Keine vollständigen Bluetooth-Kennungen oder sonstigen unnötigen Identifikatoren ohne Bedarf exportieren.

