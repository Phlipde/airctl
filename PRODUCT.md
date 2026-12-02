# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Besitzer von Libratone AIR+ 3 Earbuds mit einem Android-Telefon (Android 12+, entwickelt und getestet auf Galaxy S25, Android 17 / One UI 9). Zuerst der Entwickler selbst; die App soll aber auch anderen AIR+ 3-Besitzern dienen (Veröffentlichungsweg noch offen: GitHub, F-Droid oder Play Store). Typische Situation: unterwegs, Earbuds im Ohr oder im Case, kurzer Blick oder ein Griff zum Umschalten – nicht langes Verweilen in der App.

## Product Purpose

AIR+ Control steuert und überwacht AIR+ 3 Earbuds ohne die Libratone-App: Geräuschsteuerung (Transparenz, ANC mit Stärke, Auto, Sport, „0 %“), Klang-Presets, Touch-Gesten, Multipoint und Gerätewechsel, Trageerkennung, optimiertes Laden, Akku von Earbuds und Case mit Verlauf und Restlaufzeit. Erfolg heißt: Der Nutzer braucht die Hersteller-App nicht mehr, sieht jederzeit einen vertrauenswürdigen Zustand und erreicht das Häufigste in einem Griff.

## Positioning

Unabhängige Alternative zur Hersteller-App, die der Nutzer als unzuverlässig erlebt, mit vier Versprechen:

- **Zuverlässig:** eine stabile Verbindung mit sichtbarem Zustand und automatischer Wiederverbindung.
- **Schnell erreichbar:** Quick-Settings-Kachel, Homescreen-Widget und Benachrichtigung, ohne die App zu öffnen.
- **Ehrliche Daten:** Angezeigt wird nur, was die Earbuds bestätigt haben (Zurücklesen nach jedem Schreiben). Veraltete Werte tragen ihr Alter, fehlende stehen nie als 0 %. Prognosen zeigen ihre Unsicherheit und brauchen eine Mindestdatenbasis.
- **Ohne Konto und Cloud:** keine Internet-Berechtigung, kein Hersteller-Konto, alle Daten bleiben auf dem Gerät.

## Operating Context

- Verbindung über Bluetooth Classic (RFCOMM, GAIA v3, Libratone-Herstellerbefehle), eine Verbindung für Activity, Hintergrunddienst, Kachel und Widget.
- Das Protokoll ist selbst erschlossen und in `docs/PROTOCOL.md` mit Status je Aussage dokumentiert. Eine Funktion kommt erst in die normale UI, wenn sie dort bestätigt ist.
- Die Libratone-App darf nicht gleichzeitig verbunden sein: Wer zuletzt verbindet, verliert.
- Die Earbuds speichern ihre Einstellungen selbst. Lokale App-Daten sind Alias und Typ je Gerät, Akkuverlauf (30 Tage), Entladungs-Log (unbegrenzt), Regeln und Schalter.
- Bedienstruktur: vier Tabs (Übersicht, Audio, Akku, Mehr) laut `docs/prd/`.

## Capabilities and Constraints

- **Nie anbieten:** Firmware-Updates, Werksreset, Umbenennen der Earbuds, Entkoppeln.
- **Gesperrte Befehle:** Unbekannte Befehle werden nur nach Zustimmung gesendet. Der Gitter-Reset ist ungetestet.
- **Gerät entfernen:** nur mit Rückfrage und nie das aktive Gerät.
- **Keine Funktion vortäuschen:** Earbuds-Finder und Multipoint-Priorisierung entfallen, weil kein Befehl dafür nachgewiesen ist. Der eigene EQ ist bei AIR+ 3 unzuverlässig und erscheint nur, wenn die Earbuds ihn melden.
- **Kein Aus-Modus:** Die Earbuds haben keinen echten Aus-Modus; „0 %“ heißt ANC mit Stärke 0.
- **Sprachen:** Deutsch und Englisch. Bisher sind alle Texte fest auf Deutsch geschrieben; die Auslagerung in Ressourcen und die englische Übersetzung stehen noch aus.
- **Technik:** Kotlin, Jetpack Compose, Material 3, minSdk 31, targetSdk 37.
- **Offen:** Veröffentlichungsweg und Lizenz. Eigene Audio-Profile sind zurückgestellt, Tasker und Home Assistant nicht gewählt.

## Brand Commitments

- **Name:** „AIR+ Control“, Paket `app.airctl`.
- **Keine Herstellermarke:** Keine Herstellerbilder, kein Herstellercode und keine Herstellermarke im Repo oder in einer verteilten App. Produktbilder liegen nur lokal und gitignored unter `app/src/vendor/`; das veröffentlichte Icon ist ein eigenes Kopfhörer-Symbol.
- **Kein offizieller Eindruck:** Die App darf nicht wie ein offizielles Libratone-Produkt wirken.
- **Ton:** knapp, sachlich, ehrlich über Grenzen. Erklärungen wie „Einen echten Aus-Modus haben die AIR+ 3 nicht.“ stehen direkt am Bedienelement.

## Evidence on Hand

- Eigene Mitschnitte und Gerätetests am S25 (`docs/PROTOCOL.md`, `docs/phase0/` bis `docs/phase4/`).
- Eine lokale Aufzeichnung für den Emulator; gitignored, weil sie Namen, MACs und die Seriennummer enthält.
- Es gibt keine Nutzerstimmen, Bewertungen, Downloadzahlen oder Pressestimmen. Erfunden werden dürfen sie nicht.

## Product Principles

1. **Bestätigt vor optimistisch:** Was nicht von den Earbuds kommt, wird als solches gekennzeichnet oder nicht gezeigt.
2. **Das Häufige in einem Griff:** Geräuschsteuerung und Akku auf der Übersicht, in der Kachel und im Widget. Seltenes liegt unter „Mehr“.
3. **Sicher vor vollständig:** Riskante oder unbestätigte Befehle bleiben gesperrt, auch wenn die Hersteller-App sie hat.
4. **Lokal und privat:** keine Netzwerkzugriffe. Exporte und Diagnoseberichte blenden Seriennummer, Gerätenamen und Adressen aus und werden nur auf Knopfdruck geteilt.

## Accessibility & Inclusion

- **Schriftgröße:** Die App muss große Systemschrift tragen; 150 % ist im Emulator geprüft, 200 % noch nicht.
- **Screenreader:** Alles, was nur über Farbe oder Grafik läuft (Case-LED-Farbe, Akkudiagramm, Gerätetyp), bekommt einen Text. TalkBack am Gerät ist noch nicht geprüft.
- **Sprache:** Deutsch und Englisch (siehe oben).
