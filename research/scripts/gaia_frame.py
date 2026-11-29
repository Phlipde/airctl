"""GAIA v3 RFCOMM frames for Libratone AIR+ 3 (see docs/PROTOCOL.md).

  python gaia_frame.py 0x0303            -> encode a Libratone v2 command number
  python gaia_frame.py --decode "FF 03 00 01 03 4B 61 03 55"
  python gaia_frame.py                   -> run self-check
"""
import sys

VENDOR_LIBRATONE = 0x034B
TYPES = {0: "command", 1: "notification", 2: "response", 3: "error"}


def v3_command(v2: int, ptype: int = 0) -> int:
    feature = (v2 >> 7) << 3
    return (feature << 9) | (ptype << 7) | (v2 & 0x7F)


def encode(v2: int, payload: bytes = b"", vendor: int = VENDOR_LIBRATONE) -> bytes:
    assert len(payload) <= 254, "version 3 frames carry at most 254 payload bytes"
    cmd = v3_command(v2)
    return bytes([0xFF, 0x03, 0x00, len(payload), vendor >> 8, vendor & 0xFF, cmd >> 8, cmd & 0xFF]) + payload


def decode(frame: bytes) -> dict:
    if len(frame) < 8 or frame[0] != 0xFF:
        raise ValueError("not a GAIA frame")
    flags, length = frame[2], frame[3]
    if flags & 0x02:
        raise ValueError("length extension not supported")
    if flags & 0x01:
        cs = 0
        for b in frame[:-1]:
            cs ^= b
        if cs != frame[-1]:
            raise ValueError("checksum mismatch")
    vendor = (frame[4] << 8) | frame[5]
    cmd = (frame[6] << 8) | frame[7]
    payload = frame[8:8 + length].hex(" ").upper()
    if frame[1] != 0x03:
        # GAIA v1/v2 frame: command field holds the raw v2 number (bit 15 = acknowledgement)
        return {"version": frame[1], "vendor": f"0x{vendor:04X}", "v2": f"0x{cmd:04X}", "payload": payload}
    feature, ptype, command = cmd >> 9, (cmd >> 7) & 0x3, cmd & 0x7F
    return {
        "version": frame[1],
        "vendor": f"0x{vendor:04X}",
        "type": TYPES[ptype],
        "feature": feature,
        "command": command,
        "v2": f"0x{command + (feature << 4):04X}",
        "payload": payload,
    }


def decode_ble(value: bytes) -> dict:
    """BLE GATT values carry the v3 content without the 4-byte RFCOMM header."""
    return decode(bytes([0xFF, 0x03, 0x00, len(value) - 4]) + value)


def _self_check():
    table = {
        0x0300: "FF 03 00 00 03 4B 60 00",
        0x0301: "FF 03 00 00 03 4B 60 01",
        0x0302: "FF 03 00 00 03 4B 60 02",
        0x0197: "FF 03 00 00 03 4B 30 17",
        0x01A0: "FF 03 00 00 03 4B 30 20",
        0x0184: "FF 03 00 00 03 4B 30 04",
        0x01A1: "FF 03 00 00 03 4B 30 21",
        0x0344: "FF 03 00 00 03 4B 60 44",
        0x0117: "FF 03 00 00 03 4B 20 17",
    }
    for v2, want in table.items():
        got = encode(v2).hex(" ").upper()
        assert got == want, (hex(v2), got, want)
        assert decode(bytes.fromhex(want))["v2"] == f"0x{v2:04X}"
    bat = encode(0x0303, bytes.fromhex("12345678")).hex(" ").upper()
    assert bat == "FF 03 00 04 03 4B 60 03 12 34 56 78", bat
    resp = decode(bytes.fromhex("FF 03 00 03 03 4B 61 03 E4 50 1E"))
    assert resp["type"] == "response" and resp["v2"] == "0x0303" and resp["payload"] == "E4 50 1E"
    assert decode(bytes.fromhex("FF 01 00 00 03 4B 03 03"))["v2"] == "0x0303"
    assert decode_ble(bytes.fromhex("03 4B 61 03 E4 50 1E")) == resp
    print("self-check ok")


if __name__ == "__main__":
    if len(sys.argv) == 1:
        _self_check()
    elif sys.argv[1] == "--decode":
        print(decode(bytes.fromhex(sys.argv[2])))
    elif sys.argv[1] == "--decode-ble":
        print(decode_ble(bytes.fromhex(sys.argv[2])))
    else:
        print(encode(int(sys.argv[1], 0)).hex(" ").upper())
