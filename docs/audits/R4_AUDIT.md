# R4 audit: automated regression testing

Date: 2026-12-27. Status: **in progress**: infrastructure and the first suites written and compiled offline; first
device run (V2) pending. No gameplay code changed.

## 1. Infrastructure (D-R4-05, D-R4-06)
| Part | What |
|---|---|
| `src/gametest` | GameTests, generated 1.12.2 reference data and fixtures; part of the development mod only (Forge runs), never in the release jar (`verifyReleaseJar` checks it) |
| `tools/gametest/gen_structures.py` | writes the empty structure templates (`empty` 5×5×5, `empty_large` 9×9×9) deterministically |
| `tools/gametest/gen_upstream_reference.py` | generates `reference/UpstreamMaterials.java` from the pinned 1.12.2 material files, applying the 1.12.2 factory rules |
| `Gt` helper | `[mfr-gt]` log markers; `pending()` for `r5_*` regression tests (optional, "R5-PENDING" until fixed, "R5-PENDING-PASSES" afterwards) |
| `gradlew runGameTestServer` | dedicated test server, namespace `minefantasyreforged`; exit code = failed required tests |
| Verification script, check V2 | runs the GameTest server in the clean clone, classifies: required failures and optional failures other than R5-PENDING are unexpected (FAIL); R5-PENDING failures are expected; an `r5_` test that passes is flagged (WARN: make it required) |
| Offline pre-check | compiles `src/gametest` against the same jars as `src/main` |

## 2. First suites (written; see the test matrix for the list)
Round trips (all MineFantasy recipes through their network serializers; all MineFantasy block entities through save and
load), material parity (64 metals and woods, every property and the derived values), heating thresholds (every metal
bar), config defaults (77 options), skills (XP curve for levels 1-100, weapon modifier, persistence through death and
dimension change), and regression tests for R3-01 (two), R3-02, R3-03 and R4-01.

Offline pre-validation of the expectations (so the first run does not ask for avoidable repeats): the port's material
files run through a simulation of the port's loader match the 1.12.2 reference in all 64 materials; the 77 config
defaults match statically. The block-entity round trip and the recipe round trip can only be judged by running them.

## 3. Finding R4-01: skill XP carries over several levels
1.12.2 `Skill.addXP` (constants/Skill.java): when XP reaches the bar's maximum, the skill gains **one** level and keeps
the surplus in the bar; when XP drops below zero it loses **one** level; at the maximum level the call does nothing.
The port's `SkillProgress.add` loops: one large grant can raise several levels at once, and negative XP at level 100
lowers the level. Over many gains the total progression is the same (1.12.2 levels up again on the next gain while the
surplus stays above the next bar), but a single large grant (skill books, high-XP recipes) levels faster in the port.

Proposed R5 fix: restore the 1.12.2 rule (one level per call; no change at the maximum). It restores original
progression behaviour; because it touches progression it is listed for the maintainer before R5 applies it.
Regression test: `SkillTests.r5_addXpOneLevelPerCall`.

## 4. Material synchronization investigation (MFR-025, D-R4-03)
**What the client uses.** 23 files read materials; the client-side uses are: item colours (tints), item names and
tooltips (material name, tier, weight, protection, sharpness), rarity colour, the durability bar (maximum damage is
computed from the head and haft materials), attack damage and speed shown in tooltips, armour ratings and weights in
tooltips, heat stages and colours, block-entity renderers (storage, components, cogwork), the research book's recipe
pages, JEI's material subtypes and heating category, and the creative tab's per-material entries. So the client needs
every defining property; nothing material-related is server-only, and the ingredient (`materialIngredient`) is needed
too (it identifies raw materials such as ingots in tooltips and JEI).

**How it would sync.** As the smithing data already does: the server reads the materials (reload listener), and on
`OnDatapackSyncEvent` (login and `/reload`) sends one packet with all materials; the client replaces its table. When the
client leaves a server it restores the built-in set (`ClientPlayerNetworkEvent.LoggingOut`). In single player the client
and the integrated server share the table; the packet then sets equal values (as with smithing data).

**Registry and saves.** Materials are not registry entries: items keep the material's name in their NBT and look it up.
So no registry change, no save-format change; existing items pick up changed definitions immediately, and a removed
material falls back to the "none" material as it does today. Materials are only loaded at mod construction today;
nothing in registration depends on them, so moving the load to a reload listener changes no registration.

**Points R5 must handle.**
1. The creative tab and JEI's material subtypes are built from the material table; the sync must arrive before JEI
   reloads (the smithing-data packet already meets that order) and the creative tab contents must be rebuilt after a
   sync.
2. The config-folder source (`config/minefantasyreforged/custom/materials`) and `materials.disabled` stay as extra
   sources on the server for existing setups.
3. Packet handling on the main thread (the smithing-data handler currently assigns its lists on the network thread:
   finding R4-02 below; fixed together).

**Verdict:** an extension of the existing sync architecture, no persistence risk: included in R5 (D-R4-03). Tests:
GameTests for the server side (datapack material added, overridden, removed, `/reload`); the scripted multiplayer check
(V10) for the client side (tooltip and colour of a server-defined material, restore after disconnect).

## 5. Other observations
| ID | Class | Severity | Observation | Plan |
|---|---|---|---|---|
| R4-02 | defensive | Low | `SmithingData.SyncPacket.handle` replaces the client's lists on the network thread instead of the client thread (`enqueueWork`). | R5, with the material sync |
| — | note | — | Wood craft time: 1.12.2 read `craft_time_modifier` as an integer before multiplying by 4; the port reads a float. Equal for every shipped wood (all whole numbers); a datapack wood with a fraction keeps it in the port. | accepted; documented in the datapack docs (R6) |

## 6. Next in R4
Mechanics suites (heating, anvil, stations, crucible/alloys, furnaces and multiblocks, tanning, combat and damage types,
stamina), interruption and boundary cases, duplication regressions, config changes, datapack additions/overrides,
MFR-024, optional-dependency isolation, multiplayer sync (V10), the production-jar dedicated server (V3) and client
start (V4).
