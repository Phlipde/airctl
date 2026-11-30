# Lesetest 2026-11-30 (S25, Debug → Roh senden per adb)

Nur lesende Befehle, Hersteller-App gestoppt. Namen, MACs und Seriennummern hier bewusst weggelassen.

## Gruppe A – bestätigte Lesebefehle

| Befehl | Antwort | Passt zu PROTOCOL.md |
|---|---|---|
| `0301` Firmware | `80 00 01 15 · 01 00 01 15 · 00 00 00 3C` | ja (277/277/60) |
| `0302` Seriennummer | 27 B ASCII | ja |
| `0303` Akku | `64 4E 5A` → später `62 4E DA` (Case lädt) | ja |
| `0304` Tragezustand | `80 12 00 01 22 08` | ja (links Case, rechts Ohr); danach `0x03D3` beim Herausnehmen |
| `0305` EQ-Liste | `00 09 0A` | ja (kein `0D`) |
| `030A` Case | `5A 01` | ja (90 %, Deckel offen) |
| `0184` EQ | `00 00 00 00 00` | ja (Natürlich) |
| `0188` Trageerkennung | `01` | ja |
| `01A0` ANC | `03 00 00 00 64 05` | ja (ANC Stärke 0) |
| `01A1` Gesten | 4× 3 B | ja |
| `01A6` Optimiertes Laden | `01` | ja |
| `033B` Gesten-Fähigkeiten | Masken `001B20FC`/`001B20FE` | ja |
| `0344 001F` Geräteliste | 2 Einträge | ja |
| `035F` Gitter-Zähler | `03 5E` (≈ 144 h) | ja |
| `0362` Multipoint | `01` | ja |

## Gruppe B – Start-Lesebefehle der Hersteller-App

| Befehl | Antwort | Ergebnis |
|---|---|---|
| `0300` Protokollversion | `10` | neu dokumentiert |
| `0309` Adressen | 2× `Seite MAC` | gleiche MAC für beide Ohrhörer |
| `0337` ALL_INFO | 41 B | Firmware, Akku, Status, Adressen erkannt; 5 Bytes offen |
| `033A` Seriennummern | 4× ASCII, `_`-getrennt | alle gleich |
| `0342` Geräteliste ohne MAC | `01` + Namen | 1. Byte offen |
| `0197` ANC alt | keine Antwort | nicht genutzt |

## Gruppe C – nicht gesendet

Unbekannte IDs (`0180`–`01A3`, `0306`–`0359` aus der Namensliste): Nutzer hat den Test abgebrochen, nicht nötig.
