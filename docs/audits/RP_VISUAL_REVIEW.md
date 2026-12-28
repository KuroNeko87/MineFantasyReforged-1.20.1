# RP visual review (the last RP step)

Status: **done, all OK** (2026-12-28). This is a single manual session in which the maintainer looks at every scene. The automated checks
(run 20261228-010800, `RP_AUDIT.md` §9) already proved several things: every scene is registered, every layout matches
real blocks and properties, every scene plays to its end without errors, and every text exists. This session covers
what only a person can judge: how the scenes look and read, navigation (PF-5), resource reload (PF-6), the language
fallback (PF-4), JEI and Ponder together (PC-6), and the scenes with Create installed (PC-2 on the client, RP-01).

Expected time: about 45 minutes. Results go into the table below. Each scene is marked OK, or gets a short note (what,
where, at which text).

## Setup
1. Make a fresh instance: Minecraft 1.20.1 with Forge 47.3.0. Add two jars:
   - the release jar from `verification/20261228-010800/minefantasyreforged-1.20.1-1.0.0-beta.1.jar`. After the scene
     change below, use the jar from a fresh `gradlew build` instead (`build/libs/minefantasyreforged-1.20.1-1.0.0-beta.1.jar`);
   - JEI 15.20.0.130 for Forge.

   Nothing else is needed, since Ponder and Flywheel come inside the jar.
2. Create a creative world.
3. To open a scene, hover over the item in the inventory or in JEI and hold Ponder's key (W by default). The scene
   list on the left shows every scene for that item.
4. For the Create part, add Create 6.0.8 to the same instance later. `gradlew fetchPonderLibs` puts it in
   `build/ponder-libs/create-8amzvn9x.jar`.

## Per scene
For each scene, check:
- **Layout:** the blocks look right and face sensibly. The front faces the viewer where it matters. Nothing floats unless the scene builds it up step by step.
- **Animations:** the state changes the text describes are visible (lit, heat, bloom, fire, water, slices).
- **Texts:** readable, no raw `minefantasyreforged.ponder…` keys, pointing at the right place, shown long enough to read, no typos.
- **Icons:** the control icons show the right item and click.

| Scene | Open from | Watch especially | Result |
|---|---|---|---|
| forge_heating | Stone Forge | lit and heat steps 1 to 3; the red burn warning | |
| forge_metal | Advanced Forge | the lever turning it on and off | |
| bellows | Bellows (also both forges) | the bellows facing the forge; flames on each pump | |
| stone_age | Sharp Rock, Dry Rocks, Firepit | stone and leaves breaking, the dropped items; the firepit's fuel, then fire | |
| research_bench | Research Bench | the bench's facing; where the bookshelves stand | |
| anvil | any anvil, Stone Hammer | the anvil glowing while hot metal is on it | |
| quenching | Trough, Stone Tongs | the water level rising | |
| bloomery | Bloomery | the bloom state (glow); the hot bar popping out | |
| crucible | Stone and Fireclay Crucible, Ingot Mould | both crucibles turning active; the firebrick ring | |
| blast_furnace | Blast Heater, Blast Chamber | the build-up order; the fire bursting out of the sides | |
| big_furnace | Furnace Heater, Furnace | **the front (open side) faces the viewer**, burning state | |
| chimneys | any chimney, Smoke Pipe | the smoke rising from the top; how the pipes join | |
| carpenter | Carpenter Bench | the bench's facing | |
| tanning | the three tanning racks, hides | the three racks side by side | |
| repair_kit | the three repair kits | the three kits side by side | |
| cooking | Stove, Oven | the stove on the forge, the oven on the firepit (the stand) | |
| kitchen_bench | Kitchen Benches, cakes, pies, cheese, Wash Cloth | the cake losing slices | |
| quern | Quern | — | |
| salvage | Salvage Station | the sword lying on top | |
| crossbow_bench | Crossbow Bench | — | |
| bomb_bench | Bomb Bench, Bomb Press | the press sitting on the table | |
| storage | Tool Rack, boxes, Persistent Flag | **the rack hanging on the wall facing out**; the pile of iron bars; the crate | |
| cogwork | Frame Block, suit blocks, Cogwork Pulley, Cogwork Plating | the frame gantry; **after the spanner, a suit stands where the three blocks were** (added after the checkpoint run) | |

## Across scenes
| Check | How | Result |
|---|---|---|
| PF-5 navigation | Open the Stone Forge: forge_heating and bellows are both listed; switch between them. Use the keyframe jumps in a long scene (anvil). Go back and forward between scenes. | |
| PF-6 reload | Press F3+T, then open two scenes again (forge_heating, storage): texts and blocks are still right. | |
| PF-4 language fallback | Switch to another language (e.g. Deutsch) and open a scene: the English texts show, not keys. Switch back. | |
| PC-6 JEI + Ponder | In JEI, look up the Stone Forge's recipes, then hold W over it in JEI: both work. | |
| Switch off | In `minefantasyreforged-client.toml` set `[compat] ponder = false`, then restart: holding W over the Stone Forge shows no MineFantasy scenes, and nothing else changes. Set it back. | |
| Create (PC-2, RP-01) | Add Create 6.0.8 and restart. Open a Create scene (cogwheel) and three MineFantasy scenes (forge_heating, crucible, cogwork): all work. The log shows no errors. | |
| Log | Look through `logs/latest.log` for errors or warnings mentioning ponder, flywheel or minefantasyreforged. | |

## Result
2026-12-28: the maintainer reports **all OK**. Every scene and every cross-scene check passed with the jar built after
the cogwork change, including the Create 6.0.8 check (Create's Flywheel 1.0.5, RP-01). There are no notes and no fixes.
The README lists Ponder as supported, and RP is closed (D-RP-03).
