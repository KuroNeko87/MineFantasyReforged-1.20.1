#!/usr/bin/env python3
"""Sanity checks for the generated resources: every reference resolves, every registered thing has its files."""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import convert_assets as ca  # noqa: E402

MODID = ca.MODID
OUT = ca.OUT
errors = []


def exists_texture(ref):
    ns, path = (ref.split(":", 1) + [None])[:2] if ":" in ref else ("minecraft", ref)
    if ns == "minecraft":
        return True
    return os.path.exists(os.path.join(OUT, "assets", ns, "textures", path + ".png"))


def exists_model(ref):
    ns, path = ref.split(":", 1) if ":" in ref else ("minecraft", ref)
    if ns == "minecraft":
        return True
    return os.path.exists(os.path.join(OUT, "assets", ns, "models", path + ".json"))


def all_json(root):
    for dirpath, _, files in os.walk(root):
        for f in files:
            if f.endswith(".json"):
                p = os.path.join(dirpath, f)
                try:
                    with open(p, encoding="utf-8") as fh:
                        yield p, json.load(fh)
                except json.JSONDecodeError as e:
                    errors.append(f"bad json {p}: {e}")


reg = ca.Registry()
assets = os.path.join(OUT, "assets", MODID)

# models -> textures/parents
for path, m in all_json(os.path.join(assets, "models")):
    if "parent" in m and not exists_model(m["parent"]) and not m["parent"].startswith("builtin/"):
        errors.append(f"{path}: missing parent {m['parent']}")
    for k, v in m.get("textures", {}).items():
        if not v.startswith("#") and not exists_texture(v):
            errors.append(f"{path}: missing texture {v}")

# blockstates -> models
for path, bs in all_json(os.path.join(assets, "blockstates")):
    refs = []
    for v in bs.get("variants", {}).values():
        refs += [x["model"] for x in (v if isinstance(v, list) else [v])]
    for part in bs.get("multipart", []):
        refs.append(part["apply"]["model"])
    for r in refs:
        if not exists_model(r):
            errors.append(f"{path}: missing model {r}")

lang = json.load(open(os.path.join(assets, "lang", "en_us.json"), encoding="utf-8"))
for kind, name in reg.blocks:
    # blocks registered with blockOnly have no item
    for rel in (f"blockstates/{name}.json",) + (() if kind == "blockOnly" else (f"models/item/{name}.json",)):
        if not os.path.exists(os.path.join(assets, rel)):
            errors.append(f"block {name}: missing {rel}")
    if name not in ("crucible_mythic", "crucible_master", "component", "world_gen_marker") and kind not in ("cake", "pie", "cheese", "firepit") and not os.path.exists(os.path.join(OUT, "data", MODID, "loot_tables", "blocks", name + ".json")):
        errors.append(f"block {name}: missing loot table")
    if f"block.{MODID}.{name}" not in lang:
        errors.append(f"block {name}: no en_us name")
for kind, name in reg.items:
    if not os.path.exists(os.path.join(assets, "models", "item", name + ".json")):
        errors.append(f"item {name}: missing item model")
    if f"item.{MODID}.{name}" not in lang:
        errors.append(f"item {name}: no en_us name")

# data references
def items_in(data):
    found = []
    if isinstance(data, dict):
        for k, v in data.items():
            if k in ("item", "name") and isinstance(v, str) and ":" in v:
                found.append(v)
            elif k == "Name" and isinstance(v, str):
                found.append(v)
            else:
                found += items_in(v)
    elif isinstance(data, list):
        for v in data:
            found += items_in(v)
    return found


for root in (os.path.join(OUT, "data", MODID, "recipes"), os.path.join(OUT, "data", MODID, "loot_tables"),
             os.path.join(OUT, "data", MODID, "worldgen"), os.path.join(OUT, "data", "minecraft", "recipes")):
    for path, d in all_json(root):
        for ref in items_in(d):
            if ref.startswith(MODID + ":") and ref not in reg.ids and "/" not in ref:
                # worldgen feature ids also use the namespace
                if "worldgen" in path and os.path.exists(os.path.join(OUT, "data", MODID, "worldgen", "configured_feature", ref.split(":")[1] + ".json")):
                    continue
                errors.append(f"{path}: unknown id {ref}")

for path, d in all_json(os.path.join(OUT, "data")):
    if "/tags/" in path.replace("\\", "/"):
        for v in d["values"]:
            if isinstance(v, dict):
                continue  # optional entries ({"id": ..., "required": false}) may point at later milestones
            if v.startswith(MODID + ":") and v not in reg.ids:
                if "/damage_type/" in path.replace("\\", "/") and os.path.exists(
                        os.path.join(OUT, "data", MODID, "damage_type", v.split(":")[1] + ".json")):
                    continue
                errors.append(f"{path}: unknown tag entry {v}")

# knowledge entries: parents exist, categories valid
kfile = os.path.join(assets, "knowledge", MODID, "entries.json")
if os.path.exists(kfile):
    entries = json.load(open(kfile, encoding="utf-8"))["entries"]
    names = {e["name"] for e in entries}
    for e in entries:
        if "parent" in e and e["parent"] not in names:
            errors.append(f"knowledge {e['name']}: unknown parent {e['parent']}")
        for page in e["pages"]:
            if page["type"] == "image" and not exists_texture(page["texture"].replace("textures/", "").removesuffix(".png")):
                errors.append(f"knowledge {e['name']}: missing image {page['texture']}")
        icon = e.get("icon", {}).get("item", "")
        if icon.startswith(MODID + ":") and icon not in reg.ids:
            errors.append(f"knowledge {e['name']}: unknown icon {icon}")
        for key in (f"knowledge.{e['name']}", f"knowledge.{e['name']}.desc"):
            if key not in lang:
                errors.append(f"knowledge {e['name']}: no en_us {key}")
    adv_dir = os.path.join(OUT, "data", MODID, "advancements")
    unlocked = {e["name"] for e in entries if e.get("unlocked")}
    for path, d in all_json(adv_dir):
        for crit in d.get("criteria", {}).values():
            name = crit.get("conditions", {}).get("research") if crit.get("trigger") == f"{MODID}:research" else None
            if name and name not in names:
                errors.append(f"{path}: unknown research {name}")
            elif name in unlocked:
                errors.append(f"{path}: research {name} starts unlocked, so it never fires")
        parent = d.get("parent")
        if parent and not os.path.exists(os.path.join(adv_dir, parent.split(":")[1] + ".json")):
            errors.append(f"{path}: unknown parent {parent}")
    artefact_dir = os.path.join(OUT, "data", MODID, "tags", "items", "artefacts")
    for f in os.listdir(artefact_dir):
        if f[:-5] not in names:
            errors.append(f"artefact tag {f} has no research entry")

print("\n".join(errors) if errors else "all references resolve")
sys.exit(1 if errors else 0)
