## 4.3 Tab 2 – Audio

### SCR-AUD-01: Audio-Übersicht

**Priorität:** MUST  
**Zweck:** Einstiegspunkt zu Klangmodus, Presets und Touch-Steuerung.

**Wireframe:**

```text
┌────────────────────────────────────┐
│ Audio                              │
├────────────────────────────────────┤
│ AKTIVER KLANGMODUS                 │
│ [0 %] [Transparenz] [ANC] [Sport]  │
│                                    │
│ Intensität                         │
│ ─────────●──────────────  65 %      │
├────────────────────────────────────┤
│ KLANGPROFILE                       │
│ Natürlich                  Aktiv   │
│ Kräftiger Bass                     │
│ Klarer Gesang                     │
│ Profile verwalten  ›               │
├────────────────────────────────────┤
│ TOUCH-STEUERUNG                    │
│ Linker Ohrhörer             ›      │
│ Rechter Ohrhörer            ›      │
├────────────────────────────────────┤
│ Übersicht    Audio    Akku    Mehr  │
└────────────────────────────────────┘
```

**Anforderungen:**
- Keine Bezeichnung „Aus“, wenn tatsächlich nur 0 % Geräuschreduzierung gesetzt wird.
- Aktueller bestätigter Modus und ausstehender Moduswechsel werden unterschieden.
- Slider bleibt an derselben Position und in derselben Höhe.
- Nicht relevante Intensitätssteuerung wird deaktiviert oder durch einen erklärenden Text ersetzt.

### SCR-AUD-02: Klangmodus

**Priorität:** MUST  
**Bestandsfunktionen:** [B] 0 % Geräuschreduzierung, Transparenz, ANC, Sport; [B] ANC-Intensität.

**Wireframe:**

```text
┌────────────────────────────────────┐
│ ‹ Klangmodus                       │
├────────────────────────────────────┤
│ Wähle den Geräuschmodus            │
│                                    │
│ ○ 0 % Geräuschreduzierung          │
│   Keine aktive Geräuschreduzierung │
│                                    │
│ ○ Transparenz                      │
│   Umgebungsgeräusche wahrnehmen    │
│                                    │
│ ● ANC                              │
│   Aktive Geräuschunterdrückung     │
│                                    │
│ ○ Sport                            │
│   Gerätemodus laut Bestands-App    │
│                                    │
│ ANC-Intensität                     │
│ ─────────●──────────────  65 %      │
│                                    │
│ Status: Aktiv                      │
└────────────────────────────────────┘
```

**Interaktionen:**
- Moduswechsel startet asynchronen Hardwarebefehl.
- Vor Bestätigung: `Wird angewendet…`.
- Bei Erfolg: bestätigter Modus wird aktualisiert.
- Bei Fehler: vorherigen bestätigten Modus beibehalten und Fehler sichtbar anzeigen.
- Intensitätsänderung nicht bei jedem Pixel-/Drag-Schritt unkontrolliert senden; Übertragungsstrategie im Protokoll prüfen (z. B. Debounce/Commit beim Loslassen).

**Offener Punkt:** Bedeutung und genaue Wirkung des Sport-Modus anhand der bisherigen Geräte-/App-Implementierung verifizieren. UI-Texte dürfen keine nicht belegte Wirkungsbeschreibung behaupten.

### SCR-AUD-03: Klangprofile

**Priorität:** MUST für vorhandene Presets; SHOULD für eigene Profile.

**Wireframe:**

```text
┌────────────────────────────────────┐
│ ‹ Klangprofile                     │
├────────────────────────────────────┤
│ VORHANDENE PROFILE                 │
│ ● Natürlich                        │
│ ○ Kräftiger Bass                   │
│ ○ Klarer Gesang                    │
│                                    │
│ [Profil anwenden]                  │
│                                    │
│ EIGENE PROFILE                     │
│ Noch keine eigenen Profile         │
│ [Eigenes Profil erstellen]         │
│                                    │
│ Hinweis: Eigene Profile sind       │
│ eine App-Erweiterung und müssen    │
│ auf unterstützte Hardware-         │
│ parameter abgebildet werden.      │
└────────────────────────────────────┘
```

**Status:**
- Vorhandene Klang-Presets: [B].
- Eigene Profile speichern/duplizieren/löschen: [U]/[P], abhängig davon, ob die Hardware mehrere Parameter/Preset-Werte unterstützt und ob diese Werte persistent geschrieben werden können.
- Ein App-seitig gespeicherter Profilname allein verändert nicht automatisch den Klang.

### SCR-AUD-04: Touch-Steuerung

**Priorität:** MUST

**Wireframe:**

```text
┌────────────────────────────────────┐
│ ‹ Touch-Steuerung                  │
├────────────────────────────────────┤
│ LINKER OHRHÖRER                    │
│ Doppeltippen       [Aktion  ›]     │
│ Dreifachtippen     [Aktion  ›]     │
│ Weitere Gesten nur, wenn unterstützt│
├────────────────────────────────────┤
│ RECHTER OHRHÖRER                  │
│ Doppeltippen       [Aktion  ›]     │
│ Dreifachtippen     [Aktion  ›]     │
├────────────────────────────────────┤
│ Änderungen werden erst nach       │
│ erfolgreicher Übertragung aktiv.  │
└────────────────────────────────────┘
```

**Interaktionen:**
- Jede Zeile öffnet ein Modal Bottom Sheet mit ausschließlich unterstützten Aktionen.
- Linke und rechte Seite werden unabhängig bearbeitet.
- Während der Übertragung wird die betroffene Zeile gesperrt.
- Fehler führt zur Wiederherstellung der letzten bestätigten Auswahl.
- Nicht unterstützte Gesten werden nicht als auswählbar angezeigt.

### SCR-AUD-05: Gesten-Aktion auswählen (Bottom Sheet)

**Priorität:** MUST

```text
┌────────────────────────────────────┐
│ Aktion für Doppeltippen            │
├────────────────────────────────────┤
│ ○ Vorheriger Titel                 │
│ ○ Nächster Titel                   │
│ ○ Wiedergabe / Pause               │
│ ○ Geräuschmodus wechseln           │
│ ○ Keine Aktion                     │
│                                    │
│ [Abbrechen]              [Übernehmen]│
└────────────────────────────────────┘
```

Die konkreten Aktionsoptionen müssen aus der vorhandenen App-/Protokollimplementierung übernommen werden. Die oben gezeigten Einträge sind Wireframe-Beispiele und keine Behauptung, dass jede Aktion unterstützt wird.

### SCR-AUD-06: Audio-Profile (geplant)

**Priorität:** LATER  
**Zweck:** Optionaler Profil-Workflow, der Klangmodus, Preset und Touch-Konfiguration als lokale App-Profile bündelt.

**Wireframe:**

```text
┌────────────────────────────────────┐
│ ‹ Audio-Profile                    │
├────────────────────────────────────┤
│ Pendeln                            │
│ ANC · Natürlich                    │
│                                    │
│ Büro                               │
│ Transparenz · Klarer Gesang        │
│                                    │
│ [Profil hinzufügen]                │
└────────────────────────────────────┘
```

**Status:** [U] als lokale Konfigurationsvorlage; tatsächliche automatische Hardware-Umschaltung [P]. Kein automatisches Profilwechsel-Feature ohne zuverlässige Trigger und Nutzerfreigabe.

