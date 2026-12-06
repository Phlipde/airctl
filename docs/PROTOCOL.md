# Libratone AIR+ 3 – Steuerprotokoll

Status je Aussage: **bestätigt** (im Mitschnitt gesehen) · **aus Code** (nur im dekompilierten Code) · **Vermutung**.
Eigene Beschreibung, kein kopierter Herstellercode. Belege nennen Klassen aus `research/decompiled/` (lokal, gitignored).

## Quelle
- Offizielle App `com.libratone` v8.3.1 (versionCode 831), base.apk vom Nutzer-Handy, jadx 1.5.7.

## Modelle
| Aussage | Status | Beleg |
|---|---|---|
| Zwei Varianten: `AIRPLUS3` (interne Typ-ID 32; Farben schwarz/weiß/pink/grün) und `AIRPLUS35141` („AIR+ 3S“, Typ-ID 42; grau) | aus Code | `v3/enums/SpeakerType`, `SpeakerModel`, `DeviceAirResModel` |
| Beide nutzen **Qualcomm GAIA**, nicht Airoha (Airoha nur AIRLITE, AIR2A, AIRBLADES_A, TRACKLITE, BOAT, TRACKPLUS2) | aus Code | `AbstractSpeakerDevice.isAirohaEarbuds/isAirohaHeadset/isAirPlus3Series` |
| Protokollwahl nach SDP-UUIDs: Airoha → GAIA v2 (`GAIA_UUID`/`AIR_UUID`…) → **GAIA v3** (`GAIA_V3_UUID` oder `0000eb07-d102-11e1-9b23-00025b00a5a5`) → Cute → SPP. Ohne UUIDs: Name enthält „Air+ 3“ → v3 | aus Code | `BluetoothDeviceExtKt.getLbtProtocolType`, `checkGaia`, `checkGaiaV3` |
| Nutzer-Gerät heißt „Libratone AIR+ 3“ (nicht 3S) und meldet `eb04`, `eb05`, `eb06`, `eb07`-`d102-11e1-9b23-00025b00a5a5` + AudioSink/Avrcp/Handsfree, **kein** `1101` (SPP) und kein v2-`eb03` → App wählt **GAIA v3** | bestätigt (Geräte-UUIDs via `dumpsys bluetooth_manager`) + aus Code | 2026-11-29 |

## Transport
Zwei Wege, die App nimmt je nach Verbindungszustand einen davon (`LSSDPNode.protocol`: 2 = Classic/SPP, 5 = BLE).

| Aussage | Status | Beleg |
|---|---|---|
| **Classic:** App öffnet RFCOMM mit Standard-SPP-UUID `00001101-0000-1000-8000-00805F9B34FB` | aus Code | `BluetoothDeviceExtKt.getSppUUID` (GAIA-Geräte → `SPP_UUID`), `BTService` ReadThread |
| Offizielle App spricht mit dem AIR+ 3 über **RFCOMM (Classic)**, Serverkanal **1** (DLCI 3), nicht über BLE | **bestätigt** | Mitschnitt Pixel 7a, 2026-11-29 (L2CAP PSM 3, alle GAIA-Rahmen auf DLCI 3) |
| Welche SDP-UUID die App für Kanal 1 auflöst, ist nicht ausgewertet (Gerät listet `1101` nicht, Verbindung klappt trotzdem). Unsere App: `1101` versuchen, dann `0000eb07-d102-11e1-9b23-00025b00a5a5` | Vermutung | Geräte-UUIDs |
| SDP-Kennungen GAIA v3 (zur Erkennung): `a5a5005b-0200-239b-e111-02d107eb0000` / `0000eb07-d102-11e1-9b23-00025b00a5a5` | aus Code | `BlueToothUtil.GAIA_V3_UUID` |
| **BLE:** GATT-Service `00001100-d102-11e1-9b23-00025b00a5a5`, Command (write) `00001101-…`, Response (notify) `00001102-d102-11e1-9b23-00025b00a5a5` | aus Code | `BlueToothUtil.UUID_GAIA_BLE_*`, `GaiaBleCommandController` |
| Plan für unsere App: zuerst **RFCOMM** (kein Scan, keine Standort-Berechtigung, Earbuds sind ohnehin gekoppelt) | Entscheidung | – |
| Offizielle App muss gestoppt sein, sonst ist der RFCOMM-Kanal belegt | Vermutung | Plan |

## Rahmenformat (GAIA v3 über RFCOMM)
```
FF  03  FL  LN  VV VV  CC CC  [Payload …]  [CS]
SOF Ver Flg Len Vendor Command             Checksum (nur wenn Flag 0x01)
```
| Feld | Inhalt | Status |
|---|---|---|
| SOF | `0xFF` | aus Code (`rfcomm/Format`, `RfcommFormatter`) |
| Version | `0x03` (App sendet immer Version 3 → keine Längenerweiterung, Payload max. 254 B) | aus Code |
| Flags | Bit0 = Checksumme, Bit1 = Längenerweiterung; App sendet `0x00` | aus Code |
| Länge | 1 Byte = **Payload-Länge** (ohne Vendor/Command) | aus Code (`Format.getPayloadLength`: Inhalt − 4) |
| Vendor | UINT16 big-endian, Libratone = `0x034B` (843); Qualcomm v3 = `0x001D` | aus Code (`GAIA.VENDOR_LIBRATONE`, `BytesUtils` BE) |
| Command | UINT16 BE: `Feature(7 Bit) << 9 \| Typ(2 Bit) << 7 \| Befehl(7 Bit)` | aus Code (`V3Command`) |
| Typ | 0 = Command, 1 = Notification, 2 = Response, 3 = Error | aus Code (`V3PacketType`) |
| Checksumme | XOR über alle vorherigen Bytes | aus Code |
| **BLE:** GATT-Wert = derselbe Inhalt **ohne** die 4 Kopfbytes `FF 03 FL LN`, also `VV VV CC CC Payload` | aus Code | `GaiaBleCommandController.writeCommand2Air3` (`drop(4)`) |
| GAIA v2 (andere Modelle): `FF 01 …`, Command-Feld = rohe v2-Nummer. Für AIR+ 3 nicht erwartet | aus Code | `GaiaPacketBREDR` |
| SOF `FF`, Version `03`, Flags `00` (keine Checksumme), Länge = Payload-Länge, Vendor `034B`, Command-Bitaufbau inkl. Typ 0–3 | **bestätigt** | Mitschnitt: ~480 Rahmen in beide Richtungen fehlerfrei dekodiert (`snoop_gaia.py`) |
| v2→v3-Umrechnung (`feature = (v2>>7)<<3`) | **bestätigt** | Mitschnitt: alle Befehls-IDs passen zu den App-Namen und Aktionen |

### Umrechnung der Libratone-Befehlsnummern (v2 → v3)
Die App kennt intern 16-Bit-„v2“-Nummern (Liste unten) und rechnet sie um (`BTCommandToPacket.convertV2ForV3Rfcomm`):
- `feature = (v2 >> 7) << 3`, `befehl = v2 & 0x7F`, Typ = Command
- Rückweg für Antworten: `v2 = befehl + (feature << 4)` (`V3Packet.getCommandV2`)

Daraus: v2 `0x01xx` (< 0x180) → Feature `0x10`, v2 `0x018x–0x01FF` → Feature `0x18`, v2 `0x03xx` (< 0x380) → Feature `0x30`.

### Antworten
| Aussage | Status | Beleg |
|---|---|---|
| Antwort = gleicher Befehl mit Typ 2 (Command-Feld + `0x0100`), Notification Typ 1 (+ `0x0080`), Error Typ 3 | **bestätigt** | Mitschnitt |
| Auf der Leitung hat die Antwort-Payload **kein** Statusbyte; die Daten beginnen sofort (die App fügt `0x00` erst intern ein) | **bestätigt** | Mitschnitt (z. B. Akku-Antwort `64 64 32`) |
| Schreibbefehle werden mit leerer Response quittiert | **bestätigt** | Mitschnitt (`0x0120`, `0x0104`, `0x0121`, `0x0126`) |
| Nicht unterstützte Befehle: Error-Typ mit 1 Byte Code (`01`, `06` gesehen) | **bestätigt** | Mitschnitt (`0x030A` → `06`, `0x0358`/`0x0352`/`0x019A`/`0x0199` → `01`) |
| Die App sendet mehrere Befehle direkt hintereinander, ohne auf Antworten zu warten | **bestätigt** | Mitschnitt (Startsequenz) |
| Pakete mit anderem Vendor werden nur geloggt | aus Code | ebd. |

## Handshake / Authentifizierung
| Aussage | Status | Beleg |
|---|---|---|
| Kein Handshake: nach `connect()` direkt Lese-/Schreib-Thread | aus Code + Mitschnitt (nur normale GET-Befehle zu Beginn gesehen) | `BTService` ReadThread |

## BLE-Werbung (Akku + Deckel ohne Verbindung)

Status: **aus Code** (Hersteller-App 8.3.1: BLE-Scan während die App offen ist, Parser für Earbud-Protokoll „V1“), am S25 **bestätigt** (2026-12-04: Akku links, rechts und Case kamen vor der Steuerverbindung und stimmten danach überein; Deckel-Meldung nicht einzeln geprüft). Eigene Umsetzung: `protocol/BleAdvert.kt`, `transport/BleScanner.kt`.

- Herstellerdaten (AD-Typ `FF`) mit Firmen-ID `0x034B` (dieselbe wie der GAIA-Vendor; als Rohbytes `4B 03`).
- Nutzdaten nach der Firmen-ID: `TT FF FF MM MM MM LL RR CC SN[10]`
  - `TT` Typ: `04`/`06` = Earbud-Protokoll V1 (AIR+ 3); andere Werte = Lautsprecher, ältere AIR+, WLAN-Geräte.
  - `FF FF` Flags, u16 little-endian: `0x0001` Kopplungsmodus, `0x0004` links vorhanden, `0x0008` rechts vorhanden, `0x0010` Case-Daten gültig, `0x0020` links im Case, `0x0040` rechts im Case, `0x0080` Deckel offen, `0x0100` klassisches BT verbunden, `0x0200` BLE verbindbar, `0x0400` SPP verbindbar, `0x1000` Case lädt.
  - `MM MM MM` letzte drei Bytes der Earbud-MAC (vorwärts) → Zuordnung zum gekoppelten Gerät.
  - `LL`/`RR`/`CC` Akku wie `0x0303`: Bit 7 = lädt, Rest = Prozent; Case-Wert nur bei Flag `0x0010` und > 0 (Hersteller-App nimmt „Case lädt“ aus Flag `0x1000`).
  - `SN` Seriennummer (10 Byte, codiert).
- Nutzen: Case-Wert ist hier **aktuell**, auch wenn beide Buds draußen sind (die Steuerverbindung meldet dann nur den alten Wert, siehe Case-Akku). Deckel offen/zu ohne Verbindung.
- Berechtigung: `BLUETOOTH_SCAN` mit `neverForLocation`; Filter auf Firmen-ID im Bluetooth-Chip; nur solange die App sichtbar ist.
- Zu prüfen am S25: kommen Werbungen bei offenem Deckel, passen Typ, MAC-Zuordnung, Werte (Vergleich mit `0x0303`), endet die Werbung beim Schließen.

## Befehle

### Im Mitschnitt bestätigt (Pixel 7a, Libratone 8.3.1, Firmware-Antwort `80 00 01 15 01 00 01 15 00 00 00 3C`)
Aktionen per Bildschirmvideo zeitlich zugeordnet (±2 s). Nur Bytes, keine personenbezogenen Daten.

**Akku** – `GET 0x0303`, App sendet 4 Byte Unix-Zeit (BE) mit. Antwort 3 Byte: links, rechts, Case; Bit7 = lädt, Bit0–6 = %. Gesehen: `64 64 32` = 100/100/50 % (passt zur App-Anzeige). **bestätigt**

**ANC / Klangmodus** – `SET 0x0120` (SET_ANCV3), 5 Byte: `MM 00 00 LL 64`
| Byte | Bedeutung | Status |
|---|---|---|
| MM | Modus: `01` = Transparenz/Umgebung, `03` = Geräuschreduzierung, `06` = Sport/Laufen | **bestätigt** |
| LL | ANC-Stärke 0–100 (`00` = „Minimum“, `64` = „Maximal“; Stufen dazwischen sind nur App-Beschriftung des Reglers) | **bestätigt** |
| Byte 2, 3 = `00`, Byte 5 = `64` | immer so gesendet, Bedeutung offen | Vermutung |
- Lesen: `GET 0x01A0` → 6 Byte `MM 00 00 LL 64 05` (6. Byte offen). **bestätigt**
- Earbuds melden Moduswechsel unaufgefordert: Notification `0x03F7` mit denselben 6 Byte. **bestätigt** (einmal kam `01 00 00 00 64 05`, Ursache offen)
- Beim Ziehen des Reglers sendet die App viele `SET 0x0120` kurz hintereinander.
- S25 2026-12-01: Zwischenwert `30` (48 %) wird übernommen (später `GET 0x01A0` → `03 00 00 30 64 05`). Eine Stärkeänderung zeigt `GET` erst nach >200 ms und <1,2 s; davor kommt noch der alte Wert. **bestätigt** (zweimal gesehen). App liest deshalb bei Abweichung einmal nach 1 s nach.
- Beim Moduswechsel (z. B. Transparenz → ANC mit `LL = 64`) behalten die Earbuds ihre gespeicherte Stärke (`30` blieb), das gesendete `LL` wird ignoriert; im Transparenzmodus meldet `GET` dabei die gespeicherte Stärke mit (`01 00 00 30 64 05`), nicht immer `00`. **bestätigt** (einmal gesehen). App prüft beim Moduswechsel nur den Modus.
- Es gibt keinen Aus-Modus: Hersteller-App kennt nur 1/3/4/5/6/7 (AIR+ 3: 1, 3, 6). Test 2026-11-30: `SET 0x0120 00 00 00 00 64` → leere Response (OK), aber die nächste `0x03F7` meldet weiter `01` (Transparenz), nie `00` → Wert wird ignoriert. **bestätigt** (einmal getestet). Unsere App nutzt als „Aus“ `03 00 00 00 64` (ANC, Stärke 0).

**EQ / Klang-Presets** – `SET 0x0104` (SET_CURRENT_EQ), 1 Byte Preset-ID
| ID | App-Preset | Status |
|---|---|---|
| `00` | 1 „natürlich/neutral“ | **bestätigt** |
| `09` | 2 „kräftiger Bass“ | **bestätigt** |
| `0A` | 3 „klarer Gesang“ | **bestätigt** |
| `0D` | eigener EQ „Custom sound effects“ (Voicing `V113` CUSTOMEQ; IDs = Voicing-Nummer − 100: V100 `00`, V109 `09`, V110 `0A`, V113 `0D`); steht in der Liste `GET 0x0305` | **aus Code** |

**Eigener EQ (Bass/Höhen)** – **bestätigt** (S25, 2026-12-06: zurückgelesen und hörbar, Bass +3 klar anders als Natürlich). Herkunft: `LSSDPNode.setVoicing4Custom`: Nur Airoha-Geräte (`isSupportLbtMsgNew` = `isAirohaDevice`: AIR Lite, AIR 2A, Blades A, Track Lite/2) bekommen 1 Byte; AIR+ 3 ist keins und bekommt `set(518, [0D, Bass, Höhen])` → GAIA V3 `SET 0x0104` mit 3 Byte (`BTCommandToPacket.cmd2GaiaPut`, Fall 518).
- Test: Beim App-Start meldete `0x0184` einmal `0D FE 01 …` (eigener EQ −2/+1); `0104 0D FF 01` wurde übernommen (nach Neuverbindung `0D FF 01`). Kurz danach meldeten die Earbuds von selbst `00 00 00 00 00`; seitdem werden `0104 0D FE 01` und `0104 0D` mit OK quittiert, aber ignoriert (Preset bleibt `00`). Die EQ-Liste enthält `0D` nicht (`00 09 0A`).
- 2026-12-06: `0104 0D 01 00` → `0x0184` `0D 01 00 00 00`, dann `0D 01 02`; Wechsel auf Natürlich → `00 01 02` (Earbuds behalten Bass/Höhen hinter dem Preset), zurück auf Eigener → `0D 01 02`; 30 s stabil. Liste `0x0305` dabei `00 09 0A` (ohne `0D`) – die Liste sagt also nichts über Annahme. Frühere Rücksprünge auf `00 00 00 00 00` nicht wieder gesehen.
- App: „Eigener“ immer wählbar (Nutzerwunsch 2026-12-02), Bogenregler wie Hersteller-App (`EffectViewNewProgress`: 2 × 100°-Bogen, 7 Rasten à 16,7°, links Bass, rechts Höhen, +3 oben); kein Hinweis „experimentell“ (Wirkung hörbar bestätigt).
- Setzen: `SET 0x0104` mit 3 Byte `0D BB HH`: Bass, Höhen als vorzeichenbehaftete Bytes, Stufen −3 … +3 (`FD`…`03`)
- Lesen: `GET 0x0184` → bei AIR+ 3 ≥ 5 Byte `Preset Bass Höhen ?? ??`; Byte 1/2 = gespeicherte Bass/Höhen-Stufe (gesehen bisher nur `09 00 00 00 00`)
- Die „Custom EQ“-Debugseite der App (`DeviceDebugCustomEqActivity`) ist etwas anderes: Werkzeug, das Filterkoeffizienten aus einer Server-Konfiguration über `SET 0x0122` (DEVICE_TEST, Sub-IDs 8/12) schreibt – bleibt gesperrt.
- Lesen: `GET 0x0184` → `00 FE 01 00 00` (1. Byte = aktuelles Preset, Rest offen). **bestätigt** (1. Byte), Rest Vermutung

**Tipp-Belegung** – `SET 0x0121` (SET_GESTURE_V2), 3 Byte: `Seite Tipp Aktion`
| Feld | Werte | Status |
|---|---|---|
| Seite | `01` = links, `02` = rechts | **bestätigt** |
| Tipp | `02` = Doppeltipp, `03` = Dreifachtipp | **bestätigt** |
| Aktion | `02` = Play/Pause, `04` = Lautstärke −, `05` = Vorheriger Titel, `06` = Nächster Titel, `14` = Modusschalter „Noise Cancelling ↔ Sport“ | **bestätigt** |
| Aktion (aus App-Enum `GestureEnum`, Index = Aktions-ID) | `01` Aus · `03` Lautstärke + · `07` Sprachassistent · `0D` Gerät wechseln (2/3 Geräte) · `10` Modus Sport↔Transparenz · `11` Modus Transparenz↔ANC · `13` Modus Transparenz↔ANC↔Sport (Beschriftung Vermutung) | aus Code; alle bestätigten IDs (02/04/05/06/14) stimmen mit dem Enum überein |
| `GET 0x033B` (GESTURE_CAPABILITY_V2): je Taste 6 Byte `Seite Tipp Maske(UINT32 BE)`; Bit n gesetzt = Aktion n erlaubt. AIR+ 3: Doppeltipp `0x001B20FC`, Dreifachtipp `0x001B20FE` (nur Dreifach erlaubt `01` Aus – passt zur App-Liste im Video) | **bestätigt** (Bytes) + aus Code (Bedeutung) |
- Lesen: `GET 0x01A1` → Liste von 3-Byte-Einträgen, z. B. `01 02 02 01 03 14 02 02 06 02 03 06`. **bestätigt**
- `GET 0x033B` (GESTURE_CAPABILITY_V2) liefert die erlaubten Aktionen je Taste (Format offen).

**Optimiertes Laden** – `SET 0x0126` (SET_SWITCHER_BAT_PROTECT): `01` an, `00` aus; lesen `GET 0x01A6` → `00`/`01`. **bestätigt**. Wirkung laut Hersteller-App-Text (2026-12-01, vom Nutzer): Earbuds laden im Alltag nur bis 80 %, voll erst nach sehr tiefer Entladung; gedacht für häufige kurze Nutzung. Gilt laut Text für die Earbuds (Case nicht erwähnt). Am Gerät nicht gemessen.

**Multipoint / Geräteliste** – Achtung, enthält Gerätenamen und MAC-Adressen
- `GET 0x0344` (Payload `00 1F`) → Liste der gekoppelten Geräte mit Namen und MAC; `GET 0x0342` ohne MAC. **bestätigt** (Format im Detail offen)
- `GET 0x0362` (MULTICONNECT_SWITCH) → `01`. **bestätigt**
- Farbe am Case: `SET 0x0351`, Payload = komplette Liste `{MAC[6] Farbe}*` aller Geräte (Mitschnitt: Farben von Pixel/iPad getauscht). Farben sind je Gerät eindeutig; `01` Orange, `02` Blau, `03` Gelb, `04` Pink, `05` Türkis (Farbwerte der offiziellen App). **bestätigt** 2026-11-30 mit unserer App (iPad `03` → `05`, nach Neuverbinden gelesen, zurück auf `03`).
- Gerät entfernen: `SET 0x0343`, Payload = 6 Byte MAC → leere Response, Gerät verschwindet aus `0x0344` (Mitschnitt). **bestätigt** (nur Mitschnitt; in unserer App nicht ausgeführt). Auf Wunsch des Nutzers (2026-11-30) freigegeben – Ausnahme von „kein Entkoppeln“, nur mit Rückfrage, nicht für das aktive Gerät.
- „Mit Gerät verbinden“ im Geräteschalter: `SET 0x0345` (SET_SWITCH_CONNECTED_DEVICE), Payload = 6 Byte MAC des Zielgeräts → leere Response (OK) nach ~0,7 s; ~2,5 s später `0x0346` mit `{MAC[6] Zustand}*` für alle gekoppelten Geräte plus neue `0x0344`. **bestätigt** 2026-11-30 am S25 (Multipoint an, S25 aktiv, Laptop verbunden → Pixel 6a verbinden: Pixel `03`, Laptop `01`, S25 bleibt `07` – die Earbuds halten 2 Geräte, das nicht aktive wird ersetzt).
- Multipoint an/aus: `SET 0x0361` `01`/`00` → OK; `GET 0x0362` liest danach `00`/`01`. **bestätigt** 2026-11-30. Bei aus meldet das aktive Gerät `03` statt `07`; nach an verbindet sich ein vorher gekoppeltes zweites Gerät (Pixel) von selbst wieder.
- Wechsel zu einem Gerät, das nicht antwortet (Windows-Laptop): `0x0345` OK, das bisherige zweite Gerät wird getrennt, Ziel geht kurz auf `02` und zurück auf `01` (~50 s). Windows nimmt den eingehenden Verbindungsaufbau nicht an → am Laptop selbst verbinden. **bestätigt**
- Quelle für 0x0345 im Code: (`Air3DeviceManagementFragmentDialog.sendCommand`, `BTCommandToPacket`); im Pixel-Mitschnitt nicht über RFCOMM gesehen – die App schickt Geräteliste-Befehle teils über BLE (`GaiaBleCommandController.cmdList`).

### Mit eigener Debug-Konsole bestätigt (Galaxy S25, 2026-11-29)
- RFCOMM-Verbindung aus eigener App klappt (UUID-Reihenfolge `1101` → `eb07`; welche griff, ist nicht geloggt). **bestätigt**
- **Nach dem Verbinden senden die Earbuds unaufgefordert** eine Serie von Responses (Seriennummer, ANC `0x01A0`, `0x01A5`, Firmware, Status `0x0304`, `0x030A`, Notification `0x03D5`, Akku), ohne dass wir etwas angefragt haben. **bestätigt**
- Akku-Responses kommen auch später unaufgefordert (bei Änderung). Ladebit bestätigt: `E4` = 100 % lädt (Earbud im Case). **bestätigt**
- Alle Schreib-Presets (`0x0120` Transparenz/ANC max/ANC min/Sport, `0x0104` `00`/`09`/`0A`) → leere Response = OK. **bestätigt**
- `GET 0x0305` lieferte mal `00 09 0A`, mal `00 09 0A 0D` – Preset `0D` ist Bedeutung offen und wird in der App nicht angeboten.
- `GET 0x0184` lieferte `00 00 00 00 00` (1. Byte = Preset `00`). **bestätigt**
- Im Transparenzmodus melden die Earbuds Stärke `00`, auch wenn `64` gesendet wurde. **bestätigt**
- Einmal „Verbindung getrennt“ ohne Zutun der App; Ursache offen (Earbud ins Case? Multipoint-Wechsel?).

**Geräteliste `0x0344`** (Antwort, auch unaufgefordert bei Änderungen) – **bestätigt**
```
00  { LL  Name[LL-8]  MAC[6]  Zustand  Farbe }*
```
- `LL` = Länge des Eintrags ohne das Längenbyte (Name + 6 + 2)
- Zustand: `01` bekannt/nicht verbunden, `02` verbindet, `03` verbunden, `07` verbunden + aktive Audioquelle (Bit `04`). **aus Code** (`Air3DeviceManagementFragmentDialog`: 3 = „verbunden“, 2 = Verbindungsaufbau) + **bestätigt** (nach Wechsel `01` → `03`)
- Farbe: LED-Farbindex `01`–`05` (passt zu den Farben in der App-Geräteliste)
- `0x0346` (SWITCH_CONNECTED_DEVICE_RESULT) kommt unaufgefordert: `MAC[6] Zustand`. **bestätigt**
- **Tragezustand** `0x0304` (CURRENT_STATE, 6 Byte = 2 Gruppen) und Notification `0x03D3` (eine Gruppe bei Änderung): Gruppe = `Seite Hi Lo`, Seite `01` = rechts, sonst links (gesehen `80`); Status = `Hi<<8|Lo`, Bits: `0x2000` im Ohr, `0x1000` im Case, `0x0200` spielt, `0x0010` Telefonat, `0x0008` hält die Verbindung zum Handy. **aus Code** (`LSSDPNode.setAirStatus`) + **bestätigt** (Werte passen: `80 10 08 01 10 00` beide im Case, `80 20 08 01 20 00` beide im Ohr, App-Anzeige „im Ohr“ am S25 korrekt).

**Weitere Funktionen der offiziellen App (Abgleich 2026-11-30, Mitschnitt + Code)**
| Funktion | Befehle | Stand bei AIR+ 3 |
|---|---|---|
| Trageerkennung (Auto-Pause beim Herausnehmen) | `GET 0x0188` → `01`; `SET 0x0108` `00`/`01` | lesen + setzen **bestätigt** (S25, 2026-11-30: `SET 0x0108 00` → `GET` `00`, zurück auf `01`) |
| Mikrofongitter reinigen (Erinnerung) | `GET 0x035F` → `03 3A` = u16 Nutzungszeit in 10-min-Einheiten (826 ≈ 138 h); App erinnert ab 240 h; Zurücksetzen `SET 0x035E` ohne Payload | lesen **bestätigt**, Bedeutung + Reset **aus Code** |
| ANC „Auto“ (adaptiv, Modus `07`) | `SET 0x0120 07 00 00 64 64` | Wert **bestätigt** (S25, 2026-11-30): OK, `GET 0x01A0` meldet `07 00 00 64 64 05`, auch nach 15 s noch (anders als `00`, das ignoriert wird). Ob die Earbuds wirklich adaptiv regeln, ist nicht gehört/geprüft. Code: nur Variante „AirPlus35141“ |
| Case-Deckel | `0x030A` Response / `0x03D4` Notification: `Case-Akku Deckel` (`01` = offen); S25-Log `32 01` = 50 %, offen; 2026-11-30 `28 01` = 40 %, offen; Notification `0x03D4` `28 00` beim Schließen gesehen (Deckel zu) **bestätigt**; manchmal Fehler `06` | Format **aus Code** (`BTService` 778/84), Wert **bestätigt** |
| Earbud-Farbe | aus Seriennummer (`0x0302`, `getColorFromSN_newRule`, Kopf „600“) | **aus Code** |
| aptX an/aus `0x0199`/`0x0119`, Passform-Erkennung `0x019A`, Hinweis bei neuem Gerät `0x0358`, `0x0352` | – | Earbuds antworten mit Fehler `01` → nicht unterstützt **bestätigt** |
| Anrufe zuerst `0x018C`/`0x010C` | – | keine Antwort im Mitschnitt |
| Test-/Upgrade-Funktionen (`0x01A5` Experience, `0x035C`/`0x035D` Trial, `0x019D` Scrap, `0x019F` OTA-Flag) | – | Hersteller-intern, nicht übernehmen |

**Weitere bei App-Start gelesene Befehle** (Antworten gesehen, Bedeutung teils offen): `0x0301` Firmware, `0x0302`/`0x033A` Seriennummer(n), `0x0304` CURRENT_STATE (`80 20 08 01 20 00`), `0x0337` ALL_INFO (Sammelantwort, enthält u. a. Firmware + Akku), `0x019F` (`00 00`), `0x01A5` (`01 00`), `0x019D` (`00`), `0x035C` (`00 00 00 18 00 00`), `0x035F` (`03 3A`), `0x0188` WEAR_DETECT (`01`), `0x0309` EARBUD_ADDR (enthält MACs).

**Lesetest 2026-11-30 am S25** (Gruppe A+B, Details `docs/phase0/lesetest.md`), alle **bestätigt** außer wo vermerkt:
- `0x0301` Firmware: 3 Gruppen `Seite 00 u16` – Seite `80` links, `01` rechts, `00` Case → 277 / 277 / 60.
- `0x0300` Protokollversion → `10`.
- `0x0309` Ohrhörer-Adressen: 2× `Seite MAC[6]` (`80`, `01`); beide Ohrhörer melden dieselbe MAC.
- `0x033A` alle Seriennummern: 4 ASCII-Seriennummern, mit `_` getrennt (hier alle gleich).
- `0x0342` Geräteliste ohne MAC: `?? {Länge Name}*`; 1. Byte `01` bei 2 Geräten → Bedeutung offen.
- `0x0337` ALL_INFO: `00` + Firmware (12 B) + `?? ??` + Akku (3 B) + `0x0304`-Status (6 B) + `?? ?? ??` + `0x0309`-Adressen (14 B); markierte Bytes offen.
- `0x0197` (ANC-Modus alt): keine Antwort, auch kein Fehler → bei AIR+ 3 nicht genutzt.
- `0x030A` erneut `Case-Akku Deckel` (`5A 01` = 90 %, offen), diesmal ohne Fehler.
Unaufgeforderte Notifications: `0x03D3`, `0x03D5`, `0x03F7` (ANC-Status), `0x03F8` – außer `0x03F7` Bedeutung offen.

### Beispiel-Rahmen (Prüfwerte für Unit-Tests, berechnet; Aufbau im Mitschnitt bestätigt)
| Zweck | v2 | v3-Command | Rahmen |
|---|---|---|---|
| Protokollversion lesen | `0x0300` | `0x6000` | `FF 03 00 00 03 4B 60 00` |
| Firmware-Version lesen | `0x0301` | `0x6001` | `FF 03 00 00 03 4B 60 01` |
| Seriennummer lesen | `0x0302` | `0x6002` | `FF 03 00 00 03 4B 60 02` |
| Akku lesen (App hängt Unix-Zeit 4 B BE an) | `0x0303` | `0x6003` | `FF 03 00 04 03 4B 60 03 tt tt tt tt` |
| ANC-Modus lesen | `0x0197` | `0x3017` | `FF 03 00 00 03 4B 30 17` |
| ANC v3 lesen | `0x01A0` | `0x3020` | `FF 03 00 00 03 4B 30 20` |
| aktueller EQ lesen | `0x0184` | `0x3004` | `FF 03 00 00 03 4B 30 04` |
| Gesten v2 lesen | `0x01A1` | `0x3021` | `FF 03 00 00 03 4B 30 21` |
| verbundene Geräte (mit MAC) | `0x0344` | `0x6044` | `FF 03 00 00 03 4B 60 44` |

### Akkustand – Antwort-Payload
| Aussage | Status | Beleg |
|---|---|---|
| 3 Bytes: links, rechts, Case; je Bit7 = lädt, Bit0–6 = Prozent | **bestätigt** (Werte), Ladebit aus Code | `BTService.parseInformation` + Mitschnitt |
| Case-Ladeflag erst ab Firmware ≥ 213 (AIR+ 3) bzw. ≥ 214 (3S) ausgewertet | aus Code | ebd. |
| 1-Byte-Variante (ein Wert, Bit7 = lädt) für andere Modelle | aus Code | ebd. |

### Lesende Befehle (v2-Nummer, Name aus der App) – aus Code, Payloads noch offen
`0x0300` PROTOCOL_VER · `0x0301` SW_VER · `0x0302` SERIAL_NUM · `0x0303` BATTERY_LEVEL · `0x0304` CURRENT_STATE · `0x0305` ALL_SUPPORT_EQ · `0x0306` WEAR_STATE · `0x0309` EARBUD_ADDR · `0x030A` CASE_STATE · `0x030B` TOUCH · `0x030C` ANC_DELTA · `0x0314` LED_LEVEL · `0x0318` PLAY_STATUS · `0x0324` VOICING · `0x0329` TWS_STATUS · `0x032B` TWS_CHANNEL · `0x032C` LED_ENABLE · `0x032E` SLEEP · `0x0331` LONG_FRIENDLY_NAME · `0x0334` NEW_FUNCTIONS · `0x0337` ALL_INFO · `0x033A` ALL_SN · `0x033B` GESTURE_CAPABILITY_V2 · `0x0342` CONNECTED_DEVICES_LIST · `0x0344` …_WITHMAC · `0x0352` SWCD_STATE · `0x0355` WEAR_COMPENSATION_STATUS · `0x0359` ANC_MAX_SWITCH · `0x0362` MULTICONNECT_SWITCH ·
`0x0180` FRIENDLY_NAME · `0x0181` COLOR · `0x0182` AUTO_PWROFF_TIME · `0x0183` DTAP_BEHAVIOR · `0x0184` CURRENT_EQ · `0x0188` WEAR_DETECT · `0x0189` ANC_LEVEL · `0x018A` CITYMIX · `0x018B` HUSH · `0x018D` MAX_ANC_LEVEL · `0x0194` TALK_THROUGH_ENABLE · `0x0195` TTAP_BEHAVIOR · `0x0197` ANC_MODE · `0x01A0` ANCV3 · `0x01A1` GESTURE_V2 · `0x01A3` FEATURES_CAP_AND_STATE

### Schreibende Befehle – aus Code, **nur nach Zustimmung testen**
`0x0104` SET_CURRENT_EQ · `0x0103` SET_DTAP_BEHAVIOR · `0x0115` SET_TTAP_BEHAVIOR · `0x0117` SET_ANC_MODE · `0x0109` SET_ANC_LEVEL · `0x0120` SET_ANCV3 · `0x0121` SET_GESTURE_V2 · `0x0114` SET_TALK_THROUGH_ENABLE · `0x032D` SET_LED_ENABLE · `0x0315` SET_LED_LEVEL · `0x0345` SET_SWITCH_CONNECTED_DEVICE · `0x0361` SET_MULTICONNECT_SWITCH · `0x0102` SET_AUTO_PWROFF_TIME

### Gesperrt – werden von unserer App nie gesendet
`0x0105` SET_FACTORY_RESET · `0x0107` SET_DFU_MODE · `0x011C` SET_PREOTA · `0x011F` CLEAN_OTA_FLAG · `0x0328` SET_TWS_UNGROUP · `0x0327` SET_TWS_CREATE · `0x0326` SET_TWS_WAIT_FOR_GROUP · `0x0100`/`0x0330` SET_(LONG_)FRIENDLY_NAME · `0x0101` SET_COLOR · `0x0122` SET_DEVICE_TEST · alle Qualcomm-Vendor-Befehle (PS-Keys, Upgrade)
