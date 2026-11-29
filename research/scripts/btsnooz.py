"""Convert the BTSNOOP_LOG_SUMMARY block of `adb shell dumpsys bluetooth_manager` into a btsnoop file.

Samsung does not ship btsnoop_hci.log in bugreports; the Bluetooth service keeps a compressed
ring buffer of recent packets (btsnooz) instead.
Finding 2026-11-29 (Galaxy S25, Android 17): the buffer holds only HCI commands/events, no ACL data,
so it is useless for GAIA payloads. Kept for HCI-level questions (connections, SDP timing).

  python -I btsnooz.py <dumpsys.txt> <out.log>
"""
import base64
import struct
import sys
import zlib

BEGIN, END = "--- BEGIN:BTSNOOP_LOG_SUMMARY", "--- END:BTSNOOP_LOG_SUMMARY"
EPOCH_DELTA = 0x00DCDDB30F2F8000
HCI_TYPE = {0x20: 1, 0x10: 4, 0x11: 2, 0x21: 2, 0x12: 3, 0x22: 3, 0x17: 5, 0x2D: 5}


def extract_b64(text):
    lines, inside = [], False
    for line in text.splitlines():
        if line.startswith(BEGIN):
            inside = True
        elif line.startswith(END):
            break
        elif inside:
            lines.append(line.strip())
    if not lines:
        raise ValueError("no BTSNOOP_LOG_SUMMARY block")
    return "".join(lines)


def convert(b64, out):
    raw = base64.standard_b64decode(b64)
    version = raw[0]
    if version not in (1, 2):
        raise ValueError(f"unknown btsnooz version {version}")
    last_ts = struct.unpack_from("<q", raw, 1)[0]
    data = zlib.decompress(raw[9:])
    hdr = 9 if version == 2 else 7
    recs, off, total_delta = [], 0, 0
    while off + hdr <= len(data):
        if version == 2:
            length, pkt_len, delta, typ = struct.unpack_from("<HHIB", data, off)
        else:
            length, delta, typ = struct.unpack_from("<HIB", data, off)
            pkt_len = length
        body = data[off + hdr:off + hdr + length - 1]
        off += hdr + length - 1
        total_delta += delta
        recs.append((pkt_len, body, delta, typ))
    unix_ms = last_ts - total_delta
    with open(out, "wb") as f:
        f.write(b"btsnoop\0" + struct.pack(">II", 1, 1002))
        for pkt_len, body, delta, typ in recs:
            unix_ms += delta
            payload = bytes([HCI_TYPE.get(typ, 0)]) + body
            received = 1 if typ & 0x10 and not typ & 0x20 else 0
            flags = received | (2 if HCI_TYPE.get(typ) in (1, 4) else 0)
            f.write(struct.pack(">IIIIq", pkt_len + 1, len(payload), flags, 0, unix_ms * 1000 + EPOCH_DELTA))
            f.write(payload)
    return len(recs)


if __name__ == "__main__":
    text = open(sys.argv[1], encoding="utf-8", errors="replace").read()
    print(convert(extract_b64(text), sys.argv[2]), "records")
