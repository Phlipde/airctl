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
  md: "12dp"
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

AIR+ Control ist ein Werkzeug für den kurzen Griff: aus der Tasche nehmen, einen Blick auf den Akku werfen, den Klangmodus umstellen, wieder weg. Das Design ordnet sich diesem Moment unter. Es gibt keine eigene Markenoptik, die erst gelernt werden muss. Die App spricht Material 3 und trägt die Farben, die das Telefon selbst aus dem Hintergrundbild ableitet (Material You, `dynamicLight/DarkColorScheme`). Dadurch fühlt sie sich auf jedem Gerät wie ein Teil des Systems an, und auf jedem anders.

Wärme entsteht nicht durch Dekoration, sondern über drei Dinge: die persönlichen Systemfarben des Nutzers, die Produktansicht der Earbuds in deren tatsächlicher Farbe (nur im lokalen Build, siehe Don'ts) und eine Sprache, die direkt am Bedienelement erklärt, statt zu belehren. Die Oberfläche ist ruhig: wenig Bewegung, Farbe nur dort, wo sie Zustand oder Auswahl trägt, Zahlen groß und alles andere zurückhaltend.

**Key Characteristics:**
- Material 3 mit Dynamic Color als einziger Farbquelle für die Oberfläche
- Vier Tabs, je Tab eine ruhige Spalte aus wenigen Karten
- Werte groß (Headline Small), Erklärungen klein und gedämpft (Body Small, On Surface Variant)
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
- **Title Large** (400, 22 sp): Titel in Bottom Sheets (Multipoint, Gerätedetails, Aktionsauswahl).
- **Title Medium** (500, 16 sp): Kartentitel, Gerätename in der Kopfzeile.
- **Body Large** (400, 16 sp): Gerätenamen in Listen und Sheets.
- **Body Small** (400, 12 sp): Erklärtexte unter Schaltern und in Karten; die häufigste Stufe.
- **Label Large / Medium / Small** (500, 14/12/11 sp): Segmenttexte, Statuszeilen, Abschnittsüberschriften (Großbuchstaben, `primary`), Achsenbeschriftung.

### Named Rules
**The Number Leads Rule.** Auf jeder Karte ist der Messwert das Größte, nicht der Titel.

**The sp Only Rule.** Alle Größen in sp aus der Material-Typo-Skala; keine hart gesetzten Größen. Die App muss mindestens 150 % Systemschrift tragen (geprüft), Ziel sind 200 %.

## Layout

Eine einspaltige, vertikal scrollende Liste je Tab (`LazyColumn`) mit 16 dp Rand links und rechts und 12 dp Abstand zwischen den Karten. Oben steht eine feste Kopfzeile: Gerätename, Statuszeile und Verbinden/Trennen. Unten liegt die Material-Navigationsleiste mit vier Zielen: Übersicht, Audio, Akku, Mehr. Die Reihenfolge der Übersicht ist festgelegt: Verbindung, Akku, Geräuschsteuerung, Multipoint.

Der Abstandsrhythmus ist 4 / 8 / 12 / 16 / 24 dp. Innenabstand der Karten 16 dp, Zeilen 8–12 dp, Sheets 24 dp seitlich. Die Geräuschsteuerung hat eine feste Mindesthöhe (76 dp für Schieberegler oder Hinweis), damit ein Moduswechsel nichts darunter verschiebt.

**The Stable Ground Rule.** Ein Tipp verändert nie die Position anderer Elemente. Wechselnde Inhalte bekommen feste Mindesthöhen.

## Elevation & Depth

Flach. Karten sind gefüllte Material-Karten ohne Schatten. Die Tiefe kommt nur aus den Tonstufen der Flächen, wie im dunklen Modus von Material 3 vorgesehen. Bottom Sheets und Dialoge nutzen ihre Standard-Erhebung samt Abdunklung, sonst schwebt nichts.

**The Flat Card Rule.** Keine eigenen Schatten, keine Rahmen um Karten. Wenn eine Karte hervorgehoben werden muss, geschieht das über ihren Inhalt, nicht über ihre Kante.

## Shapes

Die Formen sind die Standard-Formen von Material 3, unverändert:
- **Karten:** sanft gerundet (12 dp).
- **Chips:** 8 dp.
- **Segmentknöpfe und Knöpfe:** vollständig rund (Pill).
- **Bottom Sheets und Dialoge:** 28 dp oben.

Die einzigen eigenen Formen sind Kreise: der LED-Punkt und die Legendenpunkte im Diagramm.

## Components

### Segmentierte Auswahl (Geräuschsteuerung, Zeitraum)
- **Charakter:** die zentrale Bedienung, ein Tipp pro Wechsel.
- **Form:** Material-Segmentknopf, Pill, 5 Segmente („0 %“, Transparenz, ANC, Auto, Sport), ohne Häkchen. Der Text schrumpft bis 9 sp, statt abgeschnitten zu werden, „Transparenz“ bekommt das 1,6-fache Gewicht.
- **Zustand:** Das ausgewählte Segment hat den Material-Container in `secondaryContainer`. Während des Zurücklesens zeigt die Statuszeile „Wird angewendet …“, nicht das Segment.

### Karten
- **Ecken:** 12 dp. **Fläche:** Standard-Karten-Container. **Innenabstand:** 16 dp. **Titel:** Title Medium, 8 dp Abstand nach unten.

### Listenzeilen (Geräte, Touch-Gesten)
- **Aufbau:** Symbol (24 dp) oder nichts · Name (Body Large) mit Statuszeile darunter (Label Medium, gedämpft) · rechts entweder eine Aktion („Verbinden“) oder „›“.
- **Verhalten:** Die ganze Zeile ist antippbar und öffnet ein Bottom Sheet.

### Bottom Sheets
- **Einsatz:** Multipoint-Schnellzugriff, Gerätedetails, Aktionsauswahl für Gesten. Sie starten auf halber Höhe und lassen sich hochziehen.
- **Aufbau:** Griff, Title Large, Abschnitte mit Großbuchstaben-Label in `primary`, unten die Hauptaktion als Textknopf.

### Chips
- **Stil:** Material-Filterchips mit führendem Symbol (Gerätetyp) oder Farbpunkt (LED). Ausgewählt heißt gefüllt.

### Navigation
- **Material-Navigationsleiste** unten mit Symbol und Text. Der aktive Tab hat einen Pill-Indikator. Zurück führt aus der Debug-Konsole zu Mehr, sonst zur Übersicht und dann aus der App.

### Statuszeile (Signatur)
- **Platz:** Unter dem Gerätenamen in der Kopfzeile: Getrennt · Verbinde … (Versuch n) · Prüfe Earbuds … · Verbunden · Wird angewendet … · Verbindung fehlgeschlagen.
- **Farben:** `primary` bei verbunden, `error` bei Fehler, sonst gedämpft. Die Zeile bleibt stehen, auch wenn die Fehlerkarte geschlossen wird.

## Do's and Don'ts

### Do:
- **Do** Farben ausschließlich über Material-Rollen setzen (`MaterialTheme.colorScheme.*`), hell und dunkel.
- **Do** Erklärungen direkt unter das Bedienelement setzen (Body Small, `onSurfaceVariant`), statt eigene Hilfeseiten zu bauen.
- **Do** veraltete Werte gedämpft und mit Alter zeigen („zuletzt vor 3 Min.“); fehlende als „–“ mit „nicht verfügbar“.
- **Do** für Auswahl, die nicht in eine Zeile passt, Bottom Sheets mit Abbrechen/Übernehmen nutzen.
- **Do** Touch-Ziele von mindestens 48 dp und Screenreader-Texte für alles, was nur Farbe oder Grafik ist.

### Don't:
- **Don't** Gaming-Look: keine Neonfarben, Verläufe, Glow-Effekte oder pulsierenden Animationen.
- **Don't** Herstellerbilder, Herstellerlogo oder die Optik der Libratone-App in einen verteilten Build bringen. Produktbilder gibt es nur lokal (`app/src/vendor/`). Ohne sie muss jede Karte vollständig funktionieren.
- **Don't** eigene Schatten, Rahmen oder feste Hex-Farben für Flächen.
- **Don't** einen Wert optimistisch als bestätigt zeigen. Solange die Earbuds nicht zurückgemeldet haben, steht „Wird angewendet …“.
- **Don't** Snackbars für Fehler, die bleiben müssen. Dafür gibt es die Fehlerkarte im Kopf und die Statuszeile.
