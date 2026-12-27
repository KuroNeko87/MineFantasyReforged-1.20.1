# Upstream API references

Status: filled from Phase 0 source inspection; versions re-checked at each milestone

## Inspected sources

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

- **Ponder on 1.20.1 is a standalone library mod.** Create 6.0 split Ponder out and bundles it in the
  Create jar, but Ponder (MIT) is also published on its own (`net.createmod.ponder:Ponder-Forge-1.20.1` on
  `maven.createmod.net`) and runs without Create. Ponder's own `mods.toml` makes **Flywheel (MIT)
  mandatory on the client**. Corrected in R1; the full investigation and the options are in
  `docs/audits/PONDER_FEASIBILITY.md`. Decision D3 (scenes only when a `ponder` mod is loaded, never
  bundled) stands until that review is decided.
- **Better Combat needs Player Animator and Cloth Config** at runtime (not our dependency, but it
  belongs in the test matrix).

---
