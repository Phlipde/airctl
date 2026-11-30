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

