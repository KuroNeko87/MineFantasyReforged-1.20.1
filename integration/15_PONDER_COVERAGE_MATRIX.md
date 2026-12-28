# Ponder coverage matrix

Status: **complete (milestone RP closed, D-RP-03).** Every area has its scenes, 23 storyboards in all. Each one is verified by the automated playback check (P-scenes) and the visual review. Ponder is listed as supported once the RP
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
| Heating | `forge_heating`: fuel, lighting, heat steps 1–3, metal in, tongs, burns without Blacksmith Attire | stone forge | P1 | ✅ verified |
| Heating | `forge_metal`: twice the fuel, lit while powered, out when the signal stops, bellows to 2x | metal forge | P1 | ✅ verified |
| Primitive crafting | `stone_age`: sharp rocks from stone, sticks and vines from leaves, first tools and dry rocks, a firepit fuelled and lit with dry rocks | sharp rock, dry rocks, firepit | P1 | ✅ verified |
| Research | `research_bench`: artefact in, study clicks, bookshelves, artefact counts and prerequisites, talismans, free space above | research bench | P1 | ✅ verified |
| Bellows | `bellows`: placement, pumping by click or jump, 1.5x / 2x, neighbours, through one solid block | bellows, both forges | P1 | ✅ verified |
| Anvil, hammering, forging | `anvil`: tiers, workable heat, tongs and grid, hammer clicks and the quality marker, hammer tier, upsetting, hot results | all anvils, stone hammer | P1 | ✅ verified |
| Quenching | `quenching`: filling, quenching with tongs without damage, the hardcore quench costs | trough, stone tongs | P1 | ✅ verified |
| Blacksmithing loop | `bloomery`: ore and carbon, lit under open sky, the bloom hammered into hot bars, then forge → anvil → trough (each step has its own scene) | bloomery | P1 | ✅ verified |
| Crucible and alloys | `crucible`: heat from below, ratios, pouring into an ingot mould, the fireclay crucible's firebrick walls | stone and fireclay crucibles, ingot mould | P1 | ✅ verified |
| Blast furnace | `blast_furnace`: heater and chamber layout, carbon and input, blast fuel, a result per chamber each minute, the fire burst, smoke and chimney | blast heater, blast chamber | P1 | ✅ verified |
| Furnaces | `big_furnace`: heater fuel, four items at once, no food, the walls, front and firebrick top, bellows | furnace heater, furnace | P2 | ✅ verified |
| Multiblocks and smoke | `chimneys`: indoor smoke and sickness, extractor beside or above, capacities, venting at the top, pipes, overfull chimneys | all chimneys, smoke pipe | P2 | ✅ verified |
| Carpentry | `carpenter`: opening, the 4x4 grid, the recipe's tool or bare hand on the top, side slots, free space above | carpenter bench | P2 | ✅ verified |
| Leatherworking and tanning | `tanning`: hanging a hide, knife or shears, tool tier, the shabby rack breaking, the advanced rack's lever | three racks, hides | P2 | ✅ verified |
| Cooking | `cooking` (stove and oven on a forge or firepit, heat ranges, burning), `kitchen_bench` (dirt and the wash cloth; cakes, pies and cheese cut with a knife), `quern` (pots, quarter turns) | stove, oven, kitchen benches, cakes, pies, cheese, wash cloth, quern | P2 | ✅ verified |
| Repair | `repair_kit`: tries, amounts mended, kits used up, enchanted items | three repair kits | P2 | ✅ verified |
| Workstations | `salvage`, `crossbow_bench`, `bomb_bench` (with the press) | those benches | P3 | ✅ verified |
| Storage | `storage`: tool rack hooks and long weapons, piles and the persistent flag, crate, provisions and ammunition boxes | rack, boxes, persistent flag | P3 | ✅ verified |
| Cogwork armour | `cogwork`: frame holder, assembly with a spanner, refined fuel, bolting plating on and off | frame, suit blocks, pulley, plating | P3 | ✅ verified |
| Tools | no scene: tool use is shown inside the anvil, carpentry and tanning scenes | — | — | reason recorded |
| Modular equipment | no scene: material composition is an item property, shown by JEI's material subtypes and the tooltips | — | — | reason recorded |

"Written" means the storyboard, layout and texts exist and pass preflight check P; playback is checked in RP.4.
Each scene gets the functional checks PF-1 to PF-7 (`docs/TEST_MATRIX.md`). PF-2 (layout), PF-3 (states the block
really has) and PF-4 (texts) are also checked offline by preflight check P. The visual review happens once, after
all scenes exist (RP.4).
