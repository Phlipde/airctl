---
name: AIR+ Control
description: Ruhige Fernbedienung für Libratone AIR+ 3 – Material 3 mit den Farben des eigenen Telefons
colors:
  led-orange: "#FFB74A"
  led-blue: "#5F5BFF"
  led-yellow: "#F2FF5C"
  led-pink: "#FF96C8"
  led-turquoise: "#3DFBEF"
typography:
  headline-small:
    fontFamily: "Roboto, system-ui, sans-serif"
    fontSize: "24sp"
    fontWeight: 400
    lineHeight: "32sp"
  title-large:
    fontFamily: "Roboto, system-ui, sans-serif"
    fontSize: "22sp"
    fontWeight: 400
    lineHeight: "28sp"
  title-medium:
    fontFamily: "Roboto, system-ui, sans-serif"
    fontSize: "16sp"
    fontWeight: 500
    lineHeight: "24sp"
    letterSpacing: "0.15sp"
  body-large:
    fontFamily: "Roboto, system-ui, sans-serif"
    fontSize: "16sp"
    fontWeight: 400
    lineHeight: "24sp"
  body-small:
    fontFamily: "Roboto, system-ui, sans-serif"
    fontSize: "12sp"
    fontWeight: 400
    lineHeight: "16sp"
    letterSpacing: "0.4sp"
  label-large:
    fontFamily: "Roboto, system-ui, sans-serif"
    fontSize: "14sp"
    fontWeight: 500
    lineHeight: "20sp"
    letterSpacing: "0.1sp"
  label-medium:
    fontFamily: "Roboto, system-ui, sans-serif"
    fontSize: "12sp"
    fontWeight: 500
    lineHeight: "16sp"
    letterSpacing: "0.5sp"
rounded:
  sm: "8dp"
  md: "20dp"
  xl: "28dp"
  full: "999dp"
spacing:
  xs: "4dp"
  sm: "8dp"
  md: "12dp"
  lg: "16dp"
  xl: "24dp"
components:
  section-card:
    rounded: "{rounded.md}"
    padding: "16dp"
  segmented-button:
    rounded: "{rounded.full}"
    height: "40dp"
  filter-chip:
    rounded: "{rounded.sm}"
    height: "32dp"
  bottom-sheet:
    rounded: "{rounded.xl}"
  list-row:
    padding: "12dp 0"
---

# Design System: AIR+ Control

## Overview

**Creative North Star: "Die ruhige Fernbedienung"**

AIR+ Control ist ein Werkzeug für den kurzen Griff: aus der Tasche nehmen, einen Blick auf den Akku werfen, die Geräuschsteuerung umstellen, wieder weg. Das Design ordnet sich diesem Moment unter. Es gibt keine eigene Markenoptik, die erst gelernt werden muss. Die App spricht Material 3 und trägt die Farben, die das Telefon selbst aus dem Hintergrundbild ableitet (Material You, `dynamicLight/DarkColorScheme`). Dadurch fühlt sie sich auf jedem Gerät wie ein Teil des Systems an, und auf jedem anders.

Die App darf warm sein, und Material liefert die Mittel dafür. Gefüllte Container, ausdrucksstärkere Formen, Tonflächen, sanfte Bewegung und dezente Dekoration sind willkommen, solange sie aus Material 3 kommen und die Bedienung nicht verdrängen. Die Mitte bildet die Produktansicht der Earbuds in ihrer echten Farbe (nur im lokalen Build, siehe Don'ts). Erklärungen bleiben leise: klein und gedämpft, oder sie erscheinen erst, wenn sie gebraucht werden. Zahlen und Bedienung stehen vorn.

**Key Characteristics:**
- Material 3 Expressive (`MaterialExpressiveTheme`, `MotionScheme.expressive()`) mit Dynamic Color als Farbquelle
- Optional „Farben der Earbuds“ (MaterialKolor, `TonalSpot`, eigene warme Ausgangsfarben je Earbud-Farbe), Standard aus
- Wärme über Material-Mittel: Container, Formen, Tonflächen, dezente Bewegung
- Produktbild der Earbuds in echter Farbe als Mitte der Übersicht
- Vier Tabs, je Tab eine Spalte aus wenigen Karten
- Werte groß (Headline Small), Erklärungen leise: klein oder erst bei Bedarf
- Zustand sichtbar statt versteckt: „Wird angewendet …“, „zuletzt vor 3 Min.“, „nicht verfügbar“
- Feste Farben nur dort, wo sie etwas Reales abbilden: die fünf Case-LED-Farben

## Colors

Die Oberfläche hat keine eigene Palette. Alle Rollen kommen zur Laufzeit aus Material You, hell und dunkel, und die einzigen festen Farben sind die LED-Farben des Case.

### Primary
- **Systemakzent** (Material-Rolle `primary`, dynamisch): ausgewählte Tabs und Segmente, Textknöpfe, Abschnittsüberschriften in Sheets („LINKER EARBUD“), Statuszeile „Verbunden“ und „Wird angewendet …“, Hinweise wie „lädt“ oder „aktuell“.

### Neutral
- **Fläche** (`surface` / Karten-Container, dynamisch): Hintergrund und Karten. Die Tiefe entsteht nur über die Tonstufen der Flächen.
- **Haupttext** (`onSurface`): Werte, Namen, Titel.
- **Gedämpfter Text** (`onSurfaceVariant`): Erklärungen, Statuszeilen unter Gerätenamen, veraltete Werte. Das ist die meistgenutzte Textfarbe der App.
- **Fehler** (`error` / `errorContainer`): nur für die Fehlerkarte im Kopf und die Statuszeile „Verbindung fehlgeschlagen“.

### Tertiary
- **Diagramm-Zweitfarbe** (`tertiary`, dynamisch): die Linie des rechten Earbuds im Akkuverlauf. Links nutzt `primary`, der Case nutzt `outline`.

### Case-LED-Farben (fest)
- **Orange** (led-orange), **Blau** (led-blue), **Gelb** (led-yellow), **Pink** (led-pink), **Türkis** (led-turquoise): Das sind die Farbwerte der Geräteliste der Hersteller-App. Sie erscheinen nur als kleiner Punkt (8 dp) oder als Chip-Symbol (14 dp) neben einem Gerät und haben immer den Farbnamen als Text daneben oder für Screenreader.

### Named Rules
**The Borrowed Palette Rule.** Die App erfindet keine Oberflächenfarben. Jede Fläche, jeder Text und jeder Akzent ist eine Material-Rolle. Ein fester Hex-Wert in der UI ist ein Fehler, außer er bildet etwas Physisches ab (LED-Farbe).

**The Colour Is Never Alone Rule.** Farbe trägt nie allein eine Information. Die LED-Farbe hat ihren Namen dabei, der Akkuzustand seine Zahl und „lädt“ als Wort.

## Typography

**Display Font:** keine. Die App nutzt keine Display-Stufe.
**Body Font:** Systemschrift (Roboto bzw. Herstellerschrift, Compose `FontFamily.Default`)

**Character:** Die Schrift des Telefons, unverändert. Hierarchie entsteht über Größe und Farbe, nicht über eine zweite Schrift.

### Hierarchy
- **Headline Small** (400, 24 sp): nur Akkuwerte („96 %“), die größte Zahl auf dem Bildschirm.
- **Title Large** (400, 22 sp): Titel in Bottom Sheets (ANC-Stärke, Klang, Gerätedetails, Aktionsauswahl).
- **Title Medium** (500, 16 sp): Kartentitel, Gerätename in der Kopfzeile.
- **Body Large** (400, 16 sp): Gerätenamen in Listen und Sheets.
- **Body Small** (400, 12 sp): Erklärtexte unter Schaltern und in Karten; leise und gedämpft.
- **Label Large / Medium / Small** (500, 14/12/11 sp): Segmenttexte, Statuszeilen, Abschnittsüberschriften (Großbuchstaben, `primary`), Achsenbeschriftung.

### Named Rules
**The Number Leads Rule.** Auf jeder Karte ist der Messwert das Größte, nicht der Titel.

**The sp Only Rule.** Alle Größen in sp aus der Material-Typo-Skala; keine hart gesetzten Größen. Die App muss mindestens 150 % Systemschrift tragen (geprüft), Ziel sind 200 %.

## Layout

Eine einspaltige, vertikal scrollende Liste je Tab (`LazyColumn`) mit 16 dp Rand links und rechts und 12 dp Abstand zwischen den Karten. Oben steht eine feste Kopfzeile: Gerätename, Statuszeile und Verbinden/Trennen. Unten liegt die Material-Navigationsleiste mit vier Zielen: Übersicht, Audio, Akku, Mehr. Die Reihenfolge der Übersicht ist festgelegt: Verbindung, Akku, Geräuschsteuerung, Multipoint.

Der Abstandsrhythmus ist 4 / 8 / 12 / 16 / 24 dp. Innenabstand der Karten 16 dp, Zeilen 8–12 dp, Sheets 24 dp seitlich. Die Geräuschsteuerung hat eine feste Mindesthöhe (76 dp für Schieberegler oder Hinweis), damit ein Moduswechsel nichts darunter verschiebt.

**The Stable Ground Rule.** Ein Tipp verändert nie die Position anderer Elemente. Wechselnde Inhalte bekommen feste Mindesthöhen.

## Shapes

Heute nutzt die App die Standard-Formen von Material 3. Ausdrucksstärkere Material-Formen sind ausdrücklich erlaubt, wenn sie Wärme bringen:
- **Karten:** weich gerundet (20 dp, `Shapes.medium` im Expressive-Theme).
- **Chips:** 8 dp.
- **Segmentknöpfe und Knöpfe:** vollständig rund (Pill).
- **Bottom Sheets und Dialoge:** 28 dp oben.

Das Produktbild steht ohne Form und ohne Karte direkt auf dem Seitenhintergrund und geht so in die Kopfzeile über, Kein Aktualisieren-Knopf (Akku wird automatisch abgefragt). **Übersicht ohne Scrollen** (Nutzerwunsch 2026-12-02): Bildhöhe variabel – das Bild nimmt den Platz, den der Rest lässt; Bild + Akku-Reihe höchstens die obere Hälfte des Inhaltsbereichs; erst wenn selbst ein kleines Bild (72 dp) nicht reicht (große Schrift, viele Geräte), scrollt die Seite statt etwas abzuschneiden. Beim ersten Anzeigen blendet das Bild in passender Größe ein (250 ms, kein Springen); spätere Größenwechsel (Verbinden, Geräte erscheinen) gleiten in 300 ms.

**Bewegung (2026-12-02):** kurz und ruhig, 100–300 ms, nichts pulsiert. Tabs: Fade through (alt 60 ms raus, neu 150 ms rein). Mehr ↔ Unterseite: 1/6 Breite seitlich + Blende (200 ms), vorwärts von rechts, zurück nach rechts. Fehlerkarte: von oben herein + Blende (200 ms), raus nur Blende. Übersicht beim Verbinden: Geräuschsteuerung, Klang, Multipoint blenden ein (200 ms). Akkuzahl: rollt 150 ms (sinkend von oben, steigend von unten). Statuszeile und Trage-Status: Überblendung 150 ms, Farbe der Statuszeile gleitet. Das Earbud-Bild wechselt weiter ohne Überblendung (Flackern). Android-Einstellung „Animationen entfernen“ gilt automatisch (Compose liest `ANIMATOR_DURATION_SCALE`). Das Case steht immer in der Mitte über der Case-Spalte (Akku-Reihe Links · Case · Rechts); Bilder mit einem Bud draußen werden dafür seitlich verschoben, Wechsel ohne Überblenden. Geräuschsteuerung auf der Übersicht ohne Karte und ohne Überschrift; ANC-Stärke im Bottom Sheet (Min/Max + Regler). Fehler schweben als Karte über der Seite. Dazu kommen Kreise für LED- und Legendenpunkte. Beim Verbinden zeigt die Kopfzeile den formwechselnden `LoadingIndicator`.

## Components

**Redesign (Branch `redesign`):** Statt der Knopfgruppe unten `ChoiceRow` (`ui/Page.kt`): runde 60-dp-Symbole mit Text darunter, ohne Symbole schmale Balken.

### Verbundene Knopfgruppe (Geräuschsteuerung)
- **Charakter:** die zentrale Bedienung, ein Tipp pro Wechsel.
- **Form:** Expressive-`ToggleButton`s mit verbundenen Formen (`ButtonGroupDefaults.connected*ButtonShapes`), 5 Knöpfe („0 %“, Transparenz, ANC, Auto, Sport); der gewählte wird zur gefüllten Pille, der gedrückte federt. Der Text schrumpft bis 9 sp, statt abgeschnitten zu werden, „Transparenz“ bekommt das 1,6-fache Gewicht.
- **Zustand:** Der gewählte Knopf ist gefüllt in `primary`. Der Zeitraum im Akkuverlauf bleibt eine Segmentleiste. Während des Zurücklesens zeigt die Statuszeile „Wird angewendet …“, nicht das Segment.

### Karten
- **Ecken:** 20 dp. **Fläche:** Standard-Karten-Container. **Innenabstand:** 16 dp. **Titel:** Title Medium, 8 dp Abstand nach unten.

### Listenzeilen (Geräte, Touch-Gesten)
- **Aufbau:** Symbol (24 dp) oder nichts · Name (Body Large) mit Statuszeile darunter (Label Medium, gedämpft) · rechts entweder eine Aktion („Verbinden“) oder „›“.
- **Verhalten:** Die ganze Zeile ist antippbar und öffnet ein Bottom Sheet.

### Bottom Sheets
- **Einsatz:** Multipoint-Schnellzugriff, Gerätedetails, Aktionsauswahl für Gesten. Sie starten auf halber Höhe und lassen sich hochziehen.
- **Aufbau:** Griff, Title Large, Abschnitte mit Großbuchstaben-Label in `primary`, unten die Hauptaktion als Textknopf.

### Chips
- **Stil:** Material-Filterchips mit führendem Symbol (Gerätetyp) oder Farbpunkt (LED). Ausgewählt heißt gefüllt.

### Navigation
- **Material-Navigationsleiste** unten mit Symbol und Text. Der aktive Tab hat einen Pill-Indikator. Zurück führt aus der Debug-Konsole zu Mehr, aus einer Mehr-Unterseite zur Mehr-Liste, sonst zur Übersicht und dann aus der App. Ein Tipp auf einen Tab öffnet immer dessen Startseite.
- **Mehr als Liste** (PRD SCR-MORE-01): zwei Gruppen (Earbuds: Touch-Steuerung, Tragen & Pflege, Automatik · App: App-Einstellungen, Einstellungen sichern, Geräteinfo & Diagnose), je Gruppe eine Karte mit `ListItem`s, Kurzstand als zweite Zeile, Chevron rechts. Unterseite: Zurück-Pfeil + Titel (`titleLarge`, Überschrift für TalkBack), darunter die bisherigen Karten; eine Karte mit gleichem Titel wie die Seite lässt ihren Titel weg (`LocalPageTitle`). Einträge ohne Daten der Earbuds (Geräte, Pflege) fehlen wie zuvor. Multipoint steht auf der Übersicht vollständig als Karte (verbundene und gekoppelte Geräte, „Verbinden“, „Alle Geräte verwalten“ → Audio-Tab), kein Sheet mehr.

### Akku-Balken
- **Form:** `LinearWavyProgressIndicator` (56 dp breit) unter jedem Akkuwert. **Wellig nur beim Laden** – die Welle bedeutet „lädt“, sonst glatt. `primary`, ≤ 15 % ohne Laden `error`, veraltete Werte `outline`. Gleiche Höhe mit und ohne Wert.

### Akku-Verlauf (Diagramm)
- **Technik:** Vico 3.4.0 (`ui/BatteryChart.kt`), Daten aus `ChartData` (getestet). Zwei-Finger-Zoom, Scrollen, Drücken zeigt eine Marke mit Uhrzeit und Werten.
- **Linien:** Stufenlinien (Werte gelten bis zum nächsten), Lücke bei > 45 min ohne Wert. Links `primary`, Rechts `tertiary` (2 dp, rund), Case `outline` 70 % gestrichelt 1,5 dp und unter den Earbuds.
- **Laden:** gerundeter Streifen (6 dp) an der Zeitachse, mind. 4 dp breit; keine vollen Höhenbänder.
- **Achse:** Beschriftung auf Uhrzeit-Grenzen (1 h / 6 h / Tag / Montag).

### Klang-Zeile (Übersicht)
- Karte „Klang · <Preset> ›“ unter der Geräuschsteuerung, öffnet ein Sheet mit den Presets der Earbuds (eigener EQ nur unter Audio).
- **Berechtigung** (`ui/PermissionScreen.kt`): ohne „Geräte in der Nähe“ ersetzt eine ruhige, zentrierte Seite die Tabs: Symbol, Titel, ein Satz wofür, eine Zeile was nicht (kein Internet; Standort nur mit dem Schalter „Zuletzt gesehen“; nur Signale von Libratone-Geräten – laut Manifest/Filter wahr), ein Knopf. Nach endgültiger Ablehnung zeigt Android keinen Dialog mehr; dann Hinweis + „App-Einstellungen öffnen“ statt eines toten Knopfs.
- **Jede Steuerung nur an einer Stelle** (Nutzerwunsch 2026-12-02): Geräuschsteuerung nur in der Übersicht. **Audio-Tab** (Neuordnung 2026-12-02): oben die Klang-Karte (Bass/Höhen-Werte, Kreis aus Linien, die die Bass/Höhen-Kurve zeigen und 300 ms gleiten, Presets als verbundene Knopfgruppe, eine Zeile Beschreibung; eigener EQ mit zwei Reglern nur, wenn die Earbuds `0D` melden), darunter Multipoint (Schalter + Geräteliste mit Details). **Touch-Steuerung** unter Mehr. In der Übersicht sind „Klang · <Preset> ›“ und „Alle Geräte verwalten“ nur Sprünge in den Audio-Tab, keine zweite Steuerung. Preset-Werte (Natürlich 0/0, Bass +2/−1, Gesang −1/+2) nur zur Anzeige, wie die Hersteller-App sie zeigt. Ohne Daten steht ein Satz statt einer leeren Seite. Anzeigen (Akku in Übersicht und Akku-Tab) dürfen sich wiederholen, Bedienelemente nicht.

### Statuszeile (Signatur)
- **Platz:** Unter dem Gerätenamen in der Kopfzeile: Getrennt · Verbinde … (Versuch n) · Prüfe Earbuds … · Verbunden · Wird angewendet … · Verbindung fehlgeschlagen.
- **Farben:** `primary` bei verbunden, `error` bei Fehler, sonst gedämpft. Die Zeile bleibt stehen, auch wenn die Fehlerkarte geschlossen wird.

## Do's and Don'ts

### Do:
- **Do** Farben ausschließlich über Material-Rollen setzen (`MaterialTheme.colorScheme.*`), hell und dunkel.
- **Do** Erklärungen leise halten: klein und gedämpft (Body Small, `onSurfaceVariant`) oder erst bei Bedarf einblenden, statt eigene Hilfeseiten zu bauen.
- **Do** Wärme über Material-Mittel holen: Container, Formen, Tonflächen, dezente Bewegung.
- **Do** veraltete Werte gedämpft und mit Alter zeigen („zuletzt vor 3 Min.“); fehlende als „–“ mit „nicht verfügbar“.
- **Do** für Auswahl, die nicht in eine Zeile passt, Bottom Sheets mit Abbrechen/Übernehmen nutzen.
- **Do** Touch-Ziele von mindestens 48 dp und Screenreader-Texte für alles, was nur Farbe oder Grafik ist.

### Don't:
- **Don't** Gaming-Look: keine Neonfarben, Verläufe, Glow-Effekte oder pulsierenden Animationen.
- **Don't** Herstellerbilder, Herstellerlogo oder die Optik der Libratone-App in einen verteilten Build bringen. Produktbilder gibt es nur lokal (`app/src/vendor/`). Ohne sie muss jede Karte vollständig funktionieren.
- **Don't** feste Hex-Farben für Flächen.
- **Don't** einen Wert optimistisch als bestätigt zeigen. Solange die Earbuds nicht zurückgemeldet haben, steht „Wird angewendet …“.
- **Don't** Snackbars für Fehler, die bleiben müssen. Dafür gibt es die Fehlerkarte im Kopf und die Statuszeile.
