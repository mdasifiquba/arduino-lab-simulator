#!/usr/bin/env python3
"""
ABCRL Pressure Monitor Node — UART 8-Byte Packet Decoder & CRC-8 Verifier
Extension: Decodes 8-byte frames, rejects bad CRCs, and counts missed sequence packets.
Usage:
  python3 receiver.py --port /dev/ttyUSB0 --baud 9600
  python3 receiver.py --selftest
"""

import argparse
import sys
from typing import Iterable, List, Optional, Tuple

START_BYTE = 0xAA
FLAG_LOW_PRESS = 0x01
FLAG_RAPID_DROP = 0x02
FLAG_HEARTBEAT = 0x04


def crc8_smbus(data: Iterable[int]) -> int:
    crc = 0x00
    for byte in data:
        crc ^= (byte & 0xFF)
        for _ in range(8):
            if crc & 0x80:
                crc = ((crc << 1) ^ 0x07) & 0xFF
            else:
                crc = (crc << 1) & 0xFF
    return crc


class PacketDecoder:
    def __init__(self) -> None:
        self.buf = bytearray()
        self.valid_packets = 0
        self.bad_crc_count = 0
        self.missed_packets = 0
        self.last_seq: Optional[int] = None

    def feed_bytes(self, chunk: bytes) -> List[dict]:
        decoded = []
        self.buf.extend(chunk)
        while len(self.buf) >= 8:
            if self.buf[0] != START_BYTE:
                del self.buf[0]
                continue
            frame = bytes(self.buf[:8])
            expected_crc = crc8_smbus(frame[:7])
            if frame[7] != expected_crc:
                self.bad_crc_count += 1
                # Shift by 1 byte to resynchronize on next valid start byte
                del self.buf[0]
                continue

            del self.buf[:8]
            seq = frame[5]
            if self.last_seq is not None:
                delta = (seq - self.last_seq) & 0xFF
                if delta > 1:
                    self.missed_packets += (delta - 1)
            self.last_seq = seq
            self.valid_packets += 1

            pressure_kpa = (frame[2] << 8) | frame[3]
            flags = frame[4]
            decoded.append({
                "device_id": frame[1],
                "pressure_kpa": pressure_kpa,
                "low_pressure_alarm": bool(flags & FLAG_LOW_PRESS),
                "rapid_drop_alarm": bool(flags & FLAG_RAPID_DROP),
                "heartbeat_30s": bool(flags & FLAG_HEARTBEAT),
                "seq": seq,
                "drop_kpa": frame[6],
                "crc": frame[7],
            })
        return decoded


def make_packet(device_id: int, pressure_kpa: int, flags: int, seq: int, drop_kpa: int = 0) -> bytes:
    body = bytes([
        START_BYTE,
        device_id & 0xFF,
        (pressure_kpa >> 8) & 0xFF,
        pressure_kpa & 0xFF,
        flags & 0xFF,
        seq & 0xFF,
        drop_kpa & 0xFF,
    ])
    return body + bytes([crc8_smbus(body)])


def run_selftest() -> None:
    dec = PacketDecoder()
    p0 = make_packet(1, 315, FLAG_HEARTBEAT, seq=0)
    p_bad = bytearray(make_packet(1, 250, FLAG_HEARTBEAT, seq=1))
    p_bad[7] ^= 0xFF  # Corrupt CRC
    # Skip seq=1 intentionally to verify missed-packet counter
    p2 = make_packet(1, 165, FLAG_LOW_PRESS | FLAG_RAPID_DROP, seq=2, drop_kpa=150)

    out = dec.feed_bytes(b"\x55\x99" + p0 + bytes(p_bad) + p2)
    assert len(out) == 2, f"Expected 2 valid packets, got {len(out)}"
    assert dec.bad_crc_count == 1, f"Expected 1 bad CRC, got {dec.bad_crc_count}"
    assert dec.missed_packets == 1, f"Expected 1 missed packet, got {dec.missed_packets}"
    assert out[1]["pressure_kpa"] == 165 and out[1]["low_pressure_alarm"] and out[1]["rapid_drop_alarm"]
    print("Self-test PASSED:", out, "bad_crc=", dec.bad_crc_count, "missed=", dec.missed_packets)


def main() -> None:
    parser = argparse.ArgumentParser(description="ABCRL 8-byte UART packet decoder")
    parser.add_argument("--port", help="Serial port (e.g. /dev/ttyUSB0 or COM3)")
    parser.add_argument("--baud", type=int, default=9600)
    parser.add_argument("--selftest", action="store_true")
    args = parser.parse_args()

    if args.selftest or not args.port:
        run_selftest()
        return

    import serial  # pyserial required only for live hardware serial port
    dec = PacketDecoder()
    with serial.Serial(args.port, args.baud, timeout=0.5) as ser:
        print(f"Listening on {args.port} @ {args.baud} baud...")
        while True:
            chunk = ser.read(64)
            if chunk:
                for pkt in dec.feed_bytes(chunk):
                    print(
                        f"[SEQ={pkt['seq']:3d}] P={pkt['pressure_kpa']:3d} kPa | "
                        f"LOW={pkt['low_pressure_alarm']} DROP={pkt['rapid_drop_alarm']}({pkt['drop_kpa']}kPa) | "
                        f"badCRC={dec.bad_crc_count} missed={dec.missed_packets}"
                    )


if __name__ == "__main__":
    main()
