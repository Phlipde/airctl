# AIR+ Control – Redesign-Spezifikation

Umsetzungsplan für die neue App-Struktur gemäß Mockup („AIR+ Control – Neue Startseite“).
Design-System: **Material 3 Expressive** (Jetpack Compose). Sprache der UI: Deutsch + Englisch.

Grundprinzip: **Alles, was man täglich braucht, auf die Startseite. Alles andere hinter das Zahnrad.**

---

## 1. Neue Informationsarchitektur

**Keine Bottom-Navigation mehr.** Vier Tabs sind für eine Earbud-App zu viel; Akku und Audio duplizieren Inhalte.

```
Startseite (scrollbar)
├── Kopfbereich: Gerätename · Status · Zahnrad
├── Hero: Produktbild + Akku (L / Case / R)
├── Karte: Geräuschsteuerung (Modi + ANC-Stärke inline)
├── Karte: Klang (Presets + Mini-Kurve → Equalizer-Detail)
└── Karte: Geräte (Multipoint, einziger Ort dafür)

Einstellungen (Zahnrad)
├── Touch Controls
├── Tragen & Pflege
│   ├── Trageerkennung
│   ├── Find my earbuds
│   └── Fit-Test (nur falls Protokoll es hergibt)
├── Automationen
├── Akku & Analyse        ← Akkuverlauf + Alterung hierher verschoben
├── App
│   ├── Hintergrundverbindung
│   ├── Benachrichtigungen
│   └── Widget / Schnelleinstellungs-Kachel
├── Backup (Export / Import)
└── Über
    ├── Firmware, Modell, Version
    └── Diagnose (nur im Entwicklermodus: 7× auf Version tippen)
```

**Entfernen / zusammenlegen:**
- [ ] Tab „Battery“ → wird `Einstellungen › Akku & Analyse`
- [ ] Tab „Audio“ → Klang-Karte auf Startseite + Equalizer-Detailseite
- [ ] „Devices“-Block im Audio-Tab → entfällt (Multipoint nur noch in Geräte-Karte + Geräteseite)
- [ ] Tab „More“ → wird Einstellungen
- [ ] „Disconnect“-Button oben rechts → ins Überlaufmenü / Einstellungen

---

## 2. Startseite – Verbunden

### 2.1 Kopfbereich
| Element | Spezifikation |
|---|---|
| Gerätename | Emphasized Headline, ~30 sp, Weight 700 („AIR+ 3“, vom Nutzer umbenennbar) |
| Statuszeile | Punkt (grün = verbunden) + „Verbunden · 2 Geräte“, 14 sp, `primary` |
| Zahnrad | IconButton 48 dp, `surfaceContainer`, `contentDescription = "Einstellungen"` |

### 2.2 Hero: Bild + Akku
- Produktbild zeigt **nur den echten Zustand** (Case offen/zu, Earbud im Ohr/außerhalb). Kein Springen zwischen Varianten.
- Akku als 3-Spalten-Grid:
  - Label 13 sp (`onSurfaceVariant`), Wert **30 sp / Weight 650** + „%“ 16 sp
  - Fortschrittsbalken 6 dp, abgerundet (oder Expressive Wavy-Indicator)
  - Statuszeile 12 sp mit Icon

**Status-Texte (ersetzen die alten Labels):**
| Alt | Neu |
|---|---|
| `current` (Case) | „vor 5 Min.“ (relative Zeit des letzten Werts) |
| `in case · charging` bei 100 % | „Voll“ |
| `in case · charging` < 100 % | ⚡ „Lädt im Case“ (grün/tertiary) |
| `in ear` | „Im Ohr“ |
| `out` | „Außerhalb des Case“ |

### 2.3 Karte: Geräuschsteuerung
- **Connected Button Group** mit 4 Buttons, je Icon + Label, Höhe ≥ 64 dp:
  Transparenz · ANC · Auto · Sport
- Form: äußere Ecken voll rund, innere 8 dp; **aktiver Button morpht zur Pille** (Spring-Animation).
- **Feste Breiten** – Label ändert sich nicht mehr („ANC 20%“ entfällt, Wert steht im Slider).
- **ANC-Stärke inline:** Wenn ANC aktiv → Slider klappt animiert unter der Gruppe auf (kein Bottom-Sheet, keine Min/Max-Buttons). Anzeige „Stärke 70 %“.
  - [ ] Prüfen, ob die Stärke auch in Auto/Sport wirkt (Log zeigt „Auto, Stärke 20“). Slider **nur dort zeigen, wo er Wirkung hat**.
- Darunter ein Satz Erklärung pro Modus:
  - Transparenz: „Umgebung wird durchgelassen – du hörst Durchsagen, Verkehr und Gespräche.“
  - ANC: „Blendet Umgebungsgeräusche aus. Stärke direkt hier anpassen.“
  - Auto: „Passt die Geräuschunterdrückung automatisch an deine Umgebung an.“
  - Sport: **[TODO: Was macht der Sport-Modus genau?]**

### 2.4 Karte: Klang
- Titel „Klang“ + Textbutton „Equalizer ›“ (→ Detailseite)
- Mini-Klangkurve (Achse: Bass · Mitten · Höhen), ändert sich animiert mit Preset
- Preset-Buttons (4er Grid, 44 dp): Natürlich · Bass · Vocals · Eigene
- Beschreibung unter den Buttons + Werte, z. B. „Mehr Höhen für klare Stimmen · Bass −1 / Höhen +2“
- **Ein Name pro Preset überall** (nicht „Clear vocals“ hier und „Vocals“ dort)

**Equalizer-Detailseite:**
- Presets sind nur Bass/Treble-Paare → „Eigene“ = zwei echte Slider (Bass, Höhen) mit Wertanzeige
- Kurve mit beschrifteter Achse statt der dekorativen Linien-Grafik

### 2.5 Karte: Geräte (Multipoint)
- Untertitel: **„2 aktiv · 4 gekoppelt“** (statt „2/4 connected“)
- Aktives Gerät hervorgehoben (`primaryContainer`): „Dieses Gerät · spielt ab“
- Weitere verbundene Geräte: Button „Wechseln“ (outlined)
- Gekoppelte, nicht verbundene: Button „Verbinden“ (tonal)
- Farbpunkt pro Gerät **mit Erklärung** („LED-Farbe am Earbud“) – falls die Punkte die LED-Farben sind
- Link „Alle Geräte verwalten“ → Geräteseite (Umbenennen, Gerätetyp, Entkoppeln)
- [ ] Beim Verbinden eines 3. Geräts **fragen, welches getrennt werden soll**, statt die Earbuds entscheiden zu lassen
- [ ] Rohe Namen (z. B. `Z00437YV_VC7D76WT7P_iPad`) beim ersten Auftauchen zum Umbenennen anbieten

---

## 3. Startseite – Getrennt

- Statuszeile grau: „Nicht verbunden“
- Hero gedimmt (~55 % Deckkraft)
- **Großer Verbinden-Button** (64 dp, Pill, `primary`), darunter Hinweis „Öffne das Case in der Nähe deines Handys.“
- Karte **„Zuletzt gesehen“** (siehe §5): Zeit, Mini-Karte, Ort, Buttons „Auf Karte öffnen“ / „Verlauf“
- Karte „Letzter bekannter Akkustand“ (grau, klein)
- Steuer-Karten (Modi, Klang) **ausblenden** statt ausgegraut anzeigen

### Zustände, die fehlen
| Zustand | Verhalten |
|---|---|
| Verbinde… | Button morpht zu Expressive `LoadingIndicator` + Text „Verbinde…“ |
| **Fehler** (neu) | Klarer Fehlerzustand + „Erneut versuchen“ + konkreter Tipp („Case öffnen“, „Bluetooth an?“) |
| Timeout | nach ~15 s → Fehlerzustand |
| Bluetooth aus | Hinweiskarte mit Button zum Einschalten |
| Berechtigung fehlt | Hinweiskarte mit Erklärung + Button |

---

## 4. Einstellungen

### 4.1 Touch Controls
- Earbud-Illustration oben, **links/rechts per Wischen** (HorizontalPager)
- Liste je Seite: Doppeltippen, Dreifachtippen – Wert rechts
- **Nicht anpassbare Gesten trotzdem zeigen** (Abschnitt „Fest belegt“), damit die Gestenübersicht vollständig ist
- Auswahl-Sheet:
  - Aktionen **gruppiert**: Wiedergabe · Lautstärke · Modi · Sonstiges · Aus
  - **Sofort übernehmen** (kein Cancel/Apply) + Snackbar „Rückgängig“
  - „Aus“ bei jeder Geste verfügbar
  - Pfeil-Glyphe `⇄` ersetzen (rendert als Emoji-Kästchen) → Material-Icon oder „→“

### 4.2 Akku & Analyse
- Akkuverlauf (6 h / 24 h / 7 T / 30 T), Alterung mit Erklärung „Wie wird das berechnet?“
- [ ] **Lücken im Verlauf beheben**: Entweder Hintergrund-Sampling über CompanionDeviceManager, oder klar kennzeichnen „nur Messungen bei geöffneter App“
- Größere Legende, Graph mit lesbaren Achsen

### 4.3 Diagnose
- Nur im Entwicklermodus sichtbar
- Bericht bleibt wie gehabt (MACs gekürzt, Teilen-Button) – gut gelöst
- Log-Texte einheitlich auf Englisch („ANC set response OK“, nicht „ANC setzen response“)

---

## 5. Find my earbuds (Eigenbau)

Kein bekannter „Ton abspielen“-Befehl im Libratone-Protokoll, Google-Find-My-Netz nicht möglich (Fast-Pair-Zertifizierung nötig). Daher drei eigene Bausteine – **Reihenfolge = Priorität**:

### 5.1 Zuletzt gesehen (Ort + Zeit) – zuerst bauen
- `CompanionDeviceManager.startObservingDevicePresence()` → Callbacks bei Erscheinen/Verschwinden, auch wenn App geschlossen ist, ohne Dauer-Service
- Bei Verschwinden: `FusedLocationProviderClient.getCurrentLocation()` → in Room speichern (Zeit, Lat/Lng, Genauigkeit, welche Seite)
- **Pro Earbud getrennt**: meldet ein Earbud „out“ und dann Abbruch → Ort nur für diese Seite
- Karte: MapLibre oder osmdroid (kein Google-API-Key)
- Berechtigung: `ACCESS_BACKGROUND_LOCATION` (bei Sideload-APK unproblematisch), mit Onboarding-Erklärung

### 5.2 Ton abspielen pro Seite
- Ton über die normale A2DP-Verbindung, **nur auf einem Stereo-Kanal** → nur linker bzw. rechter Earbud piept
- `AudioTrack`, 48 kHz Stereo, 2,8 kHz Ton, 150 ms an / 150 ms aus, `USAGE_MEDIA`
- Vorher: aktuelle Lautstärke merken → hochsetzen → danach zurücksetzen
- **Sperre, wenn der Earbud „Im Ohr“ meldet** + Warn-Dialog (Gehörschaden)
- Audio-Fokus anfordern, andere Medien pausieren (Handy muss aktive Multipoint-Quelle sein)
- Grenze: nur bei bestehender Verbindung (~10 m, nicht im geschlossenen Case)

### 5.3 Heiß-Kalt-Suche (optional)
- Erst mit **nRF Connect** prüfen, ob die Steuerverbindung BLE (GATT) oder RFCOMM ist
- BLE → `gatt.readRemoteRssi()` 1×/s, Werte glätten, Stufen „weit / nah / sehr nah“ + schneller werdende Vibration
- RFCOMM → nur möglich, falls die Earbuds zusätzlich BLE-Advertising senden

### 5.4 UI
- Startseite (getrennt): Karte „Zuletzt gesehen“
- Einstellungen › Tragen & Pflege › Find my earbuds: Illustration L/R mit je großem Play-Button (morpht zu Stop), Karte mit Verlauf, Heiß-Kalt-Anzeige falls verfügbar

---

## 6. Material 3 Expressive – Umsetzung in Compose

> API-Namen gegen die aktuelle `androidx.compose.material3`-Version prüfen; Expressive-APIs sind teils noch `@ExperimentalMaterial3ExpressiveApi`.

| Bereich | Umsetzung |
|---|---|
| Theme | `MaterialExpressiveTheme` mit `MotionScheme.expressive()` |
| Farben | Dynamic Color optional, Standard: Blau-Schema (Primary ≈ `#AAC7FF` dark) |
| Typo | Emphasized-Styles für Gerätename + Akkuwerte (z. B. `displaySmallEmphasized` / `headlineLargeEmphasized`) |
| Modi | `ButtonGroup` mit `ToggleButton` + `ButtonGroupDefaults.connected…ButtonShapes()` |
| Laden | `LoadingIndicator` (bereits genutzt – gut) |
| Slider | Expressive-Slider (dicker Track, Balken-Handle, Stop-Indikator) |
| Formen | Shape-Morphing beim aktiven Modus und beim Verbinden-Button |
| Haptik | `HapticFeedbackType.SegmentTick` / `Confirm` beim Moduswechsel |
| Navigation | Predictive Back, Edge-to-Edge |

**Kontrast & Größen:**
- [ ] Touch-Ziele ≥ 48 dp (Modus-Chips aktuell ~32 dp)
- [ ] Kein Text unter 12 sp (aktuell viele 10–11 sp)
- [ ] Sekundärtext `onSurfaceVariant` statt eigenem Grau → ≥ 4,5:1
- [ ] `contentDescription` für alle Icon-Buttons (TalkBack)

---

## 7. Technische Fixes

### 7.1 Kommunikation mit den Earbuds
- [ ] **Slider drosseln**: max. 1 Befehl alle 100–150 ms + Endwert bei `onValueChangeFinished` (Log zeigt viele Schreibbefehle direkt hintereinander)
- [ ] **Optimistische UI**: sofort umschalten, bei Fehler zurückspringen + Snackbar. Kein abgedunkelter Bildschirm bei „Applying…“
- [ ] Befehls-Queue mit Timeout + Retry (1×), danach Fehler melden
- [ ] Zurücklesen nach Schreiben beibehalten, aber nicht blockierend

### 7.2 Architektur
- [ ] **Protokoll-Schicht als Interface** (`EarbudsRepository`) → echte Implementierung + **Fake-Gerät / Demo-Modus** für UI-Entwicklung, Screenshots, Tests
- [ ] Zustand als `StateFlow<EarbudsState>` (Verbindung, Akku, Modus, Stärke, EQ, Geräte)
- [ ] Hintergrund über CompanionDeviceManager statt dauerhaftem Foreground-Service

### 7.3 Release & Betrieb
- [ ] `versionCode` automatisch hochzählen (aktuell „0.1.0 (1)“)
- [ ] Releases über GitHub, Updates via Obtainium
- [ ] Absturzberichte lokal mit ACRA (Teilen per Intent)
- [ ] Hinweis, wenn die offizielle Libratone-App installiert ist (beide senden sonst Befehle)
- [ ] Lokalisierung DE/EN vollständig (`strings.xml`), keine gemischten Sprachen

---

## 8. Neue Features (nach dem Redesign)

| Feature | Nutzen | Aufwand |
|---|---|---|
| Schnelleinstellungs-Kachel (Tippen = Modus wechseln, lang = App) | sehr hoch | gering |
| Homescreen-Widget (Glance): Akku + Modus | hoch | mittel |
| Benachrichtigung bei niedrigem Akku, pro Earbud | hoch | gering |
| Find my earbuds (§5) | hoch | mittel |
| Profile pro Gerät (Laptop → ANC, Handy → Auto) | mittel | mittel |
| Automationen: WLAN / Ort / Uhrzeit / Training → Sport | mittel | hoch |
| Onboarding: Kopplung + Berechtigungen erklärt | mittel | gering |

---

## 9. Reihenfolge der Umsetzung

1. **Architektur**: Repository-Interface + Fake-Gerät, Befehls-Queue, Slider-Drosselung, optimistische UI
2. **Navigation umbauen**: Bottom-Nav raus, Startseite + Einstellungen
3. **Startseite verbunden**: Kopf, Hero/Akku (neue Labels), Geräuschsteuerung inline, Klang, Geräte
4. **Startseite getrennt** + Verbindungs-/Fehlerzustände
5. **Einstellungen**: Touch Controls neu, Akku & Analyse, Diagnose im Entwicklermodus
6. **Expressive-Feinschliff**: Shape-Morphing, Motion, Haptik, Kontrast, Lokalisierung
7. **Find my earbuds**: 5.1 → 5.2 → (5.3)
8. **Extras**: QS-Kachel, Widget, Benachrichtigungen, Profile

---

## 10. Offene Fragen

- [ ] Was macht der **Sport-Modus** genau? (Erklärtext fehlt)
- [ ] Wirkt die **ANC-Stärke** auch in Auto/Sport?
- [ ] Sind die **Farbpunkte** bei den Geräten die LED-Farben der Earbuds?
- [ ] Gibt es fest belegte Gesten (Einfach-Tippen, langes Drücken)?
- [ ] Steuerverbindung **BLE oder RFCOMM**? (entscheidet über Heiß-Kalt-Suche)
- [ ] Liefern die Earbuds eine **Firmware-Update-Funktion** oder nur die Versionsnummer?
