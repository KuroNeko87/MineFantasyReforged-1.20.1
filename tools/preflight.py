#!/usr/bin/env python3
"""
Preflight: static checks of the mod's data, assets and Java literals that a game run would only reveal one by one.
Complements tools/check_assets.py (model, texture, blockstate, loot-table and lang coverage of registered things) and
tools/audit_integration.py (optional-mod isolation). Exit code 1 when an error is found.

Checks
  R  recipes: known type; grid patterns rectangular, every symbol keyed, every key used; tool, skill and anvil
     "dynamic" names valid; research names exist; tag references in MineFantasy's namespace exist
  L  lang: only %s / %<n>$s / %% format specifiers; translation-key literals in Java exist; advancement texts,
     damage-type death messages, entity names, sound subtitles exist
  S  sounds: every file in sounds.json exists; every registered sound event has a sounds.json entry
  W  worldgen: placed features -> configured features, biome modifiers -> placed features
  G  global loot modifiers: every listed modifier has its file
  P  Ponder (once compat/ponder exists): storyboards match their scene ids and SCENE_COUNT; schematics exist, match
     tools/ponder_schematics.py and use real blocks and properties; scene texts are in en_us.json word for word
  N  network: every packet handler hands its work to the game thread (NetworkEvent.Context#enqueueWork)
  D  example datapack (examples/datapack/minefantasy_example): pack.mcmeta; every recipe and data-map file against
     the loaders' required fields and valid values; MineFantasy item ids exist; files reusing a built-in id override
     an existing built-in file; optional-mod content carries a mod-loaded condition

Checks listed in PENDING belong to approved findings fixed in R5: their problems are printed as "pending <finding>"
and do not fail the run; the entry is removed when the fix lands (then they fail like any other check).
"""
import glob
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(ROOT, "src", "main", "java", "minefantasy", "mfr")
RES = os.path.join(ROOT, "src", "main", "resources")
MODID = "minefantasyreforged"
DATA = os.path.join(RES, "data", MODID)
ASSETS = os.path.join(RES, "assets", MODID)

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import convert_assets as ca  # noqa: E402

errors, notes, pending = [], [], []
PENDING = {}


def err(code, msg):
    if code in PENDING:
        pending.append(f"[{code}] pending {PENDING[code]}: {msg}")
    else:
        errors.append(f"[{code}] {msg}")


def rel(path):
    return os.path.relpath(path, ROOT).replace("\\", "/")


def read(path):
    with open(path, encoding="utf-8") as fh:
        return fh.read()


def json_files(root):
    for dirpath, _, files in os.walk(root):
        for f in sorted(files):
            if f.endswith(".json"):
                p = os.path.join(dirpath, f)
                try:
                    yield p, json.loads(read(p))
                except json.JSONDecodeError as e:
                    err("J", f"{rel(p)}: invalid JSON: {e}")


def java_sources():
    for dirpath, _, files in os.walk(JAVA):
        for f in files:
            if f.endswith(".java"):
                p = os.path.join(dirpath, f)
                yield p, read(p)


def enum_names(path, pattern):
    return {m.lower() for m in re.findall(pattern, read(os.path.join(JAVA, path)), re.M)}


# ------------------------------------------------------------------------------------------------ known names
reg = ca.Registry()
TOOLS = enum_names("tool/Tool.java", r'^\s*[A-Z_]+\("([a-z_]+)"')
SKILLS = enum_names("knowledge/Skill.java", r'^\s*[A-Z_]+\("([a-z_]+)"') | {"none"}
DYNAMICS = {"none", "to_bar", "to_ingot"}
_dyn = re.search(r"enum Dynamic \{\s*([A-Z_, ]+);", read(os.path.join(JAVA, "recipe/AnvilRecipe.java")))
if _dyn:
    DYNAMICS = {d.strip().lower() for d in _dyn.group(1).split(",")}
SERIALIZERS = set(re.findall(r'SERIALIZERS\.register\("([a-z_]+)"', read(os.path.join(JAVA, "init/MFRRecipes.java"))))
KNOWLEDGE = {e["name"] for e in json.loads(read(os.path.join(ASSETS, "knowledge", MODID, "entries.json")))["entries"]}
LANG = json.loads(read(os.path.join(ASSETS, "lang", "en_us.json")))
for name, label in ((TOOLS, "tools"), (SKILLS, "skills"), (SERIALIZERS, "recipe serializers"), (KNOWLEDGE, "research entries")):
    if not name:
        err("X", f"could not read the {label} from the source; the checks below would be meaningless")


def tag_file(kind, rid):
    ns, path = rid.split(":", 1)
    for k in (kind, kind + "s"):
        if os.path.exists(os.path.join(RES, "data", ns, "tags", k, path + ".json")):
            return True
    return False


# ------------------------------------------------------------------------------------------------ R recipes
GRID_KEYS = ("pattern", "key")
recipe_count = 0
for root in (os.path.join(DATA, "recipes"), os.path.join(RES, "data", "minecraft", "recipes")):
    for path, r in json_files(root):
        recipe_count += 1
        t = r.get("type", "")
        if t == "forge:conditional":
            continue
        ns, _, name = t.partition(":")
        if ns == MODID and name not in SERIALIZERS:
            err("R", f"{rel(path)}: unknown recipe type {t}")
        elif ns not in (MODID, "minecraft", "forge", "farmersdelight") and "conditions" not in r:
            err("R", f"{rel(path)}: recipe type {t} of another mod without a mod-loaded condition")
        if ns == MODID:
            if all(k in r for k in GRID_KEYS):
                pattern, key = r["pattern"], r["key"]
                if not pattern or len({len(row) for row in pattern}) != 1:
                    err("R", f"{rel(path)}: pattern rows differ in width")
                used = {c for row in pattern for c in row if c != " "}
                for c in sorted(used - set(key)):
                    err("R", f"{rel(path)}: pattern symbol '{c}' has no key")
                for c in sorted(set(key) - used):
                    err("R", f"{rel(path)}: key '{c}' is not used in the pattern")
            if "tool" in r and str(r["tool"]).lower() not in TOOLS:
                err("R", f"{rel(path)}: unknown tool '{r['tool']}'")
            if "skill" in r and str(r["skill"]).lower() not in SKILLS:
                err("R", f"{rel(path)}: unknown skill '{r['skill']}' (it would be ignored silently)")
            if name == "anvil" and "dynamic" in r and str(r["dynamic"]).lower() not in DYNAMICS:
                err("R", f"{rel(path)}: unknown anvil dynamic '{r['dynamic']}'")
            if name == "carpenter" and "dynamic" in r and r["dynamic"] != "timber":
                err("R", f"{rel(path)}: unknown carpenter dynamic '{r['dynamic']}'")
            res = r.get("research", "")
            # "tier" = the smelting research of the main metal (GridRecipe.TIER_RESEARCH); unknown names would count
            # as unlocked at run time (ResearchLogic), so a typo silently removes the requirement
            if res and res.lower() not in ("none", "tier") and res not in KNOWLEDGE:
                err("R", f"{rel(path)}: unknown research '{res}' (would count as unlocked)")
        for m in re.finditer(r'"tag"\s*:\s*"(%s:[^"]+)"' % MODID, json.dumps(r)):
            if not tag_file("item", m.group(1)) and not tag_file("block", m.group(1)):
                err("R", f"{rel(path)}: tag #{m.group(1)} does not exist")
for path, d in json_files(os.path.join(RES, "data")):
    if "/tags/" in path.replace("\\", "/"):
        kind = path.replace("\\", "/").split("/tags/")[1].split("/")[0]
        for v in d.get("values", []):
            v = v if isinstance(v, str) else v.get("id", "")
            if v.startswith("#" + MODID + ":") and not tag_file(kind.rstrip("s"), v[1:]):
                err("R", f"{rel(path)}: nested tag {v} does not exist")

# ------------------------------------------------------------------------------------------------ L lang
VANILLA_KEY_ROOTS = {"gui", "attribute", "container", "key", "options", "chat", "commands", "menu",
                     "selectWorld", "createWorld", "narrator", "enchantment", "potion", "stat", "subtitles"}
bad_spec = re.compile(r"%(?!%|s|\d+\$s)")
for k, v in LANG.items():
    if bad_spec.search(v.replace("%%", "")):
        err("L", f"en_us '{k}': format specifier other than %s / %n$s (the whole text would show raw): {v!r}")
literal = re.compile(r'Component\.translatable(?:WithFallback)?\(\s*"([a-z0-9_.]+)"')
for path, src in java_sources():
    for m in literal.finditer(src):
        key = m.group(1)
        if key.endswith((".", "_")):
            continue  # prefix completed at run time
        if key.split(".")[0] in VANILLA_KEY_ROOTS or ".minecraft." in key:
            continue  # Minecraft's own text
        if key not in LANG:
            err("L", f"{rel(path)}: translation key '{key}' has no en_us text")
for path, adv in json_files(os.path.join(DATA, "advancements")):
    disp = adv.get("display", {})
    for part in ("title", "description"):
        key = disp.get(part, {}).get("translate") if isinstance(disp.get(part), dict) else None
        if key and key not in LANG:
            err("L", f"{rel(path)}: advancement {part} key '{key}' has no en_us text")
for path, dt in json_files(os.path.join(DATA, "damage_type")):
    msg = dt.get("message_id")
    if msg and f"death.attack.{msg}" not in LANG:
        err("L", f"{rel(path)}: death message 'death.attack.{msg}' has no en_us text")
for name in re.findall(r'ENTITIES\.register\("([a-z0-9_]+)"', read(os.path.join(JAVA, "init/MFREntities.java"))) \
        if os.path.exists(os.path.join(JAVA, "init/MFREntities.java")) else []:
    if f"entity.{MODID}.{name}" not in LANG:
        err("L", f"entity {name}: no en_us name")

# ------------------------------------------------------------------------------------------------ S sounds
sounds_json = json.loads(read(os.path.join(ASSETS, "sounds.json")))
for event, entry in sounds_json.items():
    for s in entry.get("sounds", []):
        sid = s if isinstance(s, str) else s.get("name", "")
        if isinstance(s, dict) and s.get("type") == "event":
            continue
        ns, _, path = sid.partition(":") if ":" in sid else ("minecraft", "", sid)
        if ns == MODID and not os.path.exists(os.path.join(ASSETS, "sounds", path + ".ogg")):
            err("S", f"sounds.json {event}: missing file sounds/{path}.ogg")
    sub = entry.get("subtitle")
    if sub and sub not in LANG:
        err("S", f"sounds.json {event}: subtitle '{sub}' has no en_us text")
sound_src = os.path.join(JAVA, "init/MFRSounds.java")
if os.path.exists(sound_src):
    for name in re.findall(r'register\w*\("([a-z0-9_.]+)"', read(sound_src)):
        if name not in sounds_json:
            err("S", f"sound event {name} is registered but has no sounds.json entry")

# ------------------------------------------------------------------------------------------------ W worldgen
wg = os.path.join(DATA, "worldgen")


def wg_exists(kind, rid):
    if not isinstance(rid, str):
        return True  # inline definition
    ns, _, path = rid.partition(":")
    return ns != MODID or os.path.exists(os.path.join(wg, kind, path + ".json"))


for path, pf in json_files(os.path.join(wg, "placed_feature")):
    if not wg_exists("configured_feature", pf.get("feature")):
        err("W", f"{rel(path)}: configured feature {pf.get('feature')} does not exist")
for path, bm in json_files(os.path.join(DATA, "forge", "biome_modifier")):
    feats = bm.get("features", [])
    for f in ([feats] if isinstance(feats, str) else feats):
        if isinstance(f, str) and not f.startswith("#") and not wg_exists("placed_feature", f):
            err("W", f"{rel(path)}: placed feature {f} does not exist")

# ------------------------------------------------------------------------------------------------ G loot modifiers
glm = os.path.join(RES, "data", "forge", "loot_modifiers", "global_loot_modifiers.json")
if os.path.exists(glm):
    for entry in json.loads(read(glm)).get("entries", []):
        ns, _, path = entry.partition(":")
        if not os.path.exists(os.path.join(RES, "data", ns, "loot_modifiers", path + ".json")):
            err("G", f"global loot modifier {entry} has no file")

# ------------------------------------------------------------------------------------------------ P Ponder
ponder_java = os.path.join(JAVA, "compat", "ponder")
if os.path.isdir(ponder_java):
    import ponder_lang  # noqa: E402
    import ponder_schematics  # noqa: E402
    registrations = read(os.path.join(ponder_java, "MFRPonderScenes.java"))
    boards = re.findall(r'\.addStoryBoard\(\s*"([a-z0-9_/]+)"\s*,\s*(\w+)::(\w+)', registrations)
    if len(boards) != len(re.findall(r"\.addStoryBoard\(", registrations)):
        err("P", "MFRPonderScenes: an addStoryBoard(...) not of the form (\"name\", Class::method)")
    count = re.search(r"SCENE_COUNT\s*=\s*(\d+)", registrations)
    if not count or int(count.group(1)) != len(boards):
        err("P", f"MFRPonderScenes.SCENE_COUNT is {count.group(1) if count else '?'}, {len(boards)} storyboards are registered")
    # every storyboard: its method exists, its scene id is the storyboard name, its schematic exists and is current
    methods = {(os.path.basename(f)[:-5], m): (scene_id, f) for f, m, scene_id, _, _, _ in ponder_lang.scenes()}
    for name, cls, method in boards:
        if (cls, method) not in methods:
            err("P", f"storyboard {name}: {cls}.{method}(SceneBuilder, SceneBuildingUtil) not found in compat/ponder")
        elif methods[(cls, method)][0] != name:
            err("P", f"storyboard {name}: {cls}.{method} titles its scene '{methods[(cls, method)][0]}' (use the storyboard name)")
        if not os.path.exists(os.path.join(ASSETS, "ponder", name + ".nbt")):
            err("P", f"storyboard {name}: schematic ponder/{name}.nbt does not exist (tools/ponder_schematics.py)")
        if name not in ponder_schematics.SCENES:
            err("P", f"storyboard {name}: no layout in tools/ponder_schematics.py")
    for name, data in ponder_schematics.expected_files().items():
        path = os.path.join(ASSETS, "ponder", name)
        if os.path.exists(path) and open(path, "rb").read() != data:
            err("P", f"ponder/{name} differs from tools/ponder_schematics.py (run it)")
    for f in sorted(glob.glob(os.path.join(ASSETS, "ponder", "*.nbt"))):
        if os.path.basename(f)[:-4] not in {b[0] for b in boards}:
            err("P", f"ponder/{os.path.basename(f)}: no storyboard uses it")
    # schematic blocks: the block exists; each property is one the block's class declares, with a valid value
    blocks_src = read(os.path.join(JAVA, "init", "MFRBlocks.java"))

    HORIZONTAL = {"north", "south", "east", "west"}
    class_files = {os.path.basename(f)[:-5]: f for f in glob.glob(os.path.join(JAVA, "**", "*.java"), recursive=True)}

    def block_class(block_id):
        m = re.search(rf'(?:register|registerWithItem|blockOnly)\("{block_id}",\s*\(\)\s*->\s*new\s+([\w.]+)\(', blocks_src)
        if m:
            return m.group(1).split(".")[-1]
        helper = re.search(rf'=\s*(\w+)\("{block_id}"', blocks_src)  # registered through a helper: anvil("...", ...)
        name = helper.group(1) if helper else None
        for _ in range(4):  # helpers may call helpers: cake(...) -> foodBlock(...)
            body = re.search(rf"private static RegistryObject<\w+> {name}\([^)]*\)\s*\{{(.*?)\n\t\}}", blocks_src, re.S) if name else None
            if not body:
                return None
            m = re.search(r"new\s+([\w.]+)\(", body.group(1))
            if m:
                return m.group(1).split(".")[-1]
            call = re.search(r"return\s+(\w+)\(", body.group(1))
            name = call.group(1) if call else None
        return None

    def declared_properties(block_id):
        cls = block_class(block_id)
        props, found = {}, cls is not None
        while cls:
            path = class_files.get(cls)
            if not path:
                break
            src = read(path)
            for kind, pname, rest in re.findall(r'(Boolean|Integer|Enum|Direction)Property\.create\("([a-z_]+)"([^;]*)', src):
                rng = re.match(r"\s*,\s*(\d+)\s*,\s*(\d+)", rest) if kind == "Integer" else None
                props[pname] = ({"true", "false"} if kind == "Boolean"
                                else {str(i) for i in range(int(rng.group(1)), int(rng.group(2)) + 1)} if rng else None)
            for const in re.findall(r"BlockStateProperties\.([A-Z_]+)", src):
                if const in ("LIT", "NORTH", "EAST", "SOUTH", "WEST", "UP", "DOWN", "WATERLOGGED", "POWERED", "OPEN"):
                    props[const.lower()] = {"true", "false"}
                elif const == "HORIZONTAL_FACING":
                    props["facing"] = HORIZONTAL
                elif const.endswith("FACING"):
                    props["facing"] = None
            for const in re.findall(r"PipeBlock\.(NORTH|EAST|SOUTH|WEST|UP|DOWN)\b", src):
                props[const.lower()] = {"true", "false"}
            if "HorizontalDirectionalBlock.FACING" in src:
                props["facing"] = HORIZONTAL
            sup = re.search(rf"class {cls}\b[^{{]*\bextends\s+(\w+)", src)
            cls = sup.group(1) if sup else None
            if cls == "HorizontalDirectionalBlock":
                props["facing"] = HORIZONTAL
        return props if found else None

    for scene_name, layout in ponder_schematics.SCENES.items():
        for pos, (bid, props, *_) in layout["blocks"].items():
            ns, path = bid.split(":", 1)
            if ns == MODID:
                if not os.path.exists(os.path.join(ASSETS, "blockstates", path + ".json")):
                    err("P", f"schematic {scene_name} {pos}: block {bid} does not exist")
                    continue
                declared = declared_properties(path)
                if declared is None:
                    err("P", f"schematic {scene_name} {pos}: block {bid} not found in MFRBlocks")
                    continue
                for k, v in props.items():
                    if k not in declared:
                        err("P", f"schematic {scene_name} {pos}: {bid} has no property '{k}'")
                    elif declared[k] is not None and v not in declared[k]:
                        err("P", f"schematic {scene_name} {pos}: {bid} {k}={v} is not a valid value {sorted(declared[k])}")
            elif ns != "minecraft":
                err("P", f"schematic {scene_name} {pos}: block {bid} of another mod (schematics use MineFantasy and vanilla blocks only)")
    # texts: the scene code's texts are in en_us.json word for word; no leftover scene keys
    entries, problems = ponder_lang.lang_entries()
    for p in problems:
        err("P", p)
    for k, v in entries.items():
        if LANG.get(k) != v:
            err("P", f"en_us '{k}' {'missing' if k not in LANG else 'differs from the scene code'} (tools/convert_assets.py writes it)")
    for k in LANG:
        if k.startswith(f"{MODID}.ponder.") and k not in entries:
            err("P", f"en_us '{k}': no scene has this text")
    notes.append(f"Ponder: {len(boards)} storyboards, {len(entries)} scene texts, {len(ponder_schematics.SCENES)} schematics checked")
else:
    notes.append("Ponder: no compat/ponder package yet (check P inactive)")

# ------------------------------------------------------------------------------------------------ N packet handlers
# Every message on a SimpleChannel must run on the game thread: registered with consumerMainThread (Forge wraps the
# handler in enqueueWork), or with consumerNetworkThread / consumer and a handler that queues its own work. The first
# version of this check read only the handler bodies and missed consumerMainThread (R4-03, corrected 2026-12-27).
handlers = 0
handler_files = {}
for path, src in java_sources():
    for m in re.finditer(r"void\s+handle\s*\(\s*Supplier<NetworkEvent\.Context>", src):
        start = src.index("{", m.end())
        depth, end = 0, start
        for i in range(start, len(src)):
            depth += {"{": 1, "}": -1}.get(src[i], 0)
            if depth == 0:
                end = i
                break
        handler_files.setdefault(path, []).append("enqueueWork" in src[start:end])
for path, src in java_sources():
    if "/gametest/" in path.replace("\\", "/"):
        continue
    for m in re.finditer(r"messageBuilder\(\s*([\w.]+)\.class[^;]*?\.(consumerMainThread|consumerNetworkThread|consumer)\(\s*([\w.]+)::handle\s*\)", src, re.S):
        handlers += 1
        message, mode = m.group(1).split(".")[-1], m.group(2)
        if mode == "consumerMainThread":
            continue
        owner = [p for p in handler_files if p.endswith(os.sep + message.split("$")[0] + ".java") or message in read(p)]
        if not any(all(flags) for p in owner for flags in [handler_files[p]]):
            err("N", f"{rel(path)}: {message} is handled on the network thread ({mode} without enqueueWork in its handler)")
if handlers == 0:
    err("N", "no packet registrations found (check N would prove nothing)")
notes.append(f"{handlers} packet registrations checked for game-thread handling")

# ------------------------------------------------------------------------------------------------ T: GameTest status
# Since R5 every GameTest is required: no optional tests, no r5_* names, no pending helper (an expected failure must
# never hide an unexpected one).
gt_tests = 0
for path in sorted(glob.glob(os.path.join(ROOT, "src", "gametest", "java", "**", "*.java"), recursive=True)):
    src = read(path)
    # comments or other annotations may stand between @GameTest and the method
    for m in re.finditer(r"@GameTest\(([^)]*)\)(?:(?!@GameTest\().)*?public\s+static\s+void\s+(\w+)", src, re.S):
        gt_tests += 1
        args, name = m.group(1), m.group(2)
        optional = re.search(r"required\s*=\s*false", args) is not None
        if optional or name.startswith("r5_"):
            err("T", f"{rel(path)}: {name} is optional or named r5_*; every test must be required")
    if re.search(r"\bGt\.pending\(|HarnessLog\.pending\(", src):
        err("T", f"{rel(path)}: uses a pending (expected-failure) helper")
for path in sorted(glob.glob(os.path.join(ROOT, "src", "harness", "java", "**", "*.java"), recursive=True)):
    if re.search(r"HarnessLog\.pending\(|R5-PENDING", read(path)):
        err("T", f"{rel(path)}: harness check reported as pending (expected failure)")
declared = sum(len(re.findall(r"@GameTest\(", read(p_))) for p_ in glob.glob(os.path.join(ROOT, "src", "gametest", "java", "**", "*.java"), recursive=True))
if declared != gt_tests:
    err("T", f"{declared} @GameTest annotations but {gt_tests} test methods matched (check T would miss some)")
notes.append(f"{gt_tests} GameTests checked for required/optional status")

# ------------------------------------------------------------------------------------------------ D example datapack
EXAMPLE = os.path.join(ROOT, "examples", "datapack", "minefantasy_example")
ITEMS = set()
with open(os.path.join(ROOT, "audit", "inventory", "port.csv"), encoding="utf-8") as fh:
    for line in fh:
        parts = line.strip().split(",")
        if len(parts) >= 2 and parts[0] in ("item", "block"):   # blocks have block items
            ITEMS.add(parts[1])
RECIPE_FIELDS = {   # required fields per recipe type, from the serializers
    "anvil": ("pattern", "key", "result"), "carpenter": ("pattern", "key", "result"), "kitchen_bench": ("pattern", "key", "result"),
    "alloy": ("result",), "bloomery": ("ingredient", "result"), "big_furnace": ("ingredient", "result"),
    "blast_furnace": ("ingredient", "result"), "quern": ("ingredient", "result"), "roast": ("ingredient", "result"),
    "salvage": ("ingredient", "outputs"), "special": ("ingredient", "catalyst", "result"), "tanner": ("ingredient", "result"),
    "transformation": ("tool",), "timber": (), "syringe": ()}
MAP_FIELDS = {"armour_weights": ("entries",), "food_stats": ("entries",), "forge_fuels": ("ingredient", "duration", "temperature"),
              "blast_fuels": ("ingredient", "burn_time"), "carbon": ("ingredient",), "heatables": ("ingredient",),
              "random_drops": ("tool", "block", "drop", "chance"), "crafter_tools": ("items", "tool", "tier", "efficiency"),
              "damage_ratios": (), "materials": ()}
OPTIONAL_MODS = ("farmersdelight",)
example_files = 0


def has_mod_condition(d, mod):
    return any(c.get("type") == "forge:mod_loaded" and c.get("modid") == mod for c in d.get("conditions", []))


if os.path.isdir(EXAMPLE):
    try:
        mcmeta = json.loads(read(os.path.join(EXAMPLE, "pack.mcmeta")))
        if mcmeta.get("pack", {}).get("pack_format") != 15:
            err("D", "example pack.mcmeta: pack_format must be 15 (Minecraft 1.20.1)")
    except (OSError, json.JSONDecodeError) as e:
        err("D", f"example pack.mcmeta unreadable: {e}")
    for path, d in json_files(os.path.join(EXAMPLE, "data")):
        example_files += 1
        rp = os.path.relpath(path, os.path.join(EXAMPLE, "data")).replace("\\", "/")
        ns, kind_path = rp.split("/", 1)
        text = json.dumps(d)
        for m in re.finditer(r'"(%s:[a-z0-9_/]+)"' % MODID, text):
            rid = m.group(1)
            if '"item": "%s"' % rid in text or '"%s"' % rid in json.dumps(d.get("items", [])) or '"%s"' % rid in json.dumps(d.get("values", [])):
                if rid not in ITEMS:
                    err("D", f"{rel(path)}: {rid} is not a MineFantasy item")
        for mod in OPTIONAL_MODS:
            if f'"{mod}:' in text and not has_mod_condition(d, mod) and "/crafter_tools/" not in rp and "/damage_ratios/" not in rp:
                err("D", f"{rel(path)}: uses {mod} content without a forge:mod_loaded condition")
        conditions_only = set(d) == {"conditions"}
        if ns == MODID:
            # same id as a built-in file: must override or disable something that exists
            if not os.path.exists(os.path.join(DATA, kind_path)):
                err("D", f"{rel(path)}: reuses the built-in namespace but {MODID}:{kind_path} does not exist")
        if conditions_only:
            continue
        if kind_path.startswith("recipes/"):
            t = d.get("type", "")
            tns, _, tname = t.partition(":")
            if tns != MODID or tname not in SERIALIZERS:
                err("D", f"{rel(path)}: not a MineFantasy recipe type: {t}")
                continue
            for f in RECIPE_FIELDS.get(tname, ()):
                if f not in d:
                    err("D", f"{rel(path)}: missing required field '{f}' for {t}")
            if "tool" in d and str(d["tool"]).lower() not in TOOLS:
                err("D", f"{rel(path)}: unknown tool '{d['tool']}'")
            if "skill" in d and str(d["skill"]).lower() not in SKILLS:
                err("D", f"{rel(path)}: unknown skill '{d['skill']}'")
            res = d.get("research", "")
            if res and res.lower() not in ("none", "tier") and res not in KNOWLEDGE:
                err("D", f"{rel(path)}: unknown research '{res}' (would count as unlocked)")
            if tname == "special" and d.get("design", "ornate") not in ("ornate", "dragonforged"):
                err("D", f"{rel(path)}: unknown design '{d.get('design')}'")
            if all(k in d for k in GRID_KEYS):
                used = {c for row in d["pattern"] for c in row if c != " "}
                if used != set(d["key"]) or len({len(row) for row in d["pattern"]}) != 1:
                    err("D", f"{rel(path)}: pattern and key don't match")
        elif kind_path.startswith(MODID + "/"):
            kind = kind_path.split("/")[1]
            if kind not in MAP_FIELDS:
                err("D", f"{rel(path)}: unknown data map folder '{kind}'")
                continue
            for f in MAP_FIELDS[kind]:
                if f not in d:
                    err("D", f"{rel(path)}: missing required field '{f}' for {kind}")
            if kind == "crafter_tools" and str(d.get("tool", "")).lower() not in TOOLS - {"hands", "other"}:
                err("D", f"{rel(path)}: unknown tool '{d.get('tool')}'")
            if kind == "damage_ratios" and not (d.get("items") or d.get("entities")):
                err("D", f"{rel(path)}: needs items or entities")
            if kind == "random_drops" and str(d.get("tool", "")).lower() not in ("handpick", "trow"):
                err("D", f"{rel(path)}: tool must be handpick or trow")
            if kind == "armour_weights":
                for e in d.get("entries", []):
                    if str(e.get("class", "medium")).lower() not in ("light", "medium", "heavy"):
                        err("D", f"{rel(path)}: unknown weight class '{e.get('class')}'")
        elif "/tags/" not in "/" + kind_path:
            err("D", f"{rel(path)}: neither a recipe, a data map nor a tag")
    notes.append(f"example datapack: {example_files} data files checked")
else:
    err("D", "examples/datapack/minefantasy_example is missing")

# ------------------------------------------------------------------------------------------------ report
notes.insert(0, f"{recipe_count} recipes, {len(LANG)} lang keys, {len(sounds_json)} sound events, "
                f"{len(SERIALIZERS)} serializers, {len(KNOWLEDGE)} research entries, tools {len(TOOLS)}, skills {len(SKILLS) - 1}")
for n in notes:
    print("preflight:", n)
for p_ in pending:
    print(p_)
if errors:
    print("\n".join(errors))
    print(f"preflight: {len(errors)} error(s)")
    sys.exit(1)
print("preflight: OK")
