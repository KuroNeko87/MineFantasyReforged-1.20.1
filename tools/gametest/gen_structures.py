#!/usr/bin/env python3
"""
Writes the GameTest structure templates (src/gametest/resources/data/minefantasyreforged/structures/*.nbt): empty air
boxes. Binary files are generated, not hand-edited; rerun after changing SIZES. Output is deterministic (gzip without a
timestamp), so the committed files only change when this script does.
"""
import gzip
import io
import os
import struct

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, "src", "gametest", "resources", "data", "minefantasyreforged", "structures")
DATA_VERSION = 3465  # Minecraft 1.20.1
SIZES = {"empty": (5, 5, 5), "empty_large": (9, 9, 9)}


def s(text):
    b = text.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def tag(tid, name, payload):
    return bytes([tid]) + s(name) + payload


def write(name, size):
    root = b""
    root += tag(3, "DataVersion", struct.pack(">i", DATA_VERSION))
    root += tag(9, "size", bytes([3]) + struct.pack(">i", 3) + b"".join(struct.pack(">i", v) for v in size))
    air = tag(8, "Name", s("minecraft:air")) + b"\x00"
    root += tag(9, "palette", bytes([10]) + struct.pack(">i", 1) + air)
    root += tag(9, "blocks", bytes([10]) + struct.pack(">i", 0))
    root += tag(9, "entities", bytes([10]) + struct.pack(">i", 0))
    data = bytes([10]) + s("") + root + b"\x00"
    buf = io.BytesIO()
    with gzip.GzipFile(fileobj=buf, mode="wb", mtime=0, filename="") as gz:
        gz.write(data)
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, name + ".nbt"), "wb") as fh:
        fh.write(buf.getvalue())


for n, sz in SIZES.items():
    write(n, sz)
    print(f"gen_structures: {n} {sz}")
