# Ponder coverage matrix

Status: **in progress (milestone RP).** One scene exists (RP.1 pilot). Ponder is listed as supported once the RP
checkpoint has passed.

Every functional system has a scene, or a written reason why it doesn't need one. Scenes show the physical process;
JEI already shows what a recipe needs. Each scene shows only what the blocks really do, checked against the
post-R5 gameplay (PF-7 in `docs/TEST_MATRIX.md`). Priority: P1 core progression, P2 supporting, P3 optional
(plan: `docs/audits/PONDER_FEASIBILITY.md` §4, RP.2 = P1, RP.3 = P2/P3).

How a scene is made: a storyboard method under `src/main/java/minefantasy/mfr/compat/ponder/scenes/`, registered in
`MFRPonderScenes` under the items that open it. Its layout goes in `tools/ponder_schematics.py`, which generates
`assets/minefantasyreforged/ponder/<scene>.nbt`. Texts are written in the method; `tools/convert_assets.py`
copies them into `en_us.json`. `tools/preflight.py` check P verifies all of it.

| Area | Scene(s) | Opened from | Priority | Status |
|---|---|---|---|---|
| Heating | `forge_heating`: fuel, lighting, heat steps 1–3, metal in, tongs, burns without Blacksmith Attire | stone forge | P1 | ✅ implemented (RP.1 pilot), runtime check in RP.4 |
| Heating | advanced forge: lit and kept burning by redstone | metal forge | P1 | RP.2 |
| Primitive crafting | stone-age start: sharp rocks, stone anvil, first tools, dry rocks lighting a firepit | stone anvil, firepit, sharp rock, dry rocks | P1 | RP.2 |
| Research | research bench: book, researching, unlocking | research bench | P1 | RP.2 |
| Bellows | bellows facing the forge, raising heat | bellows | P1 | RP.2 |
| Anvil, hammering, forging | anvil tiers, plan, hot metal, hammer strikes, quality | anvils, hammers | P1 | RP.2 |
| Quenching | trough, quenching hot items | troughs | P1 | RP.2 |
| Blacksmithing loop | ore → bloomery → bar → heat → anvil → quench | bloomery | P1 | RP.2 |
| Crucible and alloys | crucible on a heat source, ratios, pouring | crucibles | P1 | RP.2 |
| Blast furnace | chamber stack, heater, chimney, carbon and fuel | blast chamber, blast heater | P1 | RP.2 |
| Furnaces | big furnace: heater under the furnace, fuel, smelting | furnace heater, big furnace | P2 | RP.3 |
| Multiblocks and smoke | chimney shapes and smoke extraction | chimneys | P2 | RP.3 |
| Carpentry | carpenter bench, tool and tier needs | carpenter bench | P2 | RP.3 |
| Leatherworking and tanning | hide on the tanning rack (three tiers), tool use | tanning racks | P2 | RP.3 |
| Cooking | stove, oven, firepit, kitchen bench, quern; placed cakes and pies | stove, oven, kitchen benches, quern | P2 | RP.3 |
| Repair | repair kits on damaged gear | repair kits | P2 | RP.3 |
| Workstations | salvage bench, crossbow bench, bomb bench and press | those benches | P3 | RP.3 |
| Storage | racks, component piles, the persistent flag | racks, piles | P3 | RP.3 |
| Cogwork armour | holder, assembly, fuel | cogwork holder | P3 | RP.3 |
| Tools | no scene: tool use is shown inside the anvil, carpentry and tanning scenes | — | — | reason recorded |
| Modular equipment | no scene: material composition is an item property, shown by JEI's material subtypes and the tooltips | — | — | reason recorded |

Each scene gets the functional checks PF-1 to PF-7 (`docs/TEST_MATRIX.md`). PF-2 (layout), PF-3 (states the block
really has) and PF-4 (texts) are also checked offline by preflight check P. The visual review happens once, after
all scenes exist (RP.4).
