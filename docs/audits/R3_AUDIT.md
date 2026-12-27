# R3 audit: parity and code audit against 1.12.2

Date: 2026-12-27. Status: **complete for the static parity classes; mechanic values continue in R4** (each GameTest
asserts the 1.12.2 reference numbers it covers). Upstream reference: TeamMFR/MineFantasyReforged `5768781`.
No code changed in R3; remediation is R5.

## 1. Method
| Area | How | Result |
|---|---|---|
| Registry | `tools/inventory.py`: every 1.12.2 item model and blockstate (= its registry names, including generated ones) through the rename table; every unmatched name classified in `audit/inventory/parity_review.csv` | 742 names: 609 present, 9 renamed in the rename table, 124 unmatched, **0 open** (111 model variants or unused assets, 4 renamed in the port, 3 one item with a length setting, 4 lang-only names never registered, 1 dropped on purpose, 1 tool-type name) |
| Config | every `config.get(...)` of the 14 1.12.2 config classes (218 options) matched against the port's options, defaults compared | 2 options 1.12.2 never read (iron→pig iron, arrow deflect modifier); worldgen and minotaur spawn options moved to datapack worldgen (documented, M9c); the 7 `Item_Registry` lists: only armour weights and food stats have a port equivalent (**R3-01**); every matched default equal (the two apparent differences are 1.12.2 options sharing a name) |
| Recipes | every 1.12.2 recipe file (13 types, 992 files) against the port's data | renamed slab recipes and the duplicate fence salvages (MFR-023) accounted for; **flint and steel salvage missing (R3-02)** |
| Network | `toNetwork`/`fromNetwork` and packet `encode`/`decode` compared field by field (12 serializers, 7 packets, SmithingData sync) | symmetric; R4 adds a round-trip GameTest per serializer |
| Persistence | every save/load pair (block entities, entities, capabilities): keys written vs keys read | 32 pairs, all symmetric |
| Data on clients | which reload-listener data the client uses: smithing data and Farmer's Delight data are synced; armour weights are not (**R3-03**); random drops and food stats are server-only (correct) | |
| Player data | death clone, respawn, login, dimension change | research and skills always persist; stamina only through dimension changes; fat, eat delay, repeat foods always (1.12.2 persistence, MFR-009) |
| Code hygiene | TODO/FIXME, console output, swallowed exceptions, reflection | no TODOs, no console output; reflection uses SRG names; one silent reflection failure (**R3-04**) |
| Open post-port items | MFR-024, MFR-025 | decisions below |

## 2. Findings
| ID | Class | Severity | Finding | Proposed remediation (R5) |
|---|---|---|---|---|
| R3-01 | limitation (parity) | Medium | 1.12.2's `Item_Registry` config let pack makers make other mods' items count as **crafting tools** (type, tier, efficiency), give other weapons and projectiles **damage-type ratios**, set **hoe** values and **stone-pick overrides**. The port has the armour-weight and food-stat equivalents only, so for example Farmer's Delight's own knives cannot be used at the tanning rack. | Datapack data maps in the existing style: `crafter_tools` (item or tag → tool type, tier, efficiency; read by `ToolHelper` after MFR's own tools) and `damage_ratios` (item, tag or entity type → cutting/blunt/piercing). No files shipped by default, so no gameplay change. Hoe values and stone-pick overrides are covered by vanilla tool tiers and block tags in 1.20.1: documented, not ported. |
| R3-02 | defect (data) | Low | Salvaging a flint and steel gives nothing: the two 1.12.2 salvage recipes depended on a config condition the converter skipped. | Two conditioned salvage recipes with the port's existing `minefantasyreforged:config` condition: the anvil-made version (2 steel bars, coal, flint) when vanilla's recipe is removed (default), iron ingot and flint otherwise. |
| R3-03 | defect (client display) | Low | Armour weights for other mods' and vanilla armour are loaded only on the server; on a dedicated server, clients show no weight class for that armour in tooltips. Movement and stamina are computed on the server and are correct. | Send the armour-weight data on datapack sync, as smithing data already is. |
| R3-04 | defensive | Low | Saved arrows silently turn off if the reflective `AbstractArrow.getPickupItem` lookup fails. | Log once when it fails. |
| MFR-024 | defensive | Low | `PlayerData.get` falls back to an unattached object; the provider's `LazyOptional` is never invalidated. | Invalidate on capability invalidation; log the fallback once. GameTest for death and dimension change (R4). |
| MFR-025 | limitation | Medium | Materials are read from the jar and the config folder on each side, not synced, not datapack-driven. | Keep for 1.0 and document (server and client need the same material files; tints and tooltip stats otherwise differ; server results are always right). A login sync would be an architecture change; not proposed for 1.0. |
| R1-04 | claim | Low | `mods.toml` accepts Forge `[47,)`; only 47.3.0 is built and tested. | Narrow to `[47.3,)`. |

Nothing in R3 needs a gameplay, balance or progression change. R3-01 restores a 1.12.2 extension point in the
datapack form the port already uses for armour weights and food stats; with no default files it changes no behaviour.

## 3. Carried into R4
Mechanic values are verified where they act: the GameTests for heating, anvil work, manual crafting, multiblocks,
combat and damage classes, stamina and persistence assert the 1.12.2 numbers from the upstream source (cited per test).
A mismatch found that way is an R3 finding and goes to the register before any change.
