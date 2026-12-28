#!/usr/bin/env python3
"""
MineFantasy Reforged 1.20.1 port: asset/data converter.

    python tools/convert_assets.py <path to the MineFantasyReforged 1.12.2 checkout>

Reads the 1.12.2 resources and the registry names declared in the port's Java sources (MFRItems / MFRBlocks), then
writes into src/main/resources:
  - textures (blocks -> block, items -> item), lang JSON (en_us, ru_ru, zh_cn)
  - custom materials (assets/minefantasyreforged/materials/minefantasyreforged/*.json) with 1.20 ingredients
  - blockstates, block/item models, block loot tables, tags
  - vanilla crafting/smelting recipes that only use ported items, plus vanilla recipe overrides
  - worldgen (configured/placed features + biome modifiers) from the 1.12.2 ConfigWorldGen defaults
Generated files are overwritten; hand written files live in tools/static and are copied over last.
"""

import json
import math
import os
import re
import shutil
import sys

MODID = "minefantasyreforged"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(OUT, "assets", MODID)
DATA = os.path.join(OUT, "data")
JAVA = os.path.join(ROOT, "src", "main", "java", "minefantasy", "mfr")

# 1.12.2 id -> 1.20.1 id, for everything that moved to vanilla or got renamed in the port
RENAMES = {
    f"{MODID}:copper_ingot": "minecraft:copper_ingot",
    f"{MODID}:copper_ore": "minecraft:copper_ore",
    f"{MODID}:copper_block": "minecraft:copper_block",
    f"{MODID}:ore_copper": "minecraft:raw_copper",
    f"{MODID}:ore_iron": "minecraft:raw_iron",
    f"{MODID}:ore_gold": "minecraft:raw_gold",
    f"{MODID}:ore_tin": f"{MODID}:raw_tin",
    f"{MODID}:ore_silver": f"{MODID}:raw_silver",
    f"{MODID}:ore_tungsten": f"{MODID}:raw_tungsten",
}

# 1.12.2 vanilla ids (with metadata) used by MFR recipes -> 1.20.1
VANILLA = {
    ("minecraft:planks", 0): "minecraft:oak_planks", ("minecraft:planks", 1): "minecraft:spruce_planks",
    ("minecraft:planks", 2): "minecraft:birch_planks", ("minecraft:planks", 3): "minecraft:jungle_planks",
    ("minecraft:planks", 4): "minecraft:acacia_planks", ("minecraft:planks", 5): "minecraft:dark_oak_planks",
    ("minecraft:stonebrick", 0): "minecraft:stone_bricks", ("minecraft:stonebrick", 1): "minecraft:mossy_stone_bricks",
    ("minecraft:stonebrick", 2): "minecraft:cracked_stone_bricks", ("minecraft:stone", 0): "minecraft:stone",
    ("minecraft:dye", 15): "minecraft:bone_meal", ("minecraft:dye", 4): "minecraft:lapis_lazuli",
    ("minecraft:coal", 1): "minecraft:charcoal", ("minecraft:wool", 0): "minecraft:white_wool",
    ("minecraft:hardened_clay", 0): "minecraft:terracotta", ("minecraft:reeds", 0): "minecraft:sugar_cane",
    ("minecraft:brick_block", 0): "minecraft:bricks", ("minecraft:netherbrick", 0): "minecraft:nether_brick",
    ("minecraft:grass", 0): "minecraft:grass_block", ("minecraft:log", 0): "minecraft:oak_log",
    ("minecraft:wooden_slab", 0): "minecraft:oak_slab", ("minecraft:stone_slab", 0): "minecraft:smooth_stone_slab",
    ("minecraft:fence", 0): "minecraft:oak_fence", ("minecraft:fence_gate", 0): "minecraft:oak_fence_gate",
    ("minecraft:trapdoor", 0): "minecraft:oak_trapdoor", ("minecraft:wooden_door", 0): "minecraft:oak_door",
    ("minecraft:boat", 0): "minecraft:oak_boat", ("minecraft:sign", 0): "minecraft:oak_sign",
    ("minecraft:wooden_pressure_plate", 0): "minecraft:oak_pressure_plate", ("minecraft:wooden_button", 0): "minecraft:oak_button",
    ("minecraft:red_flower", 0): "minecraft:poppy", ("minecraft:yellow_flower", 0): "minecraft:dandelion",
    ("minecraft:tallgrass", 1): "minecraft:grass", ("minecraft:fish", 0): "minecraft:cod",
    ("minecraft:cooked_fish", 0): "minecraft:cooked_cod", ("minecraft:fish", 1): "minecraft:salmon",
    ("minecraft:skull", 1): "minecraft:wither_skeleton_skull", ("minecraft:golden_rail", 0): "minecraft:powered_rail",
    ("minecraft:web", 0): "minecraft:cobweb", ("minecraft:snow", 0): "minecraft:snow_block",
    ("minecraft:lit_pumpkin", 0): "minecraft:jack_o_lantern", ("minecraft:noteblock", 0): "minecraft:note_block",
    ("minecraft:speckled_melon", 0): "minecraft:glistering_melon_slice", ("minecraft:melon", 0): "minecraft:melon_slice",
    ("minecraft:coal", 0): "minecraft:coal", ("minecraft:dye", 1): "minecraft:red_dye", ("minecraft:dye", 2): "minecraft:green_dye",
    ("minecraft:dye", 5): "minecraft:purple_dye", ("minecraft:dye", 12): "minecraft:light_blue_dye",
    ("minecraft:dye", 14): "minecraft:orange_dye",
}
# 1.12.2 metadata variants and ids renamed since (audit MFR-005, MFR-006)
VANILLA.update({
    ("minecraft:stone", 1): "minecraft:granite", ("minecraft:stone", 2): "minecraft:polished_granite",
    ("minecraft:stone", 3): "minecraft:diorite", ("minecraft:stone", 4): "minecraft:polished_diorite",
    ("minecraft:stone", 5): "minecraft:andesite", ("minecraft:stone", 6): "minecraft:polished_andesite",
    ("minecraft:sandstone", 1): "minecraft:chiseled_sandstone", ("minecraft:sandstone", 2): "minecraft:cut_sandstone",
    ("minecraft:red_sandstone", 1): "minecraft:chiseled_red_sandstone", ("minecraft:red_sandstone", 2): "minecraft:cut_red_sandstone",
    ("minecraft:sand", 1): "minecraft:red_sand", ("minecraft:prismarine", 1): "minecraft:prismarine_bricks",
    ("minecraft:prismarine", 2): "minecraft:dark_prismarine", ("minecraft:quartz_block", 1): "minecraft:chiseled_quartz_block",
    ("minecraft:quartz_block", 2): "minecraft:quartz_pillar", ("minecraft:stonebrick", 3): "minecraft:chiseled_stone_bricks",
    ("minecraft:stone_slab2", 0): "minecraft:red_sandstone_slab", ("minecraft:chorus_fruit_popped", 0): "minecraft:popped_chorus_fruit",
    ("minecraft:end_bricks", 0): "minecraft:end_stone_bricks", ("minecraft:magma", 0): "minecraft:magma_block",
    ("minecraft:deadbush", 0): "minecraft:dead_bush", ("minecraft:red_nether_brick", 0): "minecraft:red_nether_bricks",
    ("minecraft:purpur_shulker_box", 0): "minecraft:purple_shulker_box",
})


class UnmappedVanilla(Exception):
    """A 1.12.2 vanilla id or metadata variant with no 1.20.1 mapping: add it to VANILLA (audit: be strict)"""


def vanilla_id(item, data=0):
    """1.12.2 id + metadata -> 1.20.1 id. Fails on a vanilla metadata variant it doesn't know rather than guessing."""
    if (item, data) in VANILLA:
        return VANILLA[(item, data)]
    if item.startswith("minecraft:") and data not in (0, 32767):
        raise UnmappedVanilla(f"{item} data {data}")
    return RENAMES.get(item, item)


# 1.12.2 metadata colours (wool/carpet/glass order; banners count the other way, by dye damage)
COLOURS = ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple",
           "blue", "brown", "green", "red", "black")
for _meta, _colour in enumerate(COLOURS):
    VANILLA.setdefault(("minecraft:wool", _meta), f"minecraft:{_colour}_wool")
    VANILLA.setdefault(("minecraft:carpet", _meta), f"minecraft:{_colour}_carpet")
    VANILLA.setdefault(("minecraft:stained_glass", _meta), f"minecraft:{_colour}_stained_glass")
    VANILLA.setdefault(("minecraft:stained_glass_pane", _meta), f"minecraft:{_colour}_stained_glass_pane")
    VANILLA.setdefault(("minecraft:stained_hardened_clay", _meta), f"minecraft:{_colour}_terracotta")
    VANILLA.setdefault(("minecraft:banner", 15 - _meta), f"minecraft:{_colour}_banner")
    VANILLA.setdefault(("minecraft:bed", _meta), f"minecraft:{_colour}_bed")
for _meta, _dye in enumerate(("ink_sac", "red_dye", "green_dye", "cocoa_beans", "lapis_lazuli", "purple_dye", "cyan_dye",
                              "light_gray_dye", "gray_dye", "pink_dye", "lime_dye", "yellow_dye", "light_blue_dye",
                              "magenta_dye", "orange_dye", "bone_meal")):
    VANILLA.setdefault(("minecraft:dye", _meta), f"minecraft:{_dye}")
for _meta, _wood in enumerate(("oak", "spruce", "birch", "jungle", "acacia", "dark_oak")):
    VANILLA.setdefault(("minecraft:wooden_slab", _meta), f"minecraft:{_wood}_slab")
for _meta, _slab in enumerate(("smooth_stone", "sandstone", "petrified_oak", "cobblestone", "brick", "stone_brick",
                               "nether_brick", "quartz")):
    VANILLA.setdefault(("minecraft:stone_slab", _meta), f"minecraft:{_slab}_slab")

# 1.12.2 items used with the wildcard metadata 32767: any variant -> a tag
WILDCARD_TAGS = {"minecraft:wool": "minecraft:wool", "minecraft:coal": "minecraft:coals", "minecraft:planks": "minecraft:planks",
                 "minecraft:log": "minecraft:logs", "minecraft:dye": "forge:dyes"}

# 1.12.2 ore dictionary names that are a single vanilla item now (no forge tag for them)
ORE_ITEMS = {"paper": "minecraft:paper"}

# 1.12.2 vanilla ids that only exist with metadata (unmapped variants must not slip through)
OLD_VANILLA_IDS = {k[0] for k in VANILLA} - set(VANILLA.values())

# 1.12.2 ore dictionary names -> 1.20.1 tags
ORE_DICT = {
    "plankWood": "minecraft:planks", "logWood": "minecraft:logs", "stickWood": "forge:rods/wooden",
    "slabWood": "minecraft:wooden_slabs", "stairWood": "minecraft:wooden_stairs", "treeLeaves": "minecraft:leaves",
    "treeSapling": "minecraft:saplings", "cobblestone": "forge:cobblestone", "stone": "forge:stone",
    "sand": "forge:sand", "gravel": "forge:gravel", "string": "forge:string", "leather": "forge:leather",
    "feather": "forge:feathers", "gunpowder": "forge:gunpowder", "dustRedstone": "forge:dusts/redstone",
    "dustGlowstone": "forge:dusts/glowstone", "gemDiamond": "forge:gems/diamond", "gemEmerald": "forge:gems/emerald",
    "gemQuartz": "forge:gems/quartz", "gemLapis": "forge:gems/lapis", "enderpearl": "forge:ender_pearls",
    "obsidian": "forge:obsidian", "blockGlass": "forge:glass", "paneGlass": "forge:glass_panes",
    "chestWood": "forge:chests/wooden", "slimeball": "forge:slimeballs", "bone": "forge:bones",
    "egg": "forge:eggs", "cropWheat": "forge:crops/wheat", "cropCarrot": "forge:crops/carrot",
    "cropPotato": "forge:crops/potato", "dye": "forge:dyes", "wool": "minecraft:wool", "vine": f"{MODID}:vines",
    "dirt": "minecraft:dirt", "limestone": f"{MODID}:limestone", "stoneLimestone": f"{MODID}:limestone",
    "dragonHeart": f"{MODID}:dragon_hearts", "listAllIngots": "forge:ingots",
    "raw_meat": f"{MODID}:raw_meat", "listAllmeatraw": f"{MODID}:raw_meat", "listAllfishraw": f"{MODID}:raw_meat",
}


def ore_dict_tag(name):
    """ingotSteel -> forge:ingots/steel, blockTin -> forge:storage_blocks/tin, oreTin -> forge:ores/tin"""
    if name in ORE_DICT:
        return ORE_DICT[name]
    for prefix, folder in (("ingot", "ingots"), ("nugget", "nuggets"), ("block", "storage_blocks"),
                           ("ore", "ores"), ("dust", "dusts"), ("gem", "gems"), ("plate", "plates")):
        if name.startswith(prefix) and len(name) > len(prefix) and name[len(prefix)].isupper():
            return f"forge:{folder}/" + snake(name[len(prefix):])
    return None


def snake(camel):
    return re.sub(r"(?<!^)(?=[A-Z])", "_", camel).lower()


# --------------------------------------------------------------------------------------------- helpers

def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def read_json(path):
    with open(path, encoding="utf-8-sig") as f:
        return json.load(f)


def rl(name):
    return name if ":" in name else f"{MODID}:{name}"


def tex(path):
    """minefantasyreforged:blocks/x -> minefantasyreforged:block/x"""
    if ":" in path:
        ns, p = path.split(":", 1)
    else:
        ns, p = "minecraft", path
    p = re.sub(r"^blocks/", "block/", p)
    p = re.sub(r"^items/", "item/", p)
    return f"{ns}:{p}"


def java_names(file, pattern):
    with open(os.path.join(JAVA, file), encoding="utf-8") as f:
        return re.findall(pattern, f.read())


VANILLA_IDS = {line.strip() for line in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "vanilla_ids.txt"))
               if line.strip() and not line.startswith("#")}


class Registry:
    """What the Java code registers, so the generated data only references existing things"""

    def __init__(self):
        self.blocks = []  # (kind, name)
        for kind, name in java_names("init/MFRBlocks.java", r'= (\w+)\("([a-z0-9_]+)"'):
            self.blocks.append(("simple" if kind == "glassBlock" else kind.removesuffix("Fire"), name))
        self.block_kind = dict((n, k) for k, n in self.blocks)
        self.items = []  # (kind, name)
        for kind, name in java_names("init/MFRItems.java", r'= (\w+)\("([a-z0-9_]+)"'):
            self.items.append((kind, name))
        for name in java_names("init/MFRItems.java", r'= ITEMS\.register\("([a-z0-9_]+)"'):
            self.items.append(("special", name))
        self.ids = {rl(n) for _, n in self.blocks} | {rl(n) for _, n in self.items}

    def has(self, item_id):
        if item_id.startswith("minecraft:"):
            # checked against the real 1.20.1 ids, not just the namespace (audit MFR-016)
            return item_id in VANILLA_IDS
        return item_id in self.ids


# --------------------------------------------------------------------------------------------- textures + lang

def copy_textures(src):
    src_tex = os.path.join(src, "textures")
    dst_tex = os.path.join(ASSETS, "textures")
    if os.path.isdir(dst_tex):
        shutil.rmtree(dst_tex)
    count = 0
    for folder in os.listdir(src_tex):
        target = {"blocks": "block", "items": "item"}.get(folder, folder)
        # unused 1.12.2 files whose capitals aren't valid resource locations (audit MFR-019)
        shutil.copytree(os.path.join(src_tex, folder), os.path.join(dst_tex, target),
                        ignore=lambda d, names: [n for n in names if n != n.lower()])
        count += sum(len(files) for _, _, files in os.walk(os.path.join(dst_tex, target)))
    print(f"textures: {count} files, {clean_alpha(dst_tex)} cleaned")


def clean_alpha(root):
    """
    1.12.2 rendered everything with an alpha test that dropped pixels under 10% opacity, so many MFR textures carry
    near invisible leftovers (alpha 1-25). 1.20.1 GUIs draw those as solid colour and they make cutout blocks look
    translucent, so they become fully transparent here, which is what 1.12.2 showed.
    """
    from PIL import Image
    cleaned = 0
    for dirpath, _, files in os.walk(root):
        for f in files:
            if not f.endswith(".png"):
                continue
            path = os.path.join(dirpath, f)
            im = Image.open(path)
            if im.mode not in ("RGBA", "LA", "P") and "transparency" not in im.info:
                continue
            rgba = im.convert("RGBA")
            alpha = rgba.getchannel("A")
            if not any(alpha.histogram()[1:26]):
                continue
            pixels = rgba.load()
            for y in range(rgba.height):
                for x in range(rgba.width):
                    if 0 < pixels[x, y][3] < 26:
                        pixels[x, y] = (0, 0, 0, 0)
            rgba.save(path)
            cleaned += 1
    return cleaned


ITEM_GROUPS = {"forgedtool": "forgedtool", "forgedweapon": "forgedweapon", "forgedarmour": "forgedarmour",
               "MFGadgets": "gadgets", "MFUtil": "utility", "MFBows": "archery", "MFMaterials": "materials",
               "MFadvancedtool": "advancedtool", "MFcrafttool": "crafttool", "MFore": "ores", "MFfood": "food",
               "MFOld": "primitive", "MFdragonforged": "dragonforged", "MFornate": "ornate"}

# lang keys that have no 1.12.2 equivalent
EXTRA_LANG = {
    "en_us": {
        "itemGroup.minefantasyreforged.building": "[MF] Building Blocks",
        "block.minefantasyreforged.anvil_blue_steel": "Blue Steel Anvil",
        "item.minefantasyreforged.hot_item": "Hot Item",
        "item.minefantasyreforged.world_gen_ancient_forge": "World Gen Placer: Ancient Forge",
        "item.minefantasyreforged.world_gen_ancient_altar": "World Gen Placer: Ancient Altar",
        "item.minefantasyreforged.world_gen_dwarven_stronghold": "World Gen Placer: Dwarven Stronghold",
        "block.minefantasyreforged.world_gen_marker": "World Gen Marker",
        "entity.minefantasyreforged.dragon": "Dragon",
        "entity.minefantasyreforged.dragon_breath": "Dragon Breath",
        "entity.minefantasyreforged.minotaur": "Minotaur",
        "entity.minefantasyreforged.hound": "Hound",
        "item.minefantasyreforged.crossbow_custom": "Crossbow",
        "entity.minefantasyreforged.arrow": "Arrow",
        "entity.minefantasyreforged.bomb": "Bomb",
        "entity.minefantasyreforged.mine": "Mine",
        "entity.minefantasyreforged.parachute": "Parachute",
        "entity.minefantasyreforged.cogwork": "Cogwork Suit",
        "death.attack.bomb.player": "%1$s was blown up by %2$s",
        "item.minefantasyreforged.bomb_custom": "Bomb",
        "item.minefantasyreforged.mine_custom": "Mine",
        "info.minefantasyreforged.crossbow.loaded": "Loaded: %1$s (%2$s/%3$s)",
        "block.minefantasyreforged.chimney_stone_thin": "Stone Chimney",
        "block.minefantasyreforged.chimney_stone_wide": "Wide Stone Chimney",
        "block.minefantasyreforged.chimney_stone_extractor_wide": "Stone Extractor Chimney",
        "block.minefantasyreforged.chimney_pipe_thin": "Smoke Pipe",
        "entity.minefantasyreforged.smoke": "Smoke",
        "info.minefantasyreforged.transformation": "%s: %s/%s",
        "attribute.weapon.twoHanded": "Two-handed",
        "block.minefantasyreforged.blast_chamber": "Blast Furnace Chamber",
        "block.minefantasyreforged.blast_heater": "Blast Furnace Heater",
        "item.minefantasyreforged.ingot_mould_filled": "Filled Ingot Mould",
        "item.minefantasyreforged.raw_tin": "Raw Tin",
        "item.minefantasyreforged.raw_silver": "Raw Silver",
        "item.minefantasyreforged.raw_tungsten": "Raw Wolframite",
        "item.minefantasyreforged.research_book": "Research Book",
        "gui.minefantasyreforged.knowledge.recipe_missing": "(shown once %1$s is ported)",
        "command.minefantasyreforged.skill.get": "%1$s: %2$s level %3$s (%4$s/%5$s xp)",
        "command.minefantasyreforged.skill.set": "Set %1$s's %2$s to level %3$s",
        "command.minefantasyreforged.skill.xp": "Gave %1$s %2$s %3$s xp",
        "command.minefantasyreforged.research.unlock": "Unlocked %2$s research for %1$s",
        "command.minefantasyreforged.research.lock": "Locked %2$s research for %1$s",
        "command.minefantasyreforged.research.unknown": "Unknown research: %1$s",
        "command.minefantasyreforged.research.list": "%1$s has %2$s research: %3$s",
        "command.minefantasyreforged.edit.no_material": "Hold an item made of a custom material",
        "command.minefantasyreforged.edit.unknown_material": "Unknown material: %1$s",
        "command.minefantasyreforged.edit.success": "Item edited",
        "material.mangrove_wood.name": "Mangrove", "material.cherry_wood.name": "Cherry",
        "material.bamboo_wood.name": "Bamboo", "material.crimson_wood.name": "Crimson",
        "material.warped_wood.name": "Warped",
    },
}

# Ponder scene texts (RP): written in the scene code, read back by tools/ponder_lang.py
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ponder_lang  # noqa: E402
EXTRA_LANG["en_us"].update(ponder_lang.lang_entries()[0])

# JEI integration text (I2)
J = "jei.minefantasyreforged."
EXTRA_LANG["en_us"].update({
    J + "category.anvil": "Anvil", J + "category.special": "Ornate & Dragonforged", J + "category.carpenter": "Carpenter Bench",
    J + "category.kitchen_bench": "Kitchen Bench", J + "category.heating": "Forge Heating", J + "category.forge_fuel": "Forge Fuel",
    J + "category.bloomery": "Bloomery", J + "category.alloy": "Crucible", J + "category.big_furnace": "Big Furnace",
    J + "category.blast_furnace": "Blast Furnace", J + "category.roast": "Stove & Oven", J + "category.quern": "Quern",
    J + "category.tanner": "Tanning Rack", J + "category.salvage": "Salvage", J + "category.transformation": "Tool on Block",
    J + "by_hand": "By hand", J + "tool": "Tool: %s", J + "tool_tier": "Tool: %s, tier %s or better",
    J + "tool_material_tier": "Tool: %s, tier set by the metal", J + "anvil_tier": "Anvil tier %s or better",
    J + "anvil_material_tier": "Anvil tier set by the metal", J + "bench_tier": "Bench tier %s or better",
    J + "strikes": "Hammer work: %s", J + "work": "Work: %s", J + "hot_output": "Comes off the anvil hot",
    J + "custom_material": "Takes its material from the bars and timber used",
    J + "dirt": "Dirties the bench by %s", J + "must_be_hot": "Must be hot: workable from %s°C (heat it in a forge, carry it with tongs)",
    J + "research": "Research: %s", J + "research_locked": "Research: %s (not unlocked)",
    J + "research_tier": "Research: smelting for the metal used", J + "skill": "Skill: %s", J + "skill_xp": "Skill: %s (+%s xp)",
    J + "catalyst_slot": "Put this alone in the anvil's output slot", J + "special_how": "Forge the item with this in the output slot",
    J + "special_keeps": "Keeps its materials and quality", J + "dragonforge": "Ritual: lit forges within 4 blocks, %s°C in total",
    J + "carbon": "Carbon: one piece serves %s", J + "bloomery_tier": "Bloomery tier %s", J + "furnace_tier": "Furnace tier %s or better",
    J + "crucible_tier": "Crucible tier %s or better", J + "alloy_repeat": "Up to %s times the ratio at once",
    J + "oven": "In an oven", J + "stove": "On a stove", J + "temperature_range": "Cooks between %s°C and %s°C",
    J + "cook_time": "Cooking needed: %s (faster when hotter)", J + "burnt": "Burns if left in past %s",
    J + "pot_used": "The pot is used up", J + "pot_kept": "The pot is given back",
    J + "salvage_how": "Drop it on the salvage station, then right-click", J + "salvage_material": "Made of the salvaged item's material",
    J + "transformation_how": "Right-click the block with a %s", J + "uses": "Takes %s uses", J + "offhand": "Hold this in the off hand",
    J + "workable": "Workable from %s°C", J + "unstable": "Unstable above %s°C", J + "by_metal": "Depends on the metal",
    J + "heating_how": "Heat in a forge; work it on an anvil while workable",
    J + "fuel_temperature": "Burns up to %s°C", J + "fuel_duration": "Fuel value: %s", J + "fuel_lights": "Lights the forge",
    J + "fuel_refined": "Refined fuel",
    J + "info.forge": "Burns forge fuel to heat metal. Put bars, ingots and hunks on it to heat them; work them on an anvil while they are workable, before they turn unstable. Bellows push the heat to 1.5x or 2x. Neighbouring forges share heat and fuel. Hot forges indoors give off smoke.",
    J + "info.bellows": "Use it beside a forge or big furnace heater to push the fire hotter.",
    J + "info.trough": "Holds water (buckets, bottles, rain). Quenching hot items in it with tongs does no harm; quenching in plain water can damage them (config hardcoreQuench).",
    J + "info.tongs": "Grab hot items from the forge, the anvil output and the ground, put them back, and quench them. Hot metal can't be picked up by hand and burns in the inventory (config hotBurn).",
    J + "info.anvil": "Lay the pattern out in the grid (metal must be hot), then work it with a hammer. Left and right clicks move the quality marker; finishing near the centre makes superior work, far off makes inferior or damaged work. Sneak-left-click upsets the work.",
    J + "info.carpenter": "Lay the pattern out in the grid, then work it with the tool shown (saw, knife, needle, mallet...). No heat needed.",
    J + "info.kitchen_bench": "Prepares food with kitchen tools. Every recipe dirties the bench; wash it with a cloth when it gets too dirty.",
    J + "info.research_bench": "Study artefacts here to progress research (bookshelves nearby help). Research unlocks recipes; see the research book.",
    J + "info.research_book": "Lists everything you can research and what each unlocks. Recipes needing research you don't have are marked in JEI.",
    J + "info.crossbow_bench": "Assembles custom crossbows from their parts.",
    J + "info.bomb_bench": "Builds bombs and mines from a casing, powder, optional filling and a fuse, with spanner strokes on top, or in one push by a bomb press sitting on it. Needs the bombs research.",
    J + "info.crucible": "Melts metals into alloys with heat from below (a forge, lava or fire). Fireclay and auto crucibles must be walled in firebrick; higher tier crucibles make higher tier alloys. With hardcoreIngots, pour the result with an ingot mould.",
    J + "info.big_furnace": "A stone furnace on top of its heater, walled in firebrick with an open front. Smelts four items at once: ores into bars and ordinary furnace smelting.",
    J + "info.blast_furnace": "Up to 16 blast chambers on a heater, walled in firebrick, with a chimney on top. Carbon and ore go in the top chamber; results drop into a crucible below the heater. Needs the blast furnace research.",
    J + "info.chimney": "Hot forges and working crucibles indoors give off smoke, which poisons whoever breathes it. Chimneys vent it upward; smoke pipes carry it sideways into chimneys.",
    J + "info.bloomery": "Ore on top, a matching amount of carbon below; light it under open sky. When it glows, hit the bloom with a hammer to knock out hot bars.",
    J + "info.tanner": "Right-click to hang a hide, then work it with the tool shown (left or right click).",
    J + "info.quern": "Right-click a side for the slots, the top to turn it. Each quarter turn grinds one input into a pot.",
    J + "info.roast": "Put one item on; it cooks from the heat of a forge or firepit underneath. Too hot or left too long, it burns.",
    J + "info.firepit": "Burns sticks and timber; light it with a fire starter. Heats a stove or oven on top of it.",
    J + "info.salvage": "Drop an item on top and right-click: up to four break down into parts. Each part comes back by chance (better with skill, research, a saw or hammer in hand, and less worn items).",
    J + "info.dry_rocks": "Fire starters for the forge, firepit and bloomery. Sparks don't always catch: dry rocks one time in ten, a tinderbox half the time.",
    J + "info.paint_brush": "Refines timber at the carpenter and, with plant oil in the off hand, nailed planks, stairs and slabs in the world.",
    J + "info.dragon_heart": "Dropped by dragons. The catalyst for dragonforged equipment. A dropped heart can't be burnt or blown up.",
})



def convert_lang(src, registry):
    blocks = {n for _, n in registry.blocks}
    items = {n for _, n in registry.items}
    for lang_file in sorted(os.listdir(os.path.join(src, "lang"))):
        code = lang_file.split(".")[0].lower()
        out = {}
        commodity = {}
        with open(os.path.join(src, "lang", lang_file), encoding="utf-8-sig") as f:
            for line in f:
                line = line.rstrip("\n").rstrip("\r")
                if not line or line.startswith("#") or "=" not in line:
                    continue
                key, value = line.split("=", 1)
                key = key.strip()
                value = value.replace("\\n", "\n")
                m = re.fullmatch(r"tile\.([a-z0-9_]+)\.name", key)
                if m:
                    name = m.group(1)
                    out[f"block.{MODID}.{name}"] = value
                    continue
                m = re.fullmatch(r"item\.commodity_([a-z0-9_]+)\.name", key)
                if m:
                    commodity[f"item.{MODID}.{m.group(1)}"] = value
                    continue
                m = re.fullmatch(r"item\.([a-z0-9_]+)\.name", key)
                if m:
                    name = m.group(1)
                    if name in blocks:
                        out[f"block.{MODID}.{name}"] = value
                    else:
                        out[f"item.{MODID}.{name}"] = value
                    continue
                m = re.fullmatch(r"itemGroup\.(\w+)", key)
                if m and m.group(1) in ITEM_GROUPS:
                    out[f"itemGroup.{MODID}.{ITEM_GROUPS[m.group(1)]}"] = value
                    continue
                out[key] = value
        # The 1.12.2 commodity names ("%1$s Bar") win over plain names for material items
        out.update(commodity)
        # 1.12.2 ore_* items are raw_* now (en_us gets "Raw Tin" style names from EXTRA_LANG below)
        for new, old in RENAMED_ITEM_MODELS.items():
            old_key = f"item.{MODID}.{old}"
            if old_key in out:
                out[f"item.{MODID}.{new}"] = out.pop(old_key)
        for extra_code, extra in EXTRA_LANG.items():
            if extra_code == code:
                out.update(extra)
        # leaves/saplings/logs used tile.<name> too; make sure every registered thing has a name in en_us
        if code == "en_us":
            for name in sorted(blocks):
                out.setdefault(f"block.{MODID}.{name}", title(name))
            for name in sorted(items):
                out.setdefault(f"item.{MODID}.{name}", title(name))
        write_json(os.path.join(ASSETS, "lang", f"{code}.json"), dict(sorted(out.items())))
        print(f"lang: {code} ({len(out)} keys)")


def title(name):
    return " ".join(p.capitalize() for p in name.split("_"))


# --------------------------------------------------------------------------------------------- materials

NEW_WOODS = [
    # name, planks, (tier, hardness, durability, flexibility, resistance, density, rarity, craft_tier), colour
    ("mangrove_wood", "minecraft:mangrove_planks", (1, 0.6, 1.1, 1.1, 40, 0.7, "COMMON", 1), (117, 54, 48)),
    ("cherry_wood", "minecraft:cherry_planks", (1, 0.5, 0.9, 1.3, 20, 0.6, "COMMON", 1), (226, 178, 172)),
    ("bamboo_wood", "minecraft:bamboo_planks", (1, 0.3, 0.8, 1.5, 20, 0.4, "COMMON", 1), (193, 173, 80)),
    ("crimson_wood", "minecraft:crimson_planks", (1, 0.8, 1.2, 1.0, 60, 0.8, "UNCOMMON", 1), (101, 48, 70)),
    ("warped_wood", "minecraft:warped_planks", (1, 0.8, 1.2, 1.0, 60, 0.8, "UNCOMMON", 1), (43, 104, 99)),
]

# 1.12.2 MineFantasyMaterials.initLeatherMaterials (hard coded there, JSON here)
LEATHERS = [
    # name, colour, hardness, durability, flexibility, sharpness, resistance, density, tier, rarity, enchantability
    ("leather", (198, 92, 53), 1.0, 0.4, 1.2, 0.5, 0, 0.1, 0, "COMMON", 15),
    ("hard_leather", (154, 72, 41), 1.5, 0.8, 1.0, 0.5, 0, 0.2, 1, "UNCOMMON", 20),
    ("minotaur_skin", (118, 69, 48), 2.0, 1.5, 0.8, 1.0, 0, 0.5, 2, "RARE", 25),
    ("dragon_skin", (154, 72, 41), 3.0, 2.0, 1.0, 1.2, 0, 0.75, 3, "EPIC", 30),
]


def convert_ingredient(ing):
    """1.12.2 ingredient JSON -> 1.20.1 ingredient JSON (None when it can't be expressed)"""
    if isinstance(ing, list):
        parts = [convert_ingredient(i) for i in ing]
        parts = [p for p in parts if p is not None]
        flat = []
        for p in parts:
            flat.extend(p if isinstance(p, list) else [p])
        return flat or None
    t = ing.get("type", "minecraft:item")
    if t in ("forge:ore_dict",):
        if ing["ore"] in ORE_ITEMS:
            return {"item": ORE_ITEMS[ing["ore"]]}
        tag = ore_dict_tag(ing["ore"])
        return {"tag": tag} if tag else None
    if t in ("item", "minecraft:item", "forge:item"):
        item = ing["item"]
        data = ing.get("data", 0)
        if data == 32767 and item in WILDCARD_TAGS:
            return {"tag": WILDCARD_TAGS[item]}
        item = vanilla_id(item, data)
        if "nbt" in ing:
            # untyped item + nbt in 1.12.2 still meant "this item with this nbt" (audit MFR-004)
            return {"type": "forge:partial_nbt", "item": item, "nbt": ing["nbt"]}
        return {"item": item}
    if t in ("minecraft:item_nbt", "item_nbt"):
        item = RENAMES.get(ing["item"], ing["item"])
        return {"type": "forge:partial_nbt", "item": item, "nbt": ing["nbt"]}
    if t == f"{MODID}:item_material":
        out = {"type": f"{MODID}:material", "item": ing["item"], "material_type": ing["material_type"]}
        if ing.get("excluded_materials"):
            out["excluded_materials"] = ing["excluded_materials"]
        return out
    return None


LOOT_RENAMES = {f"minecraft:record_{n}": f"minecraft:music_disc_{n}" for n in
                ("11", "13", "blocks", "cat", "chirp", "far", "mall", "mellohi", "stal", "strad", "wait", "ward")}
LOOT_RENAMES[("minecraft:golden_apple", 1)] = "minecraft:enchanted_golden_apple"


def convert_loot_table(table, registry, skipped, label):
    """1.12.2 loot table JSON -> 1.20.1 (items the port doesn't have yet are left out)"""
    def count(value):
        if isinstance(value, dict):
            return {"type": "minecraft:uniform", "min": value["min"], "max": value["max"]}
        return value
    pools = []
    for pool in table["pools"]:
        entries = []
        for entry in pool["entries"]:
            name = entry["name"]
            data = 0
            functions = []
            for fn in entry.get("functions", []):
                kind = fn["function"].split(":")[-1]
                if kind == "set_count":
                    functions.append({"function": "minecraft:set_count", "count": count(fn["count"])})
                elif kind == "set_data":
                    data = fn["data"]
                elif kind == "set_nbt":
                    functions.append({"function": "minecraft:set_nbt", "tag": fn["tag"]})
            item = LOOT_RENAMES.get((name, data)) or LOOT_RENAMES.get(name)
            if item is None:
                item = convert_ingredient({"item": name, "data": data})["item"]
            if not registry.has(item):
                skipped.add(f"{label}: {item}")
                continue
            out = {"type": "minecraft:item", "name": item}
            if "weight" in entry:
                out["weight"] = entry["weight"]
            if functions:
                out["functions"] = functions
            entries.append(out)
        if entries:
            pools.append({"rolls": count(pool["rolls"]), "entries": entries})
    return {"type": "minecraft:chest", "pools": pools}


INJECT_TARGETS = {"village_blacksmith": ["chests/village/village_weaponsmith", "chests/village/village_toolsmith",
                                         "chests/village/village_armorer"]}


def convert_structure_loot(src, registry):
    """Dwarven stronghold chests, and 1.12.2's extra loot in vanilla chests (as global loot modifiers)"""
    skipped = set()
    base = os.path.join(src, "loot_tables", "dwarven_tables")
    for file in sorted(os.listdir(base)):
        name = file[:-5]
        write_json(os.path.join(DATA, MODID, "loot_tables", "chests", name + ".json"),
                   convert_loot_table(read_json(os.path.join(base, file)), registry, skipped, f"chests/{name}"))
    base = os.path.join(src, "loot_tables", "inject", "chests")
    glm_dir = os.path.join(DATA, MODID, "loot_modifiers")
    if os.path.isdir(glm_dir):
        shutil.rmtree(glm_dir)
    entries = []
    for file in sorted(os.listdir(base)):
        name = file[:-5]
        write_json(os.path.join(DATA, MODID, "loot_tables", "inject", "chests", name + ".json"),
                   convert_loot_table(read_json(os.path.join(base, file)), registry, skipped, f"inject/{name}"))
        for target in INJECT_TARGETS.get(name, [f"chests/{name}"]):
            modifier = f"inject_{target.split('/')[-1]}"
            write_json(os.path.join(glm_dir, modifier + ".json"), {
                "type": rl("inject_table"),
                "conditions": [{"condition": "forge:loot_table_id", "loot_table_id": f"minecraft:{target}"}],
                "table": rl(f"inject/chests/{name}")})
            entries.append(rl(modifier))
    write_json(os.path.join(DATA, "forge", "loot_modifiers", "global_loot_modifiers.json"), {"replace": False, "entries": entries})
    for s in sorted(skipped):
        print(f"  loot: left out {s}")


def convert_loot_sacks(src, registry):
    """Loot sacks open into these (1.12.2 loot_tables/loot_sack_tables)"""
    skipped = set()
    base = os.path.join(src, "loot_tables", "loot_sack_tables")
    for file in sorted(os.listdir(base)):
        name = file[:-5]
        write_json(os.path.join(DATA, MODID, "loot_tables", "loot_sack", name + ".json"),
                   convert_loot_table(read_json(os.path.join(base, file)), registry, skipped, f"loot_sack/{name}"))
    for s in sorted(skipped):
        print(f"  loot: left out {s}")


def convert_materials(src):
    base = os.path.join(src, "registry", "materials_mfr", MODID)
    out_dir = os.path.join(ASSETS, "materials", MODID)
    metals = read_json(os.path.join(base, "metal_types.json"))
    for metal in metals["metal_material"]:
        ing = metal["materialIngredient"]
        if ing.get("ore") == "ingotDiamond":  # encrusted: diamond studded steel, was keyed on ingotDiamond
            metal["materialIngredient"] = {"item": f"{MODID}:encrusted_ingot"}
        elif metal["name"] in ("iron", "gold", "copper"):
            metal["materialIngredient"] = {"item": f"minecraft:{metal['name']}_ingot"}
        else:
            metal["materialIngredient"] = convert_ingredient(ing)
    write_json(os.path.join(out_dir, "metal_types.json"), metals)

    woods = read_json(os.path.join(base, "wood_types.json"))
    for wood in woods["wood_material"]:
        wood["materialIngredient"] = convert_ingredient(wood["materialIngredient"])
    for name, planks, p, c in NEW_WOODS:
        woods["wood_material"].append({
            "name": name, "materialIngredient": {"item": planks},
            "properties": {"tier": p[0], "hardness": p[1], "durability": p[2], "flexibility": p[3],
                           "resistance": p[4], "density": p[5], "rarity": p[6], "craft_tier": p[7],
                           "craft_time_modifier": 2.0},
            "color": {"red": c[0], "green": c[1], "blue": c[2]}})
    write_json(os.path.join(out_dir, "wood_types.json"), woods)

    leathers = {"mod": MODID, "leather_material": []}
    for name, c, hard, dura, flex, sharp, res, dens, tier, rarity, ench in LEATHERS:
        leathers["leather_material"].append({
            "name": name, "materialIngredient": None,
            "properties": {"tier": tier, "hardness": hard, "durability": dura, "flexibility": flex,
                           "sharpness": sharp, "resistance": res, "density": dens, "rarity": rarity,
                           "enchantability": ench, "craft_tier": tier},
            "color": {"red": c[0], "green": c[1], "blue": c[2]}})
    write_json(os.path.join(out_dir, "leather_types.json"), leathers)

    # M9: Metallurgy 4: Reforged's tool metals (1.12.2 materials_mfr/metallurgy, stats by thepigemperor2), loaded only
    # when a mod with id "metallurgy" is (CustomMaterialRegistry skips folders of absent mods). Ingots through the
    # common tags the Metallurgy 1.20.1 port fills. Metals both mods have (tin, bronze, steel, silver, mithril,
    # black steel) are MineFantasy's own materials, already tag based, so Metallurgy's ingots work for those as well.
    met = read_json(os.path.join(src, "registry", "materials_mfr", "metallurgy", "metal_types.json"))
    for metal in met["metal_material"]:
        metal["name"] = metal["name"].lower()
        metal["materialIngredient"] = {"tag": f"forge:ingots/{metal['name']}"}
    write_json(os.path.join(ASSETS, "materials", "metallurgy", "metal_types.json"), met)
    print(f"materials: {len(metals['metal_material'])} metals (+{len(met['metal_material'])} Metallurgy), {len(woods['wood_material'])} woods, {len(LEATHERS)} leathers")


# --------------------------------------------------------------------------------------------- models

def block_textures(src, name):
    d = read_json(os.path.join(src, "blockstates", f"{name}.json"))
    defaults = d.get("defaults", {})
    return defaults.get("model"), {k: tex(v) for k, v in defaults.get("textures", {}).items()}


def model(path, data):
    write_json(os.path.join(ASSETS, "models", path + ".json"), data)


def blockstate(name, data):
    write_json(os.path.join(ASSETS, "blockstates", name + ".json"), data)


def bm(name):
    return f"{MODID}:block/{name}"


def gen_blocks(src, registry):
    for kind, name in registry.blocks:
        if name in ("forge_stone", "forge_metal"):
            gen_forge(src, name)
            continue
        if name == "frame_block" or name == "cogwork_holder" or name.startswith(("block_cogwork_", "schematic_")):
            gen_cogwork_block(src, name)
            continue
        if name == "tanner_metal":
            # Drawn by TanningRackRenderer: the block model only gives the breaking particles
            model("block/tanner_metal", {"textures": {"particle": f"{MODID}:block/tanner_metal"}})
            blockstate(name, {"variants": {f"facing={f}": {"model": bm(name)} for f in ("north", "east", "south", "west")}})
            model("item/tanner_metal", {"parent": "minecraft:builtin/entity", "gui_light": "side", "display": BLOCK_DISPLAY})
            continue
        if kind == "storageBox":
            # Drawn by StorageBoxRenderer: the block model only gives the breaking particles
            model(f"block/{name}", {"textures": {"particle": f"{MODID}:block/{name}_base"}})
            blockstate(name, {"variants": {f"facing={f}": {"model": bm(name)} for f in ("north", "east", "south", "west")}})
            model(f"item/{name}", {"parent": "minecraft:builtin/entity", "gui_light": "side", "display": BLOCK_DISPLAY})
            continue
        if name == "world_gen_marker":
            model("block/world_gen_marker", {"textures": {"particle": "minecraft:item/barrier"}})
            blockstate(name, {"variants": {"": {"model": bm(name)}}})
            continue
        if name == "component":
            # Items set down on the ground, drawn by ComponentRenderer; no item
            model("block/component", {"textures": {"particle": f"{MODID}:block/persistent_component"}})
            # persistent piles (placed with the persistent component flag) show the 1.12.2 frame on the ground
            frame = read_json(os.path.join(src, "models", "block", "persistent_component.json"))
            frame.pop("credit", None)
            frame["textures"] = {"texture": f"{MODID}:block/persistent_component", "particle": f"{MODID}:block/persistent_component"}
            model("block/persistent_component", frame)
            blockstate(name, {"variants": {f"facing={f},persist={p}": {"model": bm("persistent_component" if p == "true" else name)}
                                           for f in ("north", "east", "south", "west") for p in ("false", "true")}})
            continue
        if name == "bomb_press":
            # Drawn by BombPressRenderer: the block model only gives the breaking particles
            model("block/bomb_press", {"textures": {"particle": f"{MODID}:block/bomb_press"}})
            blockstate(name, {"variants": {f"facing={f}": {"model": bm(name)} for f in ("north", "east", "south", "west")}})
            model("item/bomb_press", {"parent": "minecraft:builtin/entity", "gui_light": "side", "display": BLOCK_DISPLAY})
            continue
        if name == "bellows":
            # Drawn by BellowsRenderer: the block model only gives the breaking particles
            model("block/bellows", {"textures": {"particle": f"{MODID}:block/bellows"}})
            blockstate(name, {"variants": {f"facing={f}": {"model": bm(name)} for f in ("north", "east", "south", "west")}})
            model("item/bellows", {"parent": "minecraft:builtin/entity", "gui_light": "side", "display": BLOCK_DISPLAY})
            continue
        if kind in ("bloomery", "crucible", "chimney", "chimneyPipe", "blastFurnace", "bigFurnace", "quern"):
            gen_smelter(src, kind, name)
            continue
        if kind in FOOD_BLOCK_MODELS:
            gen_food_block(src, kind, name)
            continue
        if kind == "berryBush":
            gen_berry_bush(src, name)
            continue
        if kind == "firepit":
            gen_firepit(src, name)
            continue
        if kind in ("kitchenBench", "roast"):
            kind = "register"
        if kind == "salvage":
            kind = "simple"
        if kind == "tanningRack":
            kind = "register"
        if kind in ("anvil", "registerWithItem", "repairKit"):
            kind = "register"
        base_model, t = block_textures(src, name)
        item_parent = bm(name)
        render = None
        if kind in ("simple", "ore", "storage", "register"):
            if base_model == "cube_all":
                model(f"block/{name}", {"parent": "minecraft:block/cube_all", "textures": {"all": t["all"]}})
            elif base_model == "cube_bottom_top":
                model(f"block/{name}", {"parent": "minecraft:block/cube_bottom_top",
                                        "textures": {k: t[k] for k in ("bottom", "top", "side")}})
            elif base_model.startswith(MODID + ":") and base_model != f"{MODID}:opposite_sides_mirrored":
                # A custom 1.12.2 model (research bench...): copy it, fill in its texture, rotate by facing
                custom = read_json(os.path.join(src, "models", "block", base_model.split(":")[1] + ".json"))
                custom.pop("credit", None)
                custom.pop("groups", None)
                custom["textures"] = {k: (v if v.startswith("#") else tex(v)) for k, v in custom.get("textures", {}).items()}
                custom["textures"].update(t)
                custom.setdefault("parent", "minecraft:block/block")
                if name.startswith(("tanner", "rack_")):
                    custom["render_type"] = "minecraft:cutout"
                model(f"block/{name}", custom)
                rotations = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
                variant = lambda r: {"model": bm(name), "y": r} if r else {"model": bm(name)}
                if name.startswith("anvil_"):
                    # anvils also have lit=true/false (glow while hot metal is on them)
                    blockstate(name, {"variants": {f"facing={f},lit={lit}": variant(r) for f, r in rotations
                                                   for lit in ("false", "true")}})
                else:
                    blockstate(name, {"variants": {f"facing={f}": variant(r) for f, r in rotations}})
                if item_parent:
                    model(f"item/{name}", {"parent": item_parent})
                continue
            elif base_model == f"{MODID}:opposite_sides_mirrored":
                model(f"block/{name}", {"parent": f"{MODID}:block/opposite_sides_mirrored", "textures": {"texture": t["texture"]}})
            else:
                raise SystemExit(f"unhandled model {base_model} for {name}")
            if name in ("window", "framed_glass"):
                render = render_type(t["all"])
            blockstate(name, {"variants": {"": {"model": bm(name)}}})
        elif kind == "slab":
            side, top, bottom = t.get("side", t.get("all")), t.get("top", t.get("all")), t.get("bottom", t.get("all"))
            tx = {"side": side, "top": top, "bottom": bottom}
            model(f"block/{name}", {"parent": "minecraft:block/slab", "textures": tx})
            model(f"block/{name}_top", {"parent": "minecraft:block/slab_top", "textures": tx})
            model(f"block/{name}_double", {"parent": "minecraft:block/cube_bottom_top", "textures": tx})
            blockstate(name, {"variants": {"type=bottom": {"model": bm(name)}, "type=top": {"model": bm(name + "_top")},
                                           "type=double": {"model": bm(name + "_double")}}})
        elif kind == "stairs":
            tx = {"side": t["side"], "top": t["top"], "bottom": t["bottom"]}
            model(f"block/{name}", {"parent": "minecraft:block/stairs", "textures": tx})
            model(f"block/{name}_inner", {"parent": "minecraft:block/inner_stairs", "textures": tx})
            model(f"block/{name}_outer", {"parent": "minecraft:block/outer_stairs", "textures": tx})
            blockstate(name, stairs_state(name))
        elif kind == "road":
            model(f"block/{name}", {"parent": f"{MODID}:block/road", "textures": {"texture": t["texture"]}})
            blockstate(name, {"variants": {"": {"model": bm(name)}}})
        elif kind == "pane":
            pane_models(name, t["pane"], t["edge"], "pane")
            item_parent = None
            item_model_generated(name, t["pane"], block=True)
        elif kind == "bars":
            pane_models(name, t["bars"], t["edge"], "bars")
            item_parent = None
            item_model_generated(name, t["bars"], block=True)
        elif kind == "log":
            model(f"block/{name}", {"parent": "minecraft:block/cube_column", "textures": {"end": t["top"], "side": t["side"]}})
            model(f"block/{name}_horizontal", {"parent": "minecraft:block/cube_column_horizontal",
                                                "textures": {"end": t["top"], "side": t["side"]}})
            blockstate(name, {"variants": {
                "axis=y": {"model": bm(name)},
                "axis=z": {"model": bm(name + "_horizontal"), "x": 90},
                "axis=x": {"model": bm(name + "_horizontal"), "x": 90, "y": 90}}})
        elif kind == "leaves":
            model(f"block/{name}", {"parent": "minecraft:block/leaves", "textures": {"all": t["all"]}})
            blockstate(name, {"variants": {"": {"model": bm(name)}}})
        elif kind == "sapling":
            model(f"block/{name}", {"parent": "minecraft:block/cross", "textures": {"cross": t["cross"]}, "render_type": "minecraft:cutout"})
            blockstate(name, {"variants": {"": {"model": bm(name)}}})
            item_parent = None
            item_model_generated(name, t["cross"], block=True)
        else:
            raise SystemExit(f"unknown block kind {kind} ({name})")
        if render:
            path = os.path.join(ASSETS, "models", "block", name + ".json")
            m = read_json(path)
            m["render_type"] = render
            write_json(path, m)
        if item_parent:
            model(f"item/{name}", {"parent": item_parent})

    # custom parent models from 1.12.2
    for custom in ("road", "opposite_sides_mirrored"):
        m = read_json(os.path.join(src, "models", "block", f"{custom}.json"))
        m.pop("credit", None)
        if "textures" in m:
            m["textures"] = {k: (v if v.startswith("#") else tex(v)) for k, v in m["textures"].items()}
        m.setdefault("parent", "minecraft:block/block")
        model(f"block/{custom}", m)
    print(f"blocks: {len(registry.blocks)} blockstates")


# Cakes, pies and cheese wheels: 1.12.2 parent model for each of the 9 "bites" stages
FOOD_BLOCK_MODELS = {"cake": ("cake", "cake_bite_"), "pie": ("pie", "pie_bite_"), "cheese": ("cheese_wheel", "cheese_bite_")}


def food_parent_model(src, old):
    m = read_json(os.path.join(src, "models", "block", f"{old}.json"))
    for key in ("credit", "groups", "texture_size"):
        m.pop(key, None)
    m.setdefault("parent", "minecraft:block/block")
    model(f"block/food/{old}", m)


def gen_food_block(src, kind, name):
    full, bite = FOOD_BLOCK_MODELS[kind]
    _, t = block_textures(src, name)
    variants = {}
    for i in range(9):
        old = full if i == 0 else f"{bite}{i}"
        food_parent_model(src, old)
        model(f"block/{name}_{i}", {"parent": f"{MODID}:block/food/{old}", "textures": t})
        variants[f"bites={i}"] = {"model": bm(f"{name}_{i}")}
    blockstate(name, {"variants": variants})
    model(f"item/{name}", {"parent": bm(f"{name}_0")})


def gen_berry_bush(src, name):
    m = read_json(os.path.join(src, "models", "block", "berry_bush.json"))
    m.pop("credit", None)
    m["parent"] = "minecraft:block/block"
    model("block/berry_bush_base", m)
    variants = {}
    for age in range(5):
        model(f"block/{name}_stage_{age}", {"parent": bm("berry_bush_base"), "render_type": "minecraft:cutout",
                                             "textures": {"all": f"{MODID}:block/berry_bush_stage_{age}"}})
        variants[f"age={age}"] = {"model": bm(f"{name}_stage_{age}")}
    blockstate(name, {"variants": variants})
    model(f"item/{name}", {"parent": bm("berry_bush_base"), "render_type": "minecraft:cutout",
                           "textures": {"all": f"{MODID}:block/berry_bush"}})


def gen_firepit(src, name):
    """1.12.2 forge blockstate (burning swaps the texture, planks the model, under adds the stand) -> multipart"""
    for old in ("firepit", "firepit_with_planks", "firepit_stand"):
        m = read_json(os.path.join(src, "models", "block", f"{old}.json"))
        for key in ("credit", "groups", "texture_size"):
            m.pop(key, None)
        m.setdefault("parent", "minecraft:block/block")
        if "textures" in m:
            m["textures"] = {k: (v if v.startswith("#") else tex(v)) for k, v in m["textures"].items()}
        model(f"block/firepit/{old}", m)
    cold, lit = f"{MODID}:block/firepit", f"{MODID}:block/firepit_active"
    parts = []
    for planks, base in (("false", "firepit"), ("true", "firepit_with_planks")):
        for burning, texture in (("false", cold), ("true", lit)):
            child = f"{name}_{'planks' if planks == 'true' else 'empty'}{'_lit' if burning == 'true' else ''}"
            model(f"block/{child}", {"parent": f"{MODID}:block/firepit/{base}", "textures": {"texture": texture}})
            parts.append({"when": {"planks": planks, "burning": burning}, "apply": {"model": bm(child)}})
    parts.append({"when": {"under": "true"}, "apply": {"model": f"{MODID}:block/firepit/firepit_stand"}})
    blockstate(name, {"multipart": parts})
    model(f"item/{name}", {"parent": bm(f"{name}_planks")})


# vanilla block/block display transforms, for builtin/entity block items
BLOCK_DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.40, 0.40, 0.40]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.40, 0.40, 0.40]},
}


def gen_cogwork_block(src, name):
    """Cogwork frames (a multipart of arms towards neighbours), the frame holder, the three suit blocks (a front face
    towards the player) and the schematics (a sheet on the floor with its own picture)"""
    def copy_model(old, new_name, textures=None):
        m = read_json(os.path.join(src, "models", "block", f"{old}.json"))
        for key in ("credit", "groups", "texture_size"):
            m.pop(key, None)
        m["textures"] = {k: (v if v.startswith("#") else tex(v)) for k, v in m.get("textures", {}).items()}
        if textures:
            m["textures"].update(textures)
        m.setdefault("parent", "minecraft:block/block")
        m["render_type"] = "minecraft:cutout"
        model(f"block/{new_name}", m)

    if name == "frame_block":
        parts = [{"apply": {"model": bm("frame_block")}}]
        copy_model("frame_block", "frame_block")
        for side in ("north", "east", "south", "west", "up", "down"):
            copy_model(f"frame_block_{side}", f"frame_block_{side}")
            parts.append({"when": {side: "true"}, "apply": {"model": bm(f"frame_block_{side}")}})
        blockstate(name, {"multipart": parts})
        copy_model("frame_block_normal", "frame_block_inventory")
        model("item/frame_block", {"parent": bm("frame_block_inventory")})
    elif name == "cogwork_holder":
        copy_model("cogwork_holder", "cogwork_holder")
        blockstate(name, {"variants": {"": {"model": bm(name)}}})
    elif name.startswith("block_cogwork_"):
        part = name[len("block_cogwork_"):]
        model(f"block/{name}", {"parent": "minecraft:block/orientable",
                                "textures": {"front": f"{MODID}:block/cogwork_{part}_face", "side": f"{MODID}:block/cogwork_{part}_side",
                                             "top": f"{MODID}:block/cogwork_{part}_top"}})
        rotations = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
        blockstate(name, {"variants": {f"facing={f}": ({"model": bm(name), "y": r} if r else {"model": bm(name)}) for f, r in rotations}})
        model(f"item/{name}", {"parent": bm(name)})
    else:
        copy_model("schematic_generic", name, {"0": f"{MODID}:block/{name}"})
        blockstate(name, {"variants": {"": {"model": bm(name)}}})
        item_model_generated(name, f"{MODID}:item/{name}")


def copy_parent_model(src, name):
    """A 1.12.2 block model with a #texture variable, copied as a parent for textured children"""
    m = read_json(os.path.join(src, "models", "block", f"{name}.json"))
    for key in ("credit", "groups", "texture_size"):
        m.pop(key, None)
    m.setdefault("parent", "minecraft:block/block")
    model(f"block/{name}", m)


def gen_forge(src, name):
    """
    1.12.2 forges were a forge_marker blockstate with wall/corner submodels. Here: a multipart with the side walls
    where no forge is next to it, corners where either neighbouring side has a wall, the stand under a furnace, and the
    lit texture for the metal forge.
    """
    state = read_json(os.path.join(src, "blockstates", f"{name}.json"))
    texture = tex(state["defaults"]["textures"]["texture"])
    lit_texture = tex(state["variants"]["burning"]["true"].get("textures", {}).get("texture", state["defaults"]["textures"]["texture"]))
    stand_texture = tex(state["variants"]["under"]["true"]["textures"]["texture"])
    for part in ("forge_base", "forge_wall", "forge_corner", "forge_stand", "forge_full"):
        copy_parent_model(src, part)
    textures = {"": texture} if lit_texture == texture else {"": texture, "_active": lit_texture}
    for suffix, tx in textures.items():
        for part in ("base", "wall", "corner"):
            model(f"block/{name}_{part}{suffix}", {"parent": f"{MODID}:block/forge_{part}", "render_type": "minecraft:cutout",
                                                    "textures": {"texture": tx, "particle": tx}})
    model(f"block/{name}_stand", {"parent": f"{MODID}:block/forge_stand", "textures": {"texture": stand_texture, "particle": stand_texture}})
    model(f"item/{name}", {"parent": f"{MODID}:block/forge_full", "textures": {"texture": texture, "particle": texture}})

    def when(cond, lit):
        if len(textures) == 1:
            return cond
        if "OR" in cond:
            return {"OR": [dict(c, lit=lit) for c in cond["OR"]]}
        return dict(cond, lit=lit)

    parts = []
    for suffix, lit in ((("", "false"), ("_active", "true")) if len(textures) > 1 else (("", None),)):
        base = {"model": bm(f"{name}_base{suffix}")}
        parts.append({"when": {"lit": lit}, "apply": base} if lit else {"apply": base})
        for side, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            apply = {"model": bm(f"{name}_wall{suffix}")}
            if y:
                apply["y"] = y
            parts.append({"when": when({side: "true"}, lit), "apply": apply})
        for (a, b), y in ((("north", "west"), 0), (("north", "east"), 90), (("south", "east"), 180), (("south", "west"), 270)):
            apply = {"model": bm(f"{name}_corner{suffix}")}
            if y:
                apply["y"] = y
            parts.append({"when": when({"OR": [{a: "true"}, {b: "true"}]}, lit), "apply": apply})
    parts.append({"when": {"under": "true"}, "apply": {"model": bm(f"{name}_stand")}})
    blockstate(name, {"multipart": parts})


def gen_smelter(src, kind, name):
    """M4 blocks: bloomery (bloom), crucibles (active top), chimneys, the smoke pipe multipart, blast furnace (burning),
    big furnaces and quern (block entity renderers)"""
    path = os.path.join(src, "blockstates", f"{name}.json")
    state = read_json(path) if os.path.exists(path) else {}
    defaults = state.get("defaults", {})
    if kind == "bloomery":
        for variant, value in (("normal", "false"), ("bloom", "true")):
            m = read_json(os.path.join(src, "models", "block", f"bloomery_{variant}.json"))
            for key in ("credit", "groups", "texture_size"):
                m.pop(key, None)
            t = f"{MODID}:block/bloomery_{variant}"
            m["textures"] = {"texture": t, "particle": t}
            m.setdefault("parent", "minecraft:block/block")
            model(f"block/bloomery_{variant}", m)
        blockstate(name, {"variants": {"bloom=false": {"model": bm("bloomery_normal")},
                                       "bloom=true": {"model": bm("bloomery_bloom")}}})
        model(f"item/{name}", {"parent": bm("bloomery_normal")})
    elif kind == "crucible":
        t = {k: tex(v) for k, v in defaults["textures"].items()}
        active_top = tex(state["variants"]["active"]["true"]["textures"]["top"])
        for suffix, top in (("", t["top"]), ("_active", active_top)):
            model(f"block/{name}{suffix}", {"parent": "minecraft:block/cube_bottom_top",
                                            "textures": {"bottom": t["bottom"], "top": top, "side": t["side"]}})
        blockstate(name, {"variants": {"active=false": {"model": bm(name)}, "active=true": {"model": bm(name + "_active")}}})
        model(f"item/{name}", {"parent": bm(name)})
    elif kind == "blastFurnace":
        t = {k: tex(v) for k, v in defaults["textures"].items()}
        burning = state.get("variants", {}).get("burning", {}).get("true", {}).get("textures", {})
        lit = dict(t, **{k: tex(v) for k, v in burning.items()})
        for suffix, tx in (("", t), ("_active", lit)):
            model(f"block/{name}{suffix}", {"parent": "minecraft:block/cube_bottom_top",
                                            "textures": {k: tx[k] for k in ("bottom", "top", "side")}})
        blockstate(name, {"variants": {"burning=false": {"model": bm(name)},
                                       "burning=true": {"model": bm(name + ("_active" if burning else ""))}}})
        model(f"item/{name}", {"parent": bm(name)})
    elif kind in ("bigFurnace", "quern"):
        # Drawn by a block entity renderer (BigFurnaceRenderer, QuernRenderer); 1.12.2 used cauldron_side particles
        model(f"block/{name}", {"textures": {"particle": "minecraft:block/cauldron_side"}})
        if kind == "bigFurnace":
            blockstate(name, {"variants": {f"facing={f},burning={b}": {"model": bm(name)}
                                           for f in ("north", "east", "south", "west") for b in ("false", "true")}})
        else:
            blockstate(name, {"variants": {"": {"model": bm(name)}}})
        model(f"item/{name}", {"parent": "minecraft:builtin/entity", "gui_light": "side", "display": BLOCK_DISPLAY})
    elif kind == "chimney" and defaults.get("model") == "cube_bottom_top":
        t = {k: tex(v) for k, v in defaults["textures"].items()}
        model(f"block/{name}", {"parent": "minecraft:block/cube_bottom_top",
                                "textures": {k: t[k] for k in ("bottom", "top", "side")}})
        blockstate(name, {"variants": {"": {"model": bm(name)}}})
        model(f"item/{name}", {"parent": bm(name)})
    elif kind == "chimney":
        m = read_json(os.path.join(src, "models", "block", defaults["model"].split(":")[1] + ".json"))
        for key in ("credit", "groups", "texture_size"):
            m.pop(key, None)
        t = {k: tex(v) for k, v in defaults["textures"].items()}
        m["textures"] = {"top": t["top"], "sides": t["sides"], "particle": t["sides"]}
        m.setdefault("parent", "minecraft:block/block")
        model(f"block/{name}", m)
        blockstate(name, {"variants": {"": {"model": bm(name)}}})
        model(f"item/{name}", {"parent": bm(name)})
    else:
        texture = tex(defaults["textures"]["texture"])
        parts = []
        for part in ("", "_north", "_east", "_south", "_west", "_up", "_down", "_normal"):
            m = read_json(os.path.join(src, "models", "block", f"smoke_pipe{part}.json"))
            for key in ("credit", "groups", "texture_size"):
                m.pop(key, None)
            m["textures"] = {"texture": texture, "particle": texture}
            m.setdefault("parent", "minecraft:block/block")
            model(f"block/{name}{part}", m)
            if part == "":
                parts.append({"apply": {"model": bm(name)}})
            elif part != "_normal":
                parts.append({"when": {part[1:]: "true"}, "apply": {"model": bm(name + part)}})
        blockstate(name, {"multipart": parts})
        model(f"item/{name}", {"parent": bm(name + "_normal")})


def stairs_state(name):
    variants = {}
    rot = {"east": 0, "south": 90, "west": 180, "north": 270}
    for facing, y in rot.items():
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                m = bm(name) if shape == "straight" else bm(name + ("_inner" if shape.startswith("inner") else "_outer"))
                yy = y
                if shape in ("inner_left", "outer_left"):
                    yy = (y + 270) % 360
                v = {"model": m}
                if half == "top":
                    v["x"] = 180
                    if shape in ("inner_left", "outer_left"):
                        yy = (yy + 90) % 360
                    elif shape in ("inner_right", "outer_right"):
                        yy = (yy + 90) % 360
                if yy:
                    v["y"] = yy
                if half == "top" or yy:
                    v["uvlock"] = True
                variants[f"facing={facing},half={half},shape={shape}"] = v
    return {"variants": variants}


def render_type(texture):
    """translucent when the texture has partial alpha, cutout when it only has holes"""
    from PIL import Image
    ns, path = texture.split(":", 1)
    im = Image.open(os.path.join(OUT, "assets", ns, "textures", path + ".png")).convert("RGBA")
    alphas = {im.getpixel((x, y))[3] for x in range(im.width) for y in range(im.height)}
    if any(0 < a < 255 for a in alphas):
        return "minecraft:translucent"
    return "minecraft:cutout"


def pane_models(name, pane, edge, style):
    """Glass panes and metal bars share IronBarsBlock: copy the vanilla model layouts"""
    tx = {"pane": pane, "edge": edge} if style == "pane" else {"particle": pane, "bars": pane, "edge": edge}
    rt = render_type(pane)
    parts = (["post", "side", "side_alt", "noside", "noside_alt"] if style == "pane"
             else ["post_ends", "post", "cap", "cap_alt", "side", "side_alt"])
    for part in parts:
        parent = f"minecraft:block/template_glass_pane_{part}" if style == "pane" else f"minecraft:block/iron_bars_{part}"
        model(f"block/{name}_{part}", {"parent": parent, "textures": tx, "render_type": rt})
    if style == "pane":
        multipart = [
            {"apply": {"model": bm(name + "_post")}},
            {"when": {"north": "true"}, "apply": {"model": bm(name + "_side")}},
            {"when": {"east": "true"}, "apply": {"model": bm(name + "_side"), "y": 90}},
            {"when": {"south": "true"}, "apply": {"model": bm(name + "_side_alt")}},
            {"when": {"west": "true"}, "apply": {"model": bm(name + "_side_alt"), "y": 90}},
            {"when": {"north": "false"}, "apply": {"model": bm(name + "_noside")}},
            {"when": {"east": "false"}, "apply": {"model": bm(name + "_noside_alt")}},
            {"when": {"south": "false"}, "apply": {"model": bm(name + "_noside_alt"), "y": 90}},
            {"when": {"west": "false"}, "apply": {"model": bm(name + "_noside"), "y": 270}},
        ]
    else:
        multipart = [
            {"apply": {"model": bm(name + "_post_ends")}},
            {"when": {"north": "false", "east": "false", "south": "false", "west": "false"}, "apply": {"model": bm(name + "_post")}},
            {"when": {"north": "true", "east": "false", "south": "false", "west": "false"}, "apply": {"model": bm(name + "_cap")}},
            {"when": {"north": "false", "east": "true", "south": "false", "west": "false"}, "apply": {"model": bm(name + "_cap"), "y": 90}},
            {"when": {"north": "false", "east": "false", "south": "true", "west": "false"}, "apply": {"model": bm(name + "_cap_alt")}},
            {"when": {"north": "false", "east": "false", "south": "false", "west": "true"}, "apply": {"model": bm(name + "_cap_alt"), "y": 90}},
            {"when": {"north": "true"}, "apply": {"model": bm(name + "_side")}},
            {"when": {"east": "true"}, "apply": {"model": bm(name + "_side"), "y": 90}},
            {"when": {"south": "true"}, "apply": {"model": bm(name + "_side_alt")}},
            {"when": {"west": "true"}, "apply": {"model": bm(name + "_side_alt"), "y": 90}},
        ]
    blockstate(name, {"multipart": multipart})


def item_model_generated(name, texture, block=False):
    model(f"item/{name}", {"parent": "minecraft:item/generated", "textures": {"layer0": texture}})


CROSSBOW_DISPLAY = {
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
    "thirdperson_righthand": {"rotation": [-80, 260, -40], "translation": [-1, -2, 2.5], "scale": [0.9, 0.9, 0.9]},
    "thirdperson_lefthand": {"rotation": [-80, -280, 40], "translation": [-1, -2, 2.5], "scale": [0.9, 0.9, 0.9]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "fixed": {"rotation": [0, 180, 0], "scale": [1, 1, 1]},
}


def gen_item_models(src, registry):
    missing = []
    for kind, name in registry.items:
        if name == "crossbow_custom":
            # Drawn by CrossbowRenderer from its parts' models; hand transforms as a vanilla bow
            model("item/crossbow_custom", {"parent": "minecraft:builtin/entity", "gui_light": "front", "display": CROSSBOW_DISPLAY})
            continue
        if name == "spyglass":
            # 1.12.2 used item damage 0-2 for the three lengths; here a "mode" property picks the picture
            for size in ("small", "medium", "long"):
                item_model_generated(f"spyglass_{size}", f"{MODID}:item/spyglass_{size}")
            model("item/spyglass", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MODID}:item/spyglass_small"},
                                    "overrides": [{"predicate": {f"{MODID}:mode": 1}, "model": f"{MODID}:item/spyglass_medium"},
                                                  {"predicate": {f"{MODID}:mode": 2}, "model": f"{MODID}:item/spyglass_long"}]})
            continue
        if kind == "spawnEgg":
            model(f"item/{name}", {"parent": "minecraft:item/template_spawn_egg"})
            continue
        if name == "hot_item":
            # Replaced at runtime by the model of the item inside; this is the fallback for an empty hot item
            item_model_generated(name, f"{MODID}:item/bar")
            continue
        old = RENAMED_ITEM_MODELS.get(name, name)
        path = os.path.join(src, "models", "item", f"{old}.json")
        if not os.path.exists(path):
            missing.append(name)
            continue
        m = read_json(path)
        new = {"parent": m.get("parent", "minecraft:item/generated")}
        if not new["parent"].startswith(("minecraft:", MODID + ":")):
            new["parent"] = "minecraft:" + new["parent"]
        if "textures" in m:
            new["textures"] = {k: tex(v) for k, v in m["textures"].items()}
        if "display" in m:
            new["display"] = m["display"]
        if "overrides" in m:
            # e.g. bites of a sweetroll: the stage models aren't items, so they're copied too
            new["overrides"] = []
            for override in m["overrides"]:
                target = override["model"].split(":")[-1].split("/")[-1]
                sub = read_json(os.path.join(src, "models", "item", f"{target}.json"))
                # Bow stages parent the bow itself, so they keep its hand transforms
                sub_parent = sub.get("parent", "minecraft:item/generated")
                if not sub_parent.startswith(("minecraft:", MODID + ":")):
                    sub_parent = "minecraft:" + sub_parent
                sub_new = {"parent": sub_parent, "textures": {k: tex(v) for k, v in sub.get("textures", {}).items()}}
                if "display" in sub:
                    sub_new["display"] = sub["display"]
                model(f"item/{target}", sub_new)
                new["overrides"].append({"predicate": {f"{MODID}:{k}": v for k, v in override["predicate"].items()},
                                         "model": f"{MODID}:item/{target}"})
                # Bombs and mines have no picture of their own: an item without NBT looks like the first variant
                if "textures" not in new and sub_new["textures"]:
                    new["textures"] = dict(sub_new["textures"])
        if any(name.endswith("_" + big) for big in BIG_WEAPONS) and new["parent"] == "minecraft:item/handheld":
            new["display"] = big_display()
        model(f"item/{name}", new)
    if missing:
        print("item models missing in 1.12.2:", missing)
    print(f"item models: {len(registry.items) - len(missing)}")


RENAMED_ITEM_MODELS = {"raw_tin": "ore_tin", "raw_silver": "ore_silver", "raw_tungsten": "ore_tungsten"}


def rename_raw_ore_textures():
    for new, old in RENAMED_ITEM_MODELS.items():
        src = os.path.join(ASSETS, "textures", "item", f"{old}.png")
        if os.path.exists(src):
            shutil.copy(src, os.path.join(ASSETS, "textures", "item", f"{new}.png"))


# --------------------------------------------------------------------------------------------- loot + tags

# block -> (drop item, min, max, fortune) for blocks that don't drop themselves
ORE_DROPS = {
    "tin_ore": (f"{MODID}:raw_tin", 1, 1, "ore"),
    "silver_ore": (f"{MODID}:raw_silver", 1, 1, "ore"),
    "tungsten_ore": (f"{MODID}:raw_tungsten", 1, 1, "ore"),
    "kaolinite_ore": (f"{MODID}:kaolinite", 1, 1, "ore"),
    "nitre_ore": (f"{MODID}:nitre", 1, 2, "ore"),
    "sulfur_ore": (f"{MODID}:sulfur", 1, 4, "ore"),
    "borax_ore": (f"{MODID}:flux_strong", 1, 8, "ore"),
    "clay_ore": ("minecraft:clay_ball", 1, 4, "ore"),
    "coal_rich_ore": ("minecraft:coal", 2, 6, "ore"),
}
SILK_DROPS = {"limestone": f"{MODID}:limestone_cobble"}
LEAF_SAPLING = {"yew_leaves": ("yew_sapling", 100), "ironbark_leaves": ("ironbark_sapling", 40),
                "ebony_leaves": ("ebony_sapling", 1000)}
HARVEST = {
    # name: (tool, level)  level 0 wood, 1 stone, 2 iron, 3 diamond, 4 netherite
    "tin_ore": ("pickaxe", 1), "silver_ore": ("pickaxe", 2), "mythic_ore": ("pickaxe", 4),
    "kaolinite_ore": ("pickaxe", 1), "nitre_ore": ("pickaxe", 2), "sulfur_ore": ("pickaxe", 2),
    "borax_ore": ("pickaxe", 2), "tungsten_ore": ("pickaxe", 3), "clay_ore": ("shovel", 0),
    "coal_rich_ore": ("pickaxe", 2), "mythic_stone_framed": ("pickaxe", 2), "mythic_stone_decorated": ("pickaxe", 2),
    "iron_bars": ("pickaxe", 1), "bronze_bars": ("pickaxe", 1), "steel_bars": ("pickaxe", 2),
    "black_steel_bars": ("pickaxe", 3), "red_steel_bars": ("pickaxe", 3), "blue_steel_bars": ("pickaxe", 3),
    "tin_block": ("pickaxe", 1), "silver_block": ("pickaxe", 1), "bronze_block": ("pickaxe", 1),
    "pig_iron_block": ("pickaxe", 1), "steel_block": ("pickaxe", 2), "black_steel_block": ("pickaxe", 3),
    "red_steel_block": ("pickaxe", 3), "blue_steel_block": ("pickaxe", 3), "adamantium_block": ("pickaxe", 4),
    "research_bench": ("axe", 0), "carpenter_bench": ("axe", 0), "bellows": ("axe", 0), "trough_wood": ("axe", 0), "rack_wood": ("axe", 0),
    "food_box_basic": ("axe", 0), "ammo_box_basic": ("axe", 0), "crate_basic": ("axe", 0),
    "forge_stone": ("pickaxe", 0), "forge_metal": ("pickaxe", 1), "anvil_stone": ("pickaxe", 0),
    "anvil_bronze": ("pickaxe", 1), "anvil_iron": ("pickaxe", 1), "anvil_steel": ("pickaxe", 2),
    "anvil_black_steel": ("pickaxe", 2), "anvil_blue_steel": ("pickaxe", 3), "anvil_red_steel": ("pickaxe", 3),
    "mithril_block": ("pickaxe", 4), "ignotumite_block": ("pickaxe", 4), "mithium_block": ("pickaxe", 4),
    "enderforge_block": ("pickaxe", 4),
    "bloomery": ("pickaxe", 0), "crucible_stone": ("pickaxe", 0), "crucible_fireclay": ("pickaxe", 0),
    "crucible_auto": ("pickaxe", 1), "chimney_stone_thin": ("pickaxe", 0), "chimney_stone_wide": ("pickaxe", 0),
    "chimney_stone_extractor_wide": ("pickaxe", 0), "chimney_pipe_thin": ("pickaxe", 0),
    "furnace_heater": ("pickaxe", 0), "furnace_stone": ("pickaxe", 0), "blast_chamber": ("pickaxe", 1),
    "blast_heater": ("pickaxe", 1), "quern": ("pickaxe", 0), "tanner": ("axe", 0), "tanner_refined": ("axe", 0),
    "salvage_basic": ("axe", 0), "crossbow_bench": ("axe", 0), "bomb_bench": ("axe", 0), "bomb_press": ("pickaxe", 0), "tanner_metal": ("pickaxe", 0),
    "frame_block": ("pickaxe", 0), "cogwork_holder": ("pickaxe", 0), "block_cogwork_helm": ("pickaxe", 0),
    "block_cogwork_chestplate": ("pickaxe", 0), "block_cogwork_legs": ("pickaxe", 0),
}


def block_tool(kind, name):
    if name in HARVEST:
        return HARVEST[name]
    if kind == "leaves":
        return ("hoe", 0)
    if kind == "sapling":
        return (None, 0)
    if kind in ("log",) or "planks" in name or name.startswith(("yew", "ironbark", "ebony")) or name.startswith("clay_wall"):
        return ("axe", 0)
    if name.startswith("thatch"):
        return ("hoe", 0)
    if name.startswith("mud_"):
        return ("shovel", 0)
    if name.startswith(("window", "framed_glass")):
        return (None, 0)
    return ("pickaxe", 0)


def loot_pool(entry, conditions=None):
    pool = {"rolls": 1, "bonus_rolls": 0, "entries": [entry]}
    pool["conditions"] = conditions or [{"condition": "minecraft:survives_explosion"}]
    return pool


def self_drop(block_id):
    return {"type": "minecraft:block", "pools": [loot_pool({"type": "minecraft:item", "name": block_id})]}


SILK = {"condition": "minecraft:match_tool", "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}
SHEARS_OR_SILK = {"condition": "minecraft:any_of", "terms": [{"condition": "minecraft:match_tool", "predicate": {"items": ["minecraft:shears"]}}, SILK]}


def gen_loot(registry):
    out = os.path.join(DATA, MODID, "loot_tables", "blocks")
    for kind, name in registry.blocks:
        bid = rl(name)
        if name in ("crucible_mythic", "crucible_master"):
            continue  # unbreakable, no loot table
        if name in ORE_DROPS:
            item, lo, hi, _ = ORE_DROPS[name]
            functions = []
            if (lo, hi) != (1, 1):
                functions.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
            functions.append({"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"})
            functions.append({"function": "minecraft:explosion_decay"})
            table = {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{
                "type": "minecraft:alternatives", "children": [
                    {"type": "minecraft:item", "name": bid, "conditions": [SILK]},
                    {"type": "minecraft:item", "name": item, "functions": functions}]}]}]}
        elif name in SILK_DROPS:
            table = {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{
                "type": "minecraft:alternatives", "children": [
                    {"type": "minecraft:item", "name": bid, "conditions": [SILK]},
                    {"type": "minecraft:item", "name": SILK_DROPS[name], "conditions": [{"condition": "minecraft:survives_explosion"}]}]}]}]}
        elif kind == "slab":
            table = {"type": "minecraft:block", "pools": [loot_pool({"type": "minecraft:item", "name": bid, "functions": [
                {"function": "minecraft:set_count", "count": 2, "add": False,
                 "conditions": [{"condition": "minecraft:block_state_property", "block": bid, "properties": {"type": "double"}}]},
                {"function": "minecraft:explosion_decay"}]})]}
        elif kind == "leaves":
            sapling, chance = LEAF_SAPLING[name]
            # 1.12.2 BlockLeaves: 1 in N sapling chance, fortune shrinks N; plus the vanilla stick drop
            chances = [1 / chance, 1 / max(chance - 10, 1), 1 / max(chance - 20, 1), 1 / max(chance - 40, 1)]
            table = {"type": "minecraft:block", "pools": [
                {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [
                    {"type": "minecraft:item", "name": bid, "conditions": [SHEARS_OR_SILK]},
                    {"type": "minecraft:item", "name": rl(sapling), "conditions": [
                        {"condition": "minecraft:survives_explosion"},
                        {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [round(c, 5) for c in chances]}]}]}]},
                {"rolls": 1, "bonus_rolls": 0, "conditions": [{"condition": "minecraft:inverted", "term": SHEARS_OR_SILK}],
                 "entries": [{"type": "minecraft:item", "name": "minecraft:stick", "functions": [
                     {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}},
                     {"function": "minecraft:explosion_decay"}],
                     "conditions": [{"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune",
                                     "chances": [0.02, 0.022222223, 0.025, 0.033333335, 0.1]}]}]}]}
        elif kind in FOOD_BLOCK_MODELS or kind == "firepit" or name in ("component", "world_gen_marker"):
            continue  # cakes, pies, firepits and set-down items drop nothing of their own (1.12.2)
        elif kind == "berryBush":
            # only shears take the bush itself (1.12.2 IShearable); berries come from right-clicking
            table = {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "conditions": [
                {"condition": "minecraft:match_tool", "predicate": {"tag": "forge:shears"}}],
                "entries": [{"type": "minecraft:item", "name": bid}]}]}
        elif name == "cogwork_holder":
            # it's a frame with a pulley fitted (1.12.2 dropped the frame)
            table = self_drop(rl("frame_block"))
        elif name == "rack_wood":
            # the hung tools drop from the block entity; the rack keeps its wood
            table = {"type": "minecraft:block", "pools": [loot_pool({"type": "minecraft:item", "name": bid, "functions": [
                {"function": "minecraft:copy_nbt", "source": "block_entity", "ops": [
                    {"source": "material", "target": "mf_custom_materials.main_material", "op": "replace"}]}]})]}
        elif kind == "storageBox":
            # boxes keep their wood and what they hold (1.12.2 BlockAmmoBox NBT_Ammo / NBT_Stock). No survives_explosion:
            # a box that held a stack must not lose it all to a creeper (audit MFR-018)
            table = {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": bid, "functions": [
                {"function": "minecraft:copy_nbt", "source": "block_entity", "ops": [
                    {"source": "material", "target": "mf_custom_materials.main_material", "op": "replace"},
                    {"source": "storage", "target": "BlockEntityTag.storage", "op": "replace"},
                    {"source": "stock", "target": "BlockEntityTag.stock", "op": "replace"}]}]}]}]}
        elif name == "trough_wood":
            table = {"type": "minecraft:block", "pools": [loot_pool({"type": "minecraft:item", "name": bid, "functions": [
                {"function": "minecraft:copy_nbt", "source": "block_entity", "ops": [
                    {"source": "material", "target": "mf_custom_materials.main_material", "op": "replace"},
                    {"source": "fill", "target": "BlockEntityTag.fill", "op": "replace"}]}]})]}
        elif name in ("window", "framed_glass", "window_pane", "framed_glass_pane"):
            table = {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "conditions": [SILK],
                                                          "entries": [{"type": "minecraft:item", "name": bid}]}]}
        else:
            table = self_drop(bid)
        table["random_sequence"] = f"{MODID}:blocks/{name}"
        write_json(os.path.join(out, name + ".json"), table)


def tag(path, values, replace=False):
    write_json(os.path.join(DATA, path + ".json"), {"replace": replace, "values": sorted(set(values))})


def gen_tags(registry):
    tools = {}
    levels = {1: [], 2: [], 3: [], 4: []}
    for kind, name in registry.blocks:
        tool, level = block_tool(kind, name)
        if tool:
            tools.setdefault(tool, []).append(rl(name))
        if level in levels:
            levels[level].append(rl(name))
    for tool, values in tools.items():
        tag(f"minecraft/tags/blocks/mineable/{tool}", values)
    tag("minecraft/tags/blocks/needs_stone_tool", levels[1])
    tag("minecraft/tags/blocks/needs_iron_tool", levels[2])
    tag("minecraft/tags/blocks/needs_diamond_tool", levels[3])
    tag("forge/tags/blocks/needs_netherite_tool", levels[4])

    by_kind = lambda k: [rl(n) for kind, n in registry.blocks if kind == k]
    wooden = lambda names: [n for n in names if any(w in n for w in ("planks", "yew", "ironbark", "ebony"))]
    blocks = {
        "minecraft/tags/blocks/slabs": by_kind("slab"),
        "minecraft/tags/blocks/wooden_slabs": wooden(by_kind("slab")),
        "minecraft/tags/blocks/stairs": by_kind("stairs"),
        "minecraft/tags/blocks/wooden_stairs": wooden(by_kind("stairs")),
        "minecraft/tags/blocks/logs_that_burn": by_kind("log"),
        "minecraft/tags/blocks/logs": by_kind("log"),
        "minecraft/tags/blocks/leaves": by_kind("leaves"),
        "minecraft/tags/blocks/saplings": by_kind("sapling"),
        "minecraft/tags/blocks/planks": [rl(n) for n in ("refined_planks", "nailed_planks", "yew_planks", "ironbark_planks", "ebony_planks")],
        "minecraft/tags/blocks/impermeable": [rl("window"), rl("framed_glass")],
        f"{MODID}/tags/blocks/limestone": [rl("limestone"), rl("limestone_cobble")],
        f"{MODID}/tags/blocks/roads": by_kind("road"),
        "forge/tags/blocks/ores": [rl(n) for k, n in registry.blocks if k in ("ore",) or n in ("mythic_ore", "clay_ore")],
        "forge/tags/blocks/ores/tin": [rl("tin_ore")],
        "forge/tags/blocks/ores/silver": [rl("silver_ore")],
        "forge/tags/blocks/ores/tungsten": [rl("tungsten_ore")],
        "forge/tags/blocks/ores/sulfur": [rl("sulfur_ore")],
        "forge/tags/blocks/ores/saltpeter": [rl("nitre_ore")],
        "forge/tags/blocks/ores/coal": [rl("coal_rich_ore")],
        "forge/tags/blocks/ores_in_ground/stone": [rl(n) for k, n in registry.blocks if k == "ore" or n == "mythic_ore"],
        "forge/tags/blocks/cobblestone": [rl("limestone_cobble")],
        "forge/tags/blocks/glass": [rl("window"), rl("framed_glass")],
        "forge/tags/blocks/glass_panes": [rl("window_pane"), rl("framed_glass_pane")],
        "forge/tags/blocks/storage_blocks": by_kind("storage"),
    }
    for metal in ("tin", "silver", "bronze", "pig_iron", "steel", "black_steel", "red_steel", "blue_steel",
                  "adamantium", "mithril", "ignotumite", "mithium"):
        blocks[f"forge/tags/blocks/storage_blocks/{metal}"] = [rl(f"{metal}_block")]
    blocks["forge/tags/blocks/storage_blocks/ender"] = [rl("enderforge_block")]
    for path, values in blocks.items():
        tag(path, values)
        if path.startswith(("minecraft/tags/blocks/", "forge/tags/blocks/", f"{MODID}/tags/blocks/")) and "mineable" not in path \
                and "needs_" not in path and "impermeable" not in path and "logs_that_burn" not in path:
            tag(path.replace("/tags/blocks/", "/tags/items/"), values)
    tag("minecraft/tags/items/logs_that_burn", by_kind("log"))

    ingots = ["tin", "bronze", "pig_iron", "steel", "black_steel", "silver", "red_steel", "blue_steel", "adamantium",
              "mithril", "ignotumite", "mithium", "ender", "tungsten", "obsidian", "composite_alloy", "encrusted"]
    for metal in ingots:
        tag(f"forge/tags/items/ingots/{metal}", [rl(f"{metal}_ingot")])
    tag("forge/tags/items/ingots", [rl(f"{m}_ingot") for m in ingots])
    tag("forge/tags/items/raw_materials/tin", [rl("raw_tin")])
    tag("forge/tags/items/raw_materials/silver", [rl("raw_silver")])
    tag("forge/tags/items/raw_materials/tungsten", [rl("raw_tungsten")])
    tag("forge/tags/items/raw_materials", [rl("raw_tin"), rl("raw_silver"), rl("raw_tungsten")])
    tag("forge/tags/items/dusts/sulfur", [rl("sulfur")])
    tag("forge/tags/items/dusts/saltpeter", [rl("nitre")])
    tag("forge/tags/items/dusts/coal", [rl("coal_dust")])
    tag("forge/tags/items/gems/diamond_shards", [rl("diamond_shards")])
    tag("forge/tags/items/coal_coke", [rl("coke")])
    tag(f"{MODID}/tags/items/dragon_hearts", [rl("dragon_heart")])
    tag(f"{MODID}/tags/items/vines", ["minecraft:vine", rl("vine")])
    # 1.12.2 ore dictionary raw_meat / listAllmeatraw / listAllfishraw: what the kitchen bench cuts into generic meat
    tag(f"{MODID}/tags/items/raw_meat", ["minecraft:beef", "minecraft:porkchop", "minecraft:chicken", "minecraft:mutton",
                                          "minecraft:rabbit", "minecraft:cod", "minecraft:salmon", rl("wolf_raw"), rl("horse_raw")])
    tag("forge/tags/items/cobblestone", [rl("limestone_cobble")])
    # MFR arrows go in bows (vanilla ones included); bolts only in MFR crossbows
    item_names = {n for _, n in registry.items}
    arrows = [rl(n) for n in ("standard_arrow", "standard_arrow_bodkin", "standard_arrow_broad", "exploding_arrow") if n in item_names]
    if arrows:
        tag("minecraft/tags/items/arrows", arrows)
    bolts = [rl(n) for n in ("standard_bolt", "exploding_bolt") if n in item_names]
    if bolts:
        tag(f"{MODID}/tags/items/bolts", bolts)
    # Bomb blasts (death.attack.bomb*): the fire variant is also fire damage, so fire-immune mobs shrug it off
    for name, extra in (("bomb", []), ("bomb_fire", ["is_fire"])):
        write_json(os.path.join(DATA, MODID, "damage_type", name + ".json"),
                   {"message_id": "bomb", "scaling": "when_caused_by_living_non_player", "exhaustion": 0.1})
    # Dragon breath, stomps and minotaur blows (M8): message ids keep the 1.12.2 death messages
    mob_damage = {"fireblast": "fireblast", "frostblast": "frostblast", "acidblast": "acidblast", "ashblast": "ashblast",
                  "dragon_stomp": "dragonstomp", "minotaur_pound": "mob.pound", "minotaur_gore": "mob.gore",
                  "minotaur_beserk": "mob.beserk"}
    for name, message in mob_damage.items():
        write_json(os.path.join(DATA, MODID, "damage_type", name + ".json"),
                   {"message_id": message, "scaling": "when_caused_by_living_non_player", "exhaustion": 0.1})
    breaths = [rl(n) for n in ("fireblast", "frostblast", "acidblast", "ashblast")]
    tag("minecraft/tags/damage_type/is_explosion", [rl("bomb"), rl("bomb_fire")])
    tag("minecraft/tags/damage_type/is_fire", [rl("bomb_fire"), rl("fireblast")])
    tag("minecraft/tags/damage_type/is_projectile", breaths)
    tag("minecraft/tags/damage_type/bypasses_armor", [rl("ashblast")])
    print("tags + loot tables written")


# --------------------------------------------------------------------------------------------- recipes

def load_constants(src):
    consts = {}
    for path in (os.path.join(src, "recipes", "_constants.json"),
                 os.path.join(src, "registry", "recipes_mfr", "anvil_recipes", MODID, "_constants.json")):
        if os.path.exists(path):
            for entry in read_json(path):
                consts.setdefault(entry["name"], entry["ingredient"])
    return consts


def resolve(ing, consts):
    if isinstance(ing, list):
        out = []
        for i in ing:
            r = resolve(i, consts)
            out.extend(r if isinstance(r, list) else [r])
        return out
    if isinstance(ing, dict) and isinstance(ing.get("item"), str) and ing["item"].startswith("#"):
        return resolve(consts[ing["item"][1:]], consts)
    return ing


def convert_result(res):
    item = vanilla_id(res["item"], res.get("data", 0))
    out = {"item": item}
    if res.get("count", 1) != 1:
        out["count"] = res["count"]
    if "nbt" in res:
        out["nbt"] = res["nbt"]
    return out


# research keys 1.12.2 recipes spelt differently from the knowledge entry (audit MFR-015: never unlockable)
RESEARCH_RENAMES = {"cross_bayonet": "crossbow_bayonet"}

CONDITIONS = {"minefantasyreforged:hccreduceingots": "hardcore_ingots", "minefantasyreforged:hccallowrocks": "allow_stone_age",
              "minefantasyreforged:hccpreventcook": "prevent_furnace_food", "minefantasyreforged:hccpreventceramic": "prevent_furnace_ceramic",
              "minefantasyreforged:hccremovetalismanscraft": "remove_talismans_craft",
              "minefantasyreforged:hccremovebookcrafts": "remove_books_craft"}


def convert_conditions(conds):
    out = []
    for c in conds:
        if c["type"] == "forge:not":
            inner = convert_conditions([c["value"]])
            if inner is None:
                return None
            out.append({"type": "forge:not", "value": inner[0]})
        elif c["type"] in CONDITIONS:
            out.append({"type": f"{MODID}:config", "option": CONDITIONS[c["type"]]})
        else:
            return None
    return out


def used_items(data):
    found = []
    if isinstance(data, dict):
        for k, v in data.items():
            if k == "item" and isinstance(v, str):
                found.append(v)
            else:
                found.extend(used_items(v))
    elif isinstance(data, list):
        for v in data:
            found.extend(used_items(v))
    return found


def convert_recipes(src, registry):
    consts = load_constants(src)
    out_dir = os.path.join(DATA, MODID, "recipes")
    if os.path.isdir(out_dir):
        shutil.rmtree(out_dir)
    done, skipped = 0, []
    for file in sorted(os.listdir(os.path.join(src, "recipes"))):
        if file.startswith("_") or re.fullmatch(r"smelting_\w+_bar_(raw_)?ore\.json", file):
            continue
        r = read_json(os.path.join(src, "recipes", file))
        name = file[:-5]
        t = r["type"]
        new = None
        try:
            if t in ("minecraft:crafting_shaped", "forge:ore_shaped"):
                new = {"type": "minecraft:crafting_shaped", "pattern": r["pattern"],
                       "key": {k: convert_ingredient(resolve(v, consts)) for k, v in r["key"].items()},
                       "result": convert_result(r["result"])}
            elif t in ("minecraft:crafting_shapeless", "forge:ore_shapeless"):
                new = {"type": "minecraft:crafting_shapeless",
                       "ingredients": [convert_ingredient(resolve(i, consts)) for i in r["ingredients"]],
                       "result": convert_result(r["result"])}
            elif t == "smelting":
                new = {"type": "minecraft:smelting", "ingredient": convert_ingredient(resolve(r["ingredient"], consts)),
                       "result": convert_result(r["result"]), "experience": r.get("experience", 0.1), "cookingtime": 200}
            elif t == f"{MODID}:timber_dynamic":
                new = {"type": f"{MODID}:timber", "category": "misc"}
            elif t == f"{MODID}:syringe_dynamic":
                new = {"type": f"{MODID}:syringe", "category": "misc"}
        except KeyError as e:
            skipped.append(f"{name} (unknown constant {e})")
            continue
        if new is None:
            skipped.append(f"{name} ({t})")
            continue
        if None in used_items(new) or any(v is None for v in (new.get("key") or {}).values()) or None in (new.get("ingredients") or []) \
                or ("ingredient" in new and new["ingredient"] is None):
            skipped.append(f"{name} (unconvertible ingredient)")
            continue
        if new.get("result", {}).get("item", "").startswith("minecraft:") and name.endswith("_block"):
            skipped.append(f"{name} (vanilla has it)")
            continue
        missing = [i for i in used_items(new) if not registry.has(i)]
        if missing:
            skipped.append(f"{name} (needs {', '.join(sorted(set(missing)))})")
            continue
        if "conditions" in r:
            conds = convert_conditions(r["conditions"])
            if conds is None:
                skipped.append(f"{name} (condition)")
                continue
            new["conditions"] = conds
        write_json(os.path.join(out_dir, name + ".json"), new)
        done += 1
    print(f"recipes: {done} converted, {len(skipped)} waiting for later milestones")
    with open(os.path.join(ROOT, "tools", "skipped_recipes.txt"), "w", encoding="utf-8") as f:
        f.write("\n".join(skipped) + "\n")
    gen_extra_recipes(registry)


# 1.12.2 sound names that changed
SOUND_RENAMES = {"minecraft:block.cloth.step": "minecraft:block.wool.step"}


def convert_bench_recipes(src, registry):
    """
    1.12.2 registry/recipes_mfr/{anvil,carpenter}_recipes -> data recipes of type minefantasyreforged:anvil /
    minefantasyreforged:carpenter (see AnvilRecipe and CarpenterRecipe for the format).
    """
    done, skipped = 0, []
    for bench in ("anvil", "carpenter", "kitchen_bench"):
        base = os.path.join(src, "registry", "recipes_mfr", f"{bench}_recipes", MODID)
        consts = load_constants(src)
        local = os.path.join(base, "_constants.json")
        if os.path.exists(local):
            for entry in read_json(local):
                consts[entry["name"]] = entry["ingredient"]
        out_dir = os.path.join(DATA, MODID, "recipes", bench)
        if os.path.isdir(out_dir):
            shutil.rmtree(out_dir)
        for file in sorted(os.listdir(base)):
            if file.startswith("_") or not file.endswith(".json"):
                continue
            r = read_json(os.path.join(base, file))
            name = file[:-5]
            t = r["type"]
            try:
                key = {k: convert_ingredient(resolve(v, consts)) for k, v in r["key"].items()}
            except KeyError as e:
                skipped.append(f"{bench}/{name} (unknown constant {e})")
                continue
            new = {"type": f"{MODID}:{bench}", "pattern": r["pattern"], "key": key, "result": convert_result(r["result"])}
            if bench == "anvil":
                new.update({"tool": r["tool_type"], "tool_tier": r.get("recipe_hammer", -1), "anvil_tier": r.get("anvil_tier", -1),
                            "time": r.get("recipe_time", 10), "hot_output": r.get("output_hot", False)})
                if t == "anvil_shaped_custom_material_recipe":
                    new["custom_material"] = True
                if t == "anvil_dynamic_recipe":
                    new["dynamic"] = "to_ingot" if r.get("modify_output") else "to_bar"
            elif bench == "kitchen_bench":
                new.update({"tool": r["tool_type"], "tool_tier": r.get("tool_tier", -1), "kitchen_tier": r.get("block_tier", -1),
                            "time": r.get("craft_time", 10), "dirt": r.get("dirty_progress_amount", 0),
                            "sound": SOUND_RENAMES.get(r.get("sound"), r.get("sound", "minecraft:block.wood.step"))})
                if r.get("shouldMirror") is False:
                    new["mirror"] = False
            else:
                new.update({"tool": r["tool_type"], "tool_tier": r.get("tool_tier", -1), "carpenter_tier": r.get("block_tier", -1),
                            "time": r.get("craft_time", 10),
                            "sound": SOUND_RENAMES.get(r.get("sound"), r.get("sound", "minecraft:block.wood.hit"))})
                if t == "carpenter_shaped_custom_material_recipe":
                    new["custom_material"] = True
                if t == "carpenter_dynamic_recipe":
                    new["dynamic"] = "timber"
                if r.get("shouldMirror") is False:
                    new["mirror"] = False
            if r.get("tier_modify_output_count"):
                new["tier_modify_output_count"] = True
            for field in ("research", "skill"):
                if r.get(field) and r[field] != "none":
                    new[field] = RESEARCH_RENAMES.get(r[field], r[field]) if field == "research" else r[field]
            if r.get("skill_xp"):
                new["skill_xp"] = r["skill_xp"]
            if r.get("vanilla_xp"):
                new["vanilla_xp"] = r["vanilla_xp"]
            if any(v is None for v in key.values()) or None in used_items(new):
                skipped.append(f"{bench}/{name} (unconvertible ingredient)")
                continue
            missing = [i for i in used_items(new) if not registry.has(i)]
            if missing:
                skipped.append(f"{bench}/{name} (needs {', '.join(sorted(set(missing)))})")
                continue
            if "conditions" in r:
                conds = convert_conditions(r["conditions"])
                if conds is None:
                    skipped.append(f"{bench}/{name} (condition)")
                    continue
                new["conditions"] = conds
            write_json(os.path.join(out_dir, name + ".json"), new)
            done += 1
    print(f"bench recipes: {done} converted, {len(skipped)} waiting for later milestones")
    with open(os.path.join(ROOT, "tools", "skipped_recipes.txt"), "a", encoding="utf-8") as f:
        f.write("\n".join(skipped) + "\n")


def convert_roast_recipes(src, registry):
    """1.12.2 registry/recipes_mfr/roast_recipes -> minefantasyreforged:roast (see RoastRecipe)"""
    base = os.path.join(src, "registry", "recipes_mfr", "roast_recipes", MODID)
    out_dir = os.path.join(DATA, MODID, "recipes", "roast")
    if os.path.isdir(out_dir):
        shutil.rmtree(out_dir)
    done, skipped = 0, []
    for file in sorted(os.listdir(base)):
        if file.startswith("_") or not file.endswith(".json"):
            continue
        r = read_json(os.path.join(base, file))
        name = file[:-5]
        new = {"type": f"{MODID}:roast", "ingredient": convert_ingredient(r["ingredients"][0]), "result": convert_result(r["result"]),
               "oven": r.get("is_oven_recipe", False), "min_temperature": r.get("min_temperature", 0),
               "max_temperature": r.get("max_temperature", 10000), "cook_time": r.get("cook_time", 20)}
        if r.get("can_burn") and r.get("burnt_output"):
            new.update({"can_burn": True, "burn_time": r.get("burn_time", 0), "burnt": convert_result(r["burnt_output"])})
        for field in ("research", "skill"):
            if r.get(field) and r[field] != "none":
                new[field] = RESEARCH_RENAMES.get(r[field], r[field]) if field == "research" else r[field]
        if r.get("skill_xp"):
            new["skill_xp"] = r["skill_xp"]
        if r.get("vanilla_xp"):
            new["vanilla_xp"] = r["vanilla_xp"]
        missing = [i for i in used_items(new) if not registry.has(i)]
        if missing:
            skipped.append(f"roast/{name} (needs {', '.join(sorted(set(missing)))})")
            continue
        write_json(os.path.join(out_dir, name + ".json"), new)
        done += 1
    print(f"roast recipes: {done} converted, {len(skipped)} waiting for later milestones")
    with open(os.path.join(ROOT, "tools", "skipped_recipes.txt"), "a", encoding="utf-8") as f:
        f.write("\n".join(skipped) + "\n")


def gen_atlases():
    """Textures drawn by renderers only, which no model would put on the block atlas"""
    write_json(os.path.join(OUT, "assets", "minecraft", "atlases", "blocks.json"), {"sources": [
        {"type": "minecraft:single", "resource": f"{MODID}:block/dirty_overlay"}]})


def with_raw(ing):
    """Ore tags also take the raw ore item (1.20.1 ores drop raw metal)"""
    parts = ing if isinstance(ing, list) else [ing]
    out = []
    for p in parts:
        out.append(p)
        tag_ = p.get("tag", "") if isinstance(p, dict) else ""
        if tag_.startswith("forge:ores/"):
            out.append({"tag": "forge:raw_materials/" + tag_.split("/", 1)[1]})
    return out if len(out) > 1 else out[0]


def convert_smelting_recipes(src, registry):
    """
    1.12.2 bloomery_recipes and alloy_recipes -> minefantasyreforged:bloomery and minefantasyreforged:alloy
    (see BloomeryRecipe and AlloyRecipe). Ratio alloys list each ingredient once with its count.
    """
    done, skipped = 0, []
    for kind in ("bloomery", "alloy", "big_furnace", "blast_furnace"):
        base = os.path.join(src, "registry", "recipes_mfr", f"{kind}_recipes", MODID)
        consts = load_constants(src)
        if os.path.exists(os.path.join(base, "_constants.json")):
            for entry in read_json(os.path.join(base, "_constants.json")):
                consts[entry["name"]] = entry["ingredient"]
        out_dir = os.path.join(DATA, MODID, "recipes", kind)
        if os.path.isdir(out_dir):
            shutil.rmtree(out_dir)
        for file in sorted(os.listdir(base)):
            if file.startswith("_") or not file.endswith(".json"):
                continue
            r = read_json(os.path.join(base, file))
            name = file[:-5]

            def ingredient(raw):
                converted = convert_ingredient(resolve(raw, consts))
                if converted is None:
                    return None
                parts = converted if isinstance(converted, list) else [converted]
                # drop 1.12.2-only items (the old ore_<metal> raw ores) when something else is left
                kept = [p for p in parts if "item" not in p or registry.has(p["item"])] or parts
                return with_raw(kept if len(kept) > 1 else kept[0])

            new = {"type": f"{MODID}:{kind}"}
            try:
                if kind != "alloy":
                    new["ingredient"] = ingredient(r["ingredients"][0])
                    if r.get("furnace_tier"):
                        new["tier"] = r["furnace_tier"]
                elif r["type"] == "alloy_ratio_recipe":
                    ratio = []
                    for raw in r["ingredients"]:
                        ing = ingredient(raw)
                        for part in ratio:
                            if part["ingredient"] == ing:
                                part["count"] += 1
                                break
                        else:
                            ratio.append({"ingredient": ing, "count": 1})
                    new["ratio"] = ratio
                    new["repeat"] = r.get("repeat_amount", 1)
                else:
                    new["pattern"] = r["pattern"]
                    new["key"] = {k: ingredient(v) for k, v in r["key"].items()}
            except KeyError as e:
                skipped.append(f"{kind}/{name} (unknown constant {e})")
                continue
            if kind == "alloy":
                new["crucible_tier"] = r.get("crucible_tier", 0)
            new["result"] = convert_result(r["result"])
            for field in ("research", "skill"):
                if r.get(field) and r[field] != "none":
                    new[field] = RESEARCH_RENAMES.get(r[field], r[field]) if field == "research" else r[field]
            if r.get("skill_xp"):
                new["skill_xp"] = math.ceil(r["skill_xp"])
            if r.get("vanilla_xp"):
                new["vanilla_xp"] = r["vanilla_xp"]
            if None in used_items(new) or "null" in json.dumps(new):
                skipped.append(f"{kind}/{name} (unconvertible ingredient)")
                continue
            missing = [i for i in used_items(new) if not registry.has(i)]
            if missing:
                skipped.append(f"{kind}/{name} (needs {', '.join(sorted(set(missing)))})")
                continue
            if "conditions" in r:
                conds = convert_conditions(r["conditions"])
                if conds is None:
                    skipped.append(f"{kind}/{name} (condition)")
                    continue
                new["conditions"] = conds
            write_json(os.path.join(out_dir, name + ".json"), new)
            done += 1
    print(f"bloomery/alloy/furnace recipes: {done} converted, {len(skipped)} waiting for later milestones")
    with open(os.path.join(ROOT, "tools", "skipped_recipes.txt"), "a", encoding="utf-8") as f:
        f.write("\n".join(skipped) + "\n")


def common_fields(r, new):
    for field in ("research", "skill"):
        if r.get(field) and r[field] != "none":
            new[field] = RESEARCH_RENAMES.get(r[field], r[field]) if field == "research" else r[field]
    if r.get("skill_xp"):
        new["skill_xp"] = math.ceil(r["skill_xp"])
    if r.get("vanilla_xp"):
        new["vanilla_xp"] = r["vanilla_xp"]


def ingredient_with_count(raw, consts):
    ing = convert_ingredient(resolve(raw, consts))
    if ing is None:
        return None
    if isinstance(ing, list):
        ing = ing[0] if len(ing) == 1 else ing
    if isinstance(ing, dict) and raw.get("count", 1) != 1:
        ing = dict(ing, count=raw["count"])
    return ing


TRANSFORM_SOUNDS = {"minecraft:block.cloth.hit": "minecraft:block.wool.hit"}
VANILLA_WOODS = ("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped")


def block_state(old):
    """1.12.2 {"Name": ..., "Properties": {...}} -> {"block": ..., "properties": {...}}"""
    out = {"block": RENAMES.get(old["Name"], old["Name"])}
    if old.get("Properties"):
        out["properties"] = old["Properties"]
    return out


def convert_workstation_recipes(src, registry):
    """
    1.12.2 quern, tanner, salvage and transformation recipes -> minefantasyreforged:quern / tanner / salvage /
    transformation (see QuernRecipe, TannerRecipe, SalvageRecipe, TransformationRecipe).
    """
    done, skipped = 0, []
    salvage_seen = set()
    for kind in ("quern", "tanner", "salvage", "special", "transformation"):
        base = os.path.join(src, "registry", "recipes_mfr", f"{kind}_recipes", MODID)
        consts = load_constants(src)
        if os.path.exists(os.path.join(base, "_constants.json")):
            for entry in read_json(os.path.join(base, "_constants.json")):
                consts[entry["name"]] = entry["ingredient"]
        out_dir = os.path.join(DATA, MODID, "recipes", kind)
        if os.path.isdir(out_dir):
            shutil.rmtree(out_dir)
        for file in sorted(os.listdir(base)):
            if file.startswith("_") or not file.endswith(".json"):
                continue
            r = read_json(os.path.join(base, file))
            if not isinstance(r, dict):
                continue
            name = file[:-5]
            t = r["type"]
            new = {"type": f"{MODID}:{kind}"}
            blocks = []  # block ids that must exist
            try:
                if kind == "quern":
                    new["ingredient"] = convert_ingredient(resolve(r["ingredients"], consts))
                    if r.get("pot_ingredients"):
                        new["pot"] = convert_ingredient(resolve(r["pot_ingredients"], consts))
                    new["consume_pot"] = r.get("consume_pot", True)
                    new["result"] = convert_result(r["result"])
                elif kind == "tanner":
                    new["ingredient"] = convert_ingredient(resolve(r["ingredients"][0], consts))
                    new["result"] = convert_result(r["result"])
                    new["tool"] = r.get("tool_type", "knife")
                    new["tool_tier"] = r.get("tanner_tier", -1)
                    new["time"] = r.get("craft_time", 10)
                elif kind == "salvage":
                    inputs = [r["input"]] + r.get("shared", [])
                    items = [convert_ingredient(resolve(i, consts)) for i in inputs]
                    items = [i for i in items if i and (not isinstance(i, dict) or "item" not in i or registry.has(i["item"]))]
                    if not items:
                        skipped.append(f"{kind}/{name} (needs {r['input'].get('item')})")
                        continue
                    new["ingredient"] = items[0] if len(items) == 1 else items
                    outputs = []
                    for out in r["outputs"]:
                        if out["item"].startswith("#"):
                            const = consts[out["item"][1:]]
                            const = const[0] if isinstance(const, list) else const
                            out = dict(const, count=out.get("count", 1))
                            if out.get("type") in ("minecraft:item_nbt", "item_nbt"):
                                out["type"] = "nbt"
                            elif out.get("type") != f"{MODID}:item_material":
                                raise KeyError(out.get("ore", out.get("item")))
                        item = vanilla_id(out["item"], out.get("data", 0))
                        entry = {"item": item}
                        if "nbt" in out:
                            # whatever the output type, keep its nbt: bars and timber need their material (audit MFR-003)
                            entry["nbt"] = out["nbt"]
                        if out.get("count", 1) != 1:
                            entry["count"] = out["count"]
                        if out.get("type") == f"{MODID}:item_material":
                            entry["material_type"] = out["material_type"]
                        outputs.append(entry)
                    new["outputs"] = outputs
                elif kind == "special":
                    # ornate / dragonforged anvil designs: the catalyst sits in the anvil's output slot (MFR-007)
                    new["design"] = t.removeprefix("special_recipe_")
                    new["ingredient"] = convert_ingredient(resolve(r["input"], consts))
                    new["catalyst"] = convert_ingredient(resolve(r["specialInput"], consts))
                    new["result"] = convert_result(r["result"])
                else:
                    if any(r.get(k, {}).get("Name") == "minecraft:double_wooden_slab" for k in ("inputBlockState",)) or \
                            any(i.get("item") == "minecraft:planks" for i in r.get("inputs", [])):
                        continue  # vanilla wood slabs: generated for every 1.20.1 wood below
                    new["tool"] = r["tool_type"]
                    if t == "transformation_recipe":
                        new["input"] = convert_ingredient(resolve(r["inputs"], consts))
                        result = convert_result(r["result"])
                        new["result"] = result["item"]
                        blocks.append(result["item"])
                    else:
                        new["input_state"] = block_state(r["inputBlockState"])
                        blocks.append(new["input_state"]["block"])
                        if t == "transformation_recipe_progressive":
                            new["input_state"].pop("properties", None)
                            new["progressive"] = {"property": r["propertyName"], "increment": r.get("shouldIncrement", True)}
                        new["result_state"] = block_state(r["outputBlockState"])
                        blocks.append(new["result_state"]["block"])
                    consumables = [ingredient_with_count(c, consts) for c in r.get("consumableStacks", [])]
                    if consumables:
                        new["consumables"] = consumables
                    if r.get("dropStack"):
                        new["drop"] = convert_result(r["dropStack"])
                    if r.get("shouldDropOnProgress"):
                        new["drop_on_progress"] = True
                    if r.get("maxProgress", 1) != 1:
                        new["max_progress"] = r["maxProgress"]
                    if r.get("soundName"):
                        new["sound"] = TRANSFORM_SOUNDS.get(r["soundName"], r["soundName"])
            except KeyError as e:
                skipped.append(f"{kind}/{name} (unknown constant {e})")
                continue
            common_fields(r, new)
            if "null" in json.dumps(new):
                skipped.append(f"{kind}/{name} (unconvertible ingredient)")
                continue
            missing = [i for i in used_items(new) + blocks if i != "minecraft:air" and not registry.has(i)]
            if missing:
                skipped.append(f"{kind}/{name} (needs {', '.join(sorted(set(missing)))})")
                continue
            if "conditions" in r:
                conds = convert_conditions(r["conditions"])
                if conds is None:
                    skipped.append(f"{kind}/{name} (condition)")
                    continue
                new["conditions"] = conds
            if kind == "salvage":
                if name == "sign":
                    new["ingredient"] = {"tag": "minecraft:signs"}  # 1.12.2's sign recipe salvaged chests (audit MFR-023)
                key = json.dumps(new["ingredient"], sort_keys=True)
                if key in salvage_seen:
                    continue  # fence_<wood> repeated <wood>_fence once both were mapped to the 1.20.1 id
                salvage_seen.add(key)
            write_json(os.path.join(out_dir, name + ".json"), new)
            done += 1
    # 1.12.2 sawed its six woods' planks into slabs and double slabs back to single ones; every 1.20.1 wood here
    out_dir = os.path.join(DATA, MODID, "recipes", "transformation")
    for wood in VANILLA_WOODS:
        planks, slab = f"minecraft:{wood}_planks", f"minecraft:{wood}_slab"
        common = {"type": f"{MODID}:transformation", "tool": "saw", "drop": {"item": slab}, "max_progress": 4,
                  "sound": f"{MODID}:block.sawcarpenter", "skill": "construction", "skill_xp": 1, "vanilla_xp": 0.2}
        write_json(os.path.join(out_dir, f"{wood}_slab.json"), dict(common, input={"item": planks}, result=slab))
        write_json(os.path.join(out_dir, f"{wood}_slab_double.json"), dict(
            common, input_state={"block": slab, "properties": {"type": "double"}},
            result_state={"block": slab, "properties": {"type": "bottom"}}))
        done += 2
    print(f"workstation recipes: {done} converted, {len(skipped)} waiting for later milestones")
    with open(os.path.join(ROOT, "tools", "skipped_recipes.txt"), "a", encoding="utf-8") as f:
        f.write("\n".join(skipped) + "\n")


# 1.12.2 AdvancedFuelHandler: blast furnace heater fuels, in furnace ticks
BLAST_FUELS = [
    ("coal", {"tag": "minecraft:coals"}, 1200),
    ("coke", {"item": f"{MODID}:coke"}, 2400),
    ("coal_dust", {"item": f"{MODID}:coal_dust"}, 300),
    ("coal_block", {"item": "minecraft:coal_block"}, 10800),
]


# 1.12.2 MineFantasyFuels.addCarbon: how many ores one carbon item smelts in the bloomery
CARBON = [
    ("coal", {"tag": "minecraft:coals"}, 1),
    ("coke", {"item": f"{MODID}:coke"}, 1),
    ("coal_flux", {"item": f"{MODID}:coal_flux"}, 1),
    ("coal_block", {"item": "minecraft:coal_block"}, 9),
]


# 1.12.2 MineFantasyItems.initFuels: (item, duration, temperature, lights the forge, refined: runs a cogwork suit)
FORGE_FUELS = [
    ("coal", {"item": "minecraft:coal"}, 900, 1500, False, False),
    ("charcoal", {"item": "minecraft:charcoal"}, 1200, 1800, False, False),
    ("blaze_powder", {"item": "minecraft:blaze_powder"}, 200, 3000, True, False),
    ("blaze_rod", {"item": "minecraft:blaze_rod"}, 300, 3000, True, False),
    ("fire_charge", {"item": "minecraft:fire_charge"}, 1200, 3500, True, False),
    ("lava_bucket", {"item": "minecraft:lava_bucket"}, 2400, 5000, True, False),
    ("magma_cream", {"item": "minecraft:magma_cream"}, 2400, 4000, True, True),
    ("coke", {"item": f"{MODID}:coke"}, 1200, 2500, False, True),
    ("magma_cream_refined", {"item": f"{MODID}:magma_cream_refined"}, 2400, 5000, True, True),
    ("coal_dust", {"item": f"{MODID}:coal_dust"}, 1200, 180, False, False),
]


# 1.12.2 MineFantasyItems RandomOre/RandomDigs: (tool, block, drop, chance %, harvest level, min y, max y, silk disables,
# research). 1.12.2 heights were 0-256; the 1.20.1 world starts 64 lower, so ore heights move down by 64.
RANDOM_DROPS = [
    ("handpick", "#forge:stone", f"{MODID}:kaolinite", 1.5, -1, 32, 128, False, ""),
    ("handpick", "#forge:stone", f"{MODID}:flux", 2.0, -1, 0, 128, False, ""),
    ("handpick", "#forge:stone", f"{MODID}:flux_strong", 1.0, 2, 0, 128, False, ""),
    ("handpick", f"#{MODID}:limestone", f"{MODID}:flux", 20.0, -1, 0, 256, True, ""),
    ("handpick", f"#{MODID}:limestone", f"{MODID}:flux_strong", 10.0, 2, 0, 256, True, ""),
    ("handpick", "#forge:stone", "minecraft:coal", 2.0, -1, 0, 128, False, ""),
    ("handpick", "#forge:stone", f"{MODID}:sulfur", 2.0, -1, 0, 16, False, ""),
    ("handpick", "#forge:stone", f"{MODID}:nitre", 3.0, -1, 0, 64, False, ""),
    ("handpick", "#forge:stone", "minecraft:redstone", 5.0, 2, 0, 16, False, ""),
    ("handpick", "#forge:stone", "minecraft:flint", 1.0, -1, 0, 64, False, ""),
    ("handpick", "#forge:stone", f"{MODID}:diamond_shards", 0.2, 2, 0, 16, False, ""),
    ("handpick", "#forge:stone", "minecraft:quartz", 0.5, 3, 0, 16, False, ""),
    ("handpick", "minecraft:netherrack", f"{MODID}:sulfur", 10.0, -1, -1, -1, False, ""),
    ("handpick", "minecraft:netherrack", "minecraft:glowstone_dust", 5.0, -1, -1, -1, False, ""),
    ("handpick", "minecraft:netherrack", "minecraft:quartz", 5.0, -1, -1, -1, False, ""),
    ("handpick", "minecraft:netherrack", "minecraft:blaze_powder", 5.0, -1, -1, -1, False, ""),
    ("handpick", "minecraft:netherrack", "minecraft:nether_wart", 1.0, -1, -1, -1, False, ""),
    ("handpick", "minecraft:netherrack", "minecraft:wither_skeleton_skull", 0.01, -1, -1, -1, False, ""),
    # 1.12.2 dropped the ore blocks; 1.20.1 ores drop raw metal, so the finds are raw metal too
    ("handpick", "#forge:stone", "minecraft:raw_copper", 4.0, 0, 48, 96, False, ""),
    ("handpick", "#forge:stone", f"{MODID}:raw_tin", 2.0, 0, 48, 96, False, ""),
    ("handpick", "#forge:stone", "minecraft:raw_iron", 5.0, 0, 0, 64, False, ""),
    ("handpick", "#forge:stone", f"{MODID}:raw_silver", 1.5, 0, 0, 32, False, ""),
    ("handpick", "#forge:stone", "minecraft:raw_gold", 1.0, 0, 0, 32, False, ""),
    ("handpick", "#forge:stone", f"{MODID}:raw_tungsten", 2.0, 3, 0, 16, False, "tungsten"),
    ("trow", "minecraft:soul_sand", "minecraft:wither_skeleton_skull", 0.1, 3, 0, 256, False, ""),
    ("trow", "minecraft:dirt", "minecraft:bone", 5.0, -1, 0, 256, False, ""),
    ("trow", "minecraft:dirt", "minecraft:rotten_flesh", 2.0, -1, 0, 256, False, ""),
    ("trow", "minecraft:dirt", "minecraft:charcoal", 1.0, -1, 32, 64, False, ""),
    ("trow", "minecraft:grass_block", "minecraft:melon_seeds", 5.0, -1, 0, 256, False, ""),
    ("trow", "minecraft:grass_block", "minecraft:pumpkin_seeds", 8.0, -1, 0, 256, False, ""),
]


def gen_random_drops(registry):
    base = os.path.join(DATA, MODID, MODID, "random_drops")
    if os.path.isdir(base):
        shutil.rmtree(base)
    count = 0
    for tool, block, drop, chance, level, low, high, silk, research in RANDOM_DROPS:
        if not registry.has(drop) or not (block.startswith("#") or registry.has(block)):
            continue
        entry = {"tool": tool, "block": block, "drop": {"item": drop}, "chance": chance, "harvest_level": level}
        if low != -1 or high != -1:
            entry["min_y"] = -64 if low == 0 else low - 64
            entry["max_y"] = high - 64 if high < 256 else 320
        if silk:
            entry["silk_disable"] = True
        if research:
            entry["research"] = research
        name = f"{tool}_{drop.split(':')[1]}_{block.strip('#').split(':')[1].replace('/', '_')}"
        write_json(os.path.join(base, name + ".json"), entry)
        count += 1
    print(f"random drops: {count}")


# 1.12.2 MineFantasyArmorCustomEntries: vanilla armour by design template x weight factor, and class. 1.12.2 gave each
# piece the whole suit's weight (an iron helmet weighed 90 kg); here a piece weighs its share of the suit, as MFR
# armour does. Netherite and the turtle shell weren't in 1.12.2 and follow diamond and iron.
ARMOUR_TEMPLATES = {"leather": (10, "light"), "mail": (35, "medium"), "solid": (60, "medium"), "clothing": (0, "light")}
VANILLA_ARMOUR = [("leather", "leather", 1, "light"), ("chainmail", "mail", 1, "medium"), ("iron", "solid", 1.5, "medium"),
                  ("golden", "solid", 2, "medium"), ("diamond", "solid", 2.5, "medium"), ("netherite", "solid", 2.5, "medium")]
PIECE_SIZES = {"helmet": 0.2, "chestplate": 0.3, "leggings": 0.3, "boots": 0.2}


def gen_armour_weights():
    entries = []
    for material, template, factor, weight_class in VANILLA_ARMOUR:
        for piece, size in PIECE_SIZES.items():
            entries.append({"item": f"minecraft:{material}_{piece}",
                            "weight": round(ARMOUR_TEMPLATES[template][0] * factor * size, 2), "class": weight_class})
    entries.append({"item": "minecraft:turtle_helmet", "weight": 12.0, "class": "medium"})
    entries.append({"item": "minecraft:elytra", "weight": 0.0, "class": "light"})
    for skull in ("skeleton_skull", "wither_skeleton_skull", "zombie_head", "player_head", "creeper_head", "dragon_head",
                  "piglin_head", "carved_pumpkin"):
        entries.append({"item": f"minecraft:{skull}", "weight": 0.0, "class": "light", "slows": False})
    write_json(os.path.join(DATA, MODID, MODID, "armour_weights", "vanilla.json"), {"entries": entries})
    print(f"armour weights: {len(entries)}")


# Heavy weapons and polearms are drawn twice as big in hand (1.12.2 RenderBigTool, RenderSpear, RenderLance)
BIG_WEAPONS = ("greatsword", "battleaxe", "warhammer", "katana", "spear", "halbeard", "lance",
               "lumber", "scythe")


def big_display(scale=2.0):
    """
    The vanilla handheld transforms with the model scaled up around its grip (the sprite's lower left corner, about
    6 pixels left of and below the centre), so it still sits in the hand. Transforms apply translate, rotate, scale.
    """
    import math

    def rot(deg):
        x, y, z = (math.radians(a) for a in deg)
        # rotation matrix for X then Y then Z (Quaternionf.rotationXYZ)
        cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
        rx = [[1, 0, 0], [0, cx, -sx], [0, sx, cx]]
        ry = [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]
        rz = [[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]

        def mul(a, b):
            return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
        return mul(mul(rx, ry), rz)

    grip = (-6.0, -6.0, 0.0)
    out = {}
    for view, rotation, translation, base in (
            ("thirdperson", [0, -90, 55], [0, 4.0, 0.5], 0.85),
            ("firstperson", [0, -90, 25], [1.13, 3.2, 1.13], 0.68)):
        r = rot(rotation)
        s_new = base * scale
        delta = [(base - s_new) * g for g in grip]
        shift = [sum(r[i][k] * delta[k] for k in range(3)) for i in range(3)]
        moved = [round(translation[i] + shift[i], 2) for i in range(3)]
        out[view + "_righthand"] = {"rotation": rotation, "translation": moved, "scale": [round(s_new, 2)] * 3}
        # the renderer mirrors left hand transforms itself (rotation y/z and translation x), like vanilla's handheld
        out[view + "_lefthand"] = {"rotation": [rotation[0], -rotation[1], -rotation[2]], "translation": moved,
                                   "scale": [round(s_new, 2)] * 3}
    return out


def gen_smithing_data(registry):
    """Forge fuels and heatable items as datapack JSON (read by SmithingData)"""
    base = os.path.join(DATA, MODID, MODID)
    for folder in ("forge_fuels", "heatables", "carbon", "blast_fuels"):
        if os.path.isdir(os.path.join(base, folder)):
            shutil.rmtree(os.path.join(base, folder))
    for name, ingredient, duration, temperature, lights, refined in FORGE_FUELS:
        if registry.has(ingredient["item"]):
            fuel = {"ingredient": ingredient, "duration": duration, "temperature": temperature, "lights": lights}
            if refined:
                fuel["refined"] = True
            write_json(os.path.join(base, "forge_fuels", name + ".json"), fuel)
    # 1.12.2 MetalMaterial.addHeatables: bars and hunks use their metal's temperatures, rivets fixed ones.
    # Ingots of every metal are heatable without an entry.
    for item in ("bar", "metal_hunk"):
        write_json(os.path.join(base, "heatables", item + ".json"), {"ingredient": {"item": rl(item)}, "from_material": True})
    write_json(os.path.join(base, "heatables", "rivet.json"), {"ingredient": {"item": rl("rivet")}, "workable": 1000, "unstable": 2000})
    for name, ingredient, uses in CARBON:
        if "tag" in ingredient or registry.has(ingredient["item"]):
            write_json(os.path.join(base, "carbon", name + ".json"), {"ingredient": ingredient, "uses": uses})
    for name, ingredient, burn in BLAST_FUELS:
        if "tag" in ingredient or registry.has(ingredient["item"]):
            write_json(os.path.join(base, "blast_fuels", name + ".json"), {"ingredient": ingredient, "burn_time": burn})
    print("smithing data: forge fuels and heatables")


def shaped(pattern, key, result, count=1, **extra):
    r = {"type": "minecraft:crafting_shaped", "pattern": pattern, "key": key, "result": {"item": result}}
    if count != 1:
        r["result"]["count"] = count
    r.update(extra)
    return r


def shapeless(ingredients, result, count=1, nbt=None):
    r = {"type": "minecraft:crafting_shapeless", "ingredients": ingredients, "result": {"item": result}}
    if count != 1:
        r["result"]["count"] = count
    if nbt:
        r["result"]["nbt"] = nbt
    return r


def bar_nbt(metal):
    return '{mf_custom_materials:{main_material:"%s"}}' % metal


def bar_ingredient(metal):
    return {"type": "forge:partial_nbt", "item": rl("bar"), "nbt": bar_nbt(metal)}


def gen_extra_recipes(registry):
    """Recipes that are new in the port or replace 1.12.2 code"""
    out = os.path.join(DATA, MODID, "recipes")
    # Ingot <-> bar (port addition: 1.12.2 had no way to turn bars back into ingots for vanilla recipes)
    ingots = {"iron": "minecraft:iron_ingot", "gold": "minecraft:gold_ingot", "copper": "minecraft:copper_ingot"}
    for metal in ("tin", "bronze", "pig_iron", "steel", "encrusted", "black_steel", "silver", "red_steel", "blue_steel",
                  "adamantium", "mithril", "ignotumite", "mithium", "ender", "tungsten", "obsidian", "composite_alloy"):
        ingots[metal] = rl(f"{metal}_ingot")
    for metal, ingot in ingots.items():
        # a lone iron/gold ingot already crafts nuggets, so those only convert bar -> ingot
        if metal not in ("iron", "gold"):
            write_json(os.path.join(out, "bar", f"{metal}_bar_from_ingot.json"),
                       shapeless([{"item": ingot}], rl("bar"), nbt=bar_nbt(metal)))
        write_json(os.path.join(out, "bar", f"{metal}_ingot_from_bar.json"), shapeless([bar_ingredient(metal)], ingot))
    # Storage blocks <-> ingots (1.12.2 only had ingots -> block)
    for metal in ("tin", "silver", "bronze", "pig_iron", "steel", "black_steel", "red_steel", "blue_steel",
                  "adamantium", "mithril", "ignotumite", "mithium"):
        write_json(os.path.join(out, "storage", f"{metal}_ingots_from_block.json"),
                   shapeless([{"item": rl(f"{metal}_block")}], rl(f"{metal}_ingot"), 9))
    write_json(os.path.join(out, "storage", "ender_ingots_from_block.json"),
               shapeless([{"item": rl("enderforge_block")}], rl("ender_ingot"), 9))
    # Planks from MFR logs
    for wood in ("yew", "ironbark", "ebony"):
        write_json(os.path.join(out, f"{wood}_planks_from_log.json"),
                   shapeless([{"item": rl(f"log_{wood}")}], rl(f"{wood}_planks"), 4))
    # Smelting: raw ores into bars when hardcore ingots is off (1.12.2 smelting_*_raw_ore), vanilla recipe overrides
    raw = {"tin": rl("raw_tin"), "silver": rl("raw_silver")}  # iron/gold/copper: vanilla overrides below
    not_hardcore = [{"type": "forge:not", "value": {"type": f"{MODID}:config", "option": "hardcore_ingots"}}]
    for metal, item in raw.items():
        for kind, time in (("smelting", 200), ("blasting", 100)):
            write_json(os.path.join(out, "bar", f"{metal}_bar_from_{kind}_raw.json"), {
                "type": f"minecraft:{kind}", "ingredient": {"item": item},
                "result": {"item": rl("bar"), "nbt": bar_nbt(metal)}, "experience": 0.7, "cookingtime": time,
                "conditions": not_hardcore})
    for metal, ore in (("tin", rl("tin_ore")), ("silver", rl("silver_ore"))):
        write_json(os.path.join(out, "bar", f"{metal}_bar_from_smelting_ore.json"), {
            "type": "minecraft:smelting", "ingredient": {"item": ore},
            "result": {"item": rl("bar"), "nbt": bar_nbt(metal)}, "experience": 0.7, "cookingtime": 200,
            "conditions": not_hardcore})

    # Vanilla overrides: MFR removes the stick recipe (planks -> timber -> sticks) and, with hardcore ingots, furnace
    # smelting of iron/gold/copper. Overriding a vanilla file with a failing condition removes it.
    disabled = {"conditions": [{"type": "forge:false"}]}
    stick = shaped(["#", "#"], {"#": {"tag": "minecraft:planks"}}, "minecraft:stick", 4, **disabled)
    write_json(os.path.join(DATA, "minecraft", "recipes", "stick.json"), stick)
    # M9c: 1.12.2 ConfigHardcore "Remove ... Recipes" (all on by default): vanilla's own recipe stays only while the
    # option is off. MFR makes these at its own stations (oven, kitchen bench, anvil).
    def unless(option):
        return [{"type": "forge:not", "value": {"type": f"{MODID}:config", "option": option}}]
    craft_removals = {
        "bread": shaped(["###"], {"#": {"item": "minecraft:wheat"}}, "minecraft:bread", 1),
        "pumpkin_pie": {"type": "minecraft:crafting_shapeless", "category": "misc",
                        "ingredients": [{"item": "minecraft:pumpkin"}, {"item": "minecraft:sugar"}, {"item": "minecraft:egg"}],
                        "result": {"item": "minecraft:pumpkin_pie"}},
        "cake": shaped(["AAA", "BEB", "CCC"], {"A": {"item": "minecraft:milk_bucket"}, "B": {"item": "minecraft:sugar"},
                                              "C": {"item": "minecraft:wheat"}, "E": {"item": "minecraft:egg"}}, "minecraft:cake", 1),
        "flint_and_steel": {"type": "minecraft:crafting_shapeless", "category": "equipment",
                            "ingredients": [{"item": "minecraft:iron_ingot"}, {"item": "minecraft:flint"}],
                            "result": {"item": "minecraft:flint_and_steel"}},
        "bucket": shaped(["# #", " # "], {"#": {"item": "minecraft:iron_ingot"}}, "minecraft:bucket", 1),
    }
    for name, recipe in craft_removals.items():
        recipe["conditions"] = unless(f"remove_craft_{name}")
        write_json(os.path.join(DATA, "minecraft", "recipes", name + ".json"), recipe)
    vanilla_smelt = {
        "iron_ingot_from_smelting_raw_iron": ("smelting", "minecraft:raw_iron", "minecraft:iron_ingot"),
        "iron_ingot_from_blasting_raw_iron": ("blasting", "minecraft:raw_iron", "minecraft:iron_ingot"),
        "iron_ingot_from_smelting_iron_ore": ("smelting", "#minecraft:iron_ores", "minecraft:iron_ingot"),
        "iron_ingot_from_blasting_iron_ore": ("blasting", "#minecraft:iron_ores", "minecraft:iron_ingot"),
        "gold_ingot_from_smelting_raw_gold": ("smelting", "minecraft:raw_gold", "minecraft:gold_ingot"),
        "gold_ingot_from_blasting_raw_gold": ("blasting", "minecraft:raw_gold", "minecraft:gold_ingot"),
        "gold_ingot_from_smelting_gold_ore": ("smelting", "#minecraft:gold_ores", "minecraft:gold_ingot"),
        "gold_ingot_from_blasting_gold_ore": ("blasting", "#minecraft:gold_ores", "minecraft:gold_ingot"),
        "copper_ingot_from_smelting_raw_copper": ("smelting", "minecraft:raw_copper", "minecraft:copper_ingot"),
        "copper_ingot_from_blasting_raw_copper": ("blasting", "minecraft:raw_copper", "minecraft:copper_ingot"),
        "copper_ingot_from_smelting_copper_ore": ("smelting", "#minecraft:copper_ores", "minecraft:copper_ingot"),
        "copper_ingot_from_blasting_copper_ore": ("blasting", "#minecraft:copper_ores", "minecraft:copper_ingot"),
    }
    # Vanilla also smelts each deepslate ore (and nether gold ore) on its own; the ore-tag recipes above already cover
    # them, so these go entirely (audit MFR-010: they bypassed hardcore ingots)
    for metal, ores in (("iron", ["deepslate_iron_ore"]), ("gold", ["deepslate_gold_ore", "nether_gold_ore"]),
                        ("copper", ["deepslate_copper_ore"])):
        for ore in ores:
            for kind in ("smelting", "blasting"):
                write_json(os.path.join(DATA, "minecraft", "recipes", f"{metal}_ingot_from_{kind}_{ore}.json"), {
                    "type": f"minecraft:{kind}", "ingredient": {"item": f"minecraft:{ore}"},
                    "result": {"item": f"minecraft:{metal}_ingot"}, "experience": 0.7,
                    "cookingtime": 200 if kind == "smelting" else 100, **disabled})
    for name, (kind, ing, result) in vanilla_smelt.items():
        metal = result.split(":")[1].split("_")[0]
        ingredient = {"tag": ing[1:]} if ing.startswith("#") else {"item": ing}
        # Without hardcore ingots the furnace gives MFR bars, which convert 1:1 into ingots
        write_json(os.path.join(DATA, "minecraft", "recipes", name + ".json"), {
            "type": f"minecraft:{kind}", "ingredient": ingredient,
            "result": {"item": rl("bar"), "nbt": bar_nbt(metal)}, "experience": 0.7,
            "cookingtime": 200 if kind == "smelting" else 100, "conditions": not_hardcore})


# --------------------------------------------------------------------------------------------- worldgen

# 1.12.2 ConfigWorldGen defaults: (block, target, rarity, veins min, veins max, y min, y max, size)
ORES = {
    "tin_ore": ("tin_ore", "stone", 1.0, 8, 8, 48, 96, 5),
    "silver_ore": ("silver_ore", "stone", 1.0, 3, 4, 0, 32, 8),
    "tungsten_ore": ("tungsten_ore", "stone", 1.0, 1, 1, 0, 16, 7),
    "mythic_ore": ("mythic_ore", "stone", 0.05, 2, 5, 4, 6, 8),
    "kaolinite_ore": ("kaolinite_ore", "stone", 0.25, 1, 1, 48, 72, 16),
    "clay_ore": ("clay_ore", "dirt", 0.15, 1, 1, 60, 68, 32),
    "nitre_ore": ("nitre_ore", "stone", 1.0, 2, 5, 16, 64, 8),
    "sulfur_ore": ("sulfur_ore", "stone", 1.0, 6, 12, 0, 16, 4),
    "borax_ore": ("borax_ore", "stone", 0.1, 5, 10, 48, 96, 8),
    "coal_rich_ore": ("coal_rich_ore", "stone", 1.0, 5, 5, 0, 64, 8),
    "limestone": ("limestone", "stone", 0.025, 1, 2, 48, 96, 48),
}
# (wood, rarity per chunk, temp min, temp max, rain min, rain max, trunk base, trunk rand, foliage height)
TREES = {
    "yew": (0.001, 0.2, 1.0, 0.3, 1.0, 4, 6, 4),
    "ironbark": (0.0015, 0.4, 1.2, 0.0, 0.8, 4, 6, 2),
    "ebony": (0.0005, 0.2, 1.0, 0.4, 1.0, 5, 8, 4),
}


def gen_worldgen():
    wg = os.path.join(DATA, MODID, "worldgen")
    bm_dir = os.path.join(DATA, MODID, "forge", "biome_modifier")
    for d in (wg, bm_dir):
        if os.path.isdir(d):
            shutil.rmtree(d)
    # MFR structures (M8b): one feature each, which picks its chunks itself (grid and chance in the config)
    for name in ("ancient_forge", "ancient_altar", "dwarven_stronghold"):
        write_json(os.path.join(wg, "configured_feature", f"{name}.json"), {"type": rl(name), "config": {}})
        write_json(os.path.join(wg, "placed_feature", f"{name}.json"), {"feature": rl(name), "placement": []})
        write_json(os.path.join(bm_dir, f"{name}.json"), {"type": "forge:add_features", "biomes": "#minecraft:is_overworld",
                   "features": rl(name), "step": "surface_structures"})
    # Mob spawns (M8, 1.12.2 MineFantasyEntities.addSpawn): minotaurs in the overworld and more often in the nether,
    # dragons now and then in the nether (overworld dragons come on a timer, see MobConfig)
    for name, biomes, entity, weight in (("minotaur_spawns", "#minecraft:is_overworld", "minotaur", 5),
                                         ("minotaur_nether_spawns", "#minecraft:is_nether", "minotaur", 25),
                                         ("dragon_nether_spawns", "#minecraft:is_nether", "dragon", 1)):
        write_json(os.path.join(bm_dir, f"{name}.json"), {"type": "forge:add_spawns", "biomes": biomes,
                   "spawners": {"type": rl(entity), "weight": weight, "minCount": 1, "maxCount": 1}})
    for name, (block, target, rarity, vmin, vmax, ymin, ymax, size) in ORES.items():
        if target == "stone":
            # Old Y levels kept; deepslate is replaced too so ores near y 0-8 aren't cut in half
            targets = [
                {"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"}, "state": {"Name": rl(block)}},
                {"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"}, "state": {"Name": rl(block)}}]
        else:
            targets = [{"target": {"predicate_type": "minecraft:block_match", "block": "minecraft:dirt"}, "state": {"Name": rl(block)}}]
        write_json(os.path.join(wg, "configured_feature", f"{name}.json"), {
            "type": "minecraft:ore", "config": {"size": size, "discard_chance_on_air_exposure": 0.0, "targets": targets}})
        placement = []
        if rarity < 1:
            placement.append({"type": "minecraft:rarity_filter", "chance": round(1 / rarity)})
        placement.append({"type": "minecraft:count", "count": vmin if vmin == vmax else {"type": "minecraft:uniform", "value": {"min_inclusive": vmin, "max_inclusive": vmax}}})
        placement += [{"type": "minecraft:in_square"},
                      {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform",
                                                                    "min_inclusive": {"absolute": ymin}, "max_inclusive": {"absolute": ymax}}},
                      {"type": "minecraft:biome"}]
        write_json(os.path.join(wg, "placed_feature", f"{name}.json"), {"feature": rl(name), "placement": placement})
        write_json(os.path.join(bm_dir, f"{name}.json"), {
            "type": "forge:add_features", "biomes": "#minecraft:is_overworld", "features": rl(name), "step": "underground_ores"})

    for wood, (rarity, tmin, tmax, rmin, rmax, base, rand, foliage) in TREES.items():
        write_json(os.path.join(wg, "configured_feature", f"{wood}_tree.json"), {
            "type": "minecraft:tree", "config": {
                "ignore_vines": True, "force_dirt": False,
                "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 0, "lower_size": 0, "upper_size": 0, "min_clipped_height": 4},
                "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:dirt"}},
                "trunk_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": rl(f"log_{wood}"), "Properties": {"axis": "y"}}},
                "foliage_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": rl(f"{wood}_leaves"),
                                                                                          "Properties": {"distance": "7", "persistent": "false", "waterlogged": "false"}}},
                "trunk_placer": {"type": "minecraft:fancy_trunk_placer", "base_height": base, "height_rand_a": rand, "height_rand_b": 0},
                "foliage_placer": {"type": "minecraft:fancy_foliage_placer", "radius": 2, "offset": 4, "height": foliage},
                "decorators": []}})
        write_json(os.path.join(wg, "placed_feature", f"{wood}_tree.json"), {"feature": rl(f"{wood}_tree"), "placement": [
            {"type": "minecraft:rarity_filter", "chance": round(1 / rarity)},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
            {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"},
            {"type": f"{MODID}:climate", "min_temperature": tmin, "max_temperature": tmax, "min_downfall": rmin, "max_downfall": rmax},
            {"type": "minecraft:biome"},
            {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": {"Name": rl(f"{wood}_sapling"), "Properties": {"stage": "0"}}}}]})
        write_json(os.path.join(bm_dir, f"{wood}_tree.json"), {
            "type": "forge:add_features", "biomes": "#minecraft:is_overworld", "features": rl(f"{wood}_tree"), "step": "vegetal_decoration"})
    # Berry bushes (1.12.2 WorldGenBiological.generatePlant: 20 tries a chunk at random heights, groups of 20, in
    # temperate, not too dry biomes; almost all tries missed the surface): a patch every few chunks, ripe 9 in 10
    write_json(os.path.join(wg, "configured_feature", "berry_bush_patch.json"), {
        "type": "minecraft:random_patch", "config": {"tries": 20, "xz_spread": 7, "y_spread": 3, "feature": {
            "feature": {"type": "minecraft:simple_block", "config": {"to_place": {
                "type": "minecraft:weighted_state_provider", "entries": [
                    {"weight": 9, "data": {"Name": rl("berry_bush"), "Properties": {"age": "4"}}},
                    {"weight": 1, "data": {"Name": rl("berry_bush"), "Properties": {"age": "3"}}}]}}},
            "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
                {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
                {"type": "minecraft:would_survive", "state": {"Name": rl("berry_bush"), "Properties": {"age": "0"}}}]}}]}}})
    write_json(os.path.join(wg, "placed_feature", "berry_bush_patch.json"), {"feature": rl("berry_bush_patch"), "placement": [
        {"type": "minecraft:rarity_filter", "chance": 6},
        {"type": "minecraft:in_square"},
        {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"},
        {"type": f"{MODID}:climate", "min_temperature": 0.2, "max_temperature": 1.0, "min_downfall": 0.3, "max_downfall": 1.0},
        {"type": "minecraft:biome"}]})
    write_json(os.path.join(bm_dir, "berry_bush_patch.json"), {
        "type": "forge:add_features", "biomes": "#minecraft:is_overworld", "features": rl("berry_bush_patch"), "step": "vegetal_decoration"})
    print(f"worldgen: {len(ORES)} ores, {len(TREES)} trees, berry bushes")



# --------------------------------------------------------------------------------------------- knowledge (M2)

KNOWLEDGE_CATEGORIES = {"artisanry": "artisanry", "construction": "construction", "provisioning": "provisioning",
                        "engineering": "engineering", "mastery": "mastery"}
CONFIG_OPTIONS = {"HCCreduceIngots": "hardcore_ingots", "HCCallowRocks": "allow_stone_age",
                  "HCCRemoveTalismansCraft": "remove_talismans_craft", "HCCRemoveBooksCraft": "remove_books_craft"}
PAGE_TYPES = {"EntryPageRecipeAnvil": "anvil", "EntryPageRecipeCarpenter": "carpenter",
              "EntryPageRecipeKitchenBench": "kitchen_bench", "EntryPageRecipeTanner": "tanner",
              "EntryPageRecipeBloom": "bloomery", "EntryPageCrucible": "alloy", "EntryPageBlastFurnace": "blast_furnace",
              "EntryPageGrind": "quern", "EntryPageRoast": "roast"}
# 1.12.2 constants whose registry name isn't the first constructor argument
ITEM_CONSTANT_IDS = {"RESEARCH": "research_bench", "COPPER_ORE": "minecraft:copper_ore",
                     "COPPER_INGOT": "minecraft:copper_ingot", "ORE_TUNGSTEN": "raw_tungsten",
                     "REPAIR_BASIC": "repair_kit_basic", "REPAIR_ADVANCED": "repair_kit_advanced",
                     "REPAIR_ORNATE": "repair_kit_ornate",
                     # 1.12.2 constants built with a short name (new BlockForge("metal")...) (M9: icons were missing)
                     "CARPENTER": "carpenter_bench", "SALVAGE_BASIC": "salvage_basic", "LOG_IRONBARK": "log_ironbark",
                     "CHIMNEY_STONE": "chimney_stone_thin", "CRUCIBLE_STONE": "crucible_stone", "FORGE": "forge_stone",
                     "CRUCIBLE_AUTO": "crucible_auto", "FORGE_METAL": "forge_metal", "JUG_WATER": "jug_water"}
# icons built by helper calls in MineFantasyKnowledgeList
ICON_EXPRESSIONS = {
    r"LeatherArmourListMFR\.armour\(LeatherArmourListMFR\.LEATHER, 0, 1\)": f"{MODID}:hide_chestplate",
    r"LeatherArmourListMFR\.armour\(LeatherArmourListMFR\.LEATHER, 3, 1\)": f"{MODID}:stud_leather_chestplate",
    r"LeatherArmourListMFR\.LEATHER_APRON": f"{MODID}:leather_apron",
    r"ItemBomb\.createExplosive\(MineFantasyItems\.BOMB_CUSTOM.*?\)": f"{MODID}:bomb_custom",
}


def java_constant_ids(java_root):
    ids = dict(ITEM_CONSTANT_IDS)
    for f in ("init/MineFantasyItems.java", "init/MineFantasyBlocks.java"):
        text = open(os.path.join(java_root, f), encoding="utf-8").read()
        for m in re.finditer(r'\b([A-Z][A-Z0-9_]+)\s*=\s*new\s+\w+(?:<[^>]*>)?\(\s*"([a-z0-9_]+)"', text):
            ids.setdefault(m.group(1), m.group(2))
    return ids


VANILLA_CONSTANTS = {"BOOK": "book", "LEATHER": "leather", "FEATHER": "feather", "IRON_SWORD": "iron_sword",
                     "FLINT_AND_STEEL": "flint_and_steel", "BEEF": "beef", "IRON_INGOT": "iron_ingot",
                     "BLAZE_POWDER": "blaze_powder", "SLIME_BALL": "slime_ball", "DIAMOND_CHESTPLATE": "diamond_chestplate",
                     "IRON_ORE": "iron_ore", "WOOL": "white_wool", "POTIONITEM": "potion", "BED": "red_bed",
                     "REDSTONE": "redstone", "GLOWSTONE_DUST": "glowstone_dust", "GLASS": "glass", "LEVER": "lever",
                     "STONE_PRESSURE_PLATE": "stone_pressure_plate", "FURNACE": "furnace", "GHAST_TEAR": "ghast_tear",
                     "MAGMA_CREAM": "magma_cream", "CHEST": "chest", "CLAY_BALL": "clay_ball"}


def java_item(expr, ids):
    """MineFantasyItems.X / Items.X / Blocks.X / new ItemStack(...) -> registry id"""
    expr = expr.strip()
    for pattern, item in ICON_EXPRESSIONS.items():
        if re.fullmatch(pattern, expr):
            return item
    m = re.fullmatch(r"new ItemStack\(([^,]+?)(?:,\s*\d+(?:,\s*(\d+))?)?\)", expr)
    if m:
        inner, meta = m.group(1), m.group(2)
        if inner.strip() == "Items.DYE":
            return {"4": "minecraft:lapis_lazuli", "3": "minecraft:cocoa_beans", "15": "minecraft:bone_meal"}.get(meta, "minecraft:white_dye")
        return java_item(inner, ids)
    m = re.fullmatch(r"\((MineFantasyBlocks\.\w+)\)\.construct\(.*\)", expr)
    if m:
        return java_item(m.group(1), ids)
    m = re.fullmatch(r"(MineFantasyItems|MineFantasyBlocks)\.([A-Z0-9_]+)", expr)
    if m:
        name = ids.get(m.group(2), m.group(2).lower())
        return RENAMES.get(rl(name), rl(name))
    m = re.fullmatch(r"(Items|Blocks)\.([A-Z0-9_]+)", expr)
    if m:
        return "minecraft:" + VANILLA_CONSTANTS.get(m.group(2), m.group(2).lower())
    return None


def split_args(text):
    out, depth, cur, quote = [], 0, "", False
    for c in text:
        if c == '"':
            quote = not quote
        if not quote:
            if c in "([{":
                depth += 1
            elif c in ")]}":
                depth -= 1
            elif c == "," and depth == 0:
                out.append(cur.strip())
                cur = ""
                continue
        cur += c
    if cur.strip():
        out.append(cur.strip())
    return out


def convert_knowledge(java_root):
    ids = java_constant_ids(java_root)
    text = open(os.path.join(java_root, "init", "MineFantasyKnowledgeList.java"), encoding="utf-8").read()
    text = re.sub(r"//[^\n]*", "", text)
    recipe_constants = dict(re.findall(r'([A-Z_]+_RECIPE) = .*?getMFRRecipe\("([a-z_]+)"\)', text))
    recipe_constants["DRYROCKS_RECIPE"] = "dryrocks"

    entries = {}
    order = []
    body = text[text.index("public static void init()"):text.index("private static Object getMetalTier")]
    for m in re.finditer(r'(\w+)\s*=\s*\(*\s*new InformationBase\(', body):
        depth, j = 1, m.end()
        while depth:
            depth += {"(": 1, ")": -1}.get(body[j], 0)
            j += 1
        args = split_args(body[m.end():j - 1])
        chain = body[j:body.index(";", j)]
        name, x, y, artefacts, icon, parent = args[0].strip('"'), args[1], args[2], args[3], args[4], args[5]
        icon_id = java_item(icon, ids)
        if icon_id is None:
            print(f"knowledge: unknown icon for {name}: {icon}")
            icon_id = "minecraft:book"
        entry = {"category": "basics", "x": int(x), "y": int(y), "artefacts": int(artefacts), "icon": {"item": icon_id}}
        # 1.12.2 quirk kept on purpose: a parent assigned later in init() was still null at this point
        if parent != "null":
            if parent in entries:
                entry["parent"] = parent
        page = re.search(r"setPage\((\w+)\)", chain)
        if page:
            entry["category"] = KNOWLEDGE_CATEGORIES[page.group(1)]
        for flag, key in (("setUnlocked", "unlocked"), ("setSpecial", "special"), ("setPerk", "perk")):
            if flag + "()" in chain:
                entry[key] = True
        skills = re.findall(r"addSkill\(Skill\.(\w+),\s*(\d+)\)", chain)
        if skills:
            entry["skills"] = {k.lower(): int(v) for k, v in skills}
        tier = re.search(r"getMetalTier\(MineFantasyMaterials\.Names\.(\w+)\)", chain)
        if tier:
            entry["metal_tier"] = tier.group(1).lower()
        entry["pages"] = []
        entries[name] = entry
        order.append(name)

    # pages
    reg = open(os.path.join(java_root, "client", "KnowledgePageRegistry.java"), encoding="utf-8").read()
    reg = re.sub(r"//[^\n]*", "", reg)
    reg = reg[reg.index("public static void registerPages()"):reg.index("private static EntryPage[] assembleOreDesc(")]
    conditions = []  # stack of (option, expected) or None for blocks without a config condition
    last_if = None
    i = reg.index("{") + 1
    unknown = set()
    while i < len(reg):
        rest = reg[i:]
        m = re.match(r"\s*if\s*\((!?)ConfigHardcore\.(\w+)\)\s*\{", rest)
        if m:
            last_if = (CONFIG_OPTIONS[m.group(2)], m.group(1) != "!")
            conditions.append(last_if)
            i += m.end()
            continue
        m = re.match(r"\s*\}\s*else\s*\{", rest)
        if m:
            option, expected = conditions.pop()
            conditions.append((option, not expected))
            i += m.end()
            continue
        m = re.match(r"\s*\}", rest)
        if m:
            if conditions:
                conditions.pop()
            i += m.end()
            continue
        m = re.match(r"\s*MineFantasyKnowledgeList\.(\w+)\s*\.addPages\(", rest)
        if m:
            start = i + m.end()
            depth, j = 1, start
            while depth:
                if reg[j] == "(":
                    depth += 1
                elif reg[j] == ")":
                    depth -= 1
                j += 1
            args = split_args(reg[start:j - 1])
            for arg in args:
                for page in convert_page(arg, recipe_constants, ids, unknown):
                    if conditions:
                        page["conditions"] = [{"option": o, "value": v} for o, v in conditions]
                    entries[m.group(1)]["pages"].append(page)
            i = j + 1
            continue
        m = re.match(r"\s*(String\s+\w+\s*=[^;]*;|;)", rest)
        if m:
            i += m.end()
            continue
        if not rest.strip():
            break
        raise SystemExit(f"knowledge pages: can't parse near: {rest[:120]!r}")
    if unknown:
        print("knowledge: unconverted page expressions:", sorted(unknown))

    out = {"mod": MODID, "entries": [dict(name=n, **entries[n]) for n in order]}
    write_json(os.path.join(ASSETS, "knowledge", MODID, "entries.json"), out)
    print(f"knowledge: {len(order)} entries, {sum(len(e['pages']) for e in entries.values())} pages")
    convert_artefacts(text, ids, set(order))


def image_page(path, text, width=96, height=96):
    from PIL import Image
    file = os.path.join(ASSETS, path)
    size = Image.open(file).size if os.path.exists(file) else (width, height)
    if not os.path.exists(file):
        print(f"knowledge: missing image {path}")
    return {"type": "image", "texture": f"{MODID}:{path}", "width": width, "height": height,
            "texture_width": size[0], "texture_height": size[1], "text": text}


def convert_page(arg, recipe_constants, ids, unknown):
    arg = arg.strip()
    m = re.fullmatch(r'new EntryPageText\("([^"]+)"\)', arg)
    if m:
        return [{"type": "text", "text": m.group(1)}]
    m = re.fullmatch(r'new (EntryPage\w+)\(\w+\.getRecipes?ByName\(\s*modId,\s*(.+?)\)\)', arg, re.S)
    if m and m.group(1) in PAGE_TYPES:
        names = re.findall(r'"([^"]+)"', m.group(2))
        return [{"type": PAGE_TYPES[m.group(1)], "recipes": [f"{MODID}:{n}" for n in names]}]
    if arg == 'new EntryPageText("")':
        return [{"type": "text", "text": ""}]
    m = re.fullmatch(r"new EntryPageRecipeBase\((.*)\)", arg, re.S)
    if m:
        pages = []
        for r in split_args(m.group(1)):
            c = re.fullmatch(r"MineFantasyKnowledgeList\.(\w+_RECIPE)", r)
            g = re.fullmatch(r'RecipeHelper\.getMFRRecipe\("([a-z_]+)"\)', r)
            name = recipe_constants.get(c.group(1)) if c else g.group(1) if g else None
            if name is None:
                unknown.add(arg)
                continue
            # 1.12.2 picked the dry rocks recipe by config; list both and the book shows whichever loaded
            pages.extend(["dryrocks_hc", "dryrocks"] if name == "dryrocks" else [name])
        return [{"type": "crafting", "recipes": [f"{MODID}:{n}" for n in pages]}] if pages else []
    m = re.fullmatch(r'new EntryPageImage\("([^"]+)",\s*(\d+),\s*(\d+),\s*"([^"]*)"\)', arg)
    if m:
        return [image_page(m.group(1), m.group(4), int(m.group(2)), int(m.group(3)))]
    m = re.fullmatch(r"new EntryPageSmelting\((.+)\)", arg)
    if m:
        a, b = split_args(m.group(1))
        return [{"type": "smelting", "input": {"item": java_item(a, ids)}, "output": {"item": java_item(b, ids)}}]
    m = re.fullmatch(r'assembleOreDesc(HC)?\("(\w+)"(?:,\s*(.+?),\s*(.+?))?\)', arg)
    if m:
        hc, ore, block, ingot = m.groups()
        pages = [image_page(f"textures/gui/knowledge/image/{ore}.png", f"knowledge.ores.{ore}")]
        if block:
            smelt = {"type": "smelting", "input": {"item": java_item(block, ids)}, "output": {"item": java_item(ingot, ids)}}
            if hc:
                bloom = {"type": "bloomery", "recipes": [f"{MODID}:{ore}_bar"], "conditions": [{"option": "hardcore_ingots", "value": True}]}
                smelt["conditions"] = [{"option": "hardcore_ingots", "value": False}]
                pages += [bloom, smelt]
            else:
                pages.append(smelt)
        return pages
    m = re.fullmatch(r'assembleMineralDesc\("(\w+)"\)', arg)
    if m:
        return [image_page(f"textures/gui/knowledge/image/{m.group(1)}.png", f"knowledge.minerals.{m.group(1)}")]
    m = re.fullmatch(r'assembleImgPage\("(\w+)"\)', arg)
    if m:
        return [image_page(f"textures/gui/knowledge/image/{m.group(1)}.png", f"knowledge.{m.group(1)}.1")]
    m = re.fullmatch(r'assembleMobDesc\("(\w+)"\)', arg)
    if m:
        return [image_page(f"textures/gui/knowledge/image/mob/{m.group(1)}.png", f"knowledge.{m.group(1)}.1")]
    m = re.fullmatch(r'assembleSimpleImgPage\("(\w+)",\s*"([^"]+)"\)', arg)
    if m:
        return [image_page(f"textures/gui/knowledge/image/{m.group(1)}.png", m.group(2))]
    m = re.fullmatch(r'assembleSimpleImgPage\("(\w+)",\s*MineFantasyBlocks\.(\w+)\.getTranslationKey\(\) \+ "\.name"\)', arg)
    if m:
        block = ids.get(m.group(2), m.group(2).lower())
        return [image_page(f"textures/gui/knowledge/image/{m.group(1)}.png", f"block.{MODID}.{block}")]
    unknown.add(arg)
    return []


ORE_DICT_VARS = {"ingotCopper": "forge:ingots/copper", "ingotTin": "forge:ingots/tin", "ingotPigIron": "forge:ingots/pig_iron",
                 "ingotSteel": "forge:ingots/steel", "ingotBronze": "forge:ingots/bronze",
                 "ingotBlackSteel": "forge:ingots/black_steel", "ingotSilver": "forge:ingots/silver",
                 "ingotMithril": "forge:ingots/mithril", "ingotAdamantium": "forge:ingots/adamantium"}


def convert_artefacts(text, ids, known):
    """ArtefactListMFR -> item tags minefantasyreforged:artefacts/<research> (1.12.2 used 'Artefact-<research>' ore dict)"""
    body = text[text.index("public static class ArtefactListMFR"):]
    tags = {}
    variables = {}
    for line in body.split("\n"):
        m = re.search(r'for \(ItemStack (\w+) : OreDictionary\.getOres\("(\w+)"\)\)', line)
        if m:
            variables[m.group(1)] = ORE_DICT_VARS[m.group(2)]
            continue
        m = re.search(r"\badd\((\w+),\s*(.+)\);", line)
        if not m:
            continue
        research = m.group(1)
        values = tags.setdefault(research, [])
        for arg in split_args(m.group(2)):
            if arg in variables:
                values.append({"id": "#" + variables[arg], "required": False})
                continue
            item = java_item(arg, ids)
            if item is None:
                print(f"artefact: unknown item {arg} for {research}")
                continue
            values.append({"id": item, "required": False})
    # IArtefact items (ancient jewels): their own research lists
    jewels = {"ancient_jewel_mithril": ["smelt_mithril", "smelt_master"],
              "ancient_jewel_adamant": ["smelt_adamantium", "smelt_master"],
              "ancient_jewel_master": ["smelt_master"]}
    for jewel, researches in jewels.items():
        for r in researches:
            tags.setdefault(r, []).append({"id": rl(jewel), "required": False})
    # Dwarven schematics (1.12.2 ItemSchematic, which handed the research lists to the wrong blocks but registered
    # each under the matching name, so this is what players got)
    schematics = {"schematic_bomb": ["bomb_obsidian", "mine_obsidian"],
                  "schematic_crossbow": ["crossbow_shaft_advanced", "crossbow_head_advanced"],
                  "schematic_forge": ["advanced_forge", "advanced_crucible"],
                  "schematic_gears": ["cogwork_armour"], "schematic_cogwork": ["cogwork_armour"],
                  "schematic_alloy": ["composite_alloy"]}
    for schematic, researches in schematics.items():
        for r in researches:
            tags.setdefault(r, []).append({"id": rl(schematic), "required": False})
    # 1.20 ores drop raw items and come in deepslate: an ore artefact also accepts those (else it needs silk touch)
    ore_extras = {"minecraft:iron_ore": ["minecraft:deepslate_iron_ore", "minecraft:raw_iron"]}
    for values in tags.values():
        for v in list(values):
            for extra in ore_extras.get(v["id"], []):
                values.append({"id": extra, "required": False})
    out = os.path.join(DATA, MODID, "tags", "items", "artefacts")
    if os.path.isdir(out):
        shutil.rmtree(out)
    for research, values in tags.items():
        if research not in known:
            continue  # bed_roll: its research entry is commented out in 1.12.2
        seen, unique = set(), []
        for v in values:
            if v["id"] not in seen:
                seen.add(v["id"])
                unique.append(v)
        write_json(os.path.join(out, research + ".json"), {"replace": False, "values": unique})
    print(f"artefacts: {len(tags)} research tags")


SOUND_FILES = "sounds"


def convert_sounds(src):
    """sounds.json event names must be lower case in 1.20: updateResearch -> update_research"""
    data = read_json(os.path.join(src, "sounds.json"))
    out = {}
    for name, value in data.items():
        new = re.sub(r"(?<=[a-z0-9])([A-Z])", r"_\1", name).lower()
        out[new] = value
    write_json(os.path.join(ASSETS, "sounds.json"), out)
    dst = os.path.join(ASSETS, "sounds")
    if os.path.isdir(dst):
        shutil.rmtree(dst)
    shutil.copytree(os.path.join(src, "sounds"), dst)
    print(f"sounds: {len(out)} events")

# --------------------------------------------------------------------------------------------- connected textures

# Blocks whose frame border is dropped where two of them touch, when a connected-texture mod is installed.
# The window is left out on purpose: its 1px frame plus the neighbour's 1px frame make the same 2px bar as the
# window's own crossbars, so a wall of windows already reads as one big lattice.
CTM_BLOCKS = {"framed_glass": "framed_glass_pane"}  # full block -> pane that shares its texture
CTM_BAND = 2  # 1px wood frame + 1px glass highlight


def ctm_variants(base):
    """The four connected variants of a bordered 16x16 texture, in the Athena four-slice naming:
    vertical = connected up/down (top+bottom border gone), horizontal = connected left/right,
    empty = connected everywhere, center = connected on all sides but not the diagonals (inner corners kept)."""
    w, h = base.size
    b = CTM_BAND * w // 16
    clear = (0, 0, 0, 0)

    def strip(im, sides):
        px = im.load()
        for y in range(h):
            for x in range(w):
                if (("top" in sides and y < b) or ("bottom" in sides and y >= h - b)
                        or ("left" in sides and x < b) or ("right" in sides and x >= w - b)):
                    px[x, y] = clear
        return im

    src = base.load()

    def extend_frame(im, vertical):
        """carry the remaining side frame across the cleared corners so it runs on seamlessly"""
        px = im.load()
        for i in list(range(b)) + list(range(w - b, w)):  # frame columns (or rows)
            for j in list(range(b)) + list(range(h - b, h)):  # cleared rows (or columns)
                if vertical:
                    px[i, j] = src[i, h // 2]
                else:
                    px[j, i] = src[w // 2, i]
        return im

    vertical = extend_frame(strip(base.copy(), ("top", "bottom")), True)
    horizontal = extend_frame(strip(base.copy(), ("left", "right")), False)
    empty = strip(base.copy(), ("top", "bottom", "left", "right"))
    center = empty.copy()
    cp = center.load()
    for x0 in (0, w - b):
        for y0 in (0, h - b):
            for x in range(x0, x0 + b):
                for y in range(y0, y0 + b):
                    cp[x, y] = src[x, y]
    return {"empty": empty, "center": center, "vertical": vertical, "horizontal": horizontal}


def gen_connected_textures():
    """Connected glass for the two common connected-texture mods; without either mod nothing changes.
    - Athena (and CTM Reborn): "athena:loader" data inside the blockstate file, four-slice sprites.
    - CTM (Chisel team): texture .mcmeta pointing at a 2x2 sheet: empty | vertical / horizontal | center."""
    from PIL import Image
    tex = os.path.join(ASSETS, "textures", "block")
    for name, pane in CTM_BLOCKS.items():
        base = Image.open(os.path.join(tex, name + ".png")).convert("RGBA")
        v = ctm_variants(base)
        os.makedirs(os.path.join(tex, "ctm"), exist_ok=True)
        for key, im in v.items():
            im.save(os.path.join(tex, "ctm", f"{name}_{key}.png"))
        w, h = base.size
        sheet = Image.new("RGBA", (w * 2, h * 2))
        for key, (x, y) in {"empty": (0, 0), "vertical": (1, 0), "horizontal": (0, 1), "center": (1, 1)}.items():
            sheet.paste(v[key], (x * w, y * h))
        sheet.save(os.path.join(tex, "ctm", f"{name}_ctm.png"))
        write_json(os.path.join(tex, name + ".png.mcmeta"),
                   {"ctm": {"ctm_version": 1, "type": "CTM", "textures": [f"{MODID}:block/ctm/{name}_ctm"]}})

        sprites = {"particle": f"{MODID}:block/{name}"}
        sprites.update({k: f"{MODID}:block/ctm/{name}_{k}" for k in ("center", "vertical", "horizontal", "empty")})
        for block, extra in ((name, {"athena:loader": "athena:ctm", "ctm_textures": sprites}),
                             (pane, {"athena:loader": "athena:pane_ctm",
                                     "ctm_textures": dict(sprites, edge=f"{MODID}:block/{pane}",
                                                          side_edge=f"{MODID}:block/{pane}")})):
            path = os.path.join(ASSETS, "blockstates", block + ".json")
            with open(path, encoding="utf-8") as f:
                state = json.load(f)
            write_json(path, {**extra, **state})
    print(f"connected textures: {len(CTM_BLOCKS)} blocks")


# --------------------------------------------------------------------------------------------- main

def copy_static():
    static = os.path.join(ROOT, "tools", "static")
    if os.path.isdir(static):
        shutil.copytree(static, OUT, dirs_exist_ok=True)


def gen_compat_farmersdelight():
    """I3: Farmer's Delight. Tags (inert without FD) and the optional progression recipes."""
    knives = [f"{MODID}:{p}_knife" for p in ("stone", "standard", "ornate", "dragonforged")]
    # FD's cutting board takes forge:tools/knives; its knife features (straw, cake slicing) farmersdelight:tools/knives
    for path in ("forge/tags/items/tools/knives", "farmersdelight/tags/items/tools/knives"):
        write_json(os.path.join(DATA, *path.split("/")) + ".json", {"replace": False, "values": knives})
    # the same food under the shared names FD recipes ask for
    write_json(os.path.join(DATA, "forge", "tags", "items", "raw_meat.json"),
               {"replace": False, "values": [f"{MODID}:horse_raw", f"{MODID}:wolf_raw", f"{MODID}:generic_meat_uncooked"]})
    food_tags = {
        "dough": ["dough"], "dough/wheat": ["dough"],
        "berries": ["berries", "berries_juicy"], "fruits": ["berries", "berries_juicy"],
        "milk": ["jug_milk"],  # the jug comes back (craft remainder), as FD's cooking pot gives containers back
        "flour": ["flour"], "flour/wheat": ["flour"],
        "salt": ["salt"], "dusts/salt": ["salt"],
        "cheese": ["cheese_slice"],
        "bread": ["breadroll"],
    }
    for path, names in food_tags.items():
        write_json(os.path.join(DATA, "forge", "tags", "items", *path.split("/")) + ".json",
                   {"replace": False, "values": [f"{MODID}:{n}" for n in names]})
    # Optional progression (config [compat] farmersDelightProgression, off): FD's metal kit is smithed instead.
    # A loaded recipe minefantasyreforged:compat/farmersdelight/<x> replaces farmersdelight:<x> (FarmersDelightProgression).
    out = os.path.join(DATA, MODID, "recipes", "compat", "farmersdelight")
    if os.path.isdir(out):
        shutil.rmtree(out)
    conditions = [{"type": "forge:mod_loaded", "modid": "farmersdelight"}, {"type": f"{MODID}:config", "option": "fd_progression"}]
    def bar(metal):
        return {"type": "forge:partial_nbt", "item": f"{MODID}:bar", "nbt": "{mf_custom_materials:{main_material:\"%s\"}}" % metal}
    def anvil(name, pattern, key, time, research):
        write_json(os.path.join(out, name + ".json"), {
            "type": f"{MODID}:anvil", "conditions": conditions, "pattern": pattern, "key": key,
            "result": {"item": f"farmersdelight:{name}"}, "tool": "hammer", "tool_tier": -1, "anvil_tier": -1, "time": time,
            "hot_output": False, "research": research, "skill": "artisanry", "skill_xp": 1, "vanilla_xp": 0.2})
    # FD's own shapes, ingots replaced by hot bars worked on the anvil
    anvil("skillet", [" ##", " ##", "/  "], {"#": bar("iron"), "/": {"item": "minecraft:brick"}}, 40, "smelt_iron")
    anvil("stove", ["iii", "B B", "BCB"], {"i": bar("iron"), "B": {"item": "minecraft:bricks"}, "C": {"item": "minecraft:campfire"}},
          60, "smelt_iron")
    # the anvil leaves the empty bucket in the grid, like the crafting table
    anvil("cooking_pot", ["bSb", "iWi", "iii"], {"b": {"item": "minecraft:brick"}, "S": {"item": "minecraft:wooden_shovel"},
                                                "W": {"tag": "forge:buckets/water"}, "i": bar("iron")}, 60, "smelt_iron")
    anvil("iron_knife", ["m", "s"], {"m": bar("iron"), "s": {"item": "minecraft:stick"}}, 20, "smelt_iron")
    anvil("golden_knife", ["m", "s"], {"m": bar("gold"), "s": {"item": "minecraft:stick"}}, 20, "")


def gen_compat_lso():
    """I4: Legendary Survival Overhaul data, in LSO's own formats (checked against LSO 2.4.7). Inert without LSO."""
    base = os.path.join(DATA, MODID, "legendarysurvivaloverhaul")
    if os.path.isdir(base):
        shutil.rmtree(base)
    def put(kind, name, data):
        write_json(os.path.join(base, *kind.split("/"), name + ".json"), data)
    # Heat sources, by their real activity. LSO's own scale: furnace lit 6, campfire 10, lava 12.5.
    for forge in ("forge_stone", "forge_metal"):
        # heat blockstate: 0 out, 1 lit < 500, 2 < 1500, 3 hotter (ForgeBlock.HEAT)
        put("temperature/blocks", forge, [{"properties": {"heat": str(h)}, "temperature": t}
                                          for h, t in ((0, 0.0), (1, 3.0), (2, 6.0), (3, 9.0))])
    for name, hot in (("furnace_heater", 6.0), ("furnace_stone", 4.0), ("blast_heater", 8.0), ("blast_chamber", 4.0),
                      ("firepit", 7.5)):
        put("temperature/blocks", name, [{"properties": {"burning": "true"}, "temperature": hot},
                                         {"properties": {"burning": "false"}, "temperature": 0.0}])
    for name in ("crucible_stone", "crucible_fireclay", "crucible_auto", "crucible_mythic", "crucible_master"):
        put("temperature/blocks", name, [{"properties": {"active": "true"}, "temperature": 3.0},
                                         {"properties": {"active": "false"}, "temperature": 0.0}])
    # Armour by construction, not by metal (a stronger metal doesn't insulate better). Chestplate values, LSO's
    # scale (vanilla leather chest: cold 1.5; iron chest: heat 1.0); other slots take LSO's proportions.
    slot_scale = {"helmet": 2 / 3, "chestplate": 1.0, "leggings": 2 / 3, "boots": 1 / 3}
    designs = {  # item prefix: (cold, heat)
        "hide": (2.0, 0.0),            # untanned hide with the fur on
        "rough_leather": (1.5, 0.0), "strong_leather": (1.5, 0.0), "stud_leather": (1.5, 0.0),
        "scale_leather": (1.5, 0.25),  # leather backed with small scales (added in the I8 audit)
        "padded": (2.0, 0.0),          # quilted gambeson, the warmest
        "standard_chain": (0.5, 0.25), "standard_scale": (0.5, 0.5), "standard_splint": (0.5, 0.75),
        "standard_plate": (0.5, 1.0),  # metal shells worn over padding: a little warmth, a shield against radiant heat
    }
    for prefix, (cold, heat) in list(designs.items()):
        if prefix.startswith("standard_"):
            for design in ("ornate_", "dragonforged_"):
                designs[design + prefix[len("standard_"):]] = (cold, heat)
    for prefix, (cold, heat) in designs.items():
        for slot, scale in slot_scale.items():
            put("temperature/items", f"{prefix}_{slot}", {"cold_resistance": round(cold * scale, 2),
                                                           "heat_resistance": round(heat * scale, 2),
                                                           "temperature": 0.0, "thermal_resistance": 0.0})
    # the smith's apron: MineFantasy already lets it stop forge burns
    put("temperature/items", "leather_apron", {"cold_resistance": 0.0, "heat_resistance": 1.0, "temperature": 0.0,
                                               "thermal_resistance": 0.0})
    # Hot food and drinks, matched to LSO's vanilla and Farmer's Delight entries
    put("temperature/consumables", "stew", [{"duration": 2400, "group": "FOOD", "temperature_level": 2}])
    put("temperature/consumables", "oats", [{"duration": 1200, "group": "FOOD", "temperature_level": 1}])
    put("thirst/consumables", "stew", [{"effects": [], "hydration": 4, "properties": {}, "saturation": 2.0}])
    put("thirst/consumables", "jug_water", [{"effects": [{"amplifier": 0, "chance": 0.75, "duration": 300,
                                                         "effect": "legendarysurvivaloverhaul:thirst"}],
                                            "hydration": 3, "properties": {}, "saturation": 0.0}])  # unboiled, like a water bottle
    put("thirst/consumables", "jug_milk", [{"effects": [], "hydration": 5, "properties": {}, "saturation": 1.0}])
    put("thirst/consumables", "berries", [{"effects": [], "hydration": 2, "properties": {}, "saturation": 0.5}])
    put("thirst/consumables", "berries_juicy", [{"effects": [], "hydration": 3, "properties": {}, "saturation": 0.5}])
    # Body parts for MineFantasy's own damage types (LSO keys them by message id); melee ones use LSO's hit location
    everywhere = ["HEAD", "RIGHT_ARM", "LEFT_ARM", "CHEST", "RIGHT_LEG", "RIGHT_FOOT", "LEFT_LEG", "LEFT_FOOT"]
    for msg in ("bomb", "acidblast", "ashblast", "fireblast", "frostblast"):
        put("body_damage/damage_sources", msg, {"body_parts": everywhere, "damage_distribution": "ALL"})
    put("body_damage/damage_sources", "dragonstomp", {"body_parts": ["RIGHT_LEG", "RIGHT_FOOT", "LEFT_LEG", "LEFT_FOOT"],
                                                      "damage_distribution": "ALL"})


# Better Combat presets per MineFantasy weapon type (I5; presets checked against Better Combat 1.9.0)
BETTER_COMBAT_PRESET = {
    "SWORD": "sword", "WARAXE": "axe", "MACE": "mace", "DAGGER": "dagger", "SPEAR": "spear", "GREATSWORD": "claymore",
    "BATTLEAXE": "heavy_axe", "WARHAMMER": "hammer", "KATANA": "katana", "HALBEARD": "halberd", "LANCE": "lance",
}


def weapon_type_stats():
    """Reach and two-handedness per WeaponType, read from the Java enum (the one source of truth)"""
    java = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "java", "minefantasy", "mfr",
                             "weapon", "WeaponType.java"), encoding="utf-8").read()
    stats = {}
    for name, body in re.findall(r"^\t([A-Z]+)\(new Stats\(\)(.*?)\)[,;]?\s*$(?=\s*(?:\t[A-Z]+\(new Stats|;|/\*\*))",
                                 java, re.M | re.S):
        reach = re.search(r"\.reach\(([\d.]+)F\)", body)
        stats[name] = {"reach": float(reach.group(1)) if reach else 0.0, "two_handed": ".twoHanded()" in body,
                       "shield_offhand": ".shieldOffhand()" in body}
    return stats


def mfr_weapons():
    java = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "java", "minefantasy", "mfr",
                             "init", "MFRItems.java"), encoding="utf-8").read()
    return re.findall(r'weapon\("([a-z_]+)", WeaponType\.([A-Z]+)', java)


def gen_compat_bettercombat():
    """I5: Better Combat weapon attributes. Better Combat's fallback can't see MineFantasy weapons (their damage is
    per stack), so without these files they swing like vanilla. Range: Better Combat ignores entity reach, so the
    weapon's MineFantasy reach goes into attack_range instead (no stacking): 2.5 + half of MineFantasy's reach bonus
    (which is reach + 1 blocks, see WeaponItem), daggers keep Better Combat's 2.0."""
    out = os.path.join(DATA, MODID, "weapon_attributes")
    if os.path.isdir(out):
        shutil.rmtree(out)
    stats = weapon_type_stats()
    missing = {t for _, t in mfr_weapons()} - set(stats)
    if missing:
        raise SystemExit(f"WeaponType stats not found for {missing}")
    for name, wtype in mfr_weapons():
        st = stats[wtype]
        bonus = st["reach"] + 1 if st["reach"] > 0 else 0
        attack_range = 2.0 if wtype == "DAGGER" else 2.5 + bonus / 2
        write_json(os.path.join(out, name + ".json"), {
            "parent": f"bettercombat:{BETTER_COMBAT_PRESET[wtype]}",
            "attributes": {"attack_range": attack_range, "two_handed": st["two_handed"]}})


# --------------------------------------------------------------------------------------------- advancements (M9b)

def gen_advancements(registry):
    """A MineFantasy advancement tab following the progression. New in the port (1.12.2 had none). Research-based
    ones use minefantasyreforged:research (fired when research is finished, and for everything already known at
    login), skills use minefantasyreforged:skill_level."""
    out = os.path.join(DATA, MODID, "advancements")
    if os.path.isdir(out):
        shutil.rmtree(out)
    lang = EXTRA_LANG["en_us"]
    dragonforged = sorted(rl(n) for _, n in registry.items if n.startswith("dragonforged_"))
    kits = [rl(f"repair_kit_{k}") for k in ("basic", "advanced", "ornate")]

    def has(*items):
        return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": list(items)}]}}

    def research(name):
        return {"trigger": f"{MODID}:research", "conditions": {"research": name}}

    def kill(entity):
        return {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": [{"condition": "minecraft:entity_properties",
                "entity": "this", "predicate": {"type": rl(entity)}}]}}

    # name, parent, icon, frame, title, description, criteria {key: criterion}, all (True: every criterion; False: any)
    tree = [
        ("root", None, "sharp_rock", "task", "MineFantasy", "Sharpen a rock, or open the research book: the long road to the forge starts here",
         {"rock": has(rl("sharp_rock")), "book": has(rl("research_book")), "dryrocks": has(rl("dryrocks"))}, False),
        ("carpenter", "root", "carpenter_bench", "task", "Woodworker", "Get a carpenter bench", {"c": has(rl("carpenter_bench"))}, True),
        ("research_bench", "carpenter", "research_bench", "task", "Scholar", "Get a research bench", {"c": has(rl("research_bench"))}, True),
        ("first_research", "research_bench", "research_book", "task", "Eureka!", "Finish your first research",
         {"c": {"trigger": f"{MODID}:research"}}, True),
        ("kitchen", "carpenter", "kitchen_bench_granite", "task", "Kitchen Help", "Get a kitchen bench",
         {"c": has(rl("kitchen_bench_granite"), rl("kitchen_bench_diorite"), rl("kitchen_bench_andesite"))}, True),
        ("baker", "kitchen", "cake_bf", "goal", "Master Baker", "Learn to bake a black forest cake", {"c": research("black_forest_cake")}, True),
        ("mason", "carpenter", "reinforced_stone_bricks", "task", "Mason", "Learn to decorate stone", {"c": research("decorated_stone")}, True),
        ("forge", "root", "forge_stone", "task", "Into the Fire", "Get a forge", {"c": has(rl("forge_stone"))}, True),
        ("anvil", "forge", "anvil_stone", "task", "Hammer and Anvil", "Get a stone anvil", {"c": has(rl("anvil_stone"))}, True),
        ("bronze", "anvil", "anvil_bronze", "task", "Bronze Age", "Learn to make bronze", {"c": research("smelt_bronze")}, True),
        ("iron", "bronze", "anvil_iron", "task", "Iron Age", "Learn to smelt iron", {"c": research("smelt_iron")}, True),
        ("repair", "iron", "repair_kit_basic", "task", "Good as New", "Get a repair kit", {"c": has(*kits)}, True),
        ("heavy_armour", "iron", "standard_plate_chestplate", "task", "Full Plate", "Learn to make heavy armour",
         {"c": research("craft_armour_heavy")}, True),
        ("blackpowder", "iron", "blackpowder", "task", "Black Powder", "Learn to make blackpowder", {"c": research("blackpowder")}, True),
        ("bomb", "blackpowder", "bomb_custom", "task", "Demolition", "Make a bomb", {"c": has(rl("bomb_custom"))}, True),
        ("crossbow", "blackpowder", "crossbow_custom", "task", "Bolt Action", "Make a crossbow", {"c": has(rl("crossbow_custom"))}, True),
        ("cogwork", "blackpowder", "cogwork_armour", "challenge", "Steam Knight", "Learn to build cogwork armour",
         {"c": research("cogwork_armour")}, True),
        ("steel", "iron", "anvil_steel", "task", "Age of Steel", "Learn to make steel", {"c": research("smelt_steel")}, True),
        ("ornate", "steel", "ornate_sword", "task", "Fine Work", "Learn ornate smithing", {"c": research("craft_ornate")}, True),
        ("black_steel", "steel", "anvil_black_steel", "task", "Black as Night", "Learn to make black steel",
         {"c": research("smelt_black_steel")}, True),
        ("red_blue", "black_steel", "anvil_red_steel", "goal", "Red and Blue", "Learn to make both red and blue steel",
         {"red": research("smelt_red_steel"), "blue": research("smelt_blue_steel")}, True),
        ("dragonforged", "black_steel", "dragonforged_sword", "challenge", "Dragonforged", "Hold a dragonforged item",
         {"c": has(*dragonforged)}, True),
        ("mythic", "red_blue", "mithril_ingot", "goal", "Mythic Metals", "Learn to make mithril or adamantium",
         {"mithril": research("smelt_mithril"), "adamantium": research("smelt_adamantium")}, False),
        ("master", "mythic", "ignotumite_ingot", "challenge", "Beyond Legend", "Learn to make ignotumite, mithium or ender metal",
         {"ignotumite": research("smelt_ignotumite"), "mithium": research("smelt_mithium"), "ender": research("smelt_ender")}, False),
        ("minotaur", "root", "minotaur_spawn_egg", "goal", "Labyrinth Cleared", "Kill a minotaur", {"c": kill("minotaur")}, True),
        ("dragon", "minotaur", "dragon_heart", "challenge", "Dragonslayer", "Kill a dragon", {"c": kill("dragon")}, True),
        ("journeyman", "root", "skillbook_artisanry", "task", "Journeyman", "Reach level 25 in a skill",
         {"c": {"trigger": f"{MODID}:skill_level", "conditions": {"level": 25}}}, True),
        ("grandmaster", "journeyman", "skillbook_artisanry_max", "challenge", "Grandmaster", "Reach level 100 in a skill",
         {"c": {"trigger": f"{MODID}:skill_level", "conditions": {"level": 100}}}, True),
    ]
    for name, parent, icon, frame, title, desc, criteria, every in tree:
        icon_id = rl(icon)
        if not registry.has(icon_id):
            raise SystemExit(f"advancement {name}: unknown icon {icon_id}")
        key = f"advancements.{MODID}.{name}"
        lang[key + ".title"] = title
        lang[key + ".description"] = desc
        display = {"icon": {"item": icon_id}, "title": {"translate": key + ".title"},
                   "description": {"translate": key + ".description"}, "frame": frame,
                   "show_toast": True, "announce_to_chat": True, "hidden": False}
        if parent is None:
            display["background"] = f"{MODID}:textures/block/reinforced_stone_bricks_base.png"
            display["announce_to_chat"] = False
        adv = {"display": display, "criteria": criteria,
               "requirements": [[k] for k in criteria] if every else [list(criteria)]}
        if parent:
            adv["parent"] = f"{MODID}:{parent}"
        write_json(os.path.join(out, name + ".json"), adv)
    print(f"advancements: {len(tree)}")


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    src = os.path.join(sys.argv[1], "src", "main", "resources", "assets", MODID)
    if not os.path.isdir(src):
        raise SystemExit(f"not a MineFantasyReforged checkout: {sys.argv[1]}")
    registry = Registry()
    for d in ("blockstates", "models", "lang", "materials", "knowledge"):
        p = os.path.join(ASSETS, d)
        if os.path.isdir(p):
            shutil.rmtree(p)
    for d in ("loot_tables",):
        p = os.path.join(DATA, MODID, d)
        if os.path.isdir(p):
            shutil.rmtree(p)
    copy_textures(src)
    rename_raw_ore_textures()
    gen_advancements(registry)  # before convert_lang: it adds lang entries
    convert_lang(src, registry)
    convert_materials(src)
    gen_blocks(src, registry)
    gen_connected_textures()
    gen_item_models(src, registry)
    gen_loot(registry)
    convert_loot_sacks(src, registry)
    convert_structure_loot(src, registry)
    gen_tags(registry)
    convert_recipes(src, registry)
    convert_bench_recipes(src, registry)
    convert_roast_recipes(src, registry)
    gen_atlases()
    convert_smelting_recipes(src, registry)
    convert_workstation_recipes(src, registry)
    gen_random_drops(registry)
    gen_armour_weights()
    gen_smithing_data(registry)
    gen_worldgen()
    gen_compat_farmersdelight()
    gen_compat_lso()
    gen_compat_bettercombat()
    java_root = os.path.join(sys.argv[1], "src", "main", "java", "minefantasy", "mfr")
    convert_knowledge(java_root)
    convert_sounds(src)
    copy_static()


if __name__ == "__main__":
    main()
