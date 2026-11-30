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

