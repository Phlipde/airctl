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
| Das Gerät meldet `1101` nicht in seinen UUIDs → SDP-Suche nach `1101` könnte scheitern; dann wechselt die App auf BLE. Für unsere App zuerst `0000eb07-d102-11e1-9b23-00025b00a5a5` probieren, sonst `1101` | Vermutung | Geräte-UUIDs, `BlueToothUtil` Receiver (protocol 2 → 5) |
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

### Umrechnung der Libratone-Befehlsnummern (v2 → v3)
Die App kennt intern 16-Bit-„v2“-Nummern (Liste unten) und rechnet sie um (`BTCommandToPacket.convertV2ForV3Rfcomm`):
- `feature = (v2 >> 7) << 3`, `befehl = v2 & 0x7F`, Typ = Command
- Rückweg für Antworten: `v2 = befehl + (feature << 4)` (`V3Packet.getCommandV2`)

Daraus: v2 `0x01xx` (< 0x180) → Feature `0x10`, v2 `0x018x–0x01FF` → Feature `0x18`, v2 `0x03xx` (< 0x380) → Feature `0x30`.

### Antworten
| Aussage | Status | Beleg |
|---|---|---|
| Antwort = gleicher Befehl mit Typ 2 (Command-Feld + `0x0100`), Notification Typ 1 (+ `0x0080`), Error Typ 3 | aus Code | `BTService.parseGAIAPacketV3` |
| App setzt vor die Antwort-Payload ein Statusbyte `0x00` und wertet sie dann wie GAIA v2 aus | aus Code | `parseGAIAPacketV3` → `parseGAIAPacketCommon` |
| Pakete mit anderem Vendor werden nur geloggt | aus Code | ebd. |

## Handshake / Authentifizierung
| Aussage | Status | Beleg |
|---|---|---|
| Kein Handshake: nach `connect()` direkt Lese-/Schreib-Thread | Vermutung (im Code nichts gefunden) | `BTService` ReadThread |

## Befehle

### Beispiel-Rahmen (Prüfwerte für Unit-Tests, alle **aus Code** berechnet, noch nicht im Mitschnitt gesehen)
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
| 3 Bytes: links, rechts, Case; je Bit7 = lädt, Bit0–6 = Prozent | aus Code | `BTService.parseInformation` (Battery_Level, limit == 3) |
| Case-Ladeflag erst ab Firmware ≥ 213 (AIR+ 3) bzw. ≥ 214 (3S) ausgewertet | aus Code | ebd. |
| 1-Byte-Variante (ein Wert, Bit7 = lädt) für andere Modelle | aus Code | ebd. |

### Lesende Befehle (v2-Nummer, Name aus der App) – aus Code, Payloads noch offen
`0x0300` PROTOCOL_VER · `0x0301` SW_VER · `0x0302` SERIAL_NUM · `0x0303` BATTERY_LEVEL · `0x0304` CURRENT_STATE · `0x0305` ALL_SUPPORT_EQ · `0x0306` WEAR_STATE · `0x0309` EARBUD_ADDR · `0x030A` CASE_STATE · `0x030B` TOUCH · `0x030C` ANC_DELTA · `0x0314` LED_LEVEL · `0x0318` PLAY_STATUS · `0x0324` VOICING · `0x0329` TWS_STATUS · `0x032B` TWS_CHANNEL · `0x032C` LED_ENABLE · `0x032E` SLEEP · `0x0331` LONG_FRIENDLY_NAME · `0x0334` NEW_FUNCTIONS · `0x0337` ALL_INFO · `0x033A` ALL_SN · `0x033B` GESTURE_CAPABILITY_V2 · `0x0342` CONNECTED_DEVICES_LIST · `0x0344` …_WITHMAC · `0x0352` SWCD_STATE · `0x0355` WEAR_COMPENSATION_STATUS · `0x0359` ANC_MAX_SWITCH · `0x0362` MULTICONNECT_SWITCH ·
`0x0180` FRIENDLY_NAME · `0x0181` COLOR · `0x0182` AUTO_PWROFF_TIME · `0x0183` DTAP_BEHAVIOR · `0x0184` CURRENT_EQ · `0x0188` WEAR_DETECT · `0x0189` ANC_LEVEL · `0x018A` CITYMIX · `0x018B` HUSH · `0x018D` MAX_ANC_LEVEL · `0x0194` TALK_THROUGH_ENABLE · `0x0195` TTAP_BEHAVIOR · `0x0197` ANC_MODE · `0x01A0` ANCV3 · `0x01A1` GESTURE_V2 · `0x01A3` FEATURES_CAP_AND_STATE

### Schreibende Befehle – aus Code, **nur nach Zustimmung testen**
`0x0104` SET_CURRENT_EQ · `0x0103` SET_DTAP_BEHAVIOR · `0x0115` SET_TTAP_BEHAVIOR · `0x0117` SET_ANC_MODE · `0x0109` SET_ANC_LEVEL · `0x0120` SET_ANCV3 · `0x0121` SET_GESTURE_V2 · `0x0114` SET_TALK_THROUGH_ENABLE · `0x032D` SET_LED_ENABLE · `0x0315` SET_LED_LEVEL · `0x0345` SET_SWITCH_CONNECTED_DEVICE · `0x0361` SET_MULTICONNECT_SWITCH · `0x0102` SET_AUTO_PWROFF_TIME

### Gesperrt – werden von unserer App nie gesendet
`0x0105` SET_FACTORY_RESET · `0x0107` SET_DFU_MODE · `0x011C` SET_PREOTA · `0x011F` CLEAN_OTA_FLAG · `0x0328` SET_TWS_UNGROUP · `0x0327` SET_TWS_CREATE · `0x0326` SET_TWS_WAIT_FOR_GROUP · `0x0343` SET_REMOVE_CONNECTED_DEVICE · `0x0100`/`0x0330` SET_(LONG_)FRIENDLY_NAME · `0x0101` SET_COLOR · `0x0351` SET_DEVICE_COLOR · `0x0122` SET_DEVICE_TEST · alle Qualcomm-Vendor-Befehle (PS-Keys, Upgrade)
