## 4.5 Tab 4 – Mehr

### SCR-MORE-01: Mehr – Einstellungsindex

**Priorität:** MUST

```text
┌────────────────────────────────────┐
│ Mehr                               │
├────────────────────────────────────┤
│ GERÄTE                             │
│ Geräteverwaltung             ›     │
│                                    │
│ APP-BETRIEB                        │
│ Hintergrundbetrieb          ›     │
│ Benachrichtigungen           ›     │
│                                    │
│ APP                                │
│ App-Einstellungen           ›     │
│                                    │
│ INFORMATIONEN                      │
│ Geräteinfo & Diagnose       ›      │
├────────────────────────────────────┤
│ Übersicht    Audio    Akku    Mehr  │
└────────────────────────────────────┘
```

### SCR-MORE-02: Geräteverwaltung / Multipoint

**Priorität:** MUST  
**Bestandsfunktion:** [B] Multipoint-Geräteverwaltung.

```text
┌────────────────────────────────────┐
│ ‹ Geräteverwaltung                 │
├────────────────────────────────────┤
│ MULTIPOINT                         │
│                                    │
│ Telefon                            │
│ ● Verbunden                  ⋮     │
│                                    │
│ Tablet                             │
│ ○ Gekoppelt                  ⋮     │
│                                    │
│ Laptop                             │
│ ○ Nicht verbunden           ⋮     │
│                                    │
│ Geräteverwaltung erklären  ⓘ      │
└────────────────────────────────────┘
```

**Anforderungen:**
- Statusbegriffe nicht vermischen: aktiv verbunden, gekoppelt, nicht verbunden, Verbindung wird hergestellt, unbekannt.
- Original-Bluetooth-Namen bleiben erhalten.
- Alias ist lokales App-Metadatum [U].
- Priorisierung/Verbindungsreihenfolge nur anzeigen, wenn technisch steuerbar [P].
- Zeilen müssen klar als antippbar erkennbar sein.

### SCR-OV-03: Multipoint-Schnellzugriff (Modal Bottom Sheet)

**Priorität:** MUST  
**Zweck:** Von der Startseite aus schnell sehen, welche Geräte über Multipoint verbunden bzw. gekoppelt sind, ohne die Übersicht zu verlassen.

**Darstellung und Verhalten:**
- Material-3-Modal-Bottom-Sheet mit Drag Handle.
- Öffnet von unten; Standardhöhe etwa 55–65 % der verfügbaren Bildschirmhöhe, sofern Inhalt und Gerät das sinnvoll zulassen.
- Durch Hochziehen expandierbar bis zur maximal verfügbaren Höhe unter Berücksichtigung von Status-/Navigationsleisten.
- Bei wenig Inhalt darf das Sheet kompakt bleiben.
- Bei langen Listen scrollt der Inhalt innerhalb des Sheets; die Gestenlogik muss vertikales Listen-Scrolling und Sheet-Dragging sauber koordinieren.
- Reihenfolge: aktive Verbindungen, gekoppelte/nicht verbundene Geräte, Link „Alle Geräte verwalten“.
- Status wird ausschließlich aus dem bestätigten Multipoint-/Bluetooth-Zustand abgeleitet.
- Das Bottom Sheet ist ein Schnellzugriff und ersetzt nicht die vollständige Geräteverwaltung.

**Wireframe – kompakte Ansicht:**

```text
┌────────────────────────────────────┐
│                                    │
│              ━━━━━                 │
│ Multipoint                    ✕    │
│ 1 Gerät verbunden                  │
├────────────────────────────────────┤
│ ● Telefon · verbunden              │
│ ○ Tablet · gekoppelt               │
│                                    │
│ Alle Geräte verwalten           ›  │
└────────────────────────────────────┘
```

**Akzeptanzkriterien:**
- Das Sheet ist mit einem Tipp von der Übersicht erreichbar.
- Es kann durch Ziehen nach oben erweitert werden.
- Schließen per Zurück-Geste und Wisch nach unten funktioniert.
- Scrollen in der Geräteliste löst nicht unbeabsichtigt das Schließen aus.
- Die vollständige Verwaltungsseite bleibt jederzeit über einen eindeutigen Eintrag erreichbar.

### SCR-MORE-03: Gerätedetails

```text
┌────────────────────────────────────┐
│ ‹ Gerätedetails                    │
├────────────────────────────────────┤
│ Anzeigename                        │
│ Mein Telefon                 [Ändern]│
│                                    │
│ Originalname                       │
│ Pixel-…                            │
│                                    │
│ Gerätetyp                          │
│ [Smartphone  v]                    │
│                                    │
│ Case-LED-Farbe                     │
│ [Farbchip] [Farbe wählen]          │
│                                    │
│ [Gerät entfernen]                 │
└────────────────────────────────────┘
```

**Funktionen:**
- Alias bearbeiten: [U].
- Geräte-Icon lokal auswählen: [U].
- Case-LED-Farbzuordnung: [B], UI überarbeiten.
- Gerät entfernen: nur aus der App-Verwaltung oder Bluetooth-Pairing? Semantik muss vor Umsetzung geklärt werden. Dialog muss die tatsächliche Auswirkung erklären.

### SCR-MORE-04: Alias bearbeiten (Dialog)

```text
┌────────────────────────────────────┐
│ Gerät umbenennen                   │
├────────────────────────────────────┤
│ Anzeigename                        │
│ [Mein Telefon________________]     │
│                                    │
│ Originalname bleibt erhalten.     │
│                                    │
│ [Abbrechen]             [Speichern]│
└────────────────────────────────────┘
```

Alias wird lokal gespeichert und darf nicht als Bluetooth-Gerätename ausgegeben werden, sofern keine echte Rename-Funktion existiert.

### SCR-MORE-05: Geräte-Icon wählen (Bottom Sheet)

```text
┌────────────────────────────────────┐
│ Gerätetyp auswählen                │
├────────────────────────────────────┤
│ [Telefon] [Tablet] [Laptop]        │
│ [Desktop]  [Sonstiges]             │
│                                    │
│ [Abbrechen]                        │
└────────────────────────────────────┘
```

Lokale Darstellung [U]; keine Hardwareänderung.

### SCR-MORE-06: Case-LED-Farbe zuordnen

```text
┌────────────────────────────────────┐
│ Case-LED-Farbe                     │
├────────────────────────────────────┤
│ Zugeordnete Farbe                  │
│ [Farbpalette / Auswahl]            │
│                                    │
│ Bedeutung                          │
│ [Erklärung der bestehenden        │
│  Zuordnung aus der App]            │
│                                    │
│ [Abbrechen]             [Speichern]│
└────────────────────────────────────┘
```

Die vorhandene LED-Farbzuordnung und deren Bedeutung müssen exakt aus der Bestandsimplementierung übernommen werden. Keine neuen Farbsemantiken erfinden.

