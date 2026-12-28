#!/usr/bin/env python3
"""Ponder schematics (RP; integration/15_PONDER_COVERAGE_MATRIX.md). Writes the structure files Ponder's scenes are
built on, assets/minefantasyreforged/ponder/<scene>.nbt, from the block lists in SCENES below, so nobody has to build
them in game. Run from the project root:

    python3 tools/ponder_schematics.py           write every schematic
    python3 tools/ponder_schematics.py --check   only compare (exit 1 if a file is missing or differs)

The files are vanilla structure NBT (the format of structure blocks), gzip-compressed with a fixed timestamp, so the
same block lists always give the same bytes. Standard library only.

Scene layout rules (Ponder's conventions): layer y=0 is the base plate (scene.showBasePlate() shows it), the scene's
blocks stand on it from y=1. A block is ("namespace:id", {property: value}); properties not given keep the block's
defaults, as when the structure is placed. tools/preflight.py check P compares the files with these lists and the
block ids and properties with the blockstate files.
"""
import gzip
import io
import os
import struct
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "minefantasyreforged", "ponder")
DATA_VERSION = 3465  # Minecraft 1.20.1
PLATE = ("minecraft:snow_block", {})
MF = "minefantasyreforged:"


def plate(size_x, size_z):
    return {(x, 0, z): PLATE for x in range(size_x) for z in range(size_z)}


def scene(size, blocks):
    """size (x, y, z); blocks {(x, y, z): (id, props)} on top of the plate"""
    sx, sy, sz = size
    allblocks = plate(sx, sz)
    for pos, block in blocks.items():
        if not all(0 <= c < s for c, s in zip(pos, size)):
            raise ValueError(f"block {block[0]} at {pos} outside the size {size}")
        allblocks[pos] = block
    return {"size": size, "blocks": allblocks}


# Scene name -> layout. The name is the storyboard name in MFRPonderScenes (and the schematic file name).
SCENES = {
    # a stone forge alone in the middle of a 5x5 plate; HeatingScenes.forgeHeating lights it and steps its heat
    "forge_heating": scene((5, 2, 5), {
        (2, 1, 2): (MF + "forge_stone", {"lit": "false", "heat": "0", "under": "false",
                                       "north": "true", "east": "true", "south": "true", "west": "true"}),
    }),
}


# ---------------------------------------------------------------------------------------------------- NBT writer
TAG_END, TAG_INT, TAG_STRING, TAG_LIST, TAG_COMPOUND = 0, 3, 8, 9, 10


def _string(s):
    data = s.encode("utf-8")
    return struct.pack(">H", len(data)) + data


def _payload(tag, value):
    if tag == TAG_INT:
        return struct.pack(">i", value)
    if tag == TAG_STRING:
        return _string(value)
    if tag == TAG_LIST:
        elem_tag, items = value
        return struct.pack(">bi", elem_tag if items else TAG_END, len(items)) + b"".join(_payload(elem_tag, i) for i in items)
    if tag == TAG_COMPOUND:
        out = b""
        for name, (t, v) in value.items():
            out += struct.pack(">b", t) + _string(name) + _payload(t, v)
        return out + struct.pack(">b", TAG_END)
    raise ValueError(tag)


def ints(*values):
    return (TAG_LIST, (TAG_INT, list(values)))


def structure_nbt(layout):
    """The structure as vanilla writes it: size, palette (first use order), blocks sorted by y, z, x, no entities"""
    palette, blocks = [], []
    keyed = {}
    for pos in sorted(layout["blocks"], key=lambda p: (p[1], p[2], p[0])):
        name, props = layout["blocks"][pos]
        key = (name, tuple(sorted(props.items())))
        if key not in keyed:
            keyed[key] = len(palette)
            entry = {"Name": (TAG_STRING, name)}
            if props:
                entry["Properties"] = (TAG_COMPOUND, {k: (TAG_STRING, v) for k, v in sorted(props.items())})
            palette.append(entry)
        blocks.append({"pos": ints(*pos), "state": (TAG_INT, keyed[key])})
    root = {
        "DataVersion": (TAG_INT, DATA_VERSION),
        "size": ints(*layout["size"]),
        "palette": (TAG_LIST, (TAG_COMPOUND, palette)),
        "blocks": (TAG_LIST, (TAG_COMPOUND, blocks)),
        "entities": (TAG_LIST, (TAG_COMPOUND, [])),
    }
    raw = struct.pack(">b", TAG_COMPOUND) + _string("") + _payload(TAG_COMPOUND, root)
    buf = io.BytesIO()
    with gzip.GzipFile(filename="", mode="wb", fileobj=buf, mtime=0, compresslevel=9) as gz:
        gz.write(raw)
    return buf.getvalue()


def expected_files():
    return {name + ".nbt": structure_nbt(layout) for name, layout in sorted(SCENES.items())}


def main():
    check = "--check" in sys.argv[1:]
    problems = []
    files = expected_files()
    if not check:
        os.makedirs(OUT, exist_ok=True)
    for name, data in files.items():
        path = os.path.join(OUT, name)
        current = open(path, "rb").read() if os.path.exists(path) else None
        if current == data:
            continue
        if check:
            problems.append(f"{name}: {'missing' if current is None else 'differs from tools/ponder_schematics.py'}")
        else:
            with open(path, "wb") as f:
                f.write(data)
            print(f"wrote ponder/{name}")
    stale = sorted(set(f for f in os.listdir(OUT) if f.endswith(".nbt")) - set(files)) if os.path.isdir(OUT) else []
    problems += [f"{name}: no scene in tools/ponder_schematics.py" for name in stale]
    for p in problems:
        print(p)
    print(f"ponder_schematics: {len(files)} schematics, {len(problems)} problem(s)")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
