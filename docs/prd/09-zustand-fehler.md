# 6. Zustandsmodell, Datenqualität und Fehlerbehandlung

## 6.1 Verbindungszustände

Empfohlene Zustände:

```text
DISCONNECTED
    │ Nutzer startet Verbindung
    ▼
CONNECTING
    │ Socket / Verbindung hergestellt
    ▼
CHECKING
    │ Geräteabfragen erfolgreich
    ▼
CONNECTED

CONNECTING ── Fehler/Timeout ──> CONNECTION_ERROR
CHECKING   ── Fehler/Timeout ──> CONNECTION_ERROR
CONNECTED  ── Verbindung verloren ──> DISCONNECTED
CONNECTION_ERROR ── Retry ──> CONNECTING
```

**Semantik:**
- `DISCONNECTED`: aktuell keine aktive Verbindung.
- `CONNECTING`: Verbindungsaufbau läuft.
- `CHECKING`: Transportverbindung steht, Geräteinformationen werden geprüft/abgerufen.
- `CONNECTED`: Verbindung und notwendiger Status sind bestätigt.
- `CONNECTION_ERROR`: Verbindungsversuch ist fehlgeschlagen; Fehlerdetails liegen vor.

Ein kurzer Verbindungsabbruch darf nicht sofort eine unruhige Abfolge von Verbunden/Getrennt erzeugen. Entprellung und stabile Übergangslogik anhand der vorhandenen Bluetooth-Callbacks implementieren.

## 6.2 Befehlszustände

Hardware-Steuerungen benötigen zusätzlich einen Aktionszustand:

- `IDLE`
- `PENDING`
- `SUCCEEDED`
- `FAILED`
- `TIMED_OUT`

Die Anzeige des gewünschten Zielwerts darf den bestätigten Gerätezustand nicht überschreiben, bevor die Aktion erfolgreich bestätigt wurde.

## 6.3 Datenaktualität

Jeder dynamische Messwert soll einen Zeitstempel und einen Freshness-Status tragen.

| Status | Bedeutung | UI-Darstellung |
|---|---|---|
| `LIVE` | Gerade erfolgreich vom Gerät gelesen | „Aktuell“ |
| `CACHED` | Gespeicherter letzter Wert, noch nicht als veraltet bewertet | „Zuletzt bekannt“ mit Zeit |
| `STALE` | Wert älter als definierte Gültigkeit | „Veraltet · vor …“ |
| `UNAVAILABLE` | Gerät/Quelle kann den Wert derzeit nicht liefern | „Nicht verfügbar“ |
| `UNKNOWN` | Noch nie ein valider Wert vorhanden oder Datenlage unklar | „Unbekannt“ |

Die Freshness-Schwellenwerte werden je Datentyp festgelegt. Der Case-Wert kann andere Aktualisierungsbedingungen haben als die Ohrhörerwerte. Schwellenwerte nicht pauschal für alle Komponenten übernehmen.

## 6.4 Dynamische Sichtbarkeit auf der Übersicht und Multipoint

### Komponentenstatus und Sichtbarkeit

Die drei Komponenten (linker Ohrhörer, rechter Ohrhörer, Case) sind logische Bestandteile derselben Statussektion. Ihre Darstellung richtet sich nach der Datenlage:

| Datenlage | Darstellung |
|---|---|
| Aktueller Wert verfügbar | Prozentwert plus tatsächlicher Status und „Aktuell“/Zeitstempel |
| Wert vorhanden, aber nicht frisch | Letzter bekannter Prozentwert plus „Zuletzt bekannt“ und Alter |
| Komponente nicht erreichbar, Cache vorhanden | Cache-Wert sichtbar, eindeutig als nicht live gekennzeichnet |
| Kein Wert vorhanden | „Nicht verfügbar“ oder „Noch keine Daten“; niemals 0 % |
| Gerät nicht verbunden | Letzte bekannte Werte dürfen angezeigt werden, aber nur mit Zeitbezug; Live-Steuerung ist deaktiviert |

- Linker und rechter Ohrhörer bleiben als getrennte Komponenten erkennbar.
- Die Case-Karte darf in der Höhe kompakter werden, wenn keine Daten existieren; sie darf aber nicht mit einem erfundenen Zustand befüllt werden.
- Die UI darf die Case-Karte bei vollständig fehlenden Daten in eine kompakte Statuszeile umwandeln. Sobald ein Wert verfügbar ist, wird sie als reguläre Karte dargestellt.
- „Verbunden“ ist nur zulässig, wenn ein entsprechender Verbindungszustand tatsächlich ermittelt wird. Wenn nur ein Akkuwert aus einem Ohrhörer-Telegramm bekannt ist, lautet der Status beispielsweise „Wert empfangen“ oder „Zuletzt gemeldet“, nicht „Case verbunden“.
- Jede Komponente erhält einen eigenen Aktualitätszeitpunkt, falls die Datenquellen nicht synchron aktualisiert werden.

### Multipoint-Zustände

Für jede Multipoint-Gerätezeile werden mindestens diese Zustände unterschieden:
- `CONNECTED`: aktuell verbunden
- `PAIRED`: gekoppelt, derzeit nicht verbunden
- `CONNECTING`: Verbindungsaufbau läuft
- `DISCONNECTING`: Trennvorgang läuft
- `UNAVAILABLE`: Status kann nicht ermittelt werden
- `UNKNOWN`: Gerät ist bekannt, aber Status ist unklar

Die Anzeige eines Geräts in der Liste beweist nicht, dass die App es aktiv verbinden oder trennen kann. Aktionen erscheinen nur, wenn der technische Pfad dafür verifiziert ist.

## 6.5 Akku-Datenregeln

- Prozentwerte müssen im gültigen Bereich liegen.
- `null`/fehlend ist nicht gleich 0 %.
- Zeitstempel werden in einer konsistenten Zeitzonenstrategie gespeichert.
- Historische Messpunkte dürfen nicht doppelt gezählt werden.
- Ausreißer und unplausible Sprünge werden markiert oder verworfen, nicht stillschweigend geglättet.
- Messwerte aus verschiedenen Komponenten dürfen nicht vertauscht werden.
- Der Verlauf muss Datenlücken sichtbar lassen.

## 6.6 Fehlerklassen und UI-Verhalten

| Klasse | Beispiel | UI-Verhalten |
|---|---|---|
| Information | Aktualisierung erfolgreich | Snackbar, automatisch ausblendbar |
| Hinweis | Case-Wert älter als Schwelle | Sichtbarer Hinweis direkt am Wert |
| Warnung | Hintergrunddienst eingeschränkt | Persistente Statuskarte mit Erklärung |
| Fehler | Verbindung fehlgeschlagen | Persistente Fehlerkarte/Dialog |
| Kritischer Fehler | Dienst kann nicht gestartet werden / Datenbankfehler | Dialog mit konkreten nächsten Schritten |

## 6.7 RFCOMM-Fehler

Dokumentierter technischer Fehlertext:

`RFCOMM-Verbindung fehlgeschlagen (read failed, socket might closed or timeout, read ret: -1)`

Nutzerverständliche Meldung:
- „Die Verbindung zu den Ohrhörern ist fehlgeschlagen.“
- „Möglicherweise hält die offizielle Libratone-App noch eine Bluetooth-Verbindung offen.“
- Handlungsschritte:
  1. Offizielle Libratone-App vollständig schließen.
  2. Ohrhörer aus dem Case nehmen.
  3. Verbindung erneut versuchen.
  4. Falls weiterhin erfolglos: Diagnosebericht öffnen/exportieren.

Technische Details bleiben einklappbar sichtbar. Die UI darf nicht behaupten, dass die offizielle App sicher die Ursache ist; sie ist ein möglicher Konflikt, der geprüft werden sollte.

## 6.8 Fehler- und Recovery-Matrix

| Fehlerfall | Erwartetes Verhalten |
|---|---|
| Bluetooth am Telefon deaktiviert | Erklärung und Android-Einstellungsaktion, falls verfügbar |
| Gerät nicht erreichbar | Zustand „Nicht verbunden“, Retry anbieten |
| RFCOMM-Socket geschlossen/Timeout | Persistente Fehlermeldung, Logs und Troubleshooting |
| Offizielle App hält Verbindung | Als mögliche Ursache erklären, nicht als Gewissheit |
| Gerätekommando abgelehnt | Letzten bestätigten Wert anzeigen, Aktion als fehlgeschlagen markieren |
| Timeout bei Moduswechsel | Kein falsches Erfolgssignal; erneute Statusabfrage |
| Case-Wert nicht lesbar | Letzten bekannten Wert mit Zeit oder „Nicht verfügbar“ |
| Hintergrunddienst gestoppt | Status und Berechtigungs-/Systemhinweis |
| Benachrichtigungsberechtigung verweigert | App-Funktion bleibt nutzbar; Statusbenachrichtigung als eingeschränkt anzeigen |
| Datenbankmigration schlägt fehl | Keine stillschweigende Datenlöschung; Recovery-/Backupstrategie |
| Leere Verlaufshistorie | Kompakter Empty State |
| Teilweise verfügbare Daten | Verfügbare Werte anzeigen, fehlende separat kennzeichnen |

---

