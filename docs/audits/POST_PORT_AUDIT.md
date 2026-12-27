# MineFantasy Reforged 1.20.1: Post-Port Audit

> Historical record (M8b snapshot). Most findings were fixed in M8c–M8e. The items still open were revalidated in R1
> and moved to [`../ISSUE_REGISTER.md`](../ISSUE_REGISTER.md) (MFR-024…028).

**Audit date:** 2026-12-01
**Audited build:** snapshot `MFR-1.20.1-M8b`, identical to the development source tree and to `build/libs/minefantasyreforged-1.20.1-1.0.0-alpha.1.jar`. All 321 classes, assets and data match.
**Reference:** TeamMFR/MineFantasyReforged, branch `1.12.2`, commit `5768781` (v0.3.9)
**Mode:** Review only. No production code was changed.

---

## 1. Executive summary

The port is in good shape structurally. The code is consistent and well documented. It has no TODOs, stubs, Mixins or reflection, and no client classes leak into common code. Recipe network serialization matches in both directions, and NBT save and load keys match in every entity and block entity. The latest build compiles, loads, creates a world and generates structures.

The audit still found **3 critical defects**: two item-duplication bugs (one of which also deletes items) and a salvage bug that produces broken, material-less items. It also found **4 high-severity issues**: a third duplication bug, two recipe-data defects and the missing ornate/dragonforged crafting. Most of the data problems have one root cause. `tools/convert_assets.py` silently drops 1.12.2 metadata and NBT in some code paths, and `tools/check_assets.py` cannot detect it.

| Severity | Count | IDs |
|---|---|---|
| Critical | 3 | 001, 002, 003 |
| High | 4 | 004, 005, 007, 012 |
| Medium | 7 | 006, 008, 009, 010, 011, 013, 021 |
| Low | 10 | 014, 015, 016, 017, 018, 019, 020, 022, 023, 024 |
| Informational | 4 | 025, 026, 027, 028 |

**Fix first:** MFR-001 (hot items in the off hand), MFR-002 (taking from piles), MFR-003 and MFR-004 (salvage NBT), MFR-012 (tanning rack). Then fix the converter (MFR-005, MFR-016) and regenerate the data.

---

## 2. Scope

**Covered**
- All 321 Java classes. Areas most likely to hide defects were read line by line: networking, persistence, menus and inventories, item movement, heat, salvage, the anvil, structures, recipe serializers and the material ingredient. Other areas were sampled and checked against the 1.12.2 code: combat formulas, stamina, dragons, minotaurs and cogwork.
- All JSON resources under `src/main/resources`: 456 salvage recipes, 126 anvil, 141 carpenter and 47 transformation recipes, the loot tables, tags, models and the knowledge tree.
- The converter and checker scripts in `tools/`.
- Build configuration (`build.gradle`, `gradle.properties`, `mods.toml`).
- Runtime evidence: the dev-client log from 2026-12-01 11:17 (`run/logs/latest.log`) and the crash report from 2026-11-30.
- Parity: 1.12.2 registry names, recipe registries, mechanics classes, entities, keybindings and stored player variables.

**Not covered or not possible.** See §11 for details.
- A clean rebuild and a lint pass: the Forge maven was blocked from the audit environment, and access to the Gradle cache was declined.
- Running the game: there is no Minecraft runtime in the audit environment.
- Dedicated-server and multiplayer behaviour, which was assessed only statically.

---

## 3. Overall assessment

| Area | Assessment |
|---|---|
| Code quality | High. Consistent style, every deviation from 1.12.2 is documented, the code follows idiomatic 1.20.1 Forge patterns (deferred registers, datapack recipes, capabilities, `ContainerData`), and there is no dead code or leftover scaffolding. |
| API usage | Good. No deprecated substitutions that change behaviour were found. `@SuppressWarnings("deprecation")` appears only on the usual Block overrides. |
| Data conversion | **Weak point.** Metadata and NBT are lost silently in several converter branches, and the checker accepts any `minecraft:` id. |
| Item-safety invariants | **Weak point.** Two places mishandle partial inventory inserts, and one uses a slot index from the wrong inventory section. |
| Parity | About 85% of player-facing features are present. Gaps: ornate/dragonforged crafting, the mob upgrader, JEI, the paint brush, repair kits and dry rocks. |
| Tests | None. `src/test` is empty. |

The port is **not yet functionally complete**: milestone M9 is open and the gaps in §9 remain. It is **not yet safe for a public alpha** until the critical item-duplication bugs are fixed.

---

## 4. Functional parity assessment

| Subsystem (1.12.2) | Port status | Notes |
|---|---|---|
| Materials (metal/wood/leather, NBT) | ✅ Ported | Same NBT keys, data-driven. Materials are not synced server→client (MFR-025). |
| Knowledge/research, skills | ✅ Ported | 153 entries. Unknown research counts as unlocked (MFR-015). |
| Heat, forge, anvil, carpenter, tongs | ✅ Ported | MFR-001 and MFR-017. |
| Bloomery, crucibles, big/blast furnace | ✅ Ported | Hardcore-ingots bypass (MFR-010). |
| Quern, tanner, salvage, transformations | ⚠️ Ported, data defects | MFR-003, -004, -005, -006, -012, -023. |
| Weapons, tools, combat, parry | ✅ Ported | Damage formula matches 1.12.2 (`base + sharpness`, ×type multiplier). |
| **Ornate / dragonforged crafting** | ❌ **Missing** | 94 `special_recipes` not converted. Creative only (MFR-007). |
| Stamina, balance, weight | ⚠️ Ported | Persistence regression (MFR-009). |
| Armour (MFR + vanilla weights) | ✅ Ported | |
| Food, cooking, kitchen bench | ⚠️ Ported | 2 of 3 kitchen benches can't be crafted (MFR-005). |
| Storage (racks, boxes, piles) | ⚠️ Ported | Pile duplication (MFR-002). Box contents lost in explosions (MFR-018). |
| Archery, crossbows | ✅ Ported | Bayonet research key typo (MFR-015). |
| Bombs, mines | ✅ Ported | |
| Gadgets (tinderbox, spyglass, climbing pick, parachute, syringe) | ✅ Ported | **Paint brush and dry rocks missing** (MFR-008). |
| Cogwork armour | ✅ Ported | |
| Dragons, minotaurs, hounds | ✅ Ported | |
| **Mob upgrader** (zombie knights/brutes, skeletons with MFR weapons) | ❌ **Missing** | MFR-011. |
| Structures (ancient forge/altar, dwarven stronghold) | ⚠️ Ported | Runs and places. Chunk-loading cost (MFR-013). |
| Repair kits, persistent component marker | ❌ Missing | Documented in PORTING.md. |
| JEI | ❌ Missing | Planned for M9 (MFR-021). |
| Keybind "remove off hand" (G) | ❌ Missing | MFR-022. Removing the "reload menu" key was intentional. |
| Public `api` package (addon API) | ❌ Not ported | Informational. No 1.20.1 addons exist yet. |
| Thaumcraft/Astral/Atum integrations, CodeChickenLib | Intentionally dropped | Documented. |

---

## 5. Confirmed defects

### MFR-001: A cooling hot item in the off hand overwrites hotbar slot 1 and duplicates itself every 4 seconds
| Field | Detail |
|---|---|
| Severity | **Critical** |
| Confidence | High (static analysis; the root cause is in vanilla's `Inventory.tick` contract) |
| Location | `heating/HotItem.java`, class `HotItem`, method `inventoryTick`, lines 76–83 (write at line 82) |
| Description | When a hot item reaches 0 °C it replaces itself with `player.getInventory().setItem(slot, Heatable.cool(stack))`. |
| Root cause | `Inventory.tick()` passes the index **within each section** (main 0–35, armour 0–3, off hand 0). For the off hand, `slot` is 0, so `setItem(0, …)` writes hotbar slot 1. The off-hand stack is never replaced, so it stays a hot item at a temperature ≤ 0 and triggers again every 80 ticks. The 1.12.2 code had the same bug (`ItemHeated.onUpdate` → `replaceItemInInventory(itemSlot, …)`, lines 303–316). |
| Expected | The item in the off hand cools into the cold item in place. |
| Actual | Whatever is in hotbar slot 1 is deleted and replaced by the cooled item, e.g. a steel bar stack. This repeats every 4 s for as long as the hot item stays in the off hand: unlimited duplication. With an apron (or `hotBurn` off) the player takes no damage. |
| Evidence | Code path above. Vanilla `Inventory.tick` iterates `compartments` with a per-section index `i`. |
| Recommended fix | Find the stack by identity, not by index. For example: check `player.getInventory().items.get(slot) == stack`, then `offhand.get(0) == stack`, and replace in that list. Or keep `HotItem` immutable and do the cooling in `HeatingEvents.onPlayerTick`, which already loops over the inventory. |
| Implementation risk | Low. Keep the 80-tick cadence. |
| Validation | Put a hot bar in the off hand and a sword in hotbar slot 1, then wait for it to cool. The sword must stay, and exactly one cold bar must appear in the off hand. |

### MFR-002: Sneak-taking a pile into a nearly full inventory duplicates items
| Field | Detail |
|---|---|
| Severity | **Critical** |
| Confidence | High (static; based on 1.20.1 `Inventory.add` semantics) |
| Location | `storage/ComponentBlockEntity.java`, method `take`, lines 91–107 (line 100) |
| Description | `else if (!player.getInventory().add(taken)) return;` then `stack.shrink(amount)`. |
| Root cause | In 1.20.1, `Inventory.add(ItemStack)` returns **false after a partial insert**: the last loop pass made no progress, so `stack.getCount() == i`. The inserted part is already in the inventory, but the pile is not reduced. |
| Expected | The pile shrinks by exactly what was given. Any remainder stays in the pile or is dropped. |
| Actual | Hold any item, keep space for N items, and sneak-left-click a 64-bar pile. You get N bars and the pile still holds 64. Repeat for unlimited duplication. |
| Evidence | Code above. `ComponentBlock.attack` (line 119) calls it on the server. |
| Recommended fix | `int before = taken.getCount(); player.getInventory().add(taken); int moved = before - taken.getCount(); if (moved == 0) return; stack.shrink(moved);` |
| Implementation risk | Low. |
| Validation | Fill the inventory except 10 spaces, hold a tool, sneak-left-click a full bar pile. You must receive 10 and the pile must show 54. |

### MFR-003: Salvage gives material-less bars, hunks, timber and meshes from 61 recipes
| Field | Detail |
|---|---|
| Severity | **Critical** (data corruption: produces invalid items) |
| Confidence | High (verified against the data files) |
| Location | `tools/convert_assets.py` lines 1820–1838 (salvage outputs). Output: 61 files in `data/minefantasyreforged/recipes/salvage/`, e.g. `anvil_iron.json`, `bucket.json`, `iron_bars_mfr.json`, `bellows.json`, `bar_steel.json` |
| Description | 1.12.2 salvage outputs written as `{"type": "minefantasyreforged:item_count", "item": "...:bar", "nbt": "{...iron...}"}` lose their `nbt`. The converter only keeps NBT when the type is the internal alias `"nbt"`. |
| Root cause | A converter branch keeps NBT only for `#constant` outputs of type `item_nbt`. |
| Expected | Salvaging an iron anvil gives 6 **iron** bars. A bellows gives refined-wood timber. |
| Actual | 6 `minefantasyreforged:bar` with no material. They render untinted, have no stats and can't be worked or used in material recipes. |
| Evidence | `salvage/anvil_iron.json` → `{"item":"minefantasyreforged:bar","count":6}`. Original: `..."nbt": "{mf_custom_materials:{main_material:\"iron\"}}"`. Script count: 61 of 61 NBT outputs affected. |
| Recommended fix | Keep `out["nbt"]` whenever it is present, whatever the type. Regenerate the salvage recipes. |
| Implementation risk | Low. It only touches generated data. Material-less bars already in worlds stay invalid; consider a `/mfr` fix-up command or simply note it in the changelog. |
| Validation | Grep: no salvage output for a material item without `nbt` or `material_type`. In game: salvage an iron anvil and check for iron bars. |

### MFR-004: Salvage recipes that should apply to steel, encrusted and composite bars match every bar
| Field | Detail |
|---|---|
| Severity | High |
| Confidence | High |
| Location | `tools/convert_assets.py` lines 1812–1814 and 395–401 (`convert_ingredient`). Data: `salvage/bar_steel.json`, `bar_encrusted.json`, `bar_composite_alloy.json`, `trough_wood_scrap_wood.json`. Lookup: `block/SalvageBlock.java` `findRecipe`, lines 108–115 |
| Description | 1.12.2 inputs `{"item": "...:bar", "nbt": "..."}` have no `type`, so `convert_ingredient` treats them as plain items and drops the NBT. |
| Root cause | `convert_ingredient` keeps NBT only for `item_nbt` types. `SalvageBlock` takes the first matching recipe, and the order is undefined. |
| Expected | Only steel bars salvage into coal dust plus pig iron, and only encrusted bars into diamond shards. |
| Actual | Any bar, e.g. copper, matches all three recipes. Depending on load order it can turn into **diamond shards** plus a material-less bar, or rivets plus a hunk. This is both a resource exploit and item loss. Any trough also matches the scrap-wood trough recipe. |
| Evidence | Ingredient collision scan: four inputs share `{"item": "minefantasyreforged:bar"}`. |
| Recommended fix | Convert untyped `item` + `nbt` inputs to `forge:partial_nbt`, as other recipe types already do. |
| Implementation risk | Low. |
| Validation | Salvage a copper bar. It must match no recipe, or a copper-specific one. |

### MFR-005: The converter collapses 1.12.2 metadata variants silently; two kitchen benches can't be crafted
| Field | Detail |
|---|---|
| Severity | High |
| Confidence | High |
| Location | `tools/convert_assets.py` `VANILLA` table lines 45–71 and `convert_ingredient` lines 395–401. Data: `carpenter/kitchen_bench_{granite,diorite,andesite}.json`, plus 15 salvage files |
| Description | For `(item, data)` pairs missing from `VANILLA`, the item id is kept and `data` is dropped. When that id still exists in 1.20.1, the result is a **valid but wrong** item. |
| Root cause | No fallback or error for unmapped metadata. |
| Expected | Kitchen benches need polished granite, diorite and andesite (`minecraft:stone` data 2/4/6). |
| Actual | All three need plain `minecraft:stone` with identical patterns, so only one bench is ever craftable. The others are unreachable. The salvage recipes for polished stones, sandstone variants, red sandstone variants, red sand, prismarine bricks and dark prismarine, and chiseled quartz and quartz pillar all match the plain block instead, overlapping one another. |
| Evidence | Script `scripts_meta.py` lists 16 silently wrong pairs. The duplicate-pattern scan found the three kitchen-bench recipes identical. |
| Recommended fix | Add the missing pairs (stone 1–6, sandstone 1–2, red_sandstone 1–2, sand 1, prismarine 1–2, quartz_block 1–2, stonebrick 3 → chiseled) and make the converter **fail** on any unmapped `data ≠ 0`. |
| Implementation risk | Low. |
| Validation | Re-run the converter and the duplicate-pattern scan. In game: craft all three kitchen benches. |

### MFR-006: Eight salvage recipes fail to load (1.12.2 item ids)
| Field | Detail |
|---|---|
| Severity | Medium |
| Confidence | High (verified at runtime) |
| Location | `salvage/red_sandstone_stairs.json`, `red_sandstone_chiseled.json` (`stone_slab2`), `purpur_block.json`, `end_rod.json` (`chorus_fruit_popped`), `end_bricks.json`, `magma.json`, `deadbush.json`, `red_nether_brick.json` |
| Root cause | Ids renamed after 1.12.2 are missing from `VANILLA`, and the checker accepts any `minecraft:` id (MFR-016). |
| Expected / Actual | Recipes load / `RecipeManager` parsing error ×8 on every `/reload` and world load. |
| Evidence | `latest.log` lines 69–473. A scan against the 1.20.1 item registry (`minecraft-data` 3.119.0) found exactly these 8. |
| Recommended fix | Map them: `stone_slab2`→`red_sandstone_slab`, `chorus_fruit_popped`→`popped_chorus_fruit`, `end_bricks`→`end_stone_bricks`, `magma`→`magma_block`, `deadbush`→`dead_bush`, `red_nether_brick`→`red_nether_bricks`. |
| Implementation risk | None. |
| Validation | No "Parsing error" lines in the log after `/reload`. |

### MFR-007: Ornate and dragonforged equipment can't be obtained in survival
| Field | Detail |
|---|---|
| Severity | High (missing core progression) |
| Confidence | High |
| Location | 1.12.2 `registry/recipes_mfr/special_recipes` (94 recipes) has no counterpart. There is no `recipes/special/` folder and no special recipe type in `init/MFRRecipes.java`. |
| Description | The items exist (47 of each style, in creative tabs), but no recipe creates them, including the dragonforge ritual that calls a dragon. |
| Expected / Actual | Forged at the anvil with special designs / creative or `/give` only. |
| Evidence | Recipe count comparison: `special_recipes` has 94 recipes; the port has none. PORTING.md M3 lists this as "Not yet". |
| Recommended fix | Add a `minefantasyreforged:special` anvil recipe type, or a `design` field on `AnvilRecipe`, and convert the 94 recipes. Then the dragonforge ritual. |
| Implementation risk | Medium. It touches anvil matching and could shadow standard recipes, so ordering matters. |
| Validation | In survival, forge one ornate and one dragonforged item. Run a recipe-collision scan. |

### MFR-008: No paint brush, so brush recipes are unreachable; dry rocks also missing
| Field | Detail |
|---|---|
| Severity | Medium |
| Confidence | High |
| Location | `tool/Tool.java` line 18 (`BRUSH`). No item uses it; `RackBlockEntity` line 81 checks for it. Data: `carpenter/refined_timber_brush.json`, `transformation/refined_planks*.json` (4 files). `tools/skipped_recipes.txt` lists `anvil/paint_brush` and `dryrocks`. |
| Description | 1.12.2 `PAINT_BRUSH` (`ItemPaintBrush`, 256 uses) and `DRY_ROCKS` (`ItemLighter`, stone-age fire starter) aren't registered. |
| Expected | A paint brush (anvil recipe) refines timber in bulk and turns nailed planks, stairs and slabs into refined ones in the world. Dry rocks light fires in the stone age. |
| Actual | Refined timber ×4 and refining planks, stairs and slabs in the world are impossible. Refined timber ×1 by hand still works. The stone-age fire start is missing. |
| Evidence | `scripts_regdiff.py`: `paint_brush` and `dryrocks` are registered in 1.12.2 and absent from `MFRItems`. The 5 brush recipes load but can never match. |
| Recommended fix | Port `ItemPaintBrush` as a `CrafterToolItem` with `Tool.BRUSH`, and `ItemLighter`/dry rocks (reuse the tinderbox). Re-enable the skipped recipes. |
| Implementation risk | Low. |
| Validation | Craft a brush; use it on nailed planks with plant oil in the off hand. |

### MFR-009: Fat, eat delay, repeat-food count and stamina reset on death and when leaving the End
| Field | Detail |
|---|---|
| Severity | Medium |
| Confidence | High |
| Location | `stamina/Stamina.java` `data()` lines 51–61; `food/FoodData.java` `data()` lines 36–41; `knowledge/PlayerDataEvents.java` `clone` lines 37–45 |
| Root cause | These values live directly in `player.getPersistentData()`. Forge only copies the `PlayerPersisted` sub-tag to the new player entity, and `clone()` copies only `PlayerData`. |
| Expected (1.12.2) | `fatAccumulation` and `repeatedFoodCount` persist always; `eatDelay` survives respawn; stamina values survive dimension changes (`IStoredVariable` persistence flags). |
| Actual | All reset on death and on the End-exit clone. Fat gained from food disappears when you die. |
| Evidence | 1.12.2 `ItemFoodMFR` lines 45–47 and `StaminaBar` (`Persistence.ALWAYS/RESPAWN/DIMENSION_CHANGE`) versus the port's raw `getPersistentData()` keys. `DragonSpawner.data()` in the port already uses `PERSISTED_NBT_TAG` correctly. |
| Recommended fix | Put these values under `Player.PERSISTED_NBT_TAG` (as `DragonSpawner` already does), or copy them in `PlayerDataEvents.clone` according to the 1.12.2 persistence flags. |
| Implementation risk | Low. Migrate the existing `mfr_food` and stamina tags on first read. |
| Validation | Gain fat, die, respawn, and check the inventory fat readout. |

### MFR-010: `hardcoreIngots` can be bypassed by smelting deepslate ores and nether gold ore
| Field | Detail |
|---|---|
| Severity | Medium |
| Confidence | Medium-High (vanilla 1.20.1 makes one recipe per ore input; I could not list the vanilla jar here) |
| Location | `data/minecraft/recipes/` overrides only `*_from_{smelting,blasting}_{iron_ore,raw_iron,gold_ore,raw_gold,copper_ore,raw_copper}` |
| Root cause | Vanilla also ships `*_from_smelting_deepslate_*_ore`, `*_from_blasting_deepslate_*_ore` and `gold_ingot_from_*_nether_gold_ore`, which aren't overridden. |
| Expected | With hardcore ingots on, no furnace route to iron, gold or copper. |
| Actual | Silk-touched deepslate ores (common below y 0) smelt straight into vanilla ingots, which then convert to bars. |
| Evidence | Directory listing of `data/minecraft/recipes` (12 overrides, no deepslate or nether gold names). |
| Recommended fix | Add the missing overrides (smelting and blasting for the three deepslate ores and nether gold ore) with the same `forge:not config hardcore_ingots` condition. Check the vanilla jar's `data/minecraft/recipes/*_ingot_from_*` list to be sure nothing else is missing. |
| Implementation risk | None. |
| Validation | With hardcore on, put deepslate iron ore in a furnace: nothing should happen. |

### MFR-011: Mob upgrader not ported
| Field | Detail |
|---|---|
| Severity | Medium (parity) |
| Confidence | High |
| Location | 1.12.2 `mechanics/MonsterUpgrader.java`, registered in `CommonProxy` line 47. The port has no equivalent. |
| Description | Zombie knights and brutes in MFR armour, zombies with iron MFR weapons, skeletons with bronze swords, wither skeletons with encrusted weapons, zombie pigmen with obsidian weapons (config `ConfigMobs.upgradeZombieWep` etc.). PORTING.md M5c says "zombies wearing MFR armour come with M8", but M8a/M8b don't include them. |
| Root cause | Not ported. No milestone owns it. |
| Expected / Actual | Overworld mobs sometimes carry MFR weapons and armour / they never do. |
| Evidence | Grep: no `MonsterUpgrader` equivalent, no mob-equipment code apart from the minotaur ranks. |
| Recommended fix | Port it as a `MobSpawnEvent.FinalizeSpawn` handler with matching config options. |
| Implementation risk | Low; it needs the material-construction helpers that already exist. |
| Validation | Spawn many zombies on Hard and confirm some carry MFR gear. |

### MFR-012: Taking a finished stack from a tanning rack into a nearly full inventory duplicates items
| Field | Detail |
|---|---|
| Severity | High |
| Confidence | High |
| Location | `blockentity/TanningRackBlockEntity.java` lines 197–198 |
| Root cause | Same as MFR-002: `add(hung.copy())` can insert part of the stack and return false, then `drop(hung.copy())` drops the **whole** stack. Results can be up to 5 items (tanner recipes give 3–5). |
| Expected / Actual | You get the result once, split between inventory and ground / the part that fit is duplicated on the ground. |
| Evidence | Code (`finish` line 211 sets counts > 1; take at lines 197–198). |
| Recommended fix | `ItemStack give = hung.copy(); player.getInventory().add(give); if (!give.isEmpty()) player.drop(give, false);` |
| Implementation risk | None. |
| Validation | Leave 2 spaces, collect 4 leather strips: you must get 2 in the inventory and 2 dropped. |

### MFR-013: Structure markers load and generate chunks synchronously on the server thread
| Field | Detail |
|---|---|
| Severity | Medium (performance and stability) |
| Confidence | Medium (static; the log shows structures placing, but no profiler data) |
| Location | `world/structure/WorldGenMarkerBlockEntity.java` `tick` lines 52–58; `StructureModule.placeBlock*` lines 115–123 and `mapStructure` lines 324–335 |
| Description | Each marker builds its piece with `Level.setBlock` in the running world and places further markers one tick later. Pieces that reach into unloaded chunks force `ServerLevel.getChunkAt` to load or **generate** those chunks on the main thread. A stronghold (length 8, branching) can chain across many chunks. |
| Root cause | 1.12.2's build-in-world design was carried over unchanged ("inherited assumption"). |
| Expected | Structure generation shouldn't cause tick spikes. |
| Actual | Likely lag spikes when strongholds first build near players, worse on servers with several players exploring. |
| Recommended fix | Short term: before building a piece, skip or postpone it (re-arm the marker) unless all chunks in its bounds are loaded (`level.hasChunksAt(min, max)`). Long term: port the pieces to `Structure`/`StructurePiece` jigsaw-free templates so the game generates them during chunk generation. |
| Implementation risk | Short term low. Long term high (rewrite). |
| Validation | `/forge tps` or Spark while flying toward new terrain with stronghold chance set to 1.0. |

### MFR-014: "DUMMY block entity" warnings at every structure start
| Field | Detail |
|---|---|
| Severity | Low |
| Confidence | High (seen in the runtime log) |
| Location | `world/structure/StructureStart.java` `mark`, lines 150–157 |
| Root cause | During worldgen, `setBlock` stores a pending `DUMMY` block-entity tag. `getBlockEntity` then creates the real marker, but the pending tag stays. After the marker builds, the block is replaced. When the chunk later resolves the pending tag, it finds a non-entity block and warns. |
| Evidence | `latest.log`: "Tried to load a DUMMY block entity @ 192,92,194 … found cobble_brick" right after "Placed Dwarven Stronghold at 192,92,194" (same for the Ancient Forge at −159,94,224). |
| Expected / Actual | No warnings / two WARN lines per structure start. |
| Recommended fix | Write the marker's data as pending block-entity NBT (`ChunkAccess#setBlockEntityNbt` with the real id and fields) instead of creating the block entity through `getBlockEntity`. Or fix together with MFR-013 by generating pieces during worldgen. |
| Implementation risk | Low; the marker must still tick after the chunk is promoted. |
| Validation | Generate new terrain with stronghold chance 1.0: no "DUMMY block entity" lines in the log. |

### MFR-015: The crossbow bayonet recipe asks for research `cross_bayonet`, which doesn't exist, so it's always unlocked
| Field | Detail |
|---|---|
| Severity | Low |
| Confidence | High |
| Location | `data/.../recipes/anvil/crossbow_bayonet.json`; `knowledge/ResearchLogic.java` `hasUnlocked(Player, String)` lines 47–52 |
| Root cause | A typo inherited from 1.12.2 (the entry is `crossbow_bayonet`). The port treats unknown research names as unlocked, by design. |
| Expected / Actual | Bayonet needs the "crossbow_bayonet" research / anyone can forge it. |
| Evidence | Script: no knowledge entry named `cross_bayonet`. 1.12.2 `MineFantasyKnowledgeList` line 419 defines `crossbow_bayonet`. |
| Recommended fix | Rename it to `crossbow_bayonet`. Optionally log a one-time warning for unknown research names when recipes load. |
| Implementation risk | None. |
| Validation | Without the research, the bayonet must not progress on the anvil. |

### MFR-016: `check_assets.py` reports "all references resolve" while 8 recipes fail and 16 are wrong
| Field | Detail |
|---|---|
| Severity | Low (tooling, but it hid MFR-005 and MFR-006) |
| Confidence | High |
| Location | `tools/convert_assets.py` `Registry.has`, lines 186–189 (used by the checker) |
| Root cause | Any id starting with `minecraft:` is accepted unless it is in a small `OLD_VANILLA_IDS` set. |
| Expected / Actual | The checker flags invalid or wrong vanilla references / it passes. |
| Evidence | `python tools/check_assets.py` printed "all references resolve" on the same data that logged 8 parse errors. |
| Recommended fix | Check against a bundled 1.20.1 vanilla id list (e.g. a generated `registries.json` or `minecraft-data`). Fail on unmapped metadata. |
| Implementation risk | None (tooling only). |
| Validation | The checker must report the 8 ids from MFR-006 before they're fixed. |

### MFR-017: Hot anvil outputs don't stack; the second craft is pushed into the player's inventory
| Field | Detail |
|---|---|
| Severity | Low |
| Confidence | Medium |
| Location | `blockentity/AnvilBlockEntity.java` `canFitResult` lines 209–216 versus `craftItem` lines 319–332 |
| Root cause | `canFitResult` compares **unwrapped** items, but `craftItem` compares the **hot wrappers**, which carry different temperature tags. |
| Expected | Repeated hot crafts stack in the output slot (or the craft is blocked when they can't). |
| Actual | The second hot bar is given to or dropped at the player instead of stacking. This hands a hot item to a player who may not have an apron. |
| Evidence | Code comparison; not reproduced in game. |
| Recommended fix | When both are hot, merge into the output slot and keep the lower or the average temperature, or make `canFitResult` use the same comparison as `craftItem`. |
| Implementation risk | Low; averaging temperatures changes cooling time slightly. |
| Validation | Forge two hot bars in a row: both must end up in the output slot. |

### MFR-021: No JEI integration
| Field | Detail |
|---|---|
| Severity | Medium (missing functionality; planned for M9) |
| Confidence | High |
| Location | No class references `mezz.jei`. 1.12.2 `integration/jei` has 29 classes. `build.gradle` already compiles against the JEI API. |
| Description / root cause | Not ported yet. Without subtype interpreters, JEI also collapses all material variants (log lines 584–596: 75–889 duplicates per creative tab). |
| Expected / Actual | Recipe categories for all MFR benches / none. Players can't look up anvil, carpenter or salvage recipes in game, except through the research book. |
| Recommended fix | As planned for M9: one subtype interpreter per material item, then categories per recipe type. |
| Implementation risk | Medium (the RAM issue from upstream #50 if done naively). |
| Validation | No duplicate-item warnings from JEI. Every recipe type shows in JEI. |

### MFR-022: "Remove off-hand" keybind not ported
| Field | Detail |
|---|---|
| Severity | Low |
| Confidence | High |
| Location | 1.12.2 `init/MineFantasyKeybindings.java` line 12 (`REMOVE_OFFHAND`, G) and `RemoveOffhandPacket`. The port has no `KeyMapping`. |
| Description / root cause | Not carried over. The "reload menu" key was dropped on purpose with the crossbow ammo screen; this one was not mentioned. |
| Expected / Actual | Pressing G moves the off-hand item into the inventory / nothing. |
| Recommended fix | Port it as a client `KeyMapping` plus a C2S packet, or document it as dropped (vanilla F covers most of the use). |
| Implementation risk | Low. |
| Validation | Press the key with a shield in the off hand. |

---

## 6. Potential defects and minor issues

Each entry gives: **severity / confidence · location · issue and root cause · expected vs actual · evidence · fix · risk · validation**.

- **MFR-018: Storage boxes lose their contents in explosions.** Low / Medium · `loot_tables/blocks/{crate,ammo_box,food_box}_basic.json` · The tables keep `survives_explosion`, which the converter adds to every block table. · Expected: a broken box drops itself with its contents (as when mined). Actual: one creeper can delete up to `64 × (tier×4+4)` items. · Evidence: the loot JSON; the 1.12.2 behaviour wasn't checked, hence "potential". · Fix: drop the condition for the three box tables, as vanilla does for shulker boxes. · Risk: none. · Validation: blow up a full crate.
- **MFR-019: Invalid texture file names.** Low / High (confirmed in log) · `textures/block/Trough_Rock.png`, `textures/gui/craftingOverlay.png` · Uppercase names are invalid resource paths, copied from 1.12.2. · Expected: no resource errors. Actual: `latest.log` line 46 logs an ERROR on every resource reload. · Evidence: log; grep shows nothing references them. · Fix: delete both. · Risk: none. · Validation: clean log.
- **MFR-020: Missing particle texture on the world-gen marker.** Low / High (confirmed in log) · `models/block/world_gen_marker.json` · The particle `minecraft:block/barrier` isn't in the 1.20.1 block atlas. · Expected: no warning. Actual: "Missing textures in model minefantasyreforged:world_gen_marker" (log line 48). · Fix: use `minecraft:item/barrier` (the 1.20.1 block atlas also stitches `item/` textures). · Risk: none. · Validation: clean log.
- **MFR-023: Duplicate salvage recipes for one input.** Low / High · `salvage/sign.json` (input `minecraft:chest`, a 1.12.2 typo carried over); `fence_acacia.json` vs `acacia_fence.json` and four more fence pairs · The converter keeps both legacy files. · Expected: one recipe per input. Actual: the result depends on load order; chests sometimes give 3 planks instead of 8. · Evidence: ingredient-collision scan. · Fix: give `sign.json` the `#minecraft:signs` input and delete one file of each fence pair (keep the one with `material_type`). · Risk: none. · Validation: re-run the collision scan.
- **MFR-024: Silent fallback in `PlayerData.get`.** Low / Medium · `knowledge/PlayerData.java` lines 54–57 and 161–183 · `get()` returns a **new, unattached** `PlayerData` when the capability is missing (e.g. after `invalidateCaps` outside a clone), and the provider never invalidates its `LazyOptional`. · Expected: a missing capability is noticed. Actual: writes are dropped without a trace. · Evidence: code; no reproduction. · Fix: log once on fallback; invalidate the `LazyOptional` in the provider. · Risk: none. · Validation: none needed beyond a review.
- **MFR-025: Material definitions aren't synced to clients.** Informational / Medium · `config/ConfigEarlyReader.java`; `material/CustomMaterialRegistry.java` · Materials load on each side from local JSON and config (`materials.disabled`, `config/minefantasyreforged/custom/materials`). · Expected: the client knows the server's materials. Actual: if they differ, items show no tint or stats in tooltips; server-side behaviour is still correct. · Evidence: code; no network sync for materials. · Fix: send the material list at login, or document that client and server need the same material files. · Risk: low. · Validation: join a server that has a custom material the client lacks.

---

## 7. Compatibility concerns

- **Forge 47.3.0.** The log shows "OUTDATED, target 47.4.28". Moving to 47.4.x picks up later fixes. `forge_version_range=[47,)` lets players run older Forge 47 builds that the port wasn't tested on; consider `[47.3,)`.
- **Dedicated server.** No client-only classes are reachable from common code. `MFRFoodItem.appendHoverText` uses `Screen.hasShiftDown()` behind an `FMLEnvironment.dist` check, which is safe but fragile; moving the check into a client helper would make it robust. Armour weights and food stats come from datapacks and aren't synced (the port documents this for armour).
- **Metallurgy integration.** The 2026-11-30 crash came from `run/mods/metallurgy_reforged-…jar` (`NoSuchFieldError f_283947_`). That is a **reobfuscated (SRG) jar** loaded into a dev runtime that uses official mappings, not an MFR bug. For M9 testing, add Metallurgy as an `fg.deobf` dependency or a sibling project instead of putting the release jar in `run/mods`.
- **1.12.2 worlds.** Not convertible (expected for a cross-version port). Registry ids changed (e.g. `world_gen_placer_*` → `world_gen_*`, raw ores, copper), so state in the changelog that old worlds won't carry over.
- **Addon API.** The 1.12.2 `minefantasy.mfr.api.*` package (recipes, heating, armour, stamina hooks) isn't ported. Datapack recipe types cover most of what addons used.

---

## 8. Performance concerns

| Item | Kind | Notes |
|---|---|---|
| MFR-013 synchronous chunk loads from structure markers | Likely real | The only likely source of tick spikes found. |
| Forge, anvil and crucible ticking | Checked, fine | Work is gated (`ticks % 5/10/20`), and `sendUpdate` is throttled. |
| `CombatEvents.onLivingTick` on every living entity | Theoretical | Three NBT timer reads and an attribute lookup per entity per tick. Cheap. Could early-return for entities that never parried or got injured. |
| `MFRStructureFeature.find` | Theoretical | Up to 256 columns × the height scan, but only on grid chunks that pass the chance roll (≤ 8%). Fine. |
| Salvage and grid recipe lookup | Theoretical | Linear scan of `getAllRecipesFor` per click; 456 salvage recipes. Not a problem at click frequency. |
| `ContainerData` short truncation | Checked, fine | All synced values stay under 32,767 (the big furnace already scales progress /10). |
| JEI ingredient duplicates | Real (M9) | JEI warns about 209–889 duplicate entries per tab because there are no subtype interpreters. JEI collapses them, so material variants don't show. Upstream issue #50 is also scheduled for M9. |

---

## 9. Missing functionality (consolidated)

1. Ornate/dragonforged crafting and the dragonforge ritual (MFR-007). **The largest gap.**
2. Mob upgrader (MFR-011).
3. Paint brush, dry rocks (MFR-008); repair kits (3 carpenter and 3 salvage recipes skipped); persistent component marker (documented).
4. JEI categories for all 13 recipe types (M9). Research-book pages for bloomery and alloy recipes (M9).
5. "Remove off-hand" keybind (MFR-022, Low).
6. Advancements and Metallurgy materials (M9).
7. Deepslate-textured MFR ores (documented as "not yet").

---

## 10. Recommended architectural improvements

1. **Make the converter strict.** Any unmapped `(id, data)` pair, dropped `nbt`, or unknown vanilla id should **fail** the run, not just warn. Most data findings (MFR-003 to MFR-006, MFR-016) come from permissive fallbacks.
2. **One helper for moving items.** Add `ItemUtil.giveOrDrop(Player, ItemStack)` and `ItemUtil.giveAndCount(...)`, and route all 18 `Inventory.add` sites through them. This removes the class of bug behind MFR-002 and MFR-012.
3. **Persistence helper.** One `PlayerStore` with persistence policies (`ALWAYS`, `RESPAWN`, `DIMENSION`), like 1.12.2's `IStoredVariable`, used by stamina, food and combat timers (MFR-009).
4. **Structures.** In the long run, generate the pieces during chunk generation (MFR-013). Keep the current builders as a fallback for the creative placer items.
5. **Gametests.** Forge GameTest can cover most findings in this report without a human playing (see §11).

None of these require rewriting working systems.

---

## 11. Testing results and limitations

### Verified by evidence

| Check | Method | Result |
|---|---|---|
| Sources = built jar = audited snapshot | Class list and resource diff | ✅ 321/321 classes; assets and data identical |
| Compiles | `build/libs/*.jar` dated after the M8b snapshot (2026-12-01 11:16) | ✅ (inferred from your build) |
| Mod loads, world creates, structures place | `run/logs/latest.log` 2026-12-01 11:17–11:21 | ✅ No crash. 8 recipe parse errors (MFR-006), DUMMY BE warnings (MFR-014), 2 resource warnings (MFR-019/020) |
| Vanilla ids in all JSON resources | Script against the 1.20.1 registry (`minecraft-data` 3.119.0) | ❌ 8 invalid (MFR-006) |
| Metadata collapse | Script over the 1.12.2 recipe JSON versus the converter's `VANILLA` table | ❌ 16 wrong (MFR-005) |
| NBT kept in converted recipes | Script | ❌ 61 salvage outputs and 4 inputs (MFR-003/004). ✅ Alloy, bloomery, big furnace, blast furnace, anvil and carpenter results are fine |
| Duplicate recipe inputs | Script per recipe type | ❌ Kitchen benches (MFR-005), salvage collisions (MFR-023) |
| Recipe research keys exist | Script | ❌ `cross_bayonet` (MFR-015); `tier` is a valid dynamic key |
| Lang coverage | Script: 611 items/blocks and 10 entities | ✅ All have `en_us` names |
| NBT save/load key symmetry | Script over all `saveAdditional`/`load` and entity save/read | ✅ No mismatches |
| Recipe network codec symmetry | Script plus manual read of 11 serializers and `MaterialIngredient` | ✅ Symmetric |
| `check_assets.py` | Run | "all references resolve" (false negative, MFR-016) |

### Reviewed statically only
Everything in §5 except MFR-006, MFR-014, MFR-019 and MFR-020, which are confirmed in the log. The item-duplication findings (MFR-001, -002, -012) follow from documented vanilla behaviour but **weren't reproduced in game**.

### Not performed, and why
- **Clean build, compiler warnings, static analysis.** The audit environment's network policy blocked `maven.minecraftforge.net` (HTTP 403), and access to your Gradle cache was declined, so there was no classpath to compile against. Run `gradlew clean build --warning-mode all` with `options.compilerArgs << "-Xlint:all"` locally.
- **Automated tests.** None exist (`src/test/java` is empty).
- **Dedicated server and multiplayer.** Not run.

### Missing test coverage (suggested GameTests, in priority order)
1. Hot item cooling in the main inventory, off hand and armour slots (MFR-001).
2. Taking from piles, tanning racks and boxes with a nearly full inventory (MFR-002, -012).
3. Salvage of every recipe type keeps materials (MFR-003/004).
4. Every recipe JSON loads (assert no parse errors) and there are no duplicate inputs (MFR-005/006).
5. Persistent player data survives `PlayerEvent.Clone` with and without death (MFR-009).
6. Anvil craft: quality, hot output and stacking (MFR-017).

---

## 12. Prioritized remediation roadmap

| Priority | Items | Effort | Notes |
|---|---|---|---|
| **P0: before any public build** | MFR-001, MFR-002, MFR-012 | Small (≈1 h) | Item duplication. A one-file fix each. |
| **P0** | MFR-003, MFR-004 | Small | Converter fix, then regenerate `recipes/salvage`. |
| **P1: data correctness** | MFR-005, MFR-006, MFR-016, MFR-015, MFR-023 | Small–medium | Make the converter strict, regenerate, re-run the scans in §11. |
| **P1** | MFR-009, MFR-010 | Small | Persistence and the hardcore loophole. |
| **P2: parity** | MFR-007, MFR-011, MFR-008 | Medium–large | Special anvil recipes are the biggest gameplay gap. |
| **P2** | MFR-013 (short-term guard), MFR-014 | Small | |
| **P3: M9** | JEI (MFR-021), Metallurgy integration (use the deobf dependency), advancements | Large | As already planned. |
| **P3: polish** | MFR-017, -018, -019, -020, -022, -024, -025; update Forge to 47.4.x; add GameTests | Small each | |

---

## 13. Documentation and housekeeping (Informational)

- **MFR-026.** `PORTING.md` M8b says "written; needs a build", but it was built and run on 2026-12-01. "A couple of Mixins where unavoidable" in the design decisions is out of date: there are none (a good thing; update the text).
- **MFR-027.** `gradle.properties` hardcodes `org.gradle.java.home` to a JDK folder on the development machine. With the foojay resolver already configured, this line can go, which makes the project portable.
- **MFR-028.** `SmokeEntity` mentions "gas masks (later milestones)". 1.12.2 never had gas masks, so remove the promise. `src/test` is empty and `build.gradle` has no test dependencies; see §11 for suggested GameTests.
- **Licensing.** ✅ Every source file carries the GPLv3 header crediting AnonymousProductions and TeamMFR. `LICENSE` is GPLv3 (same as upstream), and `mods.toml` credits both. No issues.
