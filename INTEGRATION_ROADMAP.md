# MineFantasy Reforged 1.20.1 — Mod Integration Roadmap

Status: **Approved 2026-12-02 with every recommendation in section 11, plus: neither JEI nor any other recipe
viewer may become a required dependency.** I1 (scaffolding) delivered; the living docs are in `integration/`.
Written 2026-12-02 against the port as of milestone M8e. This document is the approval gate: the
decisions in section 11 need an answer before any integration code is written.

Everything below was checked against the actual source of each upstream mod (shallow clones of the
branches named in the brief) and the port's source. Claims that could not be checked from source are
marked **(unverified)**. Nothing here has been run in game: this environment can compile Java against
source but cannot launch Minecraft, so every runtime claim is a plan, not a result.

---

## 1. Upstream references

| Mod | Branch / commit inspected | Version in source | MC / loader | Licence | How we'd depend on it | Extension surface found |
|---|---|---|---|---|---|---|
| Just Enough Items | `1.20.1` @ `ee04bd0` (2026-11-29) | spec 15.x (the port already builds against `15.20.0.130`) | 1.20.1, Forge 47 | MIT | Already in `build.gradle`: `compileOnly` common-api + forge-api, `runtimeOnly` forge (maven.blamejared.com). `mods.toml` already lists `jei` as optional, client side | `IModPlugin` + `@JeiPlugin`: categories, recipes, catalysts, GUI handlers, transfer handlers, subtype interpreters (`registerSubtypeInterpreter`), info pages (`IRecipeRegistration.addItemStackInfo`), runtime recipe hiding |
| Farmer's Delight | `1.20` @ `e854d56` (2026-08-29) | `mod_version=1.3.4`, `mc_version=1.20.1` | 1.20.1, Forge 47 | MIT | `compileOnly` not needed for the planned work (tags, tool actions, JSON recipes); optional runtime jar for dev testing via Modrinth/Curse maven (coordinate to confirm) | Tags `forge:tools/knives`, `farmersdelight:tools/knives`, `farmersdelight:straw_harvesters`; Forge `ToolAction` `knife_dig`; recipe type `farmersdelight:cutting` (tool = tool action or tag); `farmersdelight:cooking` |
| Legendary Survival Overhaul | `1.20.1` @ `165960e` (2026-09-29) | `mod_version=2.4.7` | 1.20.1, Forge 47 | GPL-3 per `mods.toml` ("GNU General Public License v3.1"); LICENSE.txt carries Forge's LGPL preamble then GPL-3 text | Data only for most of it; attribute lookups by id at runtime (no compile dependency) | Datapack JSON under `data/<ns>/legendarysurvivaloverhaul/temperature/{blocks,items,consumables,consumable_blocks,fuel_items,...}`, thirst and body-damage equivalents; **real attributes** `legendarysurvivaloverhaul:heat_resistance`, `cold_resistance`, `thermal_resistance`, `heating_temperature`, `cooling_temperature`, per-body-part resistances; Forge registry `legendarysurvivaloverhaul:temperature_modifiers` open to third parties |
| Ponder | `mc1.20.1/dev` @ `09e008a` (2025-11-02) | `version = 1.0` | 1.20.1, Forge 47 (+Fabric) | MIT | `implementation fg.deobf("net.createmod.ponder:Ponder-Forge-1.20.1:<ver>")` from `maven.createmod.net` (README), but **compile-only + optional** for us | `PonderPlugin` (`registerScenes`, `registerTags`, `registerSharedText`), `PonderIndex.addPlugin`; schematics at `assets/<ns>/ponder/<path>.nbt` |
| Epic Fight | `1.20.1` @ `5c7f6e7` (2026-11-02) | `mod_version=20.15.2` | 1.20.1, Forge 47.4.4 | GPL-3 (code), separate `LICENSE-ASSETS` | Datapack JSON first; Java (`compileOnly`) only where JSON can't express it | `data/<ns>/capabilities/weapons/<item>.json` (`type` = `epicfight:sword` etc. + `attributes`), `.../capabilities/armors/<item>.json` (`weight`, `stun_armor`), `WeaponCapabilityPresetRegistryEvent` (mod bus), player event listeners (`StaminaConsumeEvent`, `DealDamageEvent.Attack/Hurt`, `ModifyBaseDamageEvent`, ...) |
| Better Combat | `1.20.1` @ `8814f02` (2025-12-02) | `mod_version=1.9.0` | 1.20.1, Forge 47.1.47 (Architectury; needs Player Animator and Cloth Config at runtime) | GPL-3 | Datapack JSON only | `data/<ns>/weapon_attributes/<item>.json` with `parent` presets (`bettercombat:sword`, `spear`, `claymore`, `mace`, `hammer`, `double_axe`, `heavy_axe`, `halberd`, `lance`, `dagger`, `katana`, ...); per-stack override through an NBT string (`WeaponAttributesHelper.readFromNBT`) |

Licence notes: MFR is GPL-3. Talking to MIT and GPL-3 mods through their public APIs and data
formats is compatible; we bundle none of their jars or assets, and copy none of their code.

### Dependency facts that change the plan

- **Ponder on 1.20.1 is not normally a separate download.** Create 6.0 split Ponder into a library
  mod but ships it inside the Create jar. Ponder's own `mods.toml` makes **Flywheel mandatory on the
  client**. So "Ponder without Create" works only if a pack adds the Ponder jar (and Flywheel)
  itself. We will *not* jar-in-jar Ponder: it would force Flywheel on every MFR player and breaks the
  "no bundled third-party binaries" rule. Scenes register only when a `ponder` mod is loaded. See
  decision D3.
- **Better Combat needs Player Animator and Cloth Config** at runtime (not our dependency, but it
  belongs in the test matrix).

---

## 2. MineFantasy system inventory (verified against source)

"Port" = what exists in the 1.20.1 code today. Systems in the brief that don't exist are marked so.

| System | 1.12.2 | Port | Where (port) | Notes for integration |
|---|---|---|---|---|
| Primitive progression | yes | yes | stone tools/weapons (`stone_*`), sharp rocks, dry rocks (M8e), `allowStoneAge` config | Ponder chapter 1 |
| Research / knowledge | yes | yes | `knowledge/` (ResearchLogic, Artefacts, KnowledgeRegistry), research bench, book of 153 entries | Recipes carry a `research` key; player data is synced to the client (JEI can read it) |
| Skills | yes | yes | `knowledge/Skill` (artisanry, construction, provisioning, engineering, combat), XP per recipe | Recipes carry `skill` + XP; there are no skill *level requirements* on recipes, so JEI must not invent one |
| Crafting restrictions | yes | yes | tool tier, anvil/bench tier, research, hot/cold inputs | |
| Anvil smithing (grid + hammer strikes, quality balance) | yes | yes | `AnvilBlockEntity`, `anvil` recipes (127), 7 anvil blocks | JEI category; transfer handler allowed (strikes still required) |
| Ornate / dragonforged designs | yes | yes (M8d) | `special` recipes (94), catalyst in output slot | JEI category |
| Carpenter bench | yes | yes | `carpenter` (141) | JEI category |
| Kitchen bench | yes | yes | `kitchen_bench` (41), 3 benches, dirt/washing | JEI category |
| Forge + heating | yes | yes | `forge_stone`/`forge_metal`, `heatables` data (workable/unstable temps), `forge_fuels` | JEI info + "heating" category; LSO heat source; **forge has no `lit` blockstate** (heat lives in the block entity) |
| Bellows | yes | yes | `bellows` | Ponder |
| Quenching / trough | yes | yes | `trough_wood`, `Quenching`, `hardcoreQuench` | Ponder |
| Hot items | yes | yes | `heating/HotItem`, tongs, `hotBurn` config | LSO overlap (see 6.3) |
| Bloomery | yes | yes | `bloomery` (5) | JEI category |
| Crucible / alloys | yes | yes | 5 crucibles, `alloy` (13) | JEI category (ratio alloys) |
| Big furnace (multiblock: heater + furnace) | yes | yes | `big_furnace` (5) | JEI + Ponder multiblock |
| Blast furnace (multiblock: chamber stack + heater) | yes | yes | `blast_furnace` (4), `blast_fuels`, `carbon` | JEI + Ponder multiblock |
| Chimneys / smoke | yes | yes | 3 chimneys + pipe, `smoke/` | Ponder |
| Tanning / leatherwork | yes | yes | 2 tanning racks, `tanner` (4); leather armour at carpenter | JEI category |
| Quern | yes | yes | `quern` (10) | JEI category |
| Cooking (stove, oven, firepit) | yes | yes | `roast` (30) | JEI category; FD name clash only ("stove") |
| Salvage | yes | yes | `salvage_basic` block, `salvage` recipes (454) | JEI category; recycling-loop audit |
| In-world block transformations (tools on blocks) | yes | yes | `transformation` (47) | JEI category |
| Bars / storage / misc vanilla-type recipes | yes | yes | `bar` (44), `storage` (13), smelting | vanilla categories |
| Crossbow bench, bomb bench, bomb press | yes | yes | blocks + BEs, no recipe type | JEI info pages only |
| Cogwork (powered armour) | yes | yes | `cogwork/` | Ponder; EF armour (excluded from animations, see 6.5) |
| Modular equipment (materials in NBT) | yes | yes | `material/MaterialHelper`: `{mf_custom_materials:{main_material, haft_material}}`; recipes use `minefantasyreforged:material` ingredients with `custom_material: true` | JEI subtypes; EF/BC damage stays stack-dependent through vanilla attributes |
| Equipment quality | yes | yes | superior/inferior trait, quality value | JEI note on anvil category |
| Weapon classes | yes | yes | 11 types: sword, waraxe, mace, dagger, spear, greatsword, battleaxe, warhammer, katana, halbeard, lance; designs standard / ornate / dragonforged (+ training, stone for 4 types). 41 weapon items | Weapon matrix (section 7) |
| Damage classes | yes | yes | cutting / blunt / piercing ratios per weapon type, armour resists per class (`ArmourCalculator`) | Must survive EF/BC (they still call vanilla `Player.attack`, so the Forge hurt pipeline runs) |
| Armour classes | yes | yes | `ArmourDesign`: clothing, padding, leather, studded, mail, scalemail, chainmail, splintmail, fieldplate, plate, solid (light / medium / heavy), `armour_weights` data, armour load on stamina | EF armour weight/stun; LSO insulation by design |
| Stamina | yes | yes | `stamina/` (attacks, parries, dodges, jumps, mining, armour load) | Ownership conflict with Epic Fight |
| Blocking / parrying | yes | yes | right-click hold (`UseAnim.BLOCK`), counters, power parry | Conflicts with EF guard |
| Dual wielding | partial | partial | **no off-hand attacks**; only rules on what may be held (two-handers, spear/lance + shield) | BC dual-wield must respect `allowsOffhand` |
| Attack reach | yes | yes | `ForgeMod.ENTITY_REACH` modifier per weapon type | BC/EF own their own range; avoid stacking |
| Special effects | yes | yes | injuries, shield disabling, charges, banes, knockback, balance | Run once per hit; BC sweeps hit several targets |
| Archery | yes | yes | MFR bows, modular crossbow, arrows/bolts | EF/BC bow handling (mostly vanilla-compatible) |
| Configuration | yes | yes | `MFRConfig`, `MobConfig`, client config | New `compat` section |

### Existing 1.12.2 integration code worth modernising

`integration/jei/` in 1.12.2 had 14 categories: anvil (+ dynamic), carpenter, kitchen bench, bloomery,
alloy (+ ratio), big furnace, blast furnace, quern, roast, tanner, salvage, special, transformation,
gated by `ConfigIntegration.jeiIntegration`. These map one-to-one onto the port's recipe types, so the
JEI work is a modernisation, not a design from scratch. Nothing else in 1.12.2 integrated with the
other five mods (none existed for 1.12.2 in that form).

---

## 3. Architecture

### Packages

```
minefantasy.mfr.compat
  common/            CompatConfig, ModList checks (Compat.isLoaded("jei")), shared derived facts
  jei/               @JeiPlugin class + categories (client-only classes, loaded only by JEI)
  farmersdelight/    tool-action hook (no FD classes), conditional data
  lso/               attribute bridge (looks attributes up by id; no LSO classes) + optional modifier
  ponder/            PonderPlugin + scenes (client-only)
  epicfight/         optional Java bits (compileOnly), only if JSON can't do the job
  bettercombat/      nothing in Java planned (JSON only)
```

### Optional loading rules

- Every compat class that touches another mod's API lives in its own package and is reached only
  behind `ModList.get().isLoaded(id)` through a separate class (no MFR class references a foreign class
  in a signature or field).
- JEI and Ponder plugins are discovered by those mods themselves (annotation / their registration
  call from a class only loaded when they are present).
- `mods.toml`: each mod gets an `[[dependencies]]` entry with `mandatory=false`, `ordering="NONE"`, the
  version range verified above, correct `side` (JEI, Ponder: CLIENT; FD, LSO, EF, BC: BOTH).
- Data: integration recipes and data use `forge:mod_loaded` conditions (recipes) or live under the
  other mod's own data folders (`capabilities/`, `weapon_attributes/`, `legendarysurvivaloverhaul/`),
  which are simply ignored when that mod is absent. Tags use `{"id": ..., "required": false}` entries.
- Build: `compileOnly` for any API we compile against, `runtimeOnly` dev jars behind a Gradle property
  so the default build stays lean.

### Shared data (single source of truth)

No second copy of MFR stats. Integration data is **derived** from:
- `WeaponType.Stats` (reach, two-handed, heavy, damage ratios, weapon class),
- the material registry and `MaterialHelper` NBT,
- `armour_weights` data and `ArmourDesign`,
- the recipe JSON already loaded by the server.

Static JSON for EF/BC is generated by `tools/convert_assets.py` from those same Java/data sources at
build time (the converter already derives all other data this way), so a change to a weapon type flows
into the integration data on the next conversion.

### Config

New `[compat]` section in the common config, one toggle per integration (default on, except the
optional *progression enforcement* and *balance* switches, default off), plus a client `[compat]`
section for JEI visibility behaviour. Sections 6.x list each option and when it applies (datapack
reload vs restart).

---

## 4. Integration categories (brief, Phase 8)

Every change below is labelled with one of:
1. **Native** — interoperability, on by default, no gameplay change for the other mod.
2. **Enforce** — optional progression enforcement, off by default.
3. **Balance** — optional balance adjustment, off by default.
4. **Content** — optional new content (only where existing content can't do the job).

---

## 5. Milestone plan

| # | Milestone | Depends on | Size |
|---|---|---|---|
| I1 | Compat scaffolding (packages, config, mods.toml, Gradle) + `integration/` docs skeleton | approval | S |
| I2 | JEI (section 6.1) | I1 | L |
| I3 | Farmer's Delight (6.2) | I1 | M |
| I4 | Legendary Survival Overhaul (6.3) | I1 | M |
| I5 | Better Combat (6.6) | I1 | M |
| I6 | Epic Fight (6.5): **dropped 2026-12-02** | I1, I5 lessons | L |
| I7 | Ponder (6.4): **deferred 2026-12-02** until Create is in the pack | I2 (shared text), I3/I4 for their scenes | XL |
| I8 | Progression audit, coverage matrices, final integration audit, `integration/00..19` docs | all | M |

Each milestone ships as a zip like M1–M8 plus its doc, built and checked by you with gradlew and in
game before the next starts. The brief asks for Git checkpoints per phase: the project folder on your
PC isn't a Git repo today (decision D7).

---

## 6. Integration plans

### 6.1 JEI (I2) — Native

**Categories** (one per recipe type, modernising the 1.12.2 set):

| Category | Recipe type | Shows (only what the recipe really has) | Catalysts |
|---|---|---|---|
| Anvil | `anvil` | 6×4 grid, result, tool (hammer/heavy hammer) + tier, anvil tier, strikes (`time`), hot output, research, skill + XP | all 7 anvils, hammers |
| Special designs | `special` | crafted item → catalyst → design result, research, dragonforge heat requirement (config value) | anvils |
| Carpenter | `carpenter` | grid, tool + tier, bench tier, time, research, skill | carpenter bench |
| Kitchen bench | `kitchen_bench` | grid, tool, time, dirt added, research | 3 kitchen benches |
| Bloomery | `bloomery` | input, bloom output | bloomery |
| Crucible alloys | `alloy` | ratio inputs, output, crucible tier | 5 crucibles |
| Big furnace | `big_furnace` | input, output, heat | furnace + heater |
| Blast furnace | `blast_furnace` | input, carbon/flux, output | chamber + heater |
| Cooking | `roast` | input, output, stove/oven/firepit | stove, oven, firepit |
| Quern | `quern` | input, output | quern |
| Tanning | `tanner` | hide, tool, output | 2 tanning racks |
| Salvage | `salvage` | item, outputs (with material NBT) | salvage bench (`salvage_basic`) |
| Block transformations | `transformation` | tool, block in, block out, consumables (e.g. plant oil), steps | the tools the recipes use: saw (30), knife (9), hammer (5), brush (3) |
| Heating (derived) | `heatables` data | item, workable / unstable temperature, forge fuel list | forges, bellows |

**Information pages**: workstations, tongs, bellows, trough, hot items, research bench, artefacts,
crossbow bench and bomb bench (no recipe type), cogwork, materials, dry rocks, paint brush.

**Modular equipment**: register a subtype interpreter keyed on `main_material` (+ `haft_material`) so
JEI treats each material as distinct, but only list *one representative per item* in the ingredient
list (the material-less stack the recipes already use, plus whatever the creative tab lists — count to
be measured before deciding, see decision D5). Recipe lookups on a specific steel sword still find the
anvil recipe because recipe ingredients are material-agnostic.

**Research visibility**: JEI is client side. The client already holds the player's research (synced
player data), so recipes whose research isn't known can be hidden at runtime
(`IRecipeManager.hideRecipes`) and re-shown on unlock. Option, default **show with a locked marker**
(decision D4). JEI can never unlock anything; it only reads.

**Recipe transfer**: allowed for the anvil, carpenter and kitchen bench grids (moves items into the grid
only; the hammering, tool, heat, research and tier checks all still happen when crafting). Config
toggle.

### 6.2 Farmer's Delight (I3)

Findings from source: FD's cutting board accepts a tool if it **has the `knife_dig` tool action or is
in `forge:tools/knives`**; straw comes from a loot modifier keyed on `farmersdelight:straw_harvesters`.
`ToolAction.get("knife_dig")` is a Forge API, so MFR doesn't need FD's classes for any of this.

- **Native**: MFR knives (`stone_knife`, `standard_knife`, `ornate_knife`, `dragonforged_knife`) get
  `canPerformAction(knife_dig)` and optional entries in `forge:tools/knives`,
  `farmersdelight:tools/knives`, `farmersdelight:straw_harvesters`. Durability use comes from FD's own
  code (it damages the tool), MFR stats untouched. Daggers stay weapons (not added).
- **Native**: common tags so FD recipes accept MFR food where they are the same thing (e.g. MFR raw
  meats into `forge:raw_*` tags only where the items really match; MFR has horse and wolf meat that FD
  has no equivalent of). Exact list after an item-by-item comparison in I3; no metal tags are touched.
- **Native (investigate)**: FD `cutting` recipes for MFR meats/vegetables where MFR has a knife step
  already, so both paths give the same result (no new food). Any recipe that could create food or
  material out of nothing is rejected.
- **Enforce (off by default)**: conditional recipes that make FD's metal kit (skillet, cooking pot,
  stove, iron knife...) need MFR plates/anvil work. Implemented as extra MFR recipes plus a config-
  gated recipe *disable* list via a condition on *our* overriding recipe (FD's own recipes are never
  deleted; an override with the same id only when the option is on). Decision D6.
- No new knife items (existing MFR knives cover it).

### 6.3 Legendary Survival Overhaul (I4)

Findings from source: LSO block heat is datapack JSON keyed on **block state properties** (e.g. FD's
stove: 7.5 when `lit=true`, 0 when false). LSO exposes real Forge **attributes** for heat/cold/thermal
resistance and per-body-part resistance, so MFR armour can contribute *stack-dependent* values through
`ItemAttributeModifierEvent` with attributes looked up by id (no LSO classes).

- **Heat sources (Native)**:
  - With a state property already: `furnace_heater` (`burning`), `blast_heater` (`burning`),
    `firepit` (`burning`), `crucible_*` (`active`) → plain LSO block JSON.
  - **Forge**: no state property; heat is in the block entity. Two options (decision D8):
    (a) add a `lit` (or `heat` 0–3) blockstate to the forge, updated by the block entity → plain JSON,
    also lets the forge emit light; (b) register an MFR modifier into LSO's
    `temperature_modifiers` registry that reads nearby forge block entities. (a) is cheaper and follows
    the brief's "don't add your own scan"; (b) needs compiling against LSO.
  - Stove/oven take heat from what's below them, so they get no own entry.
- **Armour (Native)**: thermal values by **armour construction** (`ArmourDesign`: padding/leather
  (clothing, padding, leather, studded) insulate against cold, mail and plate designs add heat in hot climates; no "stronger metal = better
  insulation"), scaled by coverage slot, added as attribute modifiers on the stack. Values live in a
  data file (`data/<ns>/minefantasyreforged/compat/lso_armour.json`) so packs can tune them.
- **Consumables (Native)**: thirst/temperature JSON for MFR drinks and hot food (jugs of water/milk,
  bowls of salt water, stews and pies), using LSO's consumable format. Exact list in I4.
- **Hot items (decision D9)**: MFR already burns players holding hot metal (`hotBurn`). Proposal: no
  LSO temperature effect from carrying hot items, to avoid two penalties for one event. The forge's
  *environmental* heat is a separate, legitimate effect.
- **Body damage**: MFR damage goes through normal `LivingHurtEvent` with vanilla/MFR damage types; LSO
  distributes by damage source. We add body-part mappings only for MFR's own damage types (dragon
  breath, minotaur, bombs) where LSO's defaults are wrong. No duplicate damage.

### 6.4 Ponder (I7)

> **Deferred 2026-12-02**: no Create in the target pack yet. See integration/08.

- Registration through `PonderPlugin` + `PonderIndex.addPlugin`, from a client class loaded only when
  `ponder` is present. Schematics: `assets/minefantasyreforged/ponder/*.nbt`.
- **Coverage plan** (every functional block gets a scene or a written reason):
  progression chapter (stone age → carpenter → forge → anvil → bloomery → crucible → big/blast
  furnace), forge + bellows + fuel, heating and tongs, anvil strikes and quality, quenching, crucible
  alloys, big furnace (multiblock), blast furnace (multiblock, layer by layer), chimneys and smoke,
  carpenter, kitchen bench (dirt, washing), quern, tanning rack, stove/oven/firepit, research bench,
  racks / storage boxes / component piles, crossbow bench, bomb bench/press, cogwork frame,
  ornate/dragonforged (incl. the ritual), paint brush and block transformations.
  Decorative blocks (planks, bricks, roads, glass) are listed as "no scene: decorative".
- Integration scenes (FD knives on the cutting board, LSO forge heat) register only when those mods
  are loaded too.
- This is the biggest milestone by far: each scene needs a hand-built schematic and a scripted
  timeline, and they can only be checked in game. Plan: ship it in parts (I7a progression +
  smithing, I7b multiblocks, I7c the rest).

### 6.5 Epic Fight (I6)

> **Dropped 2026-12-02**: MineFantasy supports one combat mod, Better Combat. Kept as research for datapack
> authors; see integration/06.

Findings from source:
- EF assigns capabilities **automatically by item id regex** (`.*_sword`, `.*_greatsword`,
  `.*_dagger`, `.*_spear`, `.*_axe`, `.*_katana` → uchigatana, `.*_bow`, ...) and by exact class
  (`SwordItem.class` etc.; MFR's `WeaponItem` is a subclass, so the class rule doesn't hit). Today,
  with EF installed and no integration, MFR swords, greatswords, daggers, spears, katanas, axes and bows
  already get EF movesets; **waraxe, mace, battleaxe, warhammer, halbeard, lance and knives get none**.
  Explicit JSON overrides the regex.
- EF attacks end in `Player.attack(target)`, so Forge's attack/hurt events and MFR's damage pipeline
  (cutting/blunt/piercing vs armour, parries, injuries) still run. EF sets `attackStrengthTicker` to
  max and blocks crits for its attacks.
- EF has its **own stamina** (used by its skills: guard, dodge/roll) with a `StaminaConsumeEvent`.
- EF categories available: axe, fist, greatsword, hoe, pickaxe, shovel, sword, uchigatana, spear, tachi,
  trident, longsword, dagger, shield, crossbow, bow.

Plan:
- **Native**: explicit `capabilities/weapons/minefantasyreforged/<item>.json` for all 41 weapons
  (section 7) and tools that are melee-capable (knives → dagger style, heavy hammers/mattocks →
  greatsword-weight axe/pick presets, decided per tool in I6). Attributes: `impact`, `max_strikes`,
  `armor_negation` derived from MFR type stats (penetration, heavy, two-handed). Damage stays the
  stack's vanilla attribute, so materials keep their meaning.
- **Native**: armour capabilities (`weight`, `stun_armor`) generated from `armour_weights` +
  `ArmourDesign`. Cogwork armour excluded from EF animation changes (its own movement).
- **Ownership**: see section 8. Proposed default: MFR owns damage classes, armour reduction, parry
  (when not in EF battle mode), injuries; EF owns animations, combos, hit detection; stamina handled by
  decision D10.

### 6.6 Better Combat (I5)

Findings from source:
- *(Corrected in I5: the fallback only applies to items with a default attack-damage attribute: MFR weapons
  and digging tools, not crafting tools. See integration/07.)*
- BC also auto-assigns by **id regex** (`FallbackConfig`), and several hits on MFR names are **wrong**:
  `waraxe` → `double_axe` (two-handed; MFR's waraxe is one-handed), `battleaxe` → `axe` (one-handed;
  MFR's is two-handed), the *crafting* `standard_hammer` → `mace`, `scythe` tools → weapon scythe,
  `knife` → dagger, and `halbeard` (MFR's spelling) matches nothing. Explicit JSON fixes all of these.
- BC hits each target with a separate `player.attack(entity)`. MFR charges stamina **per hit** in its
  hurt pipeline (`Stamina.onHit`) and runs specials per hit, so a three-target sweep costs three times
  the stamina and can apply three injuries. Needs a per-swing guard (section 8).
- BC's off-hand attacks temporarily move the off-hand item's attributes in; MFR has no off-hand attacks
  and forbids some combinations (two-handers, spear/lance + shield). Dual wield must respect
  `allowsOffhand`.
- Weapon range in BC is `attack_range` in the JSON; MFR adds reach through `ENTITY_REACH`. To avoid
  stacking, BC JSON ranges are set from MFR's reach and MFR's reach modifier stays (BC reads entity
  reach as its base: **checked in I5: it does not**, so MFR reach is folded into `attack_range`).

Plan (**Native**): `weapon_attributes/<item>.json` for every weapon with a preset per section 7,
`two_handed` from MFR stats, range from MFR reach, plus "no attributes" entries for crafting tools that
BC's fallback would otherwise turn into weapons. A per-swing stamina guard in MFR (one stamina charge
per swing, specials once per swing) when BC is loaded.

---

## 7. Weapon mapping (proposal)

| MFR type | Hands | MFR reach bonus | Epic Fight category | Better Combat preset |
|---|---|---|---|---|
| sword | one | — | sword | `bettercombat:sword` |
| waraxe | one | — | axe | `bettercombat:axe` (not double_axe) |
| mace | one | — | axe-style blunt (no EF mace category) | `bettercombat:mace` |
| dagger | one | — | dagger | `bettercombat:dagger` |
| spear | one (+ shield allowed) | +3 | spear | `bettercombat:spear` with `two_handed: false` override (unverified that the preset allows it) |
| greatsword | two | +2 | greatsword | `bettercombat:claymore` |
| battleaxe | two | +2 | greatsword-weight (EF has no two-handed axe) | `bettercombat:heavy_axe` |
| warhammer | two | +2 | greatsword-weight | `bettercombat:hammer` |
| katana | one | +2 | uchigatana (or tachi) | `bettercombat:katana` |
| halbeard | two | +3 | spear (long) | `bettercombat:halberd` |
| lance | one (+ shield), mounted | +3 | spear / trident-style | `bettercombat:lance` |
| knife (tool) | one | — | dagger | `bettercombat:dagger` |
| bows | — | — | bow | ranged (vanilla) |

No invented weapon types: MFR has no longsword, tachi, glaive, rapier etc.

---

## 8. Combat ownership matrices (proposal)

### With Epic Fight

> Not used: I6 dropped.

| Mechanic | Owner | How duplicates are prevented |
|---|---|---|
| Animations, combos, attack timing | EF | MFR attack speed stays the vanilla attribute EF reads |
| Hit detection, multi-target | EF | MFR specials guarded once per EF attack phase (track attack id) |
| Base damage (material) | MFR | via vanilla attribute on the stack |
| Damage classes, armour reduction | MFR | EF damage still ends in `LivingHurtEvent`; EF `armor_negation` kept at 0 so MFR armour isn't bypassed twice |
| Parry / block | MFR outside battle mode; EF guard in battle mode | MFR parry check skipped while the player is in EF battle mode (D10) |
| Dodge | EF in battle mode; MFR dodge key otherwise | same switch |
| Stamina | D10 options: (a) MFR authoritative, EF stamina mirrored/disabled; (b) EF for EF skills, MFR for the rest; (c) both (documented double cost) | |
| Reach | EF colliders | MFR reach modifier left as is (EF ignores entity reach for animated attacks; verify) |
| Knockback, injuries, shield disabling | MFR | once per hit |
| Armour weight / stun | EF stun from MFR-derived JSON; MFR armour load keeps affecting MFR stamina | |

### With Better Combat

| Mechanic | Owner | How duplicates are prevented |
|---|---|---|
| Swing animation, timing, combo | BC | |
| Target selection, multi-target | BC | MFR stamina and specials once per swing (guard keyed on swing) |
| Reach | BC JSON from MFR reach | MFR modifier kept or removed depending on the I5 check (no stacking) |
| Damage, classes, armour | MFR | BC only multiplies the vanilla attribute (`damage_multiplier` kept at 1) |
| Parry / block | MFR | BC doesn't do parries |
| Dual wield | BC, limited by MFR `allowsOffhand` | |
| Stamina | MFR | |

Epic Fight and Better Combat together: upstream doesn't support it; documented as unsupported.

---

## 9. Progression integrity rules

- No integration recipe makes an MFR item from vanilla/FD materials more cheaply than MFR's own route.
- No external station crafts something that needs an MFR station, tool tier, research or heat.
- JEI transfer never completes a craft; JEI never unlocks research.
- FD cutting recipes for MFR items: output ≤ MFR's own knife/kitchen-bench output.
- Salvage of integration-made items: only if it returns less than went in.
- FD's original recipes are never removed silently: only the off-by-default Enforce option overrides
  them, by id, and it is documented.
- Audit in I8 checks every integration recipe against these rules, using the loaded recipe set.

---

## 10. Modpack support and testing

**Scripting**: all MFR recipe types are datapack JSON with registered serializers, so KubeJS can add
them with `event.custom({...})` and CraftTweaker with `addJsonRecipe` on the recipe type (both
**unverified in game**; to test in I8). Removal by id works through either. Neither becomes a
dependency. Integration mappings (LSO armour values, EF/BC JSON) are plain datapack files packs can
override.

**Test matrix**: the 12 combinations in the brief. I can compile against each API here, but I can't
launch the game, so every milestone needs you to run it: client and dedicated server start, world
load, recipe/JEI check, and the milestone's own in-game checks. I'll keep `17_TESTING_RESULTS.md`
strictly to what was actually run and by whom.

---

## 11. Decisions needed before I1

| # | Question | My recommendation |
|---|---|---|
| D1 | Does this replace the planned M9 (JEI + advancements + Metallurgy)? | JEI moves into I2; advancements, Metallurgy and repair kits become a separate M9 after I2 |
| D2 | Order of milestones | I1 → I2 JEI → I3 FD → I4 LSO → I5 BC → I6 EF → I7 Ponder → I8 audit |
| D3 | Ponder needs the `ponder` mod (shipped inside Create 6, or added by the pack with Flywheel). OK to register scenes only when it's present, never bundle it? | Yes |
| D4 | JEI and unknown research: hide, show locked, or show everything | Show with a locked marker; "hide" as a client option |
| D5 | JEI listing of material variants | One stack per item + subtype interpreter; measure before listing more |
| D6 | FD progression enforcement (FD metal kit needs MFR smithing) | Build it, off by default |
| D7 | Git checkpoints: the brief asks for them, the project folder isn't a repo | `git init` in `C:\Modding\Minecraft\MFR` and commit each milestone |
| D8 | Forge heat for LSO: add a `lit`/heat blockstate to the forge, or an LSO modifier in Java | Blockstate (I4: the forge already had `lit`; a 0-3 `heat` state was added) |
| D9 | Hot items and LSO: no extra temperature effect while carrying hot metal | Agree (avoid double penalty) |
| D10 | Stamina with Epic Fight | (b): EF stamina for EF skills, MFR for attacks, parries and everything else, plus a config switch to (a) (void: I6 dropped) |
| D11 | Brief asks for 20 docs under `integration/`. Write them as milestones land (I8 completes them)? | Yes |
