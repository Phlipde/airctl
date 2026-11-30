# Libratone AIR+ 3 – UI/UX- und Produktanforderungsspezifikation

**Dokumenttyp:** Product Requirements Document (PRD) + UI/UX-Spezifikation  
**Produkt:** Android Companion-App für Libratone AIR+ 3  
**Status:** Konzept und Implementierungsgrundlage; technische Verifikation erforderlich  
**Plattform:** Android  
**Vorgeschlagener UI-Stack:** Kotlin, Jetpack Compose, Material 3  
**Architekturleitlinie:** UI und Hardware-Kommunikation strikt entkoppeln  
**Version:** 1.1  
**Stand:** 30.11.2026

---

## 0. Zweck, Geltungsbereich und Leseschlüssel

Dieses Dokument definiert das Zielprodukt für die Überarbeitung der bestehenden Libratone AIR+ 3 Android-App. Es führt die bisherige Funktionsanalyse, die identifizierten UX-Probleme und den vorgeschlagenen Vier-Tab-Aufbau in eine umsetzbare Spezifikation über.

Das Redesign ist ausdrücklich **keine Neuentwicklung des Bluetooth-/Hardware-Protokolls**. Bestehende, funktionierende Gerätefunktionen sollen erhalten und in eine verständlichere Informationsarchitektur überführt werden.

### 0.1 Kennzeichnung des Evidenzstands

Jede Funktion wird einer der folgenden Kategorien zugeordnet:

| Kennzeichen | Bedeutung | Umsetzungsregel |
|---|---|---|
| **[B] Bestandsfunktion** | In der bisherigen Analyse als vorhandene App-Funktion dokumentiert | Muss erhalten bleiben; Implementierung und Verhalten vor Refactoring im Quellcode verifizieren |
| **[U] UX-/Software-Erweiterung** | Lässt sich grundsätzlich in der App umsetzen, ohne eine neue Firmware-Funktion vorauszusetzen | Kann nach Architektur- und Regressionstests umgesetzt werden |
| **[P] Protokoll-/Hardwareprüfung** | Benötigt ein nachweisbares Gerätekommando, Firmware-Verhalten oder zuverlässige Telemetrie | Nicht als verfügbar anzeigen, bevor ein Test mit realen AIR+ 3 erfolgreich war |
| **[A] Android-Abhängigkeit** | Grundsätzlich durch Android-APIs möglich, aber abhängig von OS-Version, Berechtigungen, Hintergrundlimits oder Gerätehersteller | Android-Kompatibilität und Berechtigungsablauf prüfen |
| **[D] Datenabhängig** | Benötigt ausreichend lange, zuverlässige und zeitlich zuordenbare Messdaten | Erst nach Validierung der Datenqualität freischalten |

**Wichtige Einschränkung:** „Bestandsfunktion“ bedeutet, dass die Funktion in der bisherigen Analyse als vorhanden dokumentiert wurde. Es ist keine unabhängige Bestätigung der internen Implementierung oder der Kompatibilität mit jeder Firmware-Version. Die Bestandsaufnahme in Phase 0 muss die tatsächliche Implementierung bestätigen.

### 0.2 Produktziele

1. Alle dokumentierten Hardware-Funktionen erhalten.
2. Die bisherige lange, monolithische Oberfläche in vier verständliche Hauptbereiche aufteilen.
3. Die Startseite konsequent nach der Reihenfolge Verbindung → Akku-/Gerätestatus → ANC → Multipoint aufbauen.
4. Häufige Aktionen direkt auf der Übersicht anbieten und komplexe Multipoint-Verwaltung progressiv über Bottom Sheet und Detailseite erschließen.
5. Akku-, Verbindungs- und Synchronisationszustände wahrheitsgemäß und nachvollziehbar darstellen.
5. Fehler dauerhaft und handlungsorientiert kommunizieren.
6. Diagnoseinformationen erhalten, aber aus der Hauptnavigation herausnehmen.
7. Eine modulare Basis schaffen, auf der spätere Funktionen sicher ergänzt werden können.

### 0.3 Nicht-Ziele

- Kein Ersatz der offiziellen Libratone-Firmware oder Bluetooth-Implementierung.
- Keine Annahme, dass Android jedes proprietäre Gerätekommando ausführen kann.
- Keine globale Klangbearbeitung für beliebige Audio-Apps ohne nachgewiesenen Audio-/Firmwarepfad.
- Keine GPS-Ortung der Ohrhörer als Kernfunktion.
- Keine scheinpräzisen Akku-Prognosen auf Basis weniger Messpunkte.
- Keine neue Cloud-Abhängigkeit für lokale Kernfunktionen.

---

# 1. Produktgrundsätze und UX-Ziele

## 1.1 Leitprinzipien

1. **Hardware-Funktionalität vor visueller Vereinfachung:** Eine Funktion darf nicht entfernt werden, nur weil sie selten genutzt wird.
2. **Schnellzugriff statt Funktionsverlust:** Häufige Steuerungen erscheinen auf der Übersicht; komplexe Einstellungen erhalten eigene Screens.
3. **Zustand vor Aktion:** Die UI zeigt den bestätigten Gerätezustand und unterscheidet ihn von einer gerade gesendeten Nutzeraktion.
4. **Datenqualität sichtbar machen:** Live-, Cache- und veraltete Werte werden nicht gleich dargestellt.
5. **Fehler bleiben auffindbar:** Kritische Fehler verschwinden nicht nach einer kurzen Snackbar.
6. **Eine Quelle der Wahrheit:** UI, Hintergrunddienst, Widget und Benachrichtigung beziehen ihren Zustand aus einem gemeinsamen Datenmodell.
7. **Material 3 statt individueller Sonderkomponenten:** Standardkomponenten verwenden, wo sie den Zweck erfüllen.
8. **Erweiterbarkeit ohne Spekulation:** Nicht bestätigte Hardware-Funktionen bleiben hinter technischen Capability-Prüfungen.

## 1.2 UX-Erfolgskriterien

- Die Verbindung steht ganz oben auf der Startseite und lässt sich dort erkennen und bedienen.
- Direkt darunter erscheinen die Statusinformationen der tatsächlich verfügbaren Komponenten: linker Ohrhörer, rechter Ohrhörer und – sofern Daten verfügbar sind – das Ladecase.
- Der Case-Bereich wird abhängig von Erreichbarkeit und Datenlage dynamisch dargestellt; ein nicht erreichbarer Case wird nicht fälschlich als verbunden oder mit 0 % angezeigt.
- ANC/Klangmodus folgt unmittelbar auf den Akku-/Gerätestatus und ist ohne Navigation erreichbar.
- Multipoint ist auf der Startseite mit einem einzigen Tipp erreichbar; eine längere Geräteliste wird in einem ausziehbaren Bottom Sheet und einer vollständigen Verwaltungsseite dargestellt.
- Ein Moduswechsel verursacht keinen Layoutsprung.
- Die App unterscheidet „Verbindungsversuch“, „verbunden“, „prüft Daten“ und „Fehler“.
- Der letzte bekannte Case-Akkuwert wird nicht als Live-Wert ausgegeben.
- Diagnose ist weiterhin erreichbar, dominiert aber nicht die Hauptnavigation.
- Alle bisherigen Einstellmöglichkeiten sind in der Sitemap auffindbar.
- Keine Hardware-Aktion wird als erfolgreich angezeigt, bevor eine Bestätigung oder ein belastbarer Statuswechsel vorliegt.

## 1.3 Priorität der Anforderungen

| Priorität | Bedeutung |
|---|---|
| **MUST** | Für den ersten stabilen Redesign-Release zwingend |
| **SHOULD** | Hoher Produktwert; nach den MUST-Anforderungen |
| **COULD** | Sinnvolle optionale Erweiterung |
| **LATER** | Erst nach technischer Validierung oder ausreichender Datengrundlage |

---

# 2. Funktionsinventur und Erhaltungsanforderungen

## 2.1 Dokumentierte Bestandsfunktionen

Die folgende Liste stammt aus der bisherigen Bestandsanalyse. Sie bildet die verbindliche Regression-Checkliste für die Migration.

| ID | Funktion | Status | Zielbereich | Erhaltungsanforderung |
|---|---|---|---|---|
| F-001 | Bluetooth-Verbindung herstellen | [B] | Übersicht / Geräteverwaltung | Gleiche Verbindungsmöglichkeit; Zustandsmodell verbessern |
| F-002 | Bluetooth-Verbindung trennen | [B] | Übersicht / Geräteverwaltung | Bewusst bedienbare Aktion; keine konkurrierenden Befehle |
| F-003 | Akku links anzeigen | [B] | Übersicht / Akku | Einzelwert und Aktualität erhalten |
| F-004 | Akku rechts anzeigen | [B] | Übersicht / Akku | Einzelwert und Aktualität erhalten |
| F-005 | Case-Akku anzeigen | [B] | Übersicht / Akku | Einzelwert plus Zeit-/Freshness-Angabe |
| F-006 | Trage-/Ladestatus anzeigen, soweit gemeldet | [B] | Akku | Fehlende Telemetrie als unbekannt darstellen |
| F-007 | Akkuverlauf 24 Stunden | [B] | Akku → Verlauf | Vorhandene Zeitspanne erhalten |
| F-008 | Akkuverlauf 7 Tage | [B] | Akku → Verlauf | Vorhandene Zeitspanne erhalten |
| F-009 | Akkuschonende bzw. regelmäßige Statusabfrage | [B] | Mehr → Hintergrundbetrieb | Vorhandene Optionen und Wirkung erhalten |
| F-010 | Klangmodus Transparenz | [B] | Audio / Übersicht | Erhalten und eindeutig auswählbar |
| F-011 | Klangmodus ANC | [B] | Audio / Übersicht | Erhalten |
| F-012 | Klangmodus Sport | [B] | Audio / Übersicht | Erhalten |
| F-013 | 0-%-Geräuschreduzierung | [B] | Audio / Übersicht | Als „0 % Geräuschreduzierung“ bezeichnen, nicht als echten Aus-Modus |
| F-014 | ANC-Intensitätsregler | [B] | Audio / Übersicht | Fester Layoutbereich; Wert und Übertragung sauber behandeln |
| F-015 | Klang-Presets | [B] | Audio | Vorhandene Presets erhalten |
| F-016 | Touch-Gesten links konfigurieren | [B] | Audio → Touch-Steuerung | Alle vorhandenen Gesten/Aktionen erhalten |
| F-017 | Touch-Gesten rechts konfigurieren | [B] | Audio → Touch-Steuerung | Alle vorhandenen Gesten/Aktionen erhalten |
| F-018 | Optimiertes Laden / 80-%-Limit | [B] | Akku → Akkuschonung | Einstellung und Status erhalten |
| F-019 | Multipoint-Geräteverwaltung | [B] | Mehr → Geräteverwaltung | Vorhandene Geräte-/Statusinformationen erhalten |
| F-020 | Case-LED-Farbzuordnung | [B] | Mehr → Geräteverwaltung | Zuordnung und Erklärung erhalten |
| F-021 | Hintergrunddienst | [B] | Mehr → Hintergrundbetrieb | Aktivierung und Erklärtexte erhalten |
| F-022 | Benachrichtigungsoptionen | [B] | Mehr → Benachrichtigungen | Vorhandene Optionen erhalten |
| F-023 | Firmware-Informationen | [B] | Mehr → Geräteinfo & Diagnose | Werte weiterhin sichtbar |
| F-024 | Debug-/Diagnosebereich | [B] | Mehr → Geräteinfo & Diagnose | Nicht entfernen; nur aus Hauptnavigation verlagern |
| F-025 | Persistente Statusbenachrichtigung mit Modus und Akkuwerten | [B] | Mehr → Benachrichtigungen | Optionalität und kompakte Statusdarstellung erhalten |
| F-026 | RFCOMM-Fehlerdiagnose | [B] | Mehr → Diagnose / Fehlerdialog | Technischen Fehler plus konkrete Handlungsschritte erhalten |

## 2.2 Dokumentierte UX-Probleme und verbindliche Gegenmaßnahmen

| Problem | Verbindliche Produktanforderung |
|---|---|
| Eine lange Seite mit acht Funktionsblöcken | Vier Bottom-Tabs und spezialisierte Unterseiten |
| Debug als gleichwertiger Haupttab | Diagnose ausschließlich unter „Mehr“ |
| Power-Button suggeriert echtes Ausschalten | Kein Power-Button für 0 % Geräuschreduzierung; Modusauswahl mit Klartext |
| ANC-Slider verändert dynamisch die Kartenhöhe | Reservierter, stabiler Platz für Slider/Status |
| Produktbilder mit hellen rechteckigen Flächen | Transparente Assets oder bewusst gestaltete Bildcontainer |
| Lange Bluetooth-Namen umbrechen unschön | Alias als Hauptname, Originalname sekundär; Ellipsis mit Detailzugriff |
| Gerätezeilen wirken nicht antippbar | Chevron/Overflow-Menü, Touch-Feedback, eindeutige Zeileninteraktion |
| Fehlerbanner verschwindet nach ca. einer Sekunde | Persistente Fehlerkarte/Dialog; nur Info-Snackbars automatisch ausblenden |
| Verbindungsbutton flackert zwischen Verbinden/Trennen | Zustandsmaschine, Debounce/Serialisierung, Aktion während Übergang sperren |
| Leerer Akku-Chart belegt zu viel Platz | Kompakter Empty State statt leerem Diagramm |
| Case-Akku wirkt statisch | Zeitstempel und Kennzeichnung „Zuletzt bekannter Wert“ |

---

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

## 4.2 Tab 1 – Übersicht

### SCR-OV-01: Übersicht / Dashboard – verbindliche Startseitenstruktur

**Priorität:** MUST  
**Zweck:** Beim Öffnen der App sofort erkennen, ob die AIR+ 3 verbunden ist, wie es um Ohrhörer und Case steht und welcher ANC-/Klangmodus aktiv ist. Die wichtigsten Aktionen müssen ohne Wechsel in einen anderen Tab erreichbar sein.

**Verbindliche Reihenfolge der Startseite:**

1. Verbindungsstatus und Verbindungsaktion
2. Dynamischer Status von linkem Ohrhörer, rechtem Ohrhörer und Ladecase
3. ANC-/Klangmodus-Steuerung einschließlich Intensität
4. Multipoint-Schnellzugriff
5. Optional darunter: Klangprofil-Schnellwahl und Link zu allen Audio-Einstellungen

Die Reihenfolge ist bewusst festgelegt. Multipoint und weitere Komfortfunktionen dürfen den Verbindungs-, Akku- und ANC-Bereich nicht nach unten verdrängen.

**A. Verbindungsbereich ganz oben**

- Zeigt Gerätename „Libratone AIR+ 3“ sowie einen eindeutigen Textstatus.
- Mögliche Statuswerte: „Verbunden“, „Nicht verbunden“, „Verbindung wird hergestellt“, „Verbindung wird geprüft“, „Verbindung fehlgeschlagen“.
- Primäre Aktion wechselt zustandsabhängig zwischen „Verbinden“ und „Trennen“.
- Während eines Verbindungsübergangs wird ein Fortschrittsindikator gezeigt; weitere Verbindungstaps werden verhindert.
- Ein Verbindungsfehler bleibt sichtbar und kann geöffnet werden, statt nach kurzer Zeit zu verschwinden.

**B. Dynamischer Komponenten- und Akku-Status direkt darunter**

- Linker und rechter Ohrhörer werden separat dargestellt.
- Pro Ohrhörer: Akku-Prozentwert, sofern gemeldet, plus Status wie „Im Ohr“, „Im Case“, „Lädt“, „Nicht erreichbar“ oder „Unbekannt“, soweit das Gerät diese Information tatsächlich liefert.
- Das Case erhält eine eigene Anzeige, wenn der Case-Akku aktuell gemeldet oder ein gespeicherter Wert vorhanden ist.
- Bei aktueller Case-Telemetrie: Prozentwert und Kennzeichnung „Aktuell“ bzw. Aktualisierungszeit.
- Wenn das Case nicht erreichbar ist, aber ein gespeicherter Wert existiert: „Zuletzt bekannt: 64 % · vor 2 Std.“ (Beispielwert nur zur Illustration).
- Wenn kein Wert vorliegt: „Case-Akku derzeit nicht verfügbar“. Kein künstlicher 0-%-Wert.
- Wenn keine Case-Verbindung bzw. kein direkter Kanal existiert, darf die UI nicht „Case verbunden“ behaupten. Stattdessen wird die tatsächlich bekannte Datenlage beschrieben.
- Komponenten ohne verfügbare Daten werden visuell zurückgenommen, aber nicht mit erfundenen Werten gefüllt. Die Anzeige darf sich dynamisch anpassen; die Reihenfolge L/R/Case bleibt stabil.
- Ein gemeinsamer Freshness-Hinweis darf ergänzt werden, die Aktualität muss aber pro Komponente unterscheidbar bleiben, falls die Werte aus unterschiedlichen Zeitpunkten stammen.

**C. ANC-/Klangsteuerung unterhalb der Statuskarten**

- Die Modusauswahl folgt unmittelbar auf die Akku-/Gerätestatusanzeige.
- Vorhandene Modi: 0 % Geräuschreduzierung, Transparenz, ANC und Sport.
- Der aktuell vom Gerät bestätigte Modus ist eindeutig markiert.
- ANC-Intensität wird nur eingeblendet bzw. aktiviert, wenn sie für den bestätigten/ausgewählten Modus relevant und technisch unterstützt ist.
- Der Slider-Bereich reserviert eine feste Höhe. Bei nicht relevantem Modus wird ein erklärender Platzhalter verwendet, damit die darunterliegenden Inhalte nicht springen.
- Bei Dragging wird der Wert lokal vorgemerkt; das Gerät erhält nicht unkontrolliert eine Flut von Befehlen. Übertragung wird gedrosselt oder nach Loslassen ausgelöst – abhängig vom nachgewiesenen Protokollverhalten.
- Der Wert gilt erst nach Gerätebestätigung als übernommen.
- Die Bezeichnung „Aus“ ist für 0 % Geräuschreduzierung nicht zulässig.

**D. Multipoint-Schnellzugriff unterhalb der ANC-Steuerung**

- Eine kompakte Karte zeigt „Multipoint“, die Anzahl bzw. den Status der verbundenen Geräte und – wenn bekannt – kurze Gerätenamen.
- Primäre Aktion: „Geräte anzeigen“ oder „Verwalten“.
- Ein Tipp auf die Karte öffnet ein modales Bottom Sheet, das von unten hereinfährt und einen sichtbaren Drag Handle besitzt.
- Das Bottom Sheet startet in einer kompakten Peek-/Halbhöhenansicht und kann durch Hochziehen bis nahezu Vollbild erweitert werden.
- Das Sheet zeigt zunächst aktive Verbindungen und anschließend gekoppelte Geräte. Jede Zeile zeigt Alias/Name und einen eindeutigen Status.
- Eine Zeile darf nur dann eine Aktion „Verbinden“ anbieten, wenn die zugrunde liegende Verbindungsmethode tatsächlich unterstützt wird. Ansonsten führt sie zu den Geräteinformationen bzw. erklärt die Einschränkung.
- Am Ende des Sheets steht „Alle Geräte verwalten“. Diese Aktion öffnet `SCR-MORE-02` als vollständige Seite.
- Bei sehr vielen Geräten wird die Liste im Sheet scrollbar; komplexe Details, Umbenennen, Entfernen und sonstige Verwaltungsaktionen bleiben auf der vollständigen Seite.
- Das Sheet lässt sich durch Wischen nach unten, Zurück-Geste oder Tap außerhalb schließen. Ein Scroll-Gesture innerhalb der Liste darf nicht versehentlich das Sheet schließen.

**Wireframe – Normalzustand mit drei verfügbaren Komponenten:**

```text
┌────────────────────────────────────┐
│ Libratone AIR+ 3             ⋮     │
│ ● Verbunden                 Trennen│
├────────────────────────────────────┤
│ GERÄTESTATUS & AKKU                │
│ ┌──────────┬──────────┬──────────┐ │
│ │ LINKS    │ RECHTS   │ CASE     │ │
│ │  92 %    │  88 %    │  64 %    │ │
│ │ Im Ohr   │ Im Ohr   │ Aktuell  │ │
│ └──────────┴──────────┴──────────┘ │
│ Ohrhörer aktualisiert vor 1 Min.   │
├────────────────────────────────────┤
│ GERÄUSCHSTEUERUNG                  │
│ [0 %] [Transparenz] [ ANC ] [Sport]│
│                                    │
│ ANC-Intensität                65 % │
│ ─────────────●───────────────────  │
├────────────────────────────────────┤
│ MULTIPOINT                    2/2  │
│ Telefon · verbunden                │
│ Tablet · verbunden                 │
│ Geräte anzeigen                 ⌄  │
├────────────────────────────────────┤
│ Übersicht    Audio    Akku    Mehr │
└────────────────────────────────────┘
```

**Wireframe – Case nicht erreichbar, letzter Wert vorhanden:**

```text
┌────────────────────────────────────┐
│ Libratone AIR+ 3             ⋮     │
│ ● Verbunden                 Trennen│
├────────────────────────────────────┤
│ GERÄTESTATUS & AKKU                │
│ ┌──────────┬──────────┬──────────┐ │
│ │ LINKS    │ RECHTS   │ CASE     │ │
│ │  92 %    │  88 %    │  64 %    │ │
│ │ Im Ohr   │ Im Ohr   │ Zuletzt  │ │
│ └──────────┴──────────┴──────────┘ │
│ Case-Wert zuletzt vor 2 Std.       │
├────────────────────────────────────┤
│ GERÄUSCHSTEUERUNG                  │
│ [0 %] [Transparenz] [ ANC ] [Sport]│
│ ANC-Intensität                65 % │
│ ─────────────●───────────────────  │
├────────────────────────────────────┤
│ MULTIPOINT                    1/2  │
│ Telefon · verbunden                │
│ Geräte anzeigen                 ⌄  │
└────────────────────────────────────┘
```

**Wireframe – nicht verbunden:**

```text
┌────────────────────────────────────┐
│ Libratone AIR+ 3             ⋮     │
│ ○ Nicht verbunden          Verbinden│
├────────────────────────────────────┤
│ GERÄTESTATUS & AKKU                │
│ Linker Ohrhörer   Zuletzt: 92 %    │
│ Rechter Ohrhörer  Zuletzt: 88 %    │
│ Case              Nicht verfügbar │
│ Werte vom letzten Kontakt · 09:41 │
├────────────────────────────────────┤
│ GERÄUSCHSTEUERUNG                  │
│ Verbinde die Ohrhörer, um den      │
│ Klangmodus zu ändern.              │
│ [0 %] [Transparenz] [ANC] [Sport]  │
│ (Steuerung deaktiviert)            │
├────────────────────────────────────┤
│ MULTIPOINT                         │
│ Geräte und Kopplungen ansehen      │
│ Geräte anzeigen                 ⌄  │
└────────────────────────────────────┘
```

**Wireframe – Multipoint-Bottom-Sheet, ausgezogen:**

```text
┌────────────────────────────────────┐
│                                    │
│              ━━━━━                 │  Drag Handle
│ Multipoint                    ✕    │
│ 2 Geräte verbunden                 │
├────────────────────────────────────┤
│ AKTIVE VERBINDUNGEN                │
│ ● Telefon                          │
│   Verbunden                        │
│ ● Tablet                           │
│   Verbunden                        │
├────────────────────────────────────┤
│ GEKOPPELTE GERÄTE                  │
│ ○ Arbeitslaptop                    │
│   Gekoppelt · nicht verbunden      │
│ ○ Weiteres Gerät                   │
│   Nicht verbunden                  │
├────────────────────────────────────┤
│ Alle Geräte verwalten           ›  │
└────────────────────────────────────┘
```

**Interaktionen:**
- Tap auf Verbindungsaktion startet genau einen Verbindungs-/Trennvorgang.
- Während `CONNECTING` oder `CHECKING` ist die Aktion deaktiviert bzw. zeigt einen Fortschrittsstatus.
- Tap auf einen Akku-Komponentenbereich öffnet `SCR-BAT-01`; Tap auf „Akku“/„Details“ führt zur Akku-Detailansicht.
- Tap auf Klangmodus sendet Moduskommando; UI zeigt zunächst „Wird angewendet“.
- Tap auf Profil wählt das Preset; bei fehlender Verbindung wird eine klare Erklärung angezeigt.
- Wischen/Tap auf Multipoint-Karte öffnet das Bottom Sheet; Hochziehen erweitert es.
- „Alle Geräte verwalten“ öffnet `SCR-MORE-02`.
- Bottom Sheet schließt sich durch Wisch nach unten, Zurück-Geste oder explizites Schließen.

**Akzeptanzkriterien:**
- Verbindungsstatus ist das erste Informationselement unter der App-Leiste.
- Akku-/Komponentenstatus folgt unmittelbar darunter.
- Linker und rechter Ohrhörer werden getrennt dargestellt.
- Case-Status wird dynamisch anhand tatsächlich verfügbarer Daten dargestellt.
- Kein unbekannter Wert wird als 0 % ausgegeben.
- Veraltete Werte werden mit Zeitpunkt bzw. „zuletzt bekannt“ gekennzeichnet.
- ANC-Steuerung liegt direkt unter dem Akku-/Gerätestatus.
- ANC-Slider-Bereich bleibt layoutstabil.
- Multipoint ist von der Startseite mit einem Tipp erreichbar.
- Das Bottom Sheet kann ausgezogen werden und bietet einen klaren Weg zur vollständigen Geräteverwaltung.
- Die Startseite bleibt bei einer großen Zahl gekoppelter Geräte kompakt.
- Kein Erfolg wird vor einer Bestätigung behauptet.

### SCR-OV-02: Verbindungsstatus / Verbindungsdetails

**Priorität:** MUST  
**Zweck:** Verbindungszustand und letzte Verbindung transparent darstellen.

**Wireframe:**

```text
┌────────────────────────────────────┐
│ ‹ Verbindung                       │
├────────────────────────────────────┤
│ Status: Verbindung wird geprüft    │
│ Zuletzt stabil: Verbunden          │
│                                    │
│ [Erneut verbinden]                 │
│ [Trennen]                          │
│                                    │
│ Letzter Verbindungsversuch         │
│ Heute, 14:32                       │
│                                    │
│ Verbindungsdetails anzeigen  ⌄     │
└────────────────────────────────────┘
```

**Interaktionen:** Wiederholen nur bei stabilem Fehler-/Getrennt-Zustand; technische Details einklappbar.  
**Status:** [B] Verbindungssteuerung; [U] Detaildarstellung und Zustandsmodell.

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

# 6. Zustandsmodell, Datenqualität und Fehlerbehandlung

## 6.1 Verbindungszustände

Empfohlene Zustände:

```text
DISCONNECTED
    │ Nutzer startet Verbindung
    ▼
CONNECTING
    │ Socket / Verbindung hergestellt
    ▼
CHECKING
    │ Geräteabfragen erfolgreich
    ▼
CONNECTED

CONNECTING ── Fehler/Timeout ──> CONNECTION_ERROR
CHECKING   ── Fehler/Timeout ──> CONNECTION_ERROR
CONNECTED  ── Verbindung verloren ──> DISCONNECTED
CONNECTION_ERROR ── Retry ──> CONNECTING
```

**Semantik:**
- `DISCONNECTED`: aktuell keine aktive Verbindung.
- `CONNECTING`: Verbindungsaufbau läuft.
- `CHECKING`: Transportverbindung steht, Geräteinformationen werden geprüft/abgerufen.
- `CONNECTED`: Verbindung und notwendiger Status sind bestätigt.
- `CONNECTION_ERROR`: Verbindungsversuch ist fehlgeschlagen; Fehlerdetails liegen vor.

Ein kurzer Verbindungsabbruch darf nicht sofort eine unruhige Abfolge von Verbunden/Getrennt erzeugen. Entprellung und stabile Übergangslogik anhand der vorhandenen Bluetooth-Callbacks implementieren.

## 6.2 Befehlszustände

Hardware-Steuerungen benötigen zusätzlich einen Aktionszustand:

- `IDLE`
- `PENDING`
- `SUCCEEDED`
- `FAILED`
- `TIMED_OUT`

Die Anzeige des gewünschten Zielwerts darf den bestätigten Gerätezustand nicht überschreiben, bevor die Aktion erfolgreich bestätigt wurde.

## 6.3 Datenaktualität

Jeder dynamische Messwert soll einen Zeitstempel und einen Freshness-Status tragen.

| Status | Bedeutung | UI-Darstellung |
|---|---|---|
| `LIVE` | Gerade erfolgreich vom Gerät gelesen | „Aktuell“ |
| `CACHED` | Gespeicherter letzter Wert, noch nicht als veraltet bewertet | „Zuletzt bekannt“ mit Zeit |
| `STALE` | Wert älter als definierte Gültigkeit | „Veraltet · vor …“ |
| `UNAVAILABLE` | Gerät/Quelle kann den Wert derzeit nicht liefern | „Nicht verfügbar“ |
| `UNKNOWN` | Noch nie ein valider Wert vorhanden oder Datenlage unklar | „Unbekannt“ |

Die Freshness-Schwellenwerte werden je Datentyp festgelegt. Der Case-Wert kann andere Aktualisierungsbedingungen haben als die Ohrhörerwerte. Schwellenwerte nicht pauschal für alle Komponenten übernehmen.

## 6.4 Dynamische Sichtbarkeit auf der Übersicht und Multipoint

### Komponentenstatus und Sichtbarkeit

Die drei Komponenten (linker Ohrhörer, rechter Ohrhörer, Case) sind logische Bestandteile derselben Statussektion. Ihre Darstellung richtet sich nach der Datenlage:

| Datenlage | Darstellung |
|---|---|
| Aktueller Wert verfügbar | Prozentwert plus tatsächlicher Status und „Aktuell“/Zeitstempel |
| Wert vorhanden, aber nicht frisch | Letzter bekannter Prozentwert plus „Zuletzt bekannt“ und Alter |
| Komponente nicht erreichbar, Cache vorhanden | Cache-Wert sichtbar, eindeutig als nicht live gekennzeichnet |
| Kein Wert vorhanden | „Nicht verfügbar“ oder „Noch keine Daten“; niemals 0 % |
| Gerät nicht verbunden | Letzte bekannte Werte dürfen angezeigt werden, aber nur mit Zeitbezug; Live-Steuerung ist deaktiviert |

- Linker und rechter Ohrhörer bleiben als getrennte Komponenten erkennbar.
- Die Case-Karte darf in der Höhe kompakter werden, wenn keine Daten existieren; sie darf aber nicht mit einem erfundenen Zustand befüllt werden.
- Die UI darf die Case-Karte bei vollständig fehlenden Daten in eine kompakte Statuszeile umwandeln. Sobald ein Wert verfügbar ist, wird sie als reguläre Karte dargestellt.
- „Verbunden“ ist nur zulässig, wenn ein entsprechender Verbindungszustand tatsächlich ermittelt wird. Wenn nur ein Akkuwert aus einem Ohrhörer-Telegramm bekannt ist, lautet der Status beispielsweise „Wert empfangen“ oder „Zuletzt gemeldet“, nicht „Case verbunden“.
- Jede Komponente erhält einen eigenen Aktualitätszeitpunkt, falls die Datenquellen nicht synchron aktualisiert werden.

### Multipoint-Zustände

Für jede Multipoint-Gerätezeile werden mindestens diese Zustände unterschieden:
- `CONNECTED`: aktuell verbunden
- `PAIRED`: gekoppelt, derzeit nicht verbunden
- `CONNECTING`: Verbindungsaufbau läuft
- `DISCONNECTING`: Trennvorgang läuft
- `UNAVAILABLE`: Status kann nicht ermittelt werden
- `UNKNOWN`: Gerät ist bekannt, aber Status ist unklar

Die Anzeige eines Geräts in der Liste beweist nicht, dass die App es aktiv verbinden oder trennen kann. Aktionen erscheinen nur, wenn der technische Pfad dafür verifiziert ist.

## 6.5 Akku-Datenregeln

- Prozentwerte müssen im gültigen Bereich liegen.
- `null`/fehlend ist nicht gleich 0 %.
- Zeitstempel werden in einer konsistenten Zeitzonenstrategie gespeichert.
- Historische Messpunkte dürfen nicht doppelt gezählt werden.
- Ausreißer und unplausible Sprünge werden markiert oder verworfen, nicht stillschweigend geglättet.
- Messwerte aus verschiedenen Komponenten dürfen nicht vertauscht werden.
- Der Verlauf muss Datenlücken sichtbar lassen.

## 6.6 Fehlerklassen und UI-Verhalten

| Klasse | Beispiel | UI-Verhalten |
|---|---|---|
| Information | Aktualisierung erfolgreich | Snackbar, automatisch ausblendbar |
| Hinweis | Case-Wert älter als Schwelle | Sichtbarer Hinweis direkt am Wert |
| Warnung | Hintergrunddienst eingeschränkt | Persistente Statuskarte mit Erklärung |
| Fehler | Verbindung fehlgeschlagen | Persistente Fehlerkarte/Dialog |
| Kritischer Fehler | Dienst kann nicht gestartet werden / Datenbankfehler | Dialog mit konkreten nächsten Schritten |

## 6.7 RFCOMM-Fehler

Dokumentierter technischer Fehlertext:

`RFCOMM-Verbindung fehlgeschlagen (read failed, socket might closed or timeout, read ret: -1)`

Nutzerverständliche Meldung:
- „Die Verbindung zu den Ohrhörern ist fehlgeschlagen.“
- „Möglicherweise hält die offizielle Libratone-App noch eine Bluetooth-Verbindung offen.“
- Handlungsschritte:
  1. Offizielle Libratone-App vollständig schließen.
  2. Ohrhörer aus dem Case nehmen.
  3. Verbindung erneut versuchen.
  4. Falls weiterhin erfolglos: Diagnosebericht öffnen/exportieren.

Technische Details bleiben einklappbar sichtbar. Die UI darf nicht behaupten, dass die offizielle App sicher die Ursache ist; sie ist ein möglicher Konflikt, der geprüft werden sollte.

## 6.8 Fehler- und Recovery-Matrix

| Fehlerfall | Erwartetes Verhalten |
|---|---|
| Bluetooth am Telefon deaktiviert | Erklärung und Android-Einstellungsaktion, falls verfügbar |
| Gerät nicht erreichbar | Zustand „Nicht verbunden“, Retry anbieten |
| RFCOMM-Socket geschlossen/Timeout | Persistente Fehlermeldung, Logs und Troubleshooting |
| Offizielle App hält Verbindung | Als mögliche Ursache erklären, nicht als Gewissheit |
| Gerätekommando abgelehnt | Letzten bestätigten Wert anzeigen, Aktion als fehlgeschlagen markieren |
| Timeout bei Moduswechsel | Kein falsches Erfolgssignal; erneute Statusabfrage |
| Case-Wert nicht lesbar | Letzten bekannten Wert mit Zeit oder „Nicht verfügbar“ |
| Hintergrunddienst gestoppt | Status und Berechtigungs-/Systemhinweis |
| Benachrichtigungsberechtigung verweigert | App-Funktion bleibt nutzbar; Statusbenachrichtigung als eingeschränkt anzeigen |
| Datenbankmigration schlägt fehl | Keine stillschweigende Datenlöschung; Recovery-/Backupstrategie |
| Leere Verlaufshistorie | Kompakter Empty State |
| Teilweise verfügbare Daten | Verfügbare Werte anzeigen, fehlende separat kennzeichnen |

---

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

# 9. Roadmap und Priorisierung

## Phase 0 – Technische Bestandsaufnahme (MUST, vor UI-Umbau)

- [ ] Projektstruktur, Navigation und alle bestehenden Screens erfassen.
- [ ] Vollständige Funktionsinventur gegen F-001 bis F-026 durchführen.
- [ ] Bluetooth-Protokoll, RFCOMM-Lifecycle und Fehlerpfade dokumentieren.
- [ ] Statusabfragen und passive Meldungen unterscheiden.
- [ ] Bestehende Akkuhistorie und Persistenz prüfen.
- [ ] Hintergrunddienst und Benachrichtigungen nachvollziehen.
- [ ] Firmware-/Geräteversionen und reale Testgeräte erfassen.
- [ ] Regressionstestfälle für alle Hardwarefunktionen definieren.
- [ ] Offene technische Fragen mit reproduzierbaren Tests beantworten.

**Exit-Kriterium:** Keine dokumentierte Bestandsfunktion ist ohne bekannte Implementierung, Abhängigkeit oder Testfall.

## Phase 1 – UX-Fundament (MUST)

- [ ] Vier Bottom-Tabs einführen.
- [ ] Dashboard mit Status, Akku und Schnellaktionen umsetzen.
- [ ] Audio-Screen mit vorhandenen Modi/Presets umsetzen.
- [ ] Akku-Screen mit Status und bestehendem Verlauf umsetzen.
- [ ] „Mehr“-Index und Geräteverwaltung umsetzen.
- [ ] Diagnose aus Hauptnavigation entfernen, aber erhalten.
- [ ] 0-%-Geräuschreduzierung eindeutig benennen.
- [ ] ANC-Slider-Layout stabilisieren.
- [ ] Verbindung-Zustandsmaschine implementieren.
- [ ] Persistente Fehlerdarstellung einführen.
- [ ] Freshness-Status und Case-Zeitstempel einführen.
- [ ] Empty State für fehlende Akkuhistorie umsetzen.

**Exit-Kriterium:** Alle Bestandsfunktionen sind über die neue Navigation erreichbar und Regressionstests erfolgreich.

## Phase 2 – Konfiguration und Komfort (SHOULD)

- [ ] Touch-Konfigurator überarbeiten.
- [ ] Alias-Namen lokal speichern.
- [ ] Geräte-Icons anbieten.
- [ ] Case-LED-Farbzuordnung klar darstellen.
- [ ] Kompakte/erweiterte Kartenoptionen prüfen.
- [ ] Favoriten/Schnellzugriffe nur bei echtem Mehrwert ergänzen.
- [ ] Konfiguration exportieren/importieren.
- [ ] Barrierefreiheit und große Schrift vollständig testen.
- [ ] Diagnosebericht mit Vorschau bereitstellen.

**Exit-Kriterium:** Einstellungen bleiben nach Neustart konsistent; Import/Export ist versioniert und getestet.

## Phase 3 – Daten- und Android-Erweiterungen (COULD)

- [ ] Akkuverbrauchsanalyse nach Datenvalidierung.
- [ ] Restlaufzeitprognose mit Unsicherheitsanzeige.
- [ ] 30-Tage-Akkuverlauf.
- [ ] Home-Screen-Widget.
- [ ] Quick-Settings-Kachel.
- [ ] Erweiterte Benachrichtigungen.
- [ ] Eigene Audio-Profile, sofern die tatsächlichen Parameter unterstützt werden.

**Exit-Kriterium:** Jede datenabhängige Funktion weist eine belastbare Mindestdatenbasis nach; Android-Funktionen funktionieren unter den unterstützten OS-Versionen.

## Phase 4 – Automatisierung und Spezialfunktionen (LATER)

- [ ] Tasker-Integration.
- [ ] Home-Assistant-Integration.
- [ ] Automatische Profile mit transparenten Triggern.
- [ ] Multipoint-Priorisierung nur bei nachgewiesenem Kommando.
- [ ] Earbuds-Finder nur bei nachgewiesenem Firmware-Suchton.
- [ ] Langfristige Akku-Degradationsanalyse.

**Exit-Kriterium:** Sicherheits-, Datenschutz- und Hardwaretests abgeschlossen; keine Funktion wird nur simuliert.

---

# 10. Test- und Abnahmekriterien

## 10.1 Navigation
- [ ] Alle vier Root-Tabs erreichbar.
- [ ] Jeder Screen aus der Sitemap hat eine eindeutige Route.
- [ ] Zurück-Navigation funktioniert konsistent.
- [ ] Tab-Wechsel erhält den Navigationszustand.
- [ ] Diagnose ist nicht mehr Root-Tab, bleibt aber erreichbar.
- [ ] Keine Funktion ist nur über einen schwer auffindbaren Scroll-Bereich erreichbar.

## 10.2 Bluetooth und Verbindung
- [ ] Verbinden und Trennen funktionieren.
- [ ] Schnelle Mehrfach-Taps starten keine widersprüchlichen Befehle.
- [ ] Connecting/Checking/Connected/Disconnected/Error werden korrekt dargestellt.
- [ ] Reconnects funktionieren.
- [ ] RFCOMM-Fehler bleiben sichtbar und enthalten Handlungsschritte.
- [ ] Offizielle Libratone-App als möglicher Socket-Konflikt wird berücksichtigt.
- [ ] Letzter stabiler Zustand bleibt bei Fehlern nachvollziehbar.

## 10.3 Akku
- [ ] Links, rechts und Case werden getrennt dargestellt.
- [ ] Fehlende Werte sind nicht 0 %.
- [ ] Cache-Werte sind erkennbar.
- [ ] Zeitstempel sind korrekt.
- [ ] Case-Wert wird nicht fälschlich als live dargestellt.
- [ ] 24-Stunden- und 7-Tage-Verlauf funktionieren.
- [ ] Datenlücken werden sichtbar.
- [ ] Empty State ist kompakt.

## 10.4 Audio und Touch
- [ ] Alle vorhandenen Klangmodi bleiben verfügbar.
- [ ] 0 % Geräuschreduzierung wird nicht als echter Aus-Modus bezeichnet.
- [ ] ANC-Intensität bleibt layoutstabil.
- [ ] Moduswechsel zeigt Pending/Success/Failure korrekt.
- [ ] Alle bestehenden Touch-Zuweisungen bleiben erhalten.
- [ ] Nicht unterstützte Aktionen werden nicht angeboten.
- [ ] Fehlerhafte Übertragung stellt den letzten bestätigten Zustand wieder her.

## 10.5 Laden und Geräte
- [ ] 80-%-Limit/optimiertes Laden funktioniert wie zuvor.
- [ ] Multipoint-Geräte und Status sind nachvollziehbar.
- [ ] Case-LED-Farbzuordnung bleibt erhalten.
- [ ] Alias-Namen bleiben nach Neustart erhalten.
- [ ] Originalnamen bleiben zugänglich.
- [ ] Entfernen erklärt die tatsächliche Wirkung.

## 10.6 Hintergrundbetrieb und Benachrichtigungen
- [ ] Hintergrunddienst lässt sich wie zuvor aktivieren/deaktivieren.
- [ ] Polling-/Akkuschonungsoptionen bleiben erhalten.
- [ ] Statusbenachrichtigung zeigt keine veralteten Werte als live.
- [ ] Berechtigungsverweigerung wird verständlich erklärt.
- [ ] Keine doppelten Benachrichtigungen.
- [ ] Dienststatus und Datenaktualität werden getrennt dargestellt.

## 10.7 UI und Barrierefreiheit
- [ ] Dark Theme konsistent.
- [ ] Touch-Ziele ausreichend groß.
- [ ] Lange Namen brechen nicht unschön um.
- [ ] Große Schrift funktioniert.
- [ ] TalkBack-Beschriftungen vorhanden.
- [ ] Status nicht ausschließlich über Farbe kommuniziert.
- [ ] Keine Layoutsprünge bei Moduswechseln.
- [ ] Produktbilder haben passende Hintergründe.

---

# 11. Offene technische Fragen – verpflichtend vor Freigabe

1. Welche Bluetooth-Kommandos sind für alle vorhandenen Funktionen verfügbar?
2. Welche Statuswerte werden aktiv abgefragt und welche passiv gemeldet?
3. Kann das Case-Akku-Update zuverlässig erkannt werden, wenn die Ohrhörer im Ohr sind?
4. Wie lange ist ein Case-Wert sinnvoll als „zuletzt bekannt“ verwendbar?
5. Gibt es ein Firmware-Kommando zur Multipoint-Gerätepriorisierung?
6. Gibt es ein Kommando für einen Suchton?
7. Welche Touch-Gesten und Aktionen unterstützt die Firmware tatsächlich?
8. Kann der Hintergrunddienst Verbindungszustände zuverlässig erkennen?
9. Wie wird der RFCOMM-Socket-Konflikt mit der offiziellen App behandelt?
10. Welche Datenbank bzw. Persistenz ist bereits vorhanden?
11. Welche Android-Versionen und Berechtigungen werden unterstützt?
12. Welche genaue Semantik hat das vorhandene 80-%-Ladelimit?
13. Welche Parameter verändern die vorhandenen Klang-Presets?
14. Welche Firmware-Informationen sind für links, rechts und Case auslesbar?
15. Welche Funktionen sind nach einem App-Neustart im Gerät persistent und welche müssen erneut gesetzt werden?

Keine zusätzliche Hardwarefunktion darf als umgesetzt gelten, bevor sie mit dem realen Gerät und dokumentierten Testschritten erfolgreich verifiziert wurde.

---

# 12. Bild- und Designreferenzen

Die folgenden Links sind Bildersuchen zur visuellen Inspiration. Sie zeigen keine bereits implementierten AIR+ 3 Screens und sind keine verbindlichen Designvorlagen.

## Dashboard und Akku
- [Android Material 3 Dark Dashboard](https://www.google.com/search?tbm=isch&q=Android+Material+3+dark+dashboard+UI)
- [Earbuds battery dashboard UI](https://www.google.com/search?tbm=isch&q=earbuds+battery+dashboard+mobile+app+UI)
- [Battery status cards Material 3](https://www.google.com/search?tbm=isch&q=Material+3+battery+status+cards+Android)

## Navigation und Einstellungen
- [Material 3 bottom navigation](https://www.google.com/search?tbm=isch&q=Material+3+bottom+navigation+dark+Android)
- [Android settings list Material 3](https://www.google.com/search?tbm=isch&q=Android+Material+3+settings+list+dark)
- [Material 3 device management UI](https://www.google.com/search?tbm=isch&q=Material+3+connected+devices+settings+UI)

## Audio und Touch
- [Headphone ANC control UI](https://www.google.com/search?tbm=isch&q=headphones+ANC+control+mobile+app+UI)
- [Equalizer preset selector mobile UI](https://www.google.com/search?tbm=isch&q=equalizer+preset+selector+mobile+app+UI)
- [Touch gesture configuration UI](https://www.google.com/search?tbm=isch&q=earbuds+touch+control+settings+app+UI)

## Dialoge und Diagnose
- [Material 3 modal bottom sheet](https://www.google.com/search?tbm=isch&q=Material+3+modal+bottom+sheet+dark)
- [Material 3 error state mobile UI](https://www.google.com/search?tbm=isch&q=Material+3+error+state+mobile+UI)
- [Android debug log viewer UI](https://www.google.com/search?tbm=isch&q=Android+log+viewer+mobile+app+UI)

## Widgets und Quick Settings
- [Android battery widget](https://www.google.com/search?tbm=isch&q=Android+Material+You+battery+widget+dark)
- [Android Quick Settings tiles](https://www.google.com/search?tbm=isch&q=Android+quick+settings+tile+custom+app+design)

---

# 13. Verbindliche Produktentscheidungen

| Bereich | Entscheidung |
|---|---|
| Hauptnavigation | Vier Tabs: Übersicht, Audio, Akku, Mehr |
| Dashboard | Startseite in der Reihenfolge Verbindung → dynamischer Ohrhörer-/Case-Status → ANC → Multipoint-Schnellzugriff |
| Multipoint-Schnellzugriff | Ausziehbares Bottom Sheet auf der Übersicht; vollständige Verwaltung auf eigener Seite |
| Audio | Eigener Bereich für Modi, Presets und Touch |
| Akku | Eigener Bereich für Status, Verlauf und Laden |
| Diagnose | Unter Mehr → Geräteinfo & Diagnose |
| 0-%-Modus | Als „0 % Geräuschreduzierung“, nicht als „Aus“ |
| Verbindung | Explizite Zustandsmaschine; kein Button-Flackern |
| Fehler | Persistente und verständliche Fehlerzustände |
| Akkuwerte | Live/Cache/Veraltet/Nicht verfügbar sichtbar unterscheiden |
| Case-Akku | Zeitstempel bzw. „Zuletzt bekannter Wert“ |
| Multipoint | Bestehende Verwaltung erhalten; Priorisierung nicht versprechen |
| Touch | Alle bestehenden Zuweisungen erhalten; nur unterstützte Optionen anbieten |
| 80-%-Ladelimit | Bestehende Funktion erhalten und Semantik verifizieren |
| Design | Material 3, Dark Theme als Ausgangspunkt, kompakte Cards |
| Widgets | Nach dem UX-Fundament |
| Automatisierung | Spätere Ausbaustufe |
| Nicht verifizierte Hardwarefunktionen | Erst nach Protokollprüfung implementieren |

## Empfohlene Implementierungsreihenfolge

1. Quellcode- und Hardware-Bestandsaufnahme.
2. Regressionstests für jede dokumentierte Bestandsfunktion.
3. Gemeinsames Daten- und Zustandsmodell.
4. Vier-Tab-Navigation und Root-Screens.
5. Audio-/Akku-Detailseiten.
6. Geräteverwaltung, Hintergrundbetrieb und Diagnose.
7. Fehlerbehandlung, Freshness und Persistenz vervollständigen.
8. Komfortfunktionen und datenabhängige Erweiterungen.
9. Android-Integrationen und Automatisierung nur nach Machbarkeitsnachweis.

**Abschließende Leitentscheidung:** Das Redesign soll die vorhandene Hardware-Tiefe der Libratone AIR+ 3 App in eine deutlich klarere, zuverlässigere und erweiterbare Nutzererfahrung überführen. Die bestehende Funktionalität ist der Maßstab für die Regression; neue Hardware-Fähigkeiten bleiben bis zum erfolgreichen Realgerätetest ausdrücklich ungeprüft.
