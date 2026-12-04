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
- [x] Equalizer ziehen: die Earbuds lehnen den eigenen Klang ab, der Regler springt zurück und ein Hinweis kommt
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
- [ ] Gerät umbenennen (nur in der App)
- [ ] Über: 7× auf die Version tippen öffnet die Diagnose
- [ ] Schnelleinstellungs-Kachel lange drücken, Widget der neuen App hinzufügen

## Akkuverlauf übernehmen

Die neue App hat eigene Daten. Alte App: Mehr › Einstellungen sichern › „Akkuverlauf mitsichern“ › Exportieren. Neue App: Einstellungen › Einstellungen sichern › Importieren.

Danach Geräuschmodus, Klang und Gesten wieder so einstellen wie vorher.

## Nach der Übernahme in main

- [x] Update über die alte App: Akkuverlauf bleibt
- [x] Getrennt: letzte Akkustände groß und gedämpft
- [ ] Regel „Beim Verbinden → ANC Min“ aus Transparenz: ANC-Stärke steht danach auf Min
