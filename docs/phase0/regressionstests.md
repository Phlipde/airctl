# Phase 0 – Regressionstests je Hardwarefunktion

U = Unit-Test vorhanden, G = Gerätetest am S25 (adb, Hersteller-App gestoppt, danach Zustand zurücksetzen).
„neu“ = mit Phase 1 anlegen: `Earbuds` hängt an Android (Context, Bluetooth), testbar erst nach Auslagern der Verbindungs-Zustandsmaschine in reines Kotlin (PRD 6/7).

| Funktion | U | G (Schritte → erwartet) |
|---|---|---|
| Verbinden/Trennen | `LinkTest` (manuell, Fehler sichtbar, stille Earbuds, Trennen durch Nutzer) | Verbinden → Akku + ANC sichtbar; Trennen → kein Auto-Reconnect |
| Wiederverbinden | `LinkTest` (Retries ohne Flackern, Abbruch → neu verbinden) | Buds in Case und raus → verbunden ohne Tipp |
| Akku L/R/Case | EST `battery`, GT | Werte = Hersteller-App/Widget; Laden → ⚡ |
| Trageerkennung/Deckel | EST `wearState…` | Bud raus/rein → Status wechselt; Deckel auf/zu → `0x03D4` |
| Verlauf/Verbrauch | BHT (5) | 24 h/7 Tage zeigen Daten; nach Entladung Zeile „Letzte Entladung“ |
| Akkuschonend | `LinkTest.ticksOnlyWhileConnected` (Takt; an/aus-Abfrage in `Earbuds`) | aus → `0x0303` im Log alle 60 s |
| ANC-Modi inkl. Auto | EST `ancFrom…`, GT | jeden Modus setzen → `0x01A0` liest ihn zurück |
| 0 % / Regler | EST `offIsAncAtZero`; neu: Stufen 1/50 | Regler loslassen → ein Befehl, Wert zurückgelesen |
| Presets | EST, GT `roundTripsEveryPreset` | 00/09/0A setzen → `0x0184` zurück |
| Gesten L/R | EST `gestures`, `gestureCapabilities` | Aktion ändern → `0x01A1` zurück; Original wiederherstellen |
| Optimiertes Laden | EST | an/aus → `0x01A6` zurück |
| Multipoint/Wechsel | EST `deviceList`, `switchDeviceSetter`, `multipointSetterAndReadBack` | Liste = gekoppelte Geräte; Wechsel zu 2. Gerät (nur 2 Geräte gleichzeitig) |
| LED-Farbe | EST `colorAndRemoveSetters` | Farbe tauschen → nach Neuverbinden gelesen, zurücksetzen |
| Gerät entfernen | EST | **nicht am Gerät** ohne Nutzerfreigabe |
| Hintergrunddienst/Benachrichtigung | neu (Robolectric oder manuell) | App schließen, Buds raus → Benachrichtigung mit L/R/C, Aktion wechselt Modus |
| Kachel/Widget | – | Kachel wechselt Modus; Widget aktualisiert sich |
| Debug/Sperrliste | GT `blocksDangerousCommands` | gesperrter Befehl → abgelehnt |

Keine Tests für Firmware-Update, Werksreset, Umbenennen, Gitter-Reset (löscht echten Zähler).
