#!/usr/bin/env python3
"""
Machine-readable inventories (Pyrotech/Athenaeum audit/*.csv, adapted).

  python tools/inventory.py [<1.12.2 checkout>]

Writes audit/inventory/port.csv: everything the 1.20.1 port registers or ships, one row per entry
(kind, id, source): items, blocks, block entities, entities, menus, sound events, recipe types and serializers,
packets, config keys, research entries, advancements, recipes per type, data maps, worldgen features.

With a 1.12.2 checkout it also writes audit/inventory/parity_registry.csv: every 1.12.2 item model and blockstate name
(= its registry names), mapped through the port's rename table, with its status in the port (present / renamed /
missing). R3 classifies every "missing" row in audit/inventory/parity_review.csv.
Exit code 0 always; the CSVs are the result (diffs show what a change added or removed).
"""
import csv
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(ROOT, "src", "main", "java", "minefantasy", "mfr")
RES = os.path.join(ROOT, "src", "main", "resources")
MODID = "minefantasyreforged"
OUT = os.path.join(ROOT, "audit", "inventory")

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import convert_assets as ca  # noqa: E402


def read(p):
    with open(p, encoding="utf-8") as fh:
        return fh.read()


def java(rel_path):
    p = os.path.join(JAVA, rel_path)
    return read(p) if os.path.exists(p) else ""


rows = []


def add(kind, ident, source):
    rows.append((kind, ident, source))


reg = ca.Registry()
for k, n in reg.items:
    add("item", f"{MODID}:{n}", f"MFRItems ({k})")
for k, n in reg.blocks:
    add("block", f"{MODID}:{n}", f"MFRBlocks ({k})")
for n in re.findall(r'register\("([a-z0-9_]+)"', java("init/MFRBlockEntities.java")):
    add("block_entity", f"{MODID}:{n}", "MFRBlockEntities")
for n in re.findall(r'ENTITIES\.register\("([a-z0-9_]+)"', java("init/MFREntities.java")):
    add("entity", f"{MODID}:{n}", "MFREntities")
for n in re.findall(r'register\("([a-z0-9_]+)"', java("init/MFRMenus.java")):
    add("menu", f"{MODID}:{n}", "MFRMenus")
for n in re.findall(r'register\w*\("([a-z0-9_.]+)"', java("init/MFRSounds.java")):
    add("sound_event", f"{MODID}:{n}", "MFRSounds")
src = java("init/MFRRecipes.java")
for n in re.findall(r'TYPES\.register\("([a-z0-9_]+)"', src):
    add("recipe_type", f"{MODID}:{n}", "MFRRecipes")
for n in re.findall(r'SERIALIZERS\.register\("([a-z0-9_]+)"', src):
    add("recipe_serializer", f"{MODID}:{n}", "MFRRecipes")
# nested messages are registered by their qualified name (e.g. minefantasy.mfr.heating.SmithingData.SyncPacket)
for n in re.findall(r'messageBuilder\(([\w.]+)\.class', java("network/MFRNetwork.java")):
    parts = n.split(".")
    add("packet", ".".join(parts[-2:]) if parts[-1][:1].isupper() and len(parts) > 1 and parts[-2][:1].isupper() else parts[-1], "MFRNetwork")
for dirpath, _, files in os.walk(os.path.join(JAVA, "config")):
    for f in sorted(files):
        for n in re.findall(r'\.define\w*\(\s*"([A-Za-z0-9_]+)"', read(os.path.join(dirpath, f))):
            add("config", n, f)
for f in ("compat/common/CompatConfig.java",):
    for n in re.findall(r'\.define\w*\(\s*"([A-Za-z0-9_]+)"', java(f)):
        add("config", n, os.path.basename(f))
entries = json.loads(read(os.path.join(RES, "assets", MODID, "knowledge", MODID, "entries.json")))["entries"]
for e in entries:
    add("research", e["name"], "knowledge/entries.json")
data = os.path.join(RES, "data", MODID)
for sub, kind in (("advancements", "advancement"), ("worldgen/configured_feature", "configured_feature"),
                  ("worldgen/placed_feature", "placed_feature"), ("forge/biome_modifier", "biome_modifier"),
                  ("loot_modifiers", "loot_modifier"), ("damage_type", "damage_type")):
    root = os.path.join(data, sub)
    for dirpath, _, files in os.walk(root):
        for f in sorted(files):
            if f.endswith(".json"):
                add(kind, f"{MODID}:" + os.path.relpath(os.path.join(dirpath, f), root).replace("\\", "/")[:-5], sub)
recipes_by_type = {}
for dirpath, _, files in os.walk(os.path.join(data, "recipes")):
    for f in files:
        if f.endswith(".json"):
            t = json.loads(read(os.path.join(dirpath, f))).get("type", "?")
            recipes_by_type[t] = recipes_by_type.get(t, 0) + 1
for t, n in sorted(recipes_by_type.items()):
    add("recipe_count", t, str(n))
dm = os.path.join(data, MODID)
if os.path.isdir(dm):
    for kind in sorted(os.listdir(dm)):
        n = sum(len([f for f in fs if f.endswith(".json")]) for _, _, fs in os.walk(os.path.join(dm, kind)))
        add("data_map", f"{MODID}:{kind}", f"{n} files")

os.makedirs(OUT, exist_ok=True)
rows.sort()
with open(os.path.join(OUT, "port.csv"), "w", newline="", encoding="utf-8") as fh:
    w = csv.writer(fh, lineterminator="\n")
    w.writerow(["kind", "id", "source"])
    w.writerows(rows)
counts = {}
for k, _, _ in rows:
    counts[k] = counts.get(k, 0) + 1
print("inventory: port.csv " + ", ".join(f"{k} {v}" for k, v in sorted(counts.items())))

if len(sys.argv) > 1:
    # 1.12.2 registry names from its assets: every registered item has an item model, every block a blockstate
    # (literal names in the Java code miss the generated ones and the prefixes constructors add)
    up = os.path.join(sys.argv[1], "src", "main", "resources", "assets", MODID)
    names = set()
    for sub, kind in (("models/item", "item"), ("blockstates", "block")):
        for f in os.listdir(os.path.join(up, sub)):
            if f.endswith(".json"):
                names.add((kind, f[:-5]))
    port_ids = reg.ids
    out, status_count = [], {}
    for kind, n in sorted(names):
        old = f"{MODID}:{n}"
        new = ca.RENAMES.get(old, old)
        if new != old:
            status = "renamed" if (new in port_ids or new.startswith("minecraft:")) else "missing"
        else:
            status = "present" if new in port_ids else "missing"
        status_count[status] = status_count.get(status, 0) + 1
        out.append((kind, old, new, status))
    with open(os.path.join(OUT, "parity_registry.csv"), "w", newline="", encoding="utf-8") as fh:
        w = csv.writer(fh, lineterminator="\n")
        w.writerow(["kind", "id_1.12.2", "id_1.20.1", "status"])
        w.writerows(out)
    print("inventory: parity_registry.csv " + ", ".join(f"{k} {v}" for k, v in sorted(status_count.items())))

    # R3 classification of every "missing" row (audit/inventory/parity_review.csv)
    MAPPED = {  # 1.12.2 name -> how the port provides it (reviewed in R3)
        "spawn_dragon": "renamed: dragon_spawn_egg",
        "spawn_hound": "renamed: hound_spawn_egg",
        "spawn_minotaur": "renamed: minotaur_spawn_egg",
        "spawn_cogwork": "dropped on purpose: cogwork suits are not mobs (PORTING.md M7)",
        "world_gen_flag": "renamed: world_gen_marker",
        "spanner": "not a registry entry: the 1.12.2 tool-type name (model shared by the spanners); port: standard/ornate/dragonforged_spanner",
        "spyglass_small": "one item: spyglass (length set by sneak-right-click; 1.12.2 metadata variants)",
        "spyglass_medium": "one item: spyglass (length set by sneak-right-click; 1.12.2 metadata variants)",
        "spyglass_long": "one item: spyglass (length set by sneak-right-click; 1.12.2 metadata variants)",
    }
    up_java = []
    for dirpath, _, files in os.walk(os.path.join(sys.argv[1], "src", "main", "java")):
        for f in files:
            if f.endswith(".java"):
                up_java.append(read(os.path.join(dirpath, f)))
    up_java = "\n".join(up_java)
    up_lang = read(os.path.join(up, "lang", "en_us.lang"))
    review, rc = [], {}
    for kind, old, new, status in out:
        if status != "missing":
            continue
        n = old.split(":", 1)[1]
        if n in MAPPED:
            verdict = MAPPED[n]
        elif f'"{n}"' in up_java:
            verdict = "OPEN: registered in 1.12.2, not found in the port"
        elif re.search(rf"^(item|tile)\.{re.escape(n)}\.name=", up_lang, re.M):
            verdict = "never registered in 1.12.2 (lang entry only; code commented out or removed)"
        else:
            verdict = "not a 1.12.2 registry entry (model variant, render model or unused asset)"
        rc[verdict.split(":")[0]] = rc.get(verdict.split(":")[0], 0) + 1
        review.append((kind, old, verdict))
    with open(os.path.join(OUT, "parity_review.csv"), "w", newline="", encoding="utf-8") as fh:
        w = csv.writer(fh, lineterminator="\n")
        w.writerow(["kind", "id_1.12.2", "verdict"])
        w.writerows(review)
    print("inventory: parity_review.csv " + ", ".join(f"{k} {v}" for k, v in sorted(rc.items())))
