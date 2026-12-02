# Phase 5 – Struktur und Verständlichkeit (Plan, 2026-12-02)

Quelle: UX-Review `docs/ux-review/` (übernommene Punkte aus `02-abgleich.md`). Ziel: vorhandene Funktionen leichter finden und verstehen, **keine neuen Earbud-Befehle**. Alle Texte gleich in `strings_*.xml` (Englisch + Deutsch, `check_strings.py`).

Exit-Kriterium: Build + Unit-Tests grün; Nutzer hat die Punkte am S25 geprüft (Emulator nur, wenn nötig).

Reihenfolge nach Nutzen/Aufwand: 1 → 2 → 3 → 4 → 5.

## 1. „Mehr“ als Index mit Unterseiten (PRD SCR-MORE-01, MUST)

Heute: sieben Karten untereinander in `MoreTab` (`ui/Tabs.kt`).

- [ ] Startseite „Mehr“ = Liste mit Gruppen und Einträgen mit Chevron (Material-3-`ListItem`, keine Karten):
  - **Geräte:** Geräte & Multipoint (`DevicesCard`)
  - **Earbuds:** Tragen & Pflege (`CareCard`), Automatik (`RulesCard`)
  - **App:** Darstellung, Hintergrund & Benachrichtigung (`BackgroundCard`)
  - **Daten:** Sichern & Wiederherstellen (`ConfigCard`)
  - **Info:** Über die Earbuds & Diagnose (Info-Karte, Firmware, Debug-Zugang über 7× Tippen bleibt)
- [ ] Je Eintrag eine kurze Zeile mit aktuellem Stand (z. B. „2 von 2 verbunden“, „Trageerkennung an“, „1 Regel“)
- [ ] Unterseite: Titelzeile mit Zurück-Pfeil, vorhandene Karteninhalte unverändert darunter; System-Zurück schließt die Unterseite (`BackHandler`), verlässt nicht die App
- [ ] Navigation ohne neue Bibliothek: Zustand `page` im Tab (`rememberSaveable`), überlebt Drehen
- [ ] „Geräte verwalten“ aus dem Multipoint-Sheet der Übersicht öffnet direkt Mehr → Geräte (heute: springt nur in den Tab)
- [ ] Prüfen: TalkBack liest Gruppen und Einträge sinnvoll; DESIGN.md ergänzen

## 2. Optimiertes Laden mit Status

- [ ] Zeile zeigt den Stand direkt: „An – lädt im Alltag bis 80 %“ / „Aus – lädt bis 100 %“ (Erklärung bleibt hinter „i“)
- [ ] Wortlaut nur so, wie in `PROTOCOL.md` belegt (80-%-Grenze dort prüfen, sonst vorsichtiger formulieren)

## 3. Kurzfassung über dem Akku-Verlauf

- [ ] Zwei bis drei Zeilen über dem Diagramm: „Zuletzt voll geladen: vor 2 Std.“, „Reicht noch ca. 3 Std. (Schätzung)“ je Seite
- [ ] Restzeit aus vorhandenem Verbrauch (`BatteryHistory.discharge`, ±2 % Rauschen); ohne genug Daten Zeile weglassen statt raten
- [ ] Unit-Test mit Beispielverlauf (wie `ChartData`-Tests)

## 4. Kurze Bestätigung nach Änderungen

- [ ] Nach erfolgreichem Zurücklesen kurze Snackbar („Übernommen“), nur bei Änderungen aus Sheets/Slider/Regeln, nicht bei jedem Knopf (sonst zu laut) – vorher mit Nutzer abstimmen
- [ ] Fehlerfall bleibt die schwebende Fehlerkarte
- [ ] „Nicht unterstützt“: Funktionen, die die Earbuds nicht melden, bleiben ausgeblendet (heute schon so) – nur prüfen

## 5. Begriffe vereinheitlichen

- [ ] Ein Begriff je Sache in beiden Sprachen: Kachel „Klangmodus“, Karte „Geräuschsteuerung“, Benachrichtigung „Modus wechseln“ → auf einen Namen einigen (Vorschlag: „Geräuschsteuerung“ / „Noise control“)
- [ ] Liste der Fachbegriffe (Multipoint, Trageerkennung, Optimiertes Laden, Akku-Alterung) je mit einem erklärenden Satz prüfen; fehlende „i“-Texte ergänzen

## Vom Nutzer am S25 zu testen (nach Umsetzung)

- Mehr: jeden Eintrag öffnen, Zurück per Pfeil und per System-Geste, Gerät drehen
- Aus der Übersicht „Geräte verwalten“ → landet auf Mehr → Geräte
- Akku-Tab: Kurzfassung plausibel? Nach dem Laden „zuletzt voll“ aktuell?
- Optimiertes Laden umschalten: Status-Zeile folgt (danach Ausgangszustand wiederherstellen)
- Alles einmal auf Englisch (Einstellungen → Apps → AIR+ Control → Sprache)
