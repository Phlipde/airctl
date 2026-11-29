"""Find Libratone GAIA frames in an Android btsnoop_hci.log (RFCOMM and BLE ATT).

  python -I snoop_gaia.py <btsnoop_hci.log> [--all]

Prints: local time, direction (phone->buds '>' / buds->phone '<'), transport, decoded frame.
--all also prints ATT/RFCOMM payloads that are not GAIA (for finding the channel).
"""
import datetime
import os
import struct
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gaia_frame import decode, decode_ble  # noqa: E402

VENDOR = b"\x03\x4b"
EPOCH_DELTA_US = 0x00DCDDB30F2F8000  # btsnoop timestamps count microseconds from year 0
ATT_VALUE_OPS = {0x12: "write-req", 0x52: "write-cmd", 0x1B: "notify", 0x1D: "indicate"}


def records(path):
    with open(path, "rb") as f:
        head = f.read(16)
        if head[:8] != b"btsnoop\0":
            raise ValueError("not a btsnoop file")
        datalink = struct.unpack(">I", head[12:16])[0]
        while True:
            rh = f.read(24)
            if len(rh) < 24:
                return
            _orig, incl, flags, _drops, ts = struct.unpack(">IIIIq", rh)
            data = f.read(incl)
            if datalink == 1002:  # H4: first byte is the HCI packet type
                if not data or data[0] != 0x02:
                    continue
                data = data[1:]
            elif datalink != 1001:
                raise ValueError(f"unsupported datalink {datalink}")
            yield ts, bool(flags & 1), data


def l2cap_pdus(path):
    """Reassemble ACL fragments into L2CAP PDUs per (handle, direction)."""
    pending = {}
    for ts, received, acl in records(path):
        if len(acl) < 4:
            continue
        hdr, length = struct.unpack("<HH", acl[:4])
        handle, pb = hdr & 0x0FFF, (hdr >> 12) & 0x3
        body = acl[4:4 + length]
        key = (handle, received)
        if pb == 0x1 and key in pending:  # continuation
            pending[key][1].extend(body)
        else:
            pending[key] = [ts, bytearray(body)]
        start_ts, buf = pending[key]
        if len(buf) >= 4:
            l2len, cid = struct.unpack("<HH", buf[:4])
            if len(buf) >= 4 + l2len:
                del pending[key]
                yield start_ts, received, handle, cid, bytes(buf[4:4 + l2len])


def rfcomm_info(pdu):
    """Return the information field of an RFCOMM UIH frame, or None."""
    if len(pdu) < 4:
        return None
    ctrl = pdu[1]
    if ctrl & 0xEF != 0xEF:  # not UIH
        return None
    if pdu[2] & 1:
        n, off = pdu[2] >> 1, 3
    else:
        n, off = (pdu[2] >> 1) | (pdu[3] << 7), 4
    if ctrl & 0x10 and (pdu[0] >> 2) != 0:  # PF on a data channel: credit byte
        off += 1
    return pdu[off:off + n]


def fmt_ts(ts):
    t = datetime.datetime(1970, 1, 1) + datetime.timedelta(microseconds=ts - EPOCH_DELTA_US)
    return t.replace(tzinfo=datetime.timezone.utc).astimezone().strftime("%H:%M:%S.%f")[:-3]


def scan(path, show_all=False):
    for ts, received, handle, cid, pdu in l2cap_pdus(path):
        d = "<" if received else ">"
        if cid == 0x0004 and pdu and pdu[0] in ATT_VALUE_OPS:
            value = pdu[3:]
            if value[:2] == VENDOR and len(value) >= 4:
                print(fmt_ts(ts), d, f"ATT {ATT_VALUE_OPS[pdu[0]]} h=0x{struct.unpack('<H', pdu[1:3])[0]:04X}", decode_ble(value))
            elif show_all:
                print(fmt_ts(ts), d, f"ATT {ATT_VALUE_OPS[pdu[0]]}", value.hex(" "))
            continue
        if cid < 0x0040:
            continue
        info = rfcomm_info(pdu)
        if not info:
            continue
        i = info.find(b"\xff")
        found = False
        while 0 <= i <= len(info) - 8:
            if info[i + 4:i + 6] == VENDOR:
                end = i + 8 + info[i + 3] + (1 if info[i + 2] & 1 else 0)
                try:
                    print(fmt_ts(ts), d, f"RFCOMM cid=0x{cid:04X}", decode(info[i:end]))
                    found = True
                except ValueError as e:
                    print(fmt_ts(ts), d, "RFCOMM undecodable", info[i:end].hex(" "), e)
                i = info.find(b"\xff", end)
            else:
                i = info.find(b"\xff", i + 1)
        if show_all and not found:
            print(fmt_ts(ts), d, f"RFCOMM cid=0x{cid:04X}", info.hex(" "))


def _self_check():
    # one RFCOMM UIH frame (DLCI 2, len 8) carrying "get battery" inside an L2CAP PDU on CID 0x0041
    gaia = bytes.fromhex("FF 03 00 00 03 4B 60 03")
    uih = bytes([0x0B, 0xEF, (len(gaia) << 1) | 1]) + gaia + b"\x00"
    assert rfcomm_info(uih) == gaia
    print("self-check ok")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        _self_check()
    else:
        scan(sys.argv[1], "--all" in sys.argv)
