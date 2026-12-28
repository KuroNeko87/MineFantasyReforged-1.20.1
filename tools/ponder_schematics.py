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
defaults, as when the structure is placed. A third element is the block entity data: a dict of ints, strings, nested
dicts and byte(n) values (e.g. a trough's water: {"fill": 32}). tools/preflight.py check P compares the files with these lists and checks the
block ids and properties against the blocks.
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


class byte(int):
    """A TAG_Byte value in block entity data (item counts)"""


def plate(size_x, size_z):
    return {(x, 0, z): PLATE for x in range(size_x) for z in range(size_z)}


def scene(size, blocks):
    """size (x, y, z); blocks {(x, y, z): (id, props)} on top of the plate"""
    sx, sy, sz = size
    allblocks = plate(sx, sz)
    for pos, block in blocks.items():
        if not all(0 <= c < s for c, s in zip(pos, size)):
            raise ValueError(f"block {block[0]} at {pos} outside the size {size}")
        if pos[1] == 0:
            raise ValueError(f"block {block[0]} at {pos} is in the base plate layer (y=0)")
        allblocks[pos] = block
    return {"size": size, "blocks": allblocks}


def forge(block="forge_stone", **props):
    state = {"lit": "false", "heat": "0", "under": "false", "north": "true", "east": "true", "south": "true", "west": "true"}
    state.update(props)
    return (MF + block, state)


FIREBRICK = (MF + "firebricks", {})


def frame(**connected):
    """A cogwork frame strut, joined on the sides given (north, east, south, west, up, down)"""
    return (MF + "frame_block", {side: "true" if connected.get(side) else "false"
                                 for side in ("north", "east", "south", "west", "up", "down")})


# Scene name -> layout. The name is the storyboard name in MFRPonderScenes (and the schematic file name).
SCENES = {
    # a stone forge alone in the middle of a 5x5 plate; HeatingScenes.forgeHeating lights it and steps its heat
    "forge_heating": scene((5, 2, 5), {
        (2, 1, 2): forge(),
    }),
    # the advanced forge with a floor lever beside it (a lever powers the blocks next to it)
    "forge_metal": scene((5, 2, 5), {
        (2, 1, 2): forge("forge_metal"),
        (3, 1, 2): ("minecraft:lever", {"face": "floor", "facing": "east", "powered": "false"}),
    }),
    # bellows pointing east at a lit stone forge
    "bellows": scene((5, 2, 5), {
        (2, 1, 2): forge(lit="true", heat="1"),
        (1, 1, 2): (MF + "bellows", {"facing": "east"}),
    }),
    # stone to punch, leaves to cut, a firepit to light
    "stone_age": scene((5, 2, 5), {
        (1, 1, 1): ("minecraft:stone", {}),
        (3, 1, 1): ("minecraft:oak_leaves", {"persistent": "true"}),
        (2, 1, 3): (MF + "firepit", {"burning": "false", "planks": "false", "under": "false"}),
    }),
    # a research bench with two bookshelves in reach
    "research_bench": scene((5, 2, 5), {
        (2, 1, 2): (MF + "research_bench", {"facing": "north"}),
        (0, 1, 0): ("minecraft:bookshelf", {}),
        (4, 1, 0): ("minecraft:bookshelf", {}),
    }),
    # a lit forge and a stone anvil
    "anvil": scene((5, 2, 5), {
        (1, 1, 2): forge(lit="true", heat="2"),
        (3, 1, 2): (MF + "anvil_stone", {"facing": "north", "lit": "false"}),
    }),
    # an empty oak trough
    "quenching": scene((5, 2, 5), {
        (2, 1, 2): (MF + "trough_wood", {"facing": "north"}, {"fill": 0, "material": "oak_wood"}),
    }),
    # a bloomery under open sky
    "bloomery": scene((5, 2, 5), {
        (2, 1, 2): (MF + "bloomery", {"bloom": "false"}),
    }),
    # left: a stone crucible on a lit stone forge; right: a fireclay crucible walled in firebrick on a lit stone forge
    "crucible": scene((7, 3, 5), {
        (1, 1, 2): forge(lit="true", heat="2"),
        (1, 2, 2): (MF + "crucible_stone", {"active": "false"}),
        (5, 1, 2): forge(lit="true", heat="2"),
        (5, 2, 2): (MF + "crucible_fireclay", {"active": "false"}),
        (4, 2, 2): FIREBRICK, (6, 2, 2): FIREBRICK, (5, 2, 1): FIREBRICK, (5, 2, 3): FIREBRICK,
    }),
    # a crucible under a heater (firebrick corners, open sides), two chambers (firebrick sides), a chimney on top
    "blast_furnace": scene((5, 6, 5), {
        (2, 1, 2): (MF + "crucible_stone", {"active": "false"}),
        (2, 2, 2): (MF + "blast_heater", {"burning": "false"}),
        (1, 2, 1): FIREBRICK, (3, 2, 1): FIREBRICK, (1, 2, 3): FIREBRICK, (3, 2, 3): FIREBRICK,
        (2, 3, 2): (MF + "blast_chamber", {"burning": "false"}),
        (1, 3, 2): FIREBRICK, (3, 3, 2): FIREBRICK, (2, 3, 1): FIREBRICK, (2, 3, 3): FIREBRICK,
        (2, 4, 2): (MF + "blast_chamber", {"burning": "false"}),
        (1, 4, 2): FIREBRICK, (3, 4, 2): FIREBRICK, (2, 4, 1): FIREBRICK, (2, 4, 3): FIREBRICK,
        (2, 5, 2): (MF + "chimney_stone_wide", {}),
    }),
    # --- RP.3 (P2/P3) ---
    # a heater with a stone furnace on top, both walled in firebrick at the sides and back, firebrick on top, front open
    "big_furnace": scene((5, 4, 5), {
        (2, 1, 2): (MF + "furnace_heater", {"facing": "south", "burning": "false"}),
        (1, 1, 2): FIREBRICK, (3, 1, 2): FIREBRICK, (2, 1, 1): FIREBRICK,
        (2, 2, 2): (MF + "furnace_stone", {"facing": "south", "burning": "false"}),
        (1, 2, 2): FIREBRICK, (3, 2, 2): FIREBRICK, (2, 2, 1): FIREBRICK,
        (2, 3, 2): FIREBRICK,
    }),
    # a lit forge, an extractor chimney beside it, wide chimneys above, a pipe joining from the side
    "chimneys": scene((5, 4, 5), {
        (1, 1, 2): forge(lit="true", heat="2"),
        (2, 1, 2): (MF + "chimney_stone_extractor_wide", {}),
        (2, 2, 2): (MF + "chimney_stone_wide", {}),
        (2, 3, 2): (MF + "chimney_stone_wide", {}),
        (3, 2, 2): (MF + "chimney_pipe_thin", {"north": "false", "east": "true", "south": "false", "west": "true",
                                              "up": "false", "down": "false"}),
        (4, 2, 2): (MF + "chimney_pipe_thin", {"north": "false", "east": "false", "south": "false", "west": "true",
                                              "up": "false", "down": "false"}),
    }),
    "carpenter": scene((5, 2, 5), {
        (2, 1, 2): (MF + "carpenter_bench", {"facing": "north"}),
    }),
    # the shabby, refined and advanced (metal) tanning racks
    "tanning": scene((5, 2, 5), {
        (1, 1, 2): (MF + "tanner", {"facing": "north"}),
        (2, 1, 2): (MF + "tanner_refined", {"facing": "north"}),
        (3, 1, 2): (MF + "tanner_metal", {"facing": "north"}),
    }),
    # left: a stove on a lit forge; right: an oven on a burning firepit
    "cooking": scene((7, 3, 5), {
        (1, 1, 2): forge(lit="true", heat="1"),
        (1, 2, 2): (MF + "stove", {"facing": "north"}),
        (5, 1, 2): (MF + "firepit", {"burning": "true", "planks": "true", "under": "true"}),
        (5, 2, 2): (MF + "oven", {"facing": "north"}),
    }),
    # a kitchen bench and a vanilla cake
    "kitchen_bench": scene((5, 2, 5), {
        (1, 1, 2): (MF + "kitchen_bench_granite", {"facing": "north"}),
        (3, 1, 2): (MF + "cake_vanilla", {"bites": "0"}),
    }),
    "quern": scene((5, 2, 5), {
        (2, 1, 2): (MF + "quern", {}),
    }),
    # the basic, advanced and ornate repair kits
    "repair_kit": scene((5, 2, 5), {
        (1, 1, 2): (MF + "repair_kit_basic", {"facing": "north"}),
        (2, 1, 2): (MF + "repair_kit_advanced", {"facing": "north"}),
        (3, 1, 2): (MF + "repair_kit_ornate", {"facing": "north"}),
    }),
    "salvage": scene((5, 2, 5), {
        (2, 1, 2): (MF + "salvage_basic", {}),
    }),
    "crossbow_bench": scene((5, 2, 5), {
        (2, 1, 2): (MF + "crossbow_bench", {"facing": "north"}),
    }),
    # a bomb crafting table with a bomb press on it
    "bomb_bench": scene((5, 3, 5), {
        (2, 1, 2): (MF + "bomb_bench", {"facing": "north"}),
        (2, 2, 2): (MF + "bomb_press", {"facing": "north"}),
    }),
    # a wall with a tool rack on it, a pile of iron bars, a crate
    "storage": scene((5, 3, 5), {
        (1, 1, 1): ("minecraft:stone_bricks", {}), (1, 2, 1): ("minecraft:stone_bricks", {}),
        (1, 2, 2): (MF + "rack_wood", {"facing": "south"}, {"material": "oak_wood"}),
        (3, 1, 2): (MF + "component", {"facing": "north", "persist": "false"},
                    {"type": "bar", "tex": "bar", "item": {"id": MF + "bar", "Count": byte(16),
                                                           "tag": {"mf_custom_materials": {"main_material": "iron"}}}}),
        (3, 1, 0): (MF + "crate_basic", {"facing": "south"}, {"material": "oak_wood"}),
    }),
    # cogwork legs, chest and helmet stacked under a frame holder on a gantry of frames
    "cogwork": scene((5, 5, 5), {
        (2, 1, 2): (MF + "block_cogwork_legs", {"facing": "south"}),
        (2, 2, 2): (MF + "block_cogwork_chestplate", {"facing": "south"}),
        (2, 3, 2): (MF + "block_cogwork_helm", {"facing": "south"}),
        (2, 4, 2): (MF + "cogwork_holder", {}),
        (1, 4, 2): frame(east=True, down=True), (3, 4, 2): frame(west=True, down=True), (2, 4, 1): frame(south=True),
        (1, 1, 2): frame(up=True, down=True), (1, 2, 2): frame(up=True, down=True), (1, 3, 2): frame(up=True, down=True),
        (3, 1, 2): frame(up=True, down=True), (3, 2, 2): frame(up=True, down=True), (3, 3, 2): frame(up=True, down=True),
    }),
}


# ---------------------------------------------------------------------------------------------------- NBT writer
TAG_END, TAG_BYTE, TAG_INT, TAG_STRING, TAG_LIST, TAG_COMPOUND = 0, 1, 3, 8, 9, 10



def _data(value):
    """Block entity data value -> (tag, payload value)"""
    if isinstance(value, byte):
        return TAG_BYTE, int(value)
    if isinstance(value, bool):
        return TAG_BYTE, int(value)
    if isinstance(value, int):
        return TAG_INT, value
    if isinstance(value, str):
        return TAG_STRING, value
    if isinstance(value, dict):
        return TAG_COMPOUND, {k: _data(v) for k, v in sorted(value.items())}
    raise ValueError(f"unsupported block entity value {value!r}")


def _string(s):
    data = s.encode("utf-8")
    return struct.pack(">H", len(data)) + data


def _payload(tag, value):
    if tag == TAG_BYTE:
        return struct.pack(">b", value)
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
        name, props, *extra = layout["blocks"][pos]
        nbt = extra[0] if extra else None
        key = (name, tuple(sorted(props.items())))
        if key not in keyed:
            keyed[key] = len(palette)
            entry = {"Name": (TAG_STRING, name)}
            if props:
                entry["Properties"] = (TAG_COMPOUND, {k: (TAG_STRING, v) for k, v in sorted(props.items())})
            palette.append(entry)
        entry = {"pos": ints(*pos), "state": (TAG_INT, keyed[key])}
        if nbt:
            entry["nbt"] = _data(nbt)
        blocks.append(entry)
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
