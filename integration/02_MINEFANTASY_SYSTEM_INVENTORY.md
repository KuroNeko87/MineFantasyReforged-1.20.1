# MineFantasy system inventory

Status: filled from Phase 0; kept in step with the port

## Systems (verified against source)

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
