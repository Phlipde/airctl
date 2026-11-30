## 4.4 Tab 3 – Akku

### SCR-BAT-01: Akku-Übersicht

**Priorität:** MUST  
**Bestandsfunktionen:** [B] Akku links/rechts/Case; [B] Trage-/Ladestatus soweit gemeldet.

**Wireframe:**

```text
┌────────────────────────────────────┐
│ Akku                               │
├────────────────────────────────────┤
│ KOMPONENTEN                        │
│                                    │
│ Linker Ohrhörer        92 %        │
│ Im Ohr · Live                      │
│                                    │
│ Rechter Ohrhörer      88 %         │
│ Im Ohr · Live                      │
│                                    │
│ Ladecase               64 %        │
│ Zuletzt bekannt · vor 18 Min.      │
├────────────────────────────────────┤
│ [Verlauf ansehen]                  │
│ [Ladeverhalten]                    │
│ [Akkuschonung]                     │
└────────────────────────────────────┘
```

**Anforderungen:**
- Links, rechts und Case getrennt.
- Statuswerte nur zeigen, wenn das Gerät sie tatsächlich meldet.
- Fehlende Werte als „Nicht verfügbar“ oder „Unbekannt“ anzeigen.
- Zeitstempel und Freshness berücksichtigen.
- Keine Annahme, dass der Case-Akku während jeder Verbindung aktualisiert werden kann.

### SCR-BAT-02: Akku-Verlauf

**Priorität:** MUST  
**Bestandsfunktionen:** [B] 24-Stunden- und 7-Tage-Verlauf.

```text
┌────────────────────────────────────┐
│ ‹ Akku-Verlauf                     │
├────────────────────────────────────┤
│ [24 Stunden] [7 Tage] [30 Tage*]   │
│                                    │
│ [Links] [Rechts] [Case]            │
│                                    │
│       100 % ───────────            │
│        75 %    ╲                   │
│        50 %      ╲___              │
│        25 %           ╲            │
│         0 % ─────────────           │
│          08  12  16  20  24        │
│                                    │
│ Datenpunkte: 42                    │
│ Lücken: 2                          │
│ *30 Tage: geplant                  │
└────────────────────────────────────┘
```

**Anforderungen:**
- 24 Stunden und 7 Tage bleiben verfügbar.
- 30 Tage ist eine spätere Erweiterung und wird nicht als vorhandene Funktion ausgegeben.
- Datenlücken werden nicht durch erfundene lineare Werte kaschiert.
- Empty State ersetzt ein leeres Diagramm.
- Achse 0–100 %, sofern Prozentwerte dargestellt werden.
- Auswahl der Komponente und des Zeitraums ist eindeutig.

### SCR-BAT-03: Akku-Verlauf – Empty State

```text
┌────────────────────────────────────┐
│ ‹ Akku-Verlauf                     │
├────────────────────────────────────┤
│                                    │
│             [Akku-Icon]            │
│                                    │
│ Noch nicht genügend Daten          │
│                                    │
│ Die Aufzeichnung benötigt          │
│ weitere Messpunkte, bevor ein      │
│ sinnvoller Verlauf angezeigt      │
│ werden kann.                       │
│                                    │
│ Aufzeichnung: Aktiv / Inaktiv      │
└────────────────────────────────────┘
```

**Akzeptanzkriterium:** Kein großer leerer Chartbereich, wenn keine verwertbaren Daten vorliegen.

### SCR-BAT-04: Verbrauchsanalyse (geplant)

**Priorität:** LATER / [D]

```text
┌────────────────────────────────────┐
│ ‹ Verbrauchsanalyse                │
├────────────────────────────────────┤
│ Zeitraum: Letzte 7 Tage            │
│                                    │
│ Links:  8 % / Stunde*              │
│ Rechts: 7 % / Stunde*              │
│                                    │
│ Verbrauch nach Modus               │
│ ANC             Daten unzureichend │
│ Transparenz     Daten unzureichend │
│                                    │
│ *Beispielwerte – erst nach         │
│ Messdatenvalidierung anzeigen.    │
└────────────────────────────────────┘
```

**Voraussetzungen:**
- Zeitstempel und Akkuwerte sind plausibel.
- Ladephasen und Nutzungsphasen können erkannt werden.
- Links/rechts werden getrennt ausgewertet.
- Modusdaten sind zeitlich mit Akku-Messpunkten verknüpfbar.
- Datenmenge und Konfidenz werden angezeigt.

### SCR-BAT-05: Restlaufzeit-Prognose (geplant)

**Priorität:** LATER / [D]

```text
┌────────────────────────────────────┐
│ ‹ Restlaufzeit                     │
├────────────────────────────────────┤
│ Linker Ohrhörer                    │
│ Geschätzt: nicht genügend Daten    │
│                                    │
│ Rechter Ohrhörer                   │
│ Geschätzt: nicht genügend Daten    │
│                                    │
│ Die Schätzung verbessert sich      │
│ mit längeren, vergleichbaren       │
│ Nutzungs- und Entladephasen.       │
└────────────────────────────────────┘
```

**Regel:** Prognose nur anzeigen, wenn ein validierter Mindestumfang an Messdaten vorliegt. Schätzung mit Unsicherheit kennzeichnen; keine präzise Minutenangabe aus wenigen Punkten.

### SCR-BAT-06: Ladeverhalten

**Priorität:** SHOULD

**Wireframe:**

```text
┌────────────────────────────────────┐
│ ‹ Ladeverhalten                    │
├────────────────────────────────────┤
│ Linker Ohrhörer                    │
│ Ladestatus: Wird geladen / Unbekannt│
│                                    │
│ Rechter Ohrhörer                   │
│ Ladestatus: Wird geladen / Unbekannt│
│                                    │
│ Ladecase                           │
│ Status: Nicht verfügbar            │
│                                    │
│ Optimiertes Laden                  │
│ [Einstellung öffnen]               │
└────────────────────────────────────┘
```

Die Statuszeilen werden nur befüllt, wenn Telemetrie vorhanden ist. Kein Status wird aus einem bloßen Prozentwert abgeleitet.

### SCR-BAT-07: Akkuschonung / Optimiertes Laden

**Priorität:** MUST  
**Bestandsfunktion:** [B] 80-%-Ladelimit / optimiertes Laden.

```text
┌────────────────────────────────────┐
│ ‹ Akkuschonung                     │
├────────────────────────────────────┤
│ Optimiertes Laden                  │
│ Begrenzt das Laden auf 80 %,       │
│ sofern die Gerätefunktion dies     │
│ unterstützt.                       │
│                                    │
│ [Ein/Aus-Schalter]                 │
│                                    │
│ Status: Aktiv / Wird angewendet    │
└────────────────────────────────────┘
```

**Anforderungen:**
- Bestehende Einstellung und tatsächliche Semantik aus der bisherigen App übernehmen.
- Änderung erst nach erfolgreicher Hardwarebestätigung als aktiv anzeigen.
- Falls die Einstellung nur einen Teil der Komponenten betrifft, dies ausdrücklich benennen.
- Bei fehlender Verbindung darf kein falscher Erfolg suggeriert werden.

