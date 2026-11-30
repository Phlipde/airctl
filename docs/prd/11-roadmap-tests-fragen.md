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

