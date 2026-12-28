# Ponder coverage matrix

Status: **in progress (milestone RP).** RP.2 written: all P1 scenes exist (10 storyboards); P2/P3 follow in RP.3. Ponder is listed as supported once the RP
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
| Heating | `forge_heating`: fuel, lighting, heat steps 1–3, metal in, tongs, burns without Blacksmith Attire | stone forge | P1 | ✅ written (RP.1 pilot) |
| Heating | `forge_metal`: twice the fuel, lit while powered, out when the signal stops, bellows to 2x | metal forge | P1 | ✅ written (RP.2) |
| Primitive crafting | `stone_age`: sharp rocks from stone, sticks and vines from leaves, first tools and dry rocks, a firepit fuelled and lit with dry rocks | sharp rock, dry rocks, firepit | P1 | ✅ written (RP.2) |
| Research | `research_bench`: artefact in, study clicks, bookshelves, artefact counts and prerequisites, talismans, free space above | research bench | P1 | ✅ written (RP.2) |
| Bellows | `bellows`: placement, pumping by click or jump, 1.5x / 2x, neighbours, through one solid block | bellows, both forges | P1 | ✅ written (RP.2) |
| Anvil, hammering, forging | `anvil`: tiers, workable heat, tongs and grid, hammer clicks and the quality marker, hammer tier, upsetting, hot results | all anvils, stone hammer | P1 | ✅ written (RP.2) |
| Quenching | `quenching`: filling, quenching with tongs without damage, the hardcore quench costs | trough, stone tongs | P1 | ✅ written (RP.2) |
| Blacksmithing loop | `bloomery`: ore and carbon, lit under open sky, the bloom hammered into hot bars, then forge → anvil → trough (each step has its own scene) | bloomery | P1 | ✅ written (RP.2) |
| Crucible and alloys | `crucible`: heat from below, ratios, pouring into an ingot mould, the fireclay crucible's firebrick walls | stone and fireclay crucibles, ingot mould | P1 | ✅ written (RP.2) |
| Blast furnace | `blast_furnace`: heater and chamber layout, carbon and input, blast fuel, a result per chamber each minute, the fire burst, smoke and chimney | blast heater, blast chamber | P1 | ✅ written (RP.2) |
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

"Written" means the storyboard, layout and texts exist and pass preflight check P; playback is checked in RP.4.
Each scene gets the functional checks PF-1 to PF-7 (`docs/TEST_MATRIX.md`). PF-2 (layout), PF-3 (states the block
really has) and PF-4 (texts) are also checked offline by preflight check P. The visual review happens once, after
all scenes exist (RP.4).
