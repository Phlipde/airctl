# 3. Informationsarchitektur und vollständige Sitemap

## 3.1 Bottom Navigation

Die App besitzt genau vier primäre Tabs:

1. **Übersicht** – Gerätestatus und Schnellaktionen
2. **Audio** – Klangmodi, Presets und Touch-Steuerung
3. **Akku** – Akkustände, Verlauf und Laden
4. **Mehr** – Geräteverwaltung, Hintergrundbetrieb, Benachrichtigungen, App-Einstellungen und Diagnose

Die Bottom Navigation bleibt auf den Root-Screens sichtbar. Auf tieferen Detailseiten wird sie entsprechend dem Android-/Material-Navigationsverhalten ausgeblendet oder beibehalten, aber nicht doppelt dargestellt. Der Navigationszustand jedes Tabs soll beim Wechsel erhalten bleiben.

## 3.2 Vollständige Sitemap

```text
AIR+ 3 Companion
│
├── 1. ÜBERSICHT (Root)
│   ├── Verbindungsstatus / Verbinden / Trennen
│   ├── Akku-Kurzüberblick
│   │   └── Akku-Detail → Akku / Status
│   ├── Klangmodus-Schnellwahl
│   │   └── Audio → Klangmodus
│   ├── Klangprofil-Schnellwahl
│   │   └── Audio → Klangprofile
│   └── Multipoint-Kurzvorschau
│       └── Mehr → Geräteverwaltung
│
├── 2. AUDIO (Root)
│   ├── Klangmodus (Screen)
│   │   ├── 0 % Geräuschreduzierung
│   │   ├── Transparenz
│   │   ├── ANC
│   │   └── Sport
│   ├── Klangprofile (Screen)
│   │   ├── Natürlich [Bestand, sofern vorhandenes Preset]
│   │   ├── Kräftiger Bass [Bestand, sofern vorhandenes Preset]
│   │   ├── Klarer Gesang [Bestand, sofern vorhandenes Preset]
│   │   └── Eigene Profile [geplant]
│   ├── Touch-Steuerung (Screen)
│   │   ├── Linker Ohrhörer (Screen/Section)
│   │   │   └── Gesten-Zuweisung (Bottom Sheet)
│   │   └── Rechter Ohrhörer (Screen/Section)
│   │       └── Gesten-Zuweisung (Bottom Sheet)
│   └── Audio-Profile [geplant; nur falls mehr als Preset-Auswahl]
│
├── 3. AKKU (Root)
│   ├── Akkustand / Komponentenstatus (Screen)
│   ├── Akku-Verlauf (Screen)
│   │   ├── 24 Stunden
│   │   ├── 7 Tage
│   │   └── 30 Tage [geplant]
│   ├── Verbrauchsanalyse [geplant, datenabhängig]
│   ├── Restlaufzeit-Prognose [geplant, datenabhängig]
│   ├── Ladeverhalten (Screen/Section)
│   └── Akkuschonung (Screen/Section)
│       └── Optimiertes Laden / 80-%-Limit
│
└── 4. MEHR (Root)
    ├── Geräteverwaltung (Screen)
    │   ├── Multipoint (Screen/Section)
    │   ├── Gerätedetails (Screen)
    │   │   ├── Alias bearbeiten (Dialog)
    │   │   ├── Geräte-Icon wählen (Bottom Sheet)
    │   │   └── Case-LED-Farbe zuordnen (Bottom Sheet)
    │   └── Geräte entfernen (Bestätigungsdialog)
    ├── Hintergrundbetrieb (Screen)
    │   ├── Hintergrunddienst
    │   ├── Statusabfrage / Polling
    │   └── Synchronisationsstatus
    ├── Benachrichtigungen (Screen)
    │   ├── Statusbenachrichtigung
    │   ├── Akkuwarnungen
    │   ├── Verbindungsfehler
    │   └── Ladebenachrichtigungen [nur bei zuverlässigem Event]
    ├── App-Einstellungen (Screen)
    │   ├── Darstellung / Theme
    │   ├── Bedienung / Verhalten
    │   ├── Datenverwaltung
    │   └── Datenschutz
    └── Geräteinfo & Diagnose (Screen)
        ├── Firmware-Informationen (Screen/Section)
        ├── Verbindungsdiagnose (Screen)
        ├── Debug-Konsole (Screen)
        ├── RFCOMM-Logs (Screen)
        └── Diagnosebericht exportieren (Aktion)
```

## 3.3 Navigationsregeln

- Jede Funktion hat genau einen kanonischen Ort. Schnellzugriffe dürfen dieselbe Funktion ansteuern, aber keine zweite unabhängige Implementierung bilden.
- Übersichtskarten navigieren bei „Mehr anzeigen“ in den zuständigen Detailbereich.
- Bottom-Sheet-Auswahlen sind für kurze Auswahlvorgänge vorgesehen; komplexe Einstellungen bekommen eigene Screens.
- Hardware-Änderungen zeigen den Status „Wird angewendet“ und werden erst nach Bestätigung als aktiv markiert.
- Ein Tab-Wechsel darf laufende Bluetooth-Aktionen nicht duplizieren oder abbrechen.
- Android-Zurück führt zunächst innerhalb des aktuellen Tabs zurück, erst danach aus dem Tab-/App-Kontext.
- Deep Links und Benachrichtigungsaktionen öffnen den passenden Screen, sofern die App-Routing-Architektur dies unterstützt.

---

# 4. Screen-Spezifikation und textuelle Wireframes

## 4.1 Gemeinsame Screen-Konventionen

Jeder Screen verwendet – soweit passend – dieselbe Struktur:

```text
┌────────────────────────────────────┐
│ ‹ Zurück      Seitentitel      ⋮   │  Top App Bar
├────────────────────────────────────┤
│                                    │
│ Screen-Inhalt                      │
│                                    │
├────────────────────────────────────┤
│ Übersicht  Audio  Akku  Mehr       │  nur Root-Navigation
└────────────────────────────────────┘
```

- Seitentitel beschreibt die Aufgabe, nicht den technischen Klassennamen.
- Statuswerte stehen in einer gut lesbaren Primärzeile.
- Erklärtexte stehen direkt bei der betreffenden Einstellung.
- Destruktive Aktionen sind nicht als primäre Aktion gestaltet.
- Unbekannte oder nicht verfügbare Werte erhalten einen eigenen Textstatus.

