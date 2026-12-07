# Testliste für das S25

Vorher: die alte App `AIR+ Control` und die Libratone-App beenden (Einstellungen › Apps › Beenden erzwingen). Nur eine App kann die Earbuds steuern.

Abgehakt = am 2026-12-04 am S25 geprüft.

## Startseite

- [x] Nach dem Emulator-Test geändert, noch nicht angesehen: sanfter Symbolwechsel bei den Geräuschmodi, „Trennen“ führt zur Startseite
- [x] Verbindet beim Öffnen einmal, die Seite springt nicht
- [x] Alle vier Geräuschmodi umschalten: Knopf wechselt sofort und bleibt
- [x] ANC-Stärke: Wert bleibt stehen (50 %)
- [ ] ANC-Stärke: hörbar anders?
- [x] Klang-Presets umschalten: bleiben stehen
- [x] Equalizer ziehen: Earbuds übernehmen den eigenen Klang (zurückgelesen, hörbar, 2026-12-06)
- [ ] Zweites Gerät verbinden
- [ ] Buds ins Case, Deckel zu: Seite zeigt „Verbinden“ und „Zuletzt gesehen“

- [ ] Earbuds sind draußen, aber nicht mit dem Handy verbunden → App öffnen: verbindet sich nicht selbst; nach „Verbinden“ erscheint „Kein Ton von diesem Handy“

## Earbuds finden (Einstellungen)

- [ ] Buds aus dem Ohr und aus dem Case nehmen, Ton links, dann rechts: nur die gewählte Seite piept
- [ ] Danach ist die Medienlautstärke wie vorher
- [x] Bud im Ohr: Ton-Knopf gesperrt
- [ ] Bud ins Ohr: laufender Ton endet
- [ ] „Ort speichern“ einschalten: erst Standort, dann „Immer zulassen“
- [ ] App schließen, Buds ins Case, App öffnen: Uhrzeit, Ort und „Karte öffnen“ stimmen
- [ ] Schalter aus: Ort ist weg

## Einstellungen

- [x] Touch-Geste ändern, dann „Rückgängig“
- [x] Gerät umbenennen (nur in der App) – 2026-12-07: Tastatur verdeckte Feld und „Speichern“, behoben (Sheet ganz offen, über der Tastatur, „Fertig“ speichert)
- [ ] Über: 7× auf die Version tippen öffnet die Diagnose (2026-12-07: war schon freigeschaltet, Konsole öffnet; Freischalten selbst nicht neu geprüft)
- [ ] Schnelleinstellungs-Kachel lange drücken, Widget der neuen App hinzufügen

## Akkuverlauf übernehmen

Die neue App hat eigene Daten. Alte App: Mehr › Einstellungen sichern › „Akkuverlauf mitsichern“ › Exportieren. Neue App: Einstellungen › Einstellungen sichern › Importieren.

Danach Geräuschmodus, Klang und Gesten wieder so einstellen wie vorher.

## Nach der Übernahme in main

- [x] Update über die alte App: Akkuverlauf bleibt
- [x] Getrennt: letzte Akkustände groß und gedämpft
- [x] Regel „Beim Verbinden → ANC Min“ aus Transparenz: ANC-Stärke steht danach auf Min (2026-12-07)
- [ ] Libratone-App installiert + Verbinden scheitert: Knopf „Libratone-App beenden“ öffnet deren App-Info
- [ ] Eigener Klang: bleibt bei Moduswechsel und Neuverbinden (2026-12-07); einmal von selbst auf `00 00 00` gefallen – Buds ins Case/Deckel zu als Ursache prüfen
