# MineFantasy Reforged: 1.20.1 port

Unofficial port of [MineFantasy Reforged](https://github.com/TeamMFR/MineFantasyReforged) (1.12.2, v0.3.9) to
Minecraft 1.20.1 / Forge 47. GPL-3.0, same as the original. Original authors: AnonymousProductions (MineFantasy 2),
TeamMFR (Reforged). Mod id stays `minefantasyreforged`, Java package stays `minefantasy.mfr`.

This file records every porting decision and difference from 1.12.2. The milestone entries further down are a
chronological log: a "Not yet" in an early milestone is often done in a later one (search for the feature). What is
still missing is listed in `integration/18_KNOWN_LIMITATIONS.md` and `docs/ISSUE_REGISTER.md`; the release work after
R1 is recorded in `docs/` (status, decisions, issues, tests and audits).

## Build / run
- JDK 17 in `JAVA_HOME` (Gradle detects or downloads no other JDK). See [CONTRIBUTING.md](CONTRIBUTING.md).
- `gradlew runClient` starts a dev client; `gradlew build` puts the jar in `build/libs/`.

## Assets
Textures, lang files and the material/recipe JSON come from the 1.12.2 repo; block/item models, blockstates, loot
tables, tags, worldgen and vanilla recipes are generated:

    python tools/convert_assets.py <path to MineFantasyReforged 1.12.2 checkout>

The converter renames `textures/blocks` -> `textures/block` and `textures/items` -> `textures/item` (1.20.1 only stitches
those folders into the atlas) and turns the `.lang` files into JSON with the new translation keys.

## Design decisions (all milestones)
- **Custom materials stay NBT-based**, exactly like 1.12.2: one `bar`, `plate`, `metal_hunk`, `timber`... item, with the
  material in `mf_custom_materials.main_material` (and `haft_material` for tools). Materials are loaded from
  `assets/minefantasyreforged/materials/<modid>/{metal,wood,leather}_types.json` of every loaded mod, plus
  `config/minefantasyreforged/custom/materials/`, before registration. Ingredients use 1.20 JSON (tags instead of the
  ore dictionary). Other mods (or a resource pack) can add materials, e.g. the Metallurgy port's metals (M9a).
- **Vanilla parity** (same choices as the Metallurgy port): vanilla copper ingot/ore/raw copper/copper block replace the
  MFR ones; iron/gold/copper raw ores are the vanilla raw items; MFR's tin, silver and tungsten ores drop `raw_tin`,
  `raw_silver`, `raw_tungsten` (formerly `ore_tin`... items). Fortune works, silk touch gives the ore.
- **Recipe registries become datapack recipe types.** The 1.12.2 runtime registries (anvil, carpenter, kitchen bench,
  bloomery, crucible/alloy, big furnace, blast furnace, quern, tanner, roast, salvage, special, transformation) become
  `minefantasyreforged:<type>` recipes in `data/minefantasyreforged/recipes/<type>/`, converted from
  `registry/recipes_mfr`. Nothing is ever added to a synced registry at runtime (see issue #76).
- **Knowledge/research** (skills, research points, the research book) becomes a player capability synced over a
  `minefantasyreforged:main` channel.
- Config moves to Forge TOML (`config/minefantasyreforged-common.toml` etc.). Worldgen is data driven: override any
  `data/minefantasyreforged/worldgen/...` or `forge/biome_modifier` file with a datapack instead of using a config.
- **Connected textures are optional.** Framed glass (block and pane) joins seamlessly when **Athena** (or CTM Reborn)
  or **CTM** is installed; without either mod it looks exactly as before. Athena reads the `athena:loader` data that
  sits next to `variants`/`multipart` in the blockstate file; CTM reads `framed_glass.png.mcmeta` and the 2x2 sheet
  `block/ctm/framed_glass_ctm.png`. The converter (`gen_connected_textures`) builds the variants from the bordered
  texture. The window is left out: its 1px frame plus the neighbour's makes the same 2px bar as its crossbars, so a
  wall of windows already tiles as one lattice. Window and framed glass are `GlassBlock`s so touching faces are hidden.
- CodeChickenLib and MixinBooter are dropped: everything is vanilla rendering and Forge events (the port uses no Mixins).
- 1.12.2 integrations with mods that don't exist on 1.20.1 (Thaumcraft, Astral Sorcery, Atum...) are not ported.

## Intentional differences from 1.12.2 (decided during the R4 parity audit)
- **Wood craft-time modifiers keep their fractions** (D-R4-10): 1.12.2 rounded `craft_time_modifier × 4` down to a
  whole number; the port keeps the exact value.
- **Blast furnace results without a crucible under the heater** (R4-07, D-R4-21): with Hardcore Ingots on (the
  default) 1 result in 3 is dropped and the rest lost, as in 1.12.2. With it off, every result is dropped next to the
  heater; 1.12.2 destroyed them.
- **Big furnace without its heater** (R4-08, D-R4-21): the furnace's heat falls to 0 and stops there. 1.12.2 let it
  fall without limit and kept adding the negative heat to the progress, so a furnace that had lost its heater for a
  while stalled long after the heater was restored.
- **Flint and steel salvage** (R3-02, D-R5-03): 1.12.2 had two salvage recipes with the same input and condition, of
  which only one could match; the port keeps the MineFantasy one (2 steel bars, flint, coal).
- **Materials come from the server** (MFR-025, D-R5-01): 1.12.2 read material files on each side separately. The port's
  server also reads datapacks (`data/<namespace>/minefantasyreforged/materials/`) and sends its table to clients;
  the config folder and the jars' `assets/minefantasyreforged/materials/` folders keep working as before.

## Upstream issues
- #76 roast recipes added to a synced registry at runtime -> fixed by design: roast/stove recipes are datapack recipes,
  and "cook any vanilla food on the stove" uses the vanilla smelting/campfire recipe lookup at runtime without
  registering anything (M6).
- #55 hammer held on anvil/carpenter acts like an autoclicker (only with Astral Sorcery, which isn't on 1.20.1). The
  port rate limits strikes server side: a bench counts at most one hit every 3 ticks (M3).
- #50 JEI RAM spike: caused by registering every item x every material as separate JEI subtypes and recipes. The port
  registers one subtype interpreter per material item and builds material recipes lazily (M9).
- #49 crossbow string z-fighting / invisible held item while scoped: crossbow rendering is rewritten for 1.20.1 (M7).

## Milestones
- [x] M1: foundation (built and tested). Build, mod class, configs, custom
      material system (20 metals, 16 woods incl. new mangrove/cherry/bamboo/crimson/warped, 4 leathers; NBT helpers,
      tint, rarity, tooltips with tier/weight/workable temperature), ingots, the NBT material components (bar, plates,
      meshes, hunk, arrowheads, timber, cut timber, timber pane), raw tin/silver/tungsten, ~60 crafting materials,
      ores (tin, silver, tungsten, mythic, kaolinite, nitre, sulfur, borax, clay, rich coal), limestone, building blocks
      (roads with Speed I, mud/cobble/limestone bricks, firebrick, thatch, clay walls, window/framed glass + panes,
      reinforced and mythic stone, 6 metal bars, 13 storage blocks, refined/nailed planks), yew/ironbark/ebony logs,
      leaves, saplings and planks, worldgen for all ores + the three trees, the timber recipe, 75 converted 1.12.2
      recipes, tags, loot tables, 4 creative tabs, en_us/ru_ru/zh_cn.
      Notes and changes vs 1.12.2:
      - `hardcoreIngots` (default on, as in 1.12.2) means raw ores do NOT smelt in a furnace: they need the bloomery
        (M4). Turn it off in `minefantasyreforged-common.toml` to smelt raw ores into bars meanwhile. Vanilla iron/gold/
        copper smelting follows the same switch (it gives MFR bars when off).
      - New: bars convert 1:1 to and from ingots in a crafting grid, so vanilla recipes that need iron ingots still
        work. Iron/gold only convert bar -> ingot (a single iron/gold ingot already crafts nuggets).
      - Tin/silver ores drop raw ores (vanilla parity); 1.12.2 dropped the ore block. MFR copper ore is vanilla copper.
      - Ores keep their 1.12.2 Y ranges and can also replace deepslate (mythic ore sits at y 4-6, inside the
        deepslate transition). They have no deepslate-textured variants yet.
      - Trees use vanilla's fancy (big oak) trunk/foliage placers, which is what 1.12.2's WorldGenMFTree was. They
        are as rare as before (1 per 1000/667/2000 chunks), filtered by biome temperature/downfall through the
        `minefantasyreforged:climate` placement filter.
      - The vanilla stick recipe is removed like in 1.12.2: planks -> timber (2 planks stacked) -> sticks.
      - Moved to later milestones: random stone drops (handpick/trowel, M5), berry bushes (M6), ancient jewels (M2),
        hot items/moulds (M3/M4), crossbow and bomb parts (M7). `tools/skipped_recipes.txt` lists the 1.12.2 recipes
        that wait for items from later milestones.
      - `python tools/check_assets.py` verifies that every model/texture/loot/recipe/tag reference resolves.
- [x] M2: knowledge & skills (built and tested). Player capability with the five skills (XP curve, levelSpeed
      and levelUpDifficulty configs, level-up chime + chat message, `LevelUpEvent` on the Forge bus), research and
      artefact progress, kept through death and synced to the client. The research book (given on first join, like
      1.12.2) opens the research tree: six tabs, drag/zoom, skill panel, purchase dialog for "easy" entries and perks,
      and the two-page entry book with text, image, crafting and smelting pages. Research bench (block, inventory,
      menu, study clicks, talismans, +10% per bookshelf within 8 blocks), skill books (+XP / max), ancient jewels.
      `/mfr skill get|set|xp`, `/mfr research unlock|lock|list` (`all` works), `/mfr edit material` (aliases /mf,
      /minefantasy). Mythic ore now uses its own hum sound; all 37 1.12.2 sounds are in sounds.json.
      Notes and changes vs 1.12.2:
      - The research tree is data: `assets/minefantasyreforged/knowledge/<modid>/*.json`, converted from
        MineFantasyKnowledgeList + KnowledgePageRegistry (153 entries, 801 pages). Other mods can add entries the same
        way. Pages for recipe types that aren't ported yet (anvil, carpenter, kitchen bench, bloomery, crucible, blast
        furnace, quern, tanner, roast) are kept in the JSON and appear automatically when their milestone adds the
        page renderer. Config-dependent pages (hardcore ingots, stone age...) carry their condition.
      - Artefacts are item tags `minefantasyreforged:artefacts/<research>` (1.12.2: "Artefact-<research>" ore dict),
        so datapacks can change what teaches what. Each item still counts once per research.
      - 1.12.2 quirk kept on purpose: entries whose parent was declared later in the Java file had no parent at runtime
        (bloomery, thatch, ...). Giving them their intended parent would lock entries that are free in 1.12.2.
      - The research bench, research book recipe and skill books are carpenter recipes, so in survival they come with
        M3. Meanwhile: creative tabs, `/give`, or `/mfr research ...` for testing.
      - Skills only gain XP from skill books and commands until the crafting stations (M3+) and combat (M5) are ported.
- [x] M3: smithing core (built and tested).
      - Heat: hot items keep the real item in NBT (1.12.2 keys), show its name, tooltip and model glowing with the
        heat, cool in the inventory (1/4 s), faster on the ground and at once in water. Bars, hunks and ingots must
        be hot and between their workable and unstable temperatures to be worked; the temperatures come from the
        metal's melting point. Hot items burn you in the inventory and can't be picked up by hand (config `hotBurn`):
        use tongs, which grab from the forge, anvil output and the ground, place back on the forge/anvil, and quench
        in a trough (no damage) or water (25%, the source block is used up; cauldron 10%, `hardcoreQuench`).
      - Forge (stone, and the redstone-lit metal forge): fuels, temperature creeping to the fire's, shared heat/fuel
        between neighbouring forges (they merge visually), bellows boost to 1.5x/2x, burns players without the
        leather apron, hopper fuel input from above, GUI with fuel and temperature gauges, coal bed renderer.
      - Anvils (stone to red/blue steel) with the 6x4 grid, the hammer minigame (right/left click move the quality
        marker by random amounts, sneak-left-click upsets), superior/inferior/damaged results, hot outputs, tongs,
        project HUD with the quality bar, GUI, items drawn on the anvil.
      - Carpenter bench (4x4, any tool or bare hand, container slots), bellows (animated), wooden trough (wood
        material tint, capacity by wood tier, buckets/bottles, rain, keeps its water when broken).
      - Crafting tools: stone hammer/tongs/knife, bone needle, and metal hammer, heavy hammer, tongs, knife, needle,
        saw, spanner, shears plus wooden spoon and mallet, all with material tier/durability/efficiency. Leather apron.
      - Recipe types `minefantasyreforged:anvil` and `minefantasyreforged:carpenter` (110 converted, the rest wait for
        their items), the `minefantasyreforged:material` ingredient (any bar/timber of a material type), datapack
        forge fuels and heatables (`data/<ns>/minefantasyreforged/forge_fuels|heatables`). Research book anvil and
        carpenter pages now show their recipes. The research bench, research book and skill books are craftable.
      Notes and changes vs 1.12.2:
      - Left-clicking an anvil or carpenter bench with a crafting tool (or in creative) works it without breaking it.
        Hits count at most every 3 ticks per bench (issue #55).
      - The 1.12.2 anvil never called its threshold method (7.5% on normal, a quarter of that on too weak an anvil),
        so every anvil used the 10% default; the port keeps that. The anvil tier is shown but, as in 1.12.2, not
        enforced; a too weak hammer doubles every push.
      - The stone anvil is as tough as cobblestone (1.12.2: hardness 0.6, broke almost at once).
      - Troughs and the leather apron were pulled forward from M6/M5; the apron here has plain leather armour stats.
      - Not yet: ornate/dragonforged special anvil designs (M5), repair kits and component placement blocks (M5).
- [x] M4a: smelting (built and tested).
      - Bloomery: ore on top, carbon below, and the carbon must exactly match (one coal, coke or coal flux per ore, a
        coal block per 9). Light it with flint and steel or a fire charge; under open sky it takes 15 s per ore, then
        glows with a bloom. Hit the bloom with a hammer (left or right click) to knock out hot bars one at a time
        (chance = hammer efficiency / 10); they don't cool on the ground. Skill XP only up to artisanry 20.
        Recipes: copper, tin, silver always; iron and gold only with `hardcoreIngots` (as in 1.12.2). Ores and raw
        ores both work (any `forge:ores/<metal>` or `forge:raw_materials/<metal>`).
      - Crucibles: stone (tier 0), fireclay and advanced/auto (tier 1, must be walled in firebrick or firebrick
        stairs on all four sides), ancient and master ancient (tiers 2/3, unbreakable, need the ring of eight
        eye-filled end portal frames one block below at (+-1, +-3)/(+-3, +-1)). Heat from a forge below (its
        temperature), lava (50) or fire (10). Needs the bronze smelting research to use. With `hardcoreIngots` the
        metal output is locked: right-click with an ingot mould to pour one, then right-click water with the filled
        mould to get the bar and the mould back (the water isn't used up). The auto crucible lets you (and hoppers)
        take the output directly; blocks always come out by hand. A trilogy jewel turns a working ancient crucible into
        the master one. Recipe type `minefantasyreforged:alloy` (13 converted): `ratio` recipes take any multiple of
        the ratio up to `repeat` times, `pattern` recipes are shaped.
      - Smoke and chimneys: hot forges (above 250) and working crucibles indoors give off smoke; a furnace or crucible
        on the forge carries it up a block. Smoke drifts up and poisons whoever breathes it (hunger, then nausea,
        blindness and wither; undead don't care). Chimneys (thin 5, wide 10, extractor 15: also takes smoke from the
        block beside it) vent it upward; smoke pipes carry it sideways and up into chimneys. Overfull chimneys can
        burst (1 in 500).
      - Datapack bloomery carbon (`data/<ns>/minefantasyreforged/carbon`, `{"ingredient": ..., "uses": 1}`) and recipe
        type `minefantasyreforged:bloomery`.
      Notes and changes vs 1.12.2:
      - Left-click with a hammer on a bloomery with a bloom hammers it without breaking the block.
      - Not yet: research book pages for bloomery/alloy recipes (M9 with JEI), the advanced crucible recipe (needs
        engineering tools, M7).
- [x] M4b: furnaces and workstations (built).
      - Big furnace: a heater (burns forge fuel, an eighth of its forge duration, heating up a degree a tick toward
        the fuel's temperature; bellows push it to 1.5x) with a stone furnace on top that smelts four items at once,
        faster the hotter. Both need solid walls on the sides and back (the same block, firebrick or firebrick
        stairs) and an open front; the furnace also needs firebrick on top. The door swings open while the GUI is
        open. MFR recipes (`minefantasyreforged:big_furnace`, ores to bars, iron/gold only with `hardcoreIngots`)
        and any vanilla smelting except food (1.12.2 burnt food here; burnt food comes with M6). Smoke goes out the
        back wall.
      - Blast furnace: a heater (firebrick on its four corners, its four sides open) under a column of up to 16
        chambers (each walled in firebrick). Carbon and ore go in the top chamber and drop one by one into the
        chambers below. The heater burns blast fuel (`data/<ns>/minefantasyreforged/blast_fuels`: coal, charcoal,
        coke, coal dust, coal blocks); every minute each chamber with carbon turns one input into its result
        (`minefantasyreforged:blast_furnace`: prepared iron to pig iron, the weak black/red/blue steel ingots to bars).
        Results go into a crucible under the heater, else onto the ground. Fire bursts out the sides, so keep clear.
        Needs the blast furnace research. Smoke rises through the chambers and needs a chimney on top; a chamber
        overfull of smoke can explode.
      - Quern: right-click the top to turn it, a side for the slots. Each quarter turn grinds one input into a pot
        (`minefantasyreforged:quern`: coal dust, kaolinite dust, flux pot; the food ones come with M6). Clay pots
        (fired from raw clay pots) were pulled forward from M6.
      - Tanning racks (shabby and refined): right-click to hang a hide, then work it with a knife (shears for leather
        strips) by left or right click. The whole hung stack turns into the result; the shabby rack sometimes falls
        apart into scrap timber. `minefantasyreforged:tanner`.
      - Salvage station: drop an item on top and right-click; up to four of it break down into parts
        (`minefantasyreforged:salvage`, 334 converted). Each part comes back by chance: better with artisanry above 10,
        the scrapper research, a saw or hammer in hand, and less worn items. Metal and wood parts keep the item's
        materials.
      - Block transformations (`minefantasyreforged:transformation`): right-click with a crafting tool. Saw planks
        into slabs and double slabs into single ones (4 strokes, now for every 1.20.1 wood), hammer nails into planks,
        slabs and stairs, hammer clay with nails and timber into clay walls. Progress shows above the hotbar. Cakes,
        pies, cheese (knife) and refined planks (brush and plant oil) come with M6.
      Notes and changes vs 1.12.2:
      - Fixes: the blast heater checked one firebrick corner twice and another never; it placed its fire near the
        world origin instead of next to itself; and results not caught by a crucible were lost (always without
        hardcore ingots, 2 in 3 with them). Now they drop, except that with hardcore ingots 2 in 3 are still lost.
      - The blast furnace's fire is flames and burn damage (8) up to two blocks out of each side, not flying fire
        blasts. It gives no XP, as in 1.12.2.
      - Transformations carry over block properties the old and new block share, so nailing stairs keeps their
        facing and a double slab stays double (1.12.2 reset them).
      - The tanning rack's left-click stroke is weaker while the attack cooldown recovers (1.12.2 used the swing).
        Tool strokes on a rack don't break it.
      - Not yet: the advanced (metal) tanning rack with its lever (M7, engineering).
- [x] M5a: tools and weapons (built).
      - Weapons: sword, waraxe, mace, dagger, spear, greatsword, battleaxe, warhammer, katana, halberd and lance, each
        standard, ornate and dragonforged (forged from any metal, oak hafted in creative), plus training (wooden) and
        stone ones. Damage is 4 + the type's bonus + the head's sharpness (ornate -1, dragonforged +1), times the
        type's multiplier (dagger x0.5, heavy weapons and halberd x1.5, katana x0.75, lance a fixed 2 plus jousting);
        durability from the head and haft. Heavy weapons and polearms reach further (6 and 7 blocks) and are drawn
        twice as big in hand.
      - Tools: pick, axe, spade, hoe, heavy pick (digs out a 3x3x3), heavy shovel (a disc of radius 2), handpick (20%
        double ore drops and random finds), trow (random finds, flint from gravel), scythe (right-click reaps plants
        within 5 blocks, leaves within 3), mattock (pick and shovel; right-click makes mud, cobblestone and limestone
        roads), lumber axe (fells the tree, 5x durability), each standard/ornate/dragonforged, plus stone pick, axe,
        spade and hoe. Dig speed is 2 + 2 x sharpness times the tool's factor (picks and axes half, heavy tools an
        eighth: they're slow, as in 1.12.2); harvest level from the metal's tier (tier 0 stone level, 1-2 iron, then the
        tier). Right-click a block with a pick to see if you can mine it. Random finds are datapack
        (`data/<ns>/minefantasyreforged/random_drops`); 1.12.2's heights moved down 64 for the deeper 1.20.1 world.
      - Ornate and dragonforged crafting tools (hammers, tongs, shears, knife, needle, saw, spanner).
      - Combat: hold right-click to parry (not with a shield in the other hand; the shield blocks then). A parry
        stops damage up to the weapon's melee damage x its parry modifier, within its arc in front of you, and wears
        the weapon. Then a cooldown; 2 s after a parry your strikes are counter attacks (counter attack research).
        Parry pro: sneak to evade a parried blow entirely. Auto parry: parry without holding, at half the arc.
        Power attack: sneak and fall onto the target (x4/3, the target can't parry for a while). Waraxes and
        battleaxes lunge, charge and jump attack; spears hit harder mounted or sprinting; lances joust (more damage
        the faster you ride, can unhorse); maces slow, warhammers stun, katanas cleave around them on a falling strike;
        axes can injure (the target limps). Silver hurts the undead (and witches) double, ornate weapons x1.5,
        dragonforged ones x1.5 against dragons. Toughness research: 10% less damage. Mobs holding MFR weapons
        sometimes parry. Combat skill XP from damage dealt; MFR hit and parry sounds.
      Notes and changes vs 1.12.2:
      - Picks, axes and spades now add their head's sharpness to their damage like the other tools (in 1.12.2 a
        duplicate attribute made them keep the vanilla iron numbers).
      - The heavy pick digs into the block (1.12.2 dug toward the player when mining up or down); the battleaxe chops
        wood as fast as the waraxe (1.12.2 used its damage for that, 1.5); the lumber axe's 5x durability now applies to
        forged ones too.
      - The counter attack window is kept on the player instead of ticking down in the weapon's NBT.
- [x] M5b: stamina, weight and balance (built).
      - Stamina bar (bottom right by default; client config `stamina_bar` moves it, sets which way it empties and
        turns the breathing off). It flashes when something wants more than you have; open the inventory to see the
        numbers. Survival only: creative players have unlimited stamina.
      - Drains: sprinting, drawing a bow, jumping (more when sprinting), landing hits (MFR weapons by type and weight,
        other swords 5, tools 10), breaking blocks other than plants, snow and leaves, parrying (by the damage that got
        through and the weapon's parry fatigue). Everything costs more with a heavier weapon or heavier
        armour, less with the fitness research. It pauses after use, then comes back over 15 s; faster sneaking, badly
        hurt, with a dagger or katana below hard difficulty, or with Regeneration; not underwater.
      - Abilities need and spend stamina: power attack 25 (half scaled by load), axe lunge 25, charge 10, jump attack
        2, katana cleave 40, mounted spear 10, parry pro evade 10 (30 jumping), dodging. Heavy tools, the scythe and
        the lumber axe need 10% to start and tire you for each extra block; they stop when you run out.
      - Out of stamina: slowness and hunger, weakness when mining, air lost underwater; you deal 85% damage and take
        150%, your parries stop half as much and their cooldown is 3x, your bow draws 85%. Sleep refills it.
      - Dodging: jump while parrying (or holding two weapons that allow each other) and strafing or walking back to
        leap that way; 10 to the side, 15 back, +100 with a shield in the other hand. Not in heavy armour.
      - Balance: swinging greatswords, battleaxes, warhammers and the like (and lances, more the more tired you are)
        drags your view down and to the left; so does a power attack and parrying with a spear. Swinging a
        two-handed weapon with something in the other hand throws you badly off balance and costs 95 stamina.
        Common config `weapons.balance` turns it off; everything else is under `stamina`.
      Notes and changes vs 1.12.2:
      - Stamina lives in the player's persistent data and syncs to their client only when it changes.
      - Fixed: an exhausted archer's draw was multiplied by (int) 0.85, i.e. zero; it's now 85%.
      - The one-handed warning shows at most every 2 s; a parry can't be raised while its cooldown runs.
      - Food stamina buffs and the fat counter come with M6 (the API, Stamina.buff/buffRegen, is in).
- [x] M5c: armour (built).
      - Metal armour: scale, chain, splint and plate, each standard, ornate (rated x0.8, better against the unholy)
        and dragonforged (x1.2, better against dragons), forged at the anvil from any metal over the leather piece
        underneath. The metal sets the rating (its hardness), durability, weight (density x the design: chain and
        scale 8, splint 12, plate 16 kg a suit before density) and colour; silver guards against the unholy.
      - Leather armour: hide, rough leather, strong leather, padded and studded leather sets (carpenter and anvil),
        and the apron, now part of the same system.
      - Protection: MFR pieces give no vanilla armour points; each takes its share of a blow (helmet and boots 20%,
        chest and legs 30%): 1 - 1/(rating + 1), at most 99%, scaled by the design's resistance to the blow's cutting,
        blunt and piercing make-up and by condition (below 80% durability it weakens) and quality. Waraxes and
        battleaxes ignore a tenth of it. Fire on you mostly gets through (heavy suits keep out a little), magic and
        anything that bypasses armour entirely; the metal also keeps out a share of fire and magic by its melting
        point and resistance. Vanilla armour still works as before on what's left.
      - Wear: each piece wears by what it took (a fifth, +1); vanilla's flat wear doesn't apply to MFR pieces.
      - Arrows that the armour would bring down to half a heart or less glance off.
      - Weight: over 20 kg worn slows you (10% per 20 kg more, down to 10%; common config `armour`); weight also tires
        you (M5b), and bulk (medium/heavy pieces) makes dodging dearer or impossible and parrying harder (up to half
        the arc, +10 ticks of recovery in full heavy). Piercing blows are harder to parry.
      - The armour bar counts MFR pieces. Tooltips show light/medium/heavy and, holding shift, the cutting/piercing/
        blunt ratings against what you wear; weapon and tool tooltips show what their blows are made of.
      - All of it can be dyed (vanilla armour dye recipe); metal armour is drawn in its metal's colour otherwise.
      Notes and changes vs 1.12.2:
      - Vanilla and other mods' armour weights are datapack (`data/<ns>/minefantasyreforged/armour_weights`). 1.12.2
        gave each vanilla piece a whole suit's weight (an iron helmet weighed 90 kg, a full iron suit slowed you to
        the 10% minimum); here a piece weighs its share: iron 90 kg a suit (65% speed), diamond and netherite 150 kg.
        Armour without an entry counts as a 60 kg medium suit; pumpkins and heads weigh nothing (1.12.2: 60 kg).
      - On a dedicated server the client doesn't know the datapack weights, so tooltips and dodge prediction treat
        unlisted vanilla armour as basic medium armour; the server's numbers are what count.
      - The plate chest's alternative 3D model (1.12.2 customModel) isn't ported; plate uses its normal layers.
      - 1.12.2's own "mail" and "plate" designs, arrow deflection by design and mob armour (MonsterUpgrader) aren't
        used by any item; zombies wearing MFR armour come with M8. Cogwork armour comes with M7.
      - Leather armour can't be washed in a cauldron (only vanilla's can).
- [x] M6a: food (built).
      - Food: meats (wolf, horse, generic meat, strips, chunks, mince, jerky, sausages), bread rolls and slices,
        cheese, stew, oats, cheese rolls, sweetrolls, sandwiches, pie and cake slices, eclairs, berries; ingredients
        (flour, breadcrumbs, salt, sugar, icing, custard, cocoa, chocolate...), doughs, raw and uniced cakes, pies in
        their trays, burnt food. Pot ingredients leave the clay pot behind in crafting.
      - Food stats: each food is graded by sugar (restores stamina and adds regeneration for a while), carbs (extra
        max stamina for up to hours) and fats (a delay before your next MFR meal, and fat). Hold shift on a food to
        see them. Other mods' and vanilla food can get stats from a datapack
        (`data/<ns>/minefantasyreforged/food_stats`; none by default, as in 1.12.2).
      - Fat: fatty food puts it on; walking, sprinting, jumping and riding burn it off. Past 400 g it costs a tenth
        of its weight in max stamina. Shown in grams beside the stamina bar in the inventory.
      - Eating berries (or other flagged snacks) more than 3 times in a row makes you sick; juicy berries cure poison.
      - Sweetrolls (2 bites), sandwiches (2, big 4) and eclairs (4) are eaten in sittings.
      - Cakes, pies and the cheese wheel are blocks: cut slices off with a knife; breaking one loses it.
      - Berry bushes grow wild in temperate biomes; right-click ripe ones for berries, shears take the bush.
      - Jugs: fill an empty one from water; water restores 10 stamina, milk also clears effects. The clay pot scoops
        salt water from the sea, beaches or water over sand.
      - Bandages: hold right-click 5 s to heal yourself, or sneak and right-click someone repeatedly; they stop a
        limp. First aid research works a third faster, doctor research heals half as much again.
      - Common config `food`: eat delay, fat, fat threshold, repeat limit.
      Notes and changes vs 1.12.2:
      - Over the threshold fat costs max stamina as before; 1.12.2 then kept part of the penalty until the fat was
        all gone, here it lifts as soon as you're back under the threshold.
      - Berry patches: 1.12.2 tried 20 random heights a chunk, which mostly missed the surface; here a patch of up to
        20 bushes appears every 6 chunks or so in the same climates.
      - Pots, jugs and pie trays can be set down on the ground since M6c.
      - Most food is made at the kitchen bench, stove, oven and firepit (M6b); until then only quern, salvage and
        knife recipes work.
- [x] M6b: cooking (built).
      - Kitchen benches (granite, andesite, diorite): the carpenter bench for food, with 40 recipes (doughs, cakes,
        pies, sandwiches, cut meat...). Every craft makes it dirtier (less for a skilled cook) and the grime shows on
        top; when it's filthy nothing more can be made. Scrub it with a wool wash cloth (click the top or a side). The
        cloth soils with use and is rinsed by right-clicking water; a freshly rinsed one cleans twice as well.
      - Stove and oven: put one item on (right-click) and it cooks from the heat of a forge or firepit underneath,
        heat / 100 per second until its cook time, if it's hot enough. Too hot, or left too long, and it burns.
        The oven bakes (breads, pies, cakes) and fires clay over a hot forge (clay pots, jugs, ingot moulds, pie
        trays, strong bricks); the stove fries meat and also cooks anything a furnace cooks as food. 28 recipes.
      - Firepit: sticks and timber fuel it (up to 10 minutes, denser wood burns longer); light it with flint and
        steel or a neighbouring fire; rain and water put it out. It heats a stove or oven to 100-200 degrees (a stand
        appears under it), roasts raw food by hand (right-click repeatedly; it may burn, less with skill), keeps
        dropped items in the middle and burns what walks into it. Its fuel shows when you look at it.
      - Common config `food`: bench dirt limit and skill factor, burning, stove cooking furnace food.
      Notes and changes vs 1.12.2:
      - Food on a stove or in an oven burns once it's been on as long as its burn time (1.12.2 restarted the count
        when it finished cooking, so nothing ever burnt that way, only from too much heat).
      - Wash cloths clean best while still wet from rinsing, as their textures show (1.12.2 had it backwards).
      - The firepit's ignition also takes fire charges; tinderboxes come with M7.
- [x] M6c: storage (built; fix1-3 hang saws upright and turn bows string-out on racks).
      - Tool rack (one per wood, tinted by it): hangs on the wall you click (on a floor it faces you). Right-click
        one of its four hooks with a tool or weapon to hang it, with an empty hand to take it back. Greatswords,
        battleaxes and warhammers hang over a rack below; spears, halberds and lances need racks above and below.
        Blocks, armour and crossbows don't hang. Hung items drop when the rack is broken.
        Each item hangs the way 1.12.2 hung it: saws and brushes turned upright (tongs hang right untouched; bows are turned end over end so the string faces out), scythes and lumber
        axes drawn bigger over the rack below.
      - Provisions box (food, bandages, syringes), ammunition box (arrows, bolts, bombs, mines) and crate (anything),
        one per wood. Each holds one kind of item, up to its stack size x (wood tier x 4 + 4). Right-click with a
        stack to put it in, with an empty hand to take out a stack; the lid lifts as you do. Looking at one shows
        what it holds and how full it is. Broken, it keeps its contents (shown on the item).
      - Setting items down: right-click the top of a solid block with bars, ingot moulds, strong bricks, timber,
        cut timber, timber panes, mail/scale/splint mesh, plates, huge plates, pie trays, clay pots or jugs to put
        one down (sneak: as many as fit; bars, timber and pots 64, jugs 32, sheets 16, huge plates 8). Right-click
        the pile with the same item to add, left-click to take one (sneak: all). A full pile takes another on top.
        Piles are drawn in their metal or wood colour, fall apart when what's under them goes, and drop their items
        when broken.
      Notes and changes vs 1.12.2:
      - Placing doesn't happen on blocks with a block entity or a menu (chests, crafting tables, benches), so those
        still open as usual.
      - Not ported: the persistent component marker (a map-maker tool that kept an empty pile in place), and an
        ammo box loading a firearm directly (1.12.2's firearms kept a stack of ammo; the port's crossbow reloads from
        your inventory).
      - A box filled past its capacity from one big stack no longer counts the whole stack (1.12.2 bug).
- [x] M7a: archery (built).
      - Bows (standard, ornate, dragonforged): forged at the anvil from metal hunks (the joints) and timber (the
        body), named after the wood. Damage multiplier = wood flexibility x metal flexibility; draw time 1s + 0.25s
        per 25 points of the metal's resistance. Ornate and dragonforged bows pass their design to the arrow:
        ornate ones bane the undead, dragonforged ones set the target alight. Drawing still costs stamina.
      - Arrows (normal, bodkin, broadhead) and bolts, made from an arrowhead's metal: damage (4 + sharpness) x the
        head's factor, heavier metals drop faster, weaker ones break more often on blocks, silver banes the undead.
        Each head type wounds differently against armour (normal mostly piercing, bodkin pure piercing, broadhead
        cutting and piercing, bolts piercing). MFR arrows are in `minecraft:arrows`, so vanilla bows and crossbows
        fire them; bolts are only for MFR crossbows. Dispensers shoot both.
      - Plain vanilla arrows from an MFR bow fly slower and wider (common config `weapons`: spread and firepower for
        plain and for tipped/spectral arrows).
      - Crossbows: put a stock and arms (plus an optional mod and muzzle) in the crossbow assembly table and hit
        the top with a spanner until it's built (needs the "crossbows" research; 10 engineering XP). Parts set
        power, reload time, recoil, spread, capacity (repeating mod: 6 bolts), melee damage (bayonet stabs) and the
        scope's zoom. The name comes from the parts ("Repeating Heavy Crossbow"). The model is drawn from the
        parts' item models.
      - Crossbow use: hold right-click to load a bolt from your inventory (off hand first); with bolts loaded, hold
        to aim (the scope zooms in) and release to shoot. Sneak-right-click loads another bolt into a part-loaded
        repeating crossbow.
      - Common config `weapons`: arrows breaking on blocks and how often.
      Notes and changes vs 1.12.2:
      - No crossbow ammo screen: bolts are loaded straight from the inventory, like vanilla. Crossbow parts are
        stored by registry id.
      - A weak draw now does less damage (1.12.2 tracked a "firepower" it never set, so tap shots did full
        damage). Arrows only roll to break when they hit a block (1.12.2 rolled again every time something tried
        to pick them up).
      - Power on MFR bows adds 25% per level to MFR arrows (1.12.2 only applied it to vanilla arrows). A crossbow's
        power above 1 now also multiplies the bolt's damage (1.12.2 capped it into speed only, so heavy arms did
        nothing extra).
      - The head type's velocity factor stays unused, as in 1.12.2 (it was applied before the arrow was shot).
      - Broadheads keep their -0.5 penetration, so armour stops half as much of them, as in 1.12.2.
      - The crossbow scope recipe works since M7c brought the spyglass. Engineer's anvil tools came with M7b.
- [x] M7b: bombs (built).
      - Components: blackpowder and advanced blackpowder, shrapnel and refined magma cream fillings (in clay pots,
        given back), basic and long fuses, bomb and mine casings (ceramic, iron, obsidian, crystal) and arrow and
        quarrel casings. Engineer's anvil tools (64 uses, worn by each anvil recipe that needs them) came forward
        from M7c, since the iron and obsidian casings need them.
      - Bomb crafting table: a casing, powder, optional filling and a fuse (no fuse for arrow and quarrel casings),
        built with spanner strokes on the top (2 engineering XP) or in one push by a bomb press sitting on it
        (right-click or redstone). Needs the "bombs" research. Empty pots go to the spare slot. Hold a slime ball
        and hit the table (with "sticky_bomb") to make the finished bombs sticky.
      - Bombs: hold right-click for 3/4 of a second to light and throw (crude paper bombs a second). The casing
        sets damage, radius and weight, the filling the blast (24 basic, 32 shrapnel, 40 fire), the powder adds
        half again, the fuse 1.5 or 3 seconds. Full damage in the inner half of the radius, fading to nothing at
        the edge (obsidian: full all the way). Fire fillings set victims alight, and that damage counts as fire.
        Sticky bombs latch on to the first creature they touch, which takes half again. Blasts break no blocks.
      - Mines: hold right-click to lay one; it arms after 2 seconds and goes off half a second after anything
        alive comes near. Sneak-right-click a settled mine to pick it up.
      - Bomb arrows and explosive quarrels: half a bomb's charge, burst on whatever they hit. Vanilla bows fire the
        arrows; quarrels go in MFR crossbows.
      - Dispensers throw bombs, lay mines and shoot bomb arrows.
      Notes and changes vs 1.12.2:
      - Damage fades towards the edge of the blast (1.12.2 had it backwards: nothing just past half the radius,
        full damage at the very edge).
      - Long fuses work (1.12.2 looked for the wrong name, so they burnt like basic ones).
      - Shrapnel fragments are particles: 1.12.2's shrapnel entities flew half a second and hurt nothing.
      - Bomb deaths use their own damage type (`minefantasyreforged:bomb`, `bomb_fire`), tagged as explosions.
      - Not ported: the "Suicide Chook" (a sticky bomb on a chicken sent it after monsters) and mobs panicking
        with a bomb stuck to them.
- [x] M7c: gadgets (built).
      - Tinderbox: a 100-use fire starter that catches half the time; lights fires, forges, firepits and bloomeries
        like flint and steel, and only wears when it catches.
      - Spyglass: hold right-click to look through it (half, three-quarter or near-full zoom); sneak-right-click
        changes its length. It's MFR's own item, separate from vanilla's spyglass. Unlocks the crossbow scope.
      - Climbing pick: an iron pickaxe; standing at a wall, hold right-click on it to climb (sneak to go down)
        while your stamina lasts. You don't fall while hanging on.
      - Parachute: right-click (best mid-fall) to open it. You drift down well under a block a second and steer
        with the movement keys; on landing (or in water) it packs back into the item. Over 100 kg of armour or
        flying into a wall tears it, leaving 3 wool and 2 leather strips. Punch it to take it down.
      - Syringes: an empty syringe and a potion (not splash) in the crafting grid make a filled one. Right-click to
        inject yourself (4 second cooldown, common config `weapons`), or hit a creature with it; you get the empty
        syringe back.
      - Advanced (metal) tanning rack: hang a hide as usual; sneak-right-click or a redstone signal pulls its
        lever, a stroke worth 100 with no tool needed, once a second. Comparators read whether something hangs.
      Notes and changes vs 1.12.2:
      - The spyglass's longest setting zooms to a tenth of the view (1.12.2 asked for none at all).
      - Climbing tires you like other abilities do; 1.12.2 had its own steeper armour-weight penalty for climbing.
      - The lever only pulls on a redstone change, not on every neighbouring block update.
      - Ingredients made by the redstone lever give no skill XP (there's no one to give it to), as in 1.12.2.
- [x] M7d: cogwork armour (built).
      - Frames: iron struts that join each other and stand on solid ground. A frame with three frames beside it,
        hit with a spanner while you carry a cogwork pulley, becomes a frame holder.
      - Building a suit: stack the legs, chest and helmet blocks (helmet on top) with a frame holder right above
        the helmet, and hit the chest block with a spanner.
      - Wearing it: put refined fuel in it (right-click with coke, magma cream or refined magma cream; common
        config `armour.cogwork` multiplies the fuel), then right-click to climb in. Only light armour fits inside
        by default (config: none, light, medium or any). It burns fuel by its weight, three times as fast running,
        walks at half pace (a jog when sprinting), steps up whole blocks, jumps (config), and tramples soft ground:
        grass to dirt, glass and ice broken, plants and snow flattened (config). Its wearer has endless stamina,
        hits 3 harder, can't drown or burn in a plated suit, and gets a fuel gauge (top right) and, when plated,
        the helmet's view slit. Landing from a height makes a shockwave that knocks back and hurts what's near.
      - Plating: forge cogwork plating at the anvil from huge plates and plates of one metal ("cogwork_armour"
        research). Under a frame holder, right-click the empty suit with it 16 times with bolts in your inventory
        (one bolt a click), then once more to fit it; a spanner takes it off again with its wear and the bolts.
        Plating divides damage to the wearer by its hardness x 8 (a bare frame by 2) and wears in their place;
        when it's worn out it falls off. A bare frame can only be taken apart (back into its three blocks) with a
        spanner or fire, and only when empty.
      - Dwarven schematics (alloy, bomb, crossbow, forge, cogwork, gears): flat sheets to place, studied at the
        research bench (five times as long as other artefacts) for the advanced research they name.
      Notes and changes vs 1.12.2:
      - Rider controls use vanilla's ridden-entity movement (the rider's client moves the suit), so 1.12.2's
        control packet is gone. A suit only stands still after a blast or hard landing on the server side.
      - The landing shockwave now hits creatures (1.12.2's only hit boats and minecarts) and breaks no blocks.
      - Walking into creatures shoves them by how much bigger the suit is (1.12.2 multiplied the volumes the wrong
        way round).
      - The wearer isn't drawn; the suit's model covers them, and from inside you don't see its helmet or arms.
      - Not ported: the cogwork spawn egg (suits aren't mobs), going through portals, and the "Suicide Chook".
- [x] M8a: mobs (built; fix1-2 were compile fixes). Ported with their 1.12.2 models (converted box for box by
      tools/convert_models.py) and textures.
      - Dragons: red (fire), frost, green (venom) and ash breeds, the breed from the land they come to (nether: red or
        ash; dry lands ash; cold frost; wet lands, seas and rain green; else red), each young, adult, mature or
        elder, plus the ancient (dire) dragon. Bigger, tougher and self-healing with age; boss bar. They circle and
        swoop, biting and breathing within 16 blocks, land and fight on foot, take off, and now and then break off.
        - Fire breath burns and sets fires; frost slows, tires, snows the ground, freezes water and cools lava; venom
          poisons, sickens, now and then eats into armour and hurts cogwork double; ash blinds and chokes through
          armour (not through a cogwork suit). Landing stomps hurt and shatter glass.
        - Arrival: every spawnInterval ticks (12000) each player under open sky in a listed dimension has
          spawnChance % (5) of a dragon 64 blocks up, with a warning. Killing dragons earns points (being killed by
          one loses a point) that bring older dragons, more often from 50/100 points. The nether also has rare
          natural dragon spawns.
        - Drops: 1-5 valuable loot sacks (ancient: an exquisite one and a nether star), a dragon heart from elder and
          ancient dragons always, mature 75%, adult 15%.
      - Minotaurs: brown, frost (cold biomes, fear fire) and dread (nether, fireproof). Lesser ones spawn in the
        overworld (weight 5) and the nether (25) and attack anything; warriors, elites and warlords (with forged iron,
        steel or obsidian weapons, better armour, smarter, never despawn; warlords throw bombs) come with the
        structures in M8b, or a spawn egg. Pound, gore (head down, armour-piercing), grab smaller foes and hurl them,
        leap onto blockers to smash their guard and knock their weapon away; rage builds as they're hurt, and below
        their beserk threshold they drop their weapon and maul. Armour rating against blows; eat ripe berries and
        crops (crops need mobGriefing). Drops: loot sacks by rank, large rawhides, beef (cooked if burning).
      - Hounds: a wolf in all but looks (tame with a bone, sit, follow, fight, breed), halving mob damage. As in
        1.12.2 they don't spawn in the wild: spawn egg or breeding.
      - Loot sacks (common, valuable, exquisite): right-click to open; loot tables data/minefantasyreforged/
        loot_tables/loot_sack/*.json from 1.12.2 (repair kits left out until they exist).
      - Spawn eggs for all three. Config: [mobs] in the common config (per-age dragon health, bite and breath damage,
        visits, griefing, messages, heart chance; per-rank minotaur stats and armour). Spawn weights are data:
        forge/biome_modifier/minotaur_spawns.json, minotaur_nether_spawns.json, dragon_nether_spawns.json.
      Notes and changes vs 1.12.2:
      - Fixed: minotaur ranks now get their own health and bite; dragons their age's bite (1.12.2 used the young
        dragon's for all); dragon points 35-49 no longer send young dragons only, and over 75 can bring an ancient;
        breath griefing and minotaur foraging, which checked the wrong block and never happened, now work.
      - Minotaur weapons sit in their own hands (1.12.2 drew them at a player's hand position).
      - Not yet: the dragonforge ritual at the anvil (dragonforged crafting that calls a dragon) comes with the special
        anvil designs; minotaurs don't parry (the port's parrying is the player's).
- [x] M8b: structures (built; structures, loot and minotaurs checked in game). The 1.12.2 builders are ported nearly line for line
      (world/structure/pieces, converted from 1.12.2's StructureGen* classes): pieces build straight into the world
      and leave invisible markers where the next piece goes, which build it a tick later if it fits, as in 1.12.2.
      Worldgen only chooses the spot and leaves the first marker, so a structure goes up once a player is near.
      - Ancient forge (overworld, grid 2 chunks, 2.5%): a stair tunnel dug into a hillside above y 67 down to a
        mythic-stone forge hall with a lava pit and the mythic crucible, and three side rooms with silverfish
        spawners and loot chests (dungeon, stronghold, temple loot); the far room holds an ancient adamantium or
        mithril jewel.
      - Ancient altar (grid 6, 2%): a stone-brick dais on open ground above y 66 with an enderman spawner and a chest
        holding the master's ancient jewel.
      - Dwarven stronghold (grid 12, 8%): dug into solid ground above y 60 (or failing that built on the surface with
        towers and side rooms): an entry hall, stairs down to a crossroads with a fountain, then halls, intersections,
        stairs, small homes and great rooms (living hubs, forges with chimneys, anvils and schematics, studies with
        bookshelves, armouries with a cogwork frame, ammo boxes and schematics), guarded by minotaurs of the land's kind
        (frost in cold lands): warriors in halls, elites in forges and studies, a warlord in the armoury. Length 8,
        branching 1. Chests: data/minefantasyreforged/loot_tables/chests/dwarven_*.json.
      - 1.12.2's extra loot in vanilla chests (dungeons, mineshafts, temples, strongholds, village smiths) as global
        loot modifiers: data/minefantasyreforged/loot_modifiers, tables in loot_tables/inject/chests.
      - Creative "world gen placer" items build each structure at the clicked column (if it fits).
      - Config: [structures] in the common config (chance and grid of each, stronghold length and branching,
        furnace or oven, cauldrons, build tick rate). Turn one off with chance 0, or remove its biome modifier.
      Notes and changes vs 1.12.2:
      - Minotaurs stand where they're placed (1.12.2 dropped them from a block and a half up) and are persistent.
      - Repair kits are left out of loot until they exist.
- [x] M8c: post-port audit fixes (docs/audits/POST_PORT_AUDIT.md; written; built).
      Gameplay:
      - MFR-001: a hot item cooling in the off hand or armour slots no longer turns into the item in hotbar slot 1 (it
        swaps itself wherever it is; 1.12.2 had the same bug).
      - MFR-002 / -012 and the rest: everything that hands a player items (piles, tanning rack, roasts, anvil,
        carpenter, firepit, crucible, forge, trough, loot sacks, cogwork, food) goes through util/ItemUtil, which drops
        whatever didn't fit. Piles only lose what actually went into the inventory, so a full inventory can't dupe.
      - MFR-009: stamina survives dimension changes and fat / eating history survives death, as in 1.12.2.
      - MFR-013: structure markers wait until every chunk their piece reaches (32 blocks) is loaded, rather than
        loading chunks from a block entity tick. MFR-014: no more "DUMMY block entity" warnings at structure starts.
      - MFR-017: hot anvil outputs stack (by the item they hold, at the average heat).
      - MFR-018: storage boxes drop with their contents even when blown up.
      Data (tools/convert_assets.py is stricter now):
      - Checks vanilla ids against the real 1.20.1 list (tools/vanilla_ids.txt, from minecraft-data) and fails on any
        1.12.2 metadata variant it has no mapping for. Fixed: granite/diorite/andesite and polished ones, chiseled /
        cut sandstone, red sand, prismarine bricks and dark prismarine, quartz variants, chiseled stone bricks,
        red sandstone slab, popped chorus fruit, end stone bricks, magma block, dead bush, red nether bricks (MFR-005,
        -006). All three kitchen benches are craftable again.
      - Salvage keeps its outputs' NBT (61 recipes gave material-less bars and timber; MFR-003); untyped item + NBT
        inputs are partial-NBT ingredients (MFR-004).
      - Bayonet research key cross_bayonet -> crossbow_bayonet (MFR-015). Sign salvage takes signs, not chests;
        duplicate fence salvage recipes dropped (MFR-023).
      - Hardcore ingots: vanilla's deepslate iron/gold/copper and nether gold smelting recipes are removed too
        (MFR-010).
      - World gen marker particle uses minecraft:item/barrier (MFR-020); unused Trough_Rock.png and
        craftingOverlay.png are gone (MFR-019).
      - fix1: sneak + left click always breaks the anvil, carpenter/kitchen bench, crossbow and bomb benches and the
        tanning rack (kitchen benches count every MFR tool as a working tool, and creative cancelled every click, so
        some couldn't be broken at all). In creative only a working tool crafts instead of breaking.
      Build note: if gradle.properties sets org.gradle.java.home, it has to point at a JDK 17 on your machine (MFR-027).
- [x] M8d: ornate and dragonforged designs (MFR-007; written; built).
      - 94 special recipes (data/minefantasyreforged/recipes/special, type minefantasyreforged:special): forge a
        standard weapon, tool or armour piece on the anvil with the catalyst alone in the output slot and it comes
        out as the ornate (ornate items, research craft_ornate) or dragonforged (dragon heart, research
        smelt_dragonforged) version, keeping its materials and quality. The anvil shows the design as the project.
      - The dragonforge ritual: every lit forge within 4 blocks of the anvil bursts (no block damage); if their
        heat adds up to [hardcore] dragonforgeTemperature (12250, as 1.12.2) a dragon is called 64 blocks above
        the smith (who needs open sky) and the smith gains 2 dragon points. Too little heat: "The Ritual fails due to
        insufficient heat!", the heart is spent and the plain item made, as in 1.12.2.
      - Change: without the design's research the catalyst stays in the slot and the plain item goes to the smith
        (1.12.2 spent the catalyst for nothing).
- [x] M8e: mob upgrader, mob drops, paint brush, dry rocks, off-hand key (MFR-008, -011, -022; written; built).
      - Mob upgrader (mob/MobUpgrader, config [mobs.upgrades]): when a monster first joins the world, zombies may get a
        forged iron sword/waraxe/mace/dagger/spear (more often on hard; a vanilla iron sword is always swapped),
        and on harder difficulties become zombie knights (steel greatsword and plate, slow) or brutes (iron waraxe
        and mail, fast), both dropping a loot sack. Other zombies are a bit faster (fastZombies). A third of
        skeletons fight with bronze swords, wither skeletons carry encrusted weapons and zombified piglins obsidian
        ones. Spider riders (witch / creeper) are off by default: 1.12.2 only ran them with the upgrades off.
      - Mob drops (mob/MobDrops, config [food] in common: hunterKnife, lessHunt, dropRawhide): not in the audit,
        but nothing had ported 1.12.2's drop handler. Animals drop rawhide by size instead of leather (cows and
        horses large, sheep medium, pigs small, others by size; babies one smaller), wolves and horses drop meat
        (cooked when burning), chickens extra feathers, living ageable mobs sometimes guts; witches always drop a
        provisioning or engineering skill book, villagers one in five and zombies one in twenty five a random one;
        sword skeletons drop no arrows. hunterKnife: animals only drop meat and hide when a knife landed the killing
        blow. lessHunt: one of each meat.
      - Dropped dragon hearts can't be burnt or blown up.
      - Paint brush (256 uses, anvil recipe): refines timber four at a time at the carpenter and, with plant oil in
        the off hand, nailed planks/stairs/slabs into refined ones in the world. Hangs on tool racks.
      - Dry rocks: the stone-age fire starter, a tinderbox whose sparks catch one time in ten (16 uses). Made from
        two sharp rocks, or two cobblestone when allowStoneAge is off; the getting-started page shows the one in use.
      - G (rebindable, "Remove item from offhand") puts a shield or tool from the off hand back in the inventory.
      - Still not ported: repair kits (1.12.2 BlockRepairKit), the armour dye item and the persistent component flag
        (see tools/skipped_recipes.txt).
- [x] I1: integration scaffolding (docs/INTEGRATION_ROADMAP.md approved; written; built). No gameplay change.
      - compat/common: Compat (which optional mods are installed and switched on), CompatConfig: common [compat]
        farmersDelight / legendarySurvivalOverhaul / epicFight / betterCombat, client [compat] jei / ponder.
      - mods.toml: Farmer's Delight, Legendary Survival Overhaul, Ponder, Epic Fight, Better Combat as optional
        (mandatory=false) next to JEI. Nothing is required, JEI included.
      - build.gradle: createmod and Modrinth mavens (group-restricted) for later milestones; dev_jei=false in
        gradle.properties runs the dev client without JEI.
      - integration/00..19: the brief's documentation set; 00-02 filled, the rest fill in per milestone.
      - .gitignore also leaves out javac.*.args; see integration/00 for the one-time git init.
- [x] I2: JEI (written; built). integration/03_JEI_INTEGRATION.md has the details.
      - 15 categories: anvil, ornate/dragonforged, carpenter, kitchen bench, forge heating, forge fuel, bloomery,
        crucible, big furnace, blast furnace, stove/oven, quern, tanning rack, salvage, tool-on-block. Catalysts,
        tool slots, 25 information pages, click areas on the anvil/carpenter/kitchen screens, move-items for the
        carpenter and kitchen bench.
      - Research: locked recipes are marked (client option to hide them until researched).
      - Material parts get a JEI entry per material; equipment stays one entry per item.
      - Fix found on the way: heating, fuel and carbon data now reach clients (they were server-only, so hot item
        tooltips and these pages had nothing on dedicated servers).
- [x] I3: Farmer's Delight (written; built). integration/04_FARMERS_DELIGHT_INTEGRATION.md.
      - MineFantasy knives work on FD's cutting board, harvest straw, slice, and mine FD's knife blocks.
      - MineFantasy raw meats and dough count in FD recipes (forge:raw_meat, forge:dough).
      - Optional, off: farmersDelightProgression moves FD's skillet, cooking pot, stove and iron/golden knives to the anvil.
- [x] I4: Legendary Survival Overhaul (written; built). integration/05_LEGENDARY_SURVIVAL_OVERHAUL.md.
      - Data only, in LSO's formats: forge/furnace/blast/firepit/crucible heat while working, armour insulation by
        design, the smith's apron against heat, stew/oats warmth, jug and berry hydration, body parts for bombs and
        dragon attacks.
      - The forge has a new `heat` blockstate (0-3) so a smouldering forge isn't as hot as a roaring one.
      - The unused [compat] legendarySurvivalOverhaul switch from I1 is gone (nothing for it to switch).
- [x] I5: Better Combat (written; built). integration/07_BETTER_COMBAT_INTEGRATION.md.
      - weapon_attributes for all 41 weapons (preset per type, two_handed and range from MineFantasy's stats).
      - weapon/SwingGuard: with Better Combat (or Epic Fight) loaded, swing/hit stamina and balance are charged once
        per swing instead of once per target hit. [compat] betterCombat switches the guard.
      - dev_bettercombat (+ dev_playeranimator, dev_clothconfig) in gradle.properties.
- [x] I6: Epic Fight dropped (one combat mod: Better Combat). Only detection stays (SwingGuard);
      the epicFight switch and the mods.toml entry are gone. integration/06 explains what happens if installed.
- [ ] I7: Ponder deferred until Create is in the pack (integration/08).
- [x] I8: integration audit. tools/audit_integration.py (9 checks, all pass); matrices 09/10/12/14 and guide 16
      completed; 19 is the final audit. Fixed: scale_leather armour had no LSO insulation.
- [x] M9a: repair kits, Metallurgy materials, research icons (written; built).
      - Repair kits (basic, advanced, ornate; 1.12.2 BlockRepairKit): placed blocks; use a damaged MineFantasy or
        repairable item on one. Each try may succeed (5/20/25%) and mend 25/100/100% of max durability, and a success
        may use the kit up (20/5/3%). Enchanted items only on the ornate kit (50%). Stack to 8, odds in the tooltip.
        Their carpenter and salvage recipes, research entries and loot-sack/dwarven loot are back.
      - Metallurgy 4: Reforged: 33 metals as MineFantasy materials when `metallurgy` is loaded (integration/10).
      - Fix: ten research entries had no icon (1.12.2 blocks built with short names: carpenter, salvage, forge,
        metal forge, crucibles, chimney, ironbark log, water jug); tools/check_assets.py now checks icons.
- [x] M9b: advancements (new: 1.12.2 had none; written; built). A "MineFantasy" tab of 28, generated by
      tools/convert_assets.py (gen_advancements) into data/minefantasyreforged/advancements/.
      - Tree: root (sharp rock, dry rocks or the research book) -> carpenter -> research bench -> first research;
        kitchen bench -> black forest cake; decorated stone. Forge -> stone anvil -> bronze -> iron -> steel ->
        black steel -> red and blue steel -> mithril/adamantium -> ignotumite/mithium/ender; dragonforged item;
        ornate smithing; repair kit; heavy armour; blackpowder -> bomb, crossbow, cogwork armour. Minotaur ->
        dragon kills. Skill level 25 -> 100.
      - New criteria: minefantasyreforged:research (optional "research") and minefantasyreforged:skill_level
        ("level", optional "skill"), fired on research/level-up and for everything already known at login, so
        existing worlds catch up. Datapacks can use both.
      - tools/check_assets.py checks advancement research names and parents (and research icons, M9a).
- [x] M9b-fix1: stone age start was missing (sharp rocks and MFR vines had no survival source). tool/StoneAgeEvents:
      bare hand on stone -> 1-3 sharp rocks; sharp rock on leaves -> sticks (1/5) and vines (1/3), 1-3 each.
      Under [hardcore] allowStoneAge, as in 1.12.2.
- [x] M9b-fix2: research book recipe grids drew items off the slots (anvil one slot down-right; carpenter also at
      the wrong spacing: its slots are 23 px apart, not 18). Positions now from the 1.12.2 pages.
- [x] M9b-fix3: research book recipe slots drew solid black: the grid textures' slot shading is translucent and
      the pages were drawn without blending. KnowledgeEntryScreen enables blending before each page.
- [x] M9c: config audit, sounds (written; built). Every 1.12.2 config option was checked against the port.
      - New common options: [hardcore] blastFurnaceMaxHeight, weakVanillaItems (on: vanilla tools/armour nearly
        useless, as 1.12.2; restart), removeCraftBread/PumpkinPie/Cake/FlintAndSteel/Bucket (on: vanilla's crafting
        recipe is overridden with a forge:not config condition). [tools] handpickBonus, handpickFortune,
        lumberAxeMaxLogs, lumberAxeIgnoredMods, heavyToolRuinChance (were constants). [weapons] parrySpeed (was a
        constant), saveArrows (new archery/SavedArrows: arrows that hit a creature drop with its loot; 1.12.2 stored
        them but never dropped them), hitSounds, criticalLimp. [armour] stepSound (50 kg+ of armour clanks, iron
        golem sound, as 1.12.2).
      - Sounds: every 1.12.2 sound is registered and played; minotaurs now use their own idle and hurt sounds (1.12.2
        used the cow's) and dragons play their bite sound.
      - Armour dye: already works (MFR armour is DyeableLeatherItem, so vanilla's armour dye recipe colours it).
      - Not ported, on purpose: displayOreDict (no ore dictionary), knowledgelyr and debug passcode (internal),
        dynamicArrows (vanilla syncs arrows), armour-rating HUD position (the bar replaces vanilla's armour bar in
        place), cogwork fuel HUD position, MFR custom held-item animations, shouldFireCausePanic (off by default),
        vanillaArrowStackLimit (no reload screen in the port), useConfigIndirectDmg (fixed damage-type rules
        instead of a per-entity list), dragon fire time and interest time (never read in 1.12.2), minotaur spawn
        rates and all worldgen options (datapack: biome modifiers and features).
- [x] Release details: version 1.0.0-beta.1; mods.toml authors, credits (1.12.2 authors and credits from its
      mcmod.info), display and issue URLs (the port's, not TeamMFR's); NOTICE.txt and LICENSE packed into the jar's
      META-INF; README.md and CHANGELOG.md.
- [x] M9c-fix1: persistent component flag ("Placed Component Marker", 1.12.2 ItemPersistentComponentMarker; 8 sticks
      in a ring). Right-click a solid top: an empty persistent pile (a thin frame on the ground). Right-click an
      existing pile: makes it persistent. A persistent pile stays when emptied, takes any item that can be set down,
      and hands the flag back when broken. Component piles now have an item handler (1.12.2 had one): hoppers and
      pipes can fill and empty them, which is what the flag is for. ComponentBlock gained a persist state.
- [x] R1: release-preparation baseline (docs/PROJECT_STATUS.md, docs/DECISION_LOG.md, docs/ISSUE_REGISTER.md,
      docs/TEST_MATRIX.md; R0 assessment in docs/audits). No gameplay change.
      - Build: no machine-specific JDK path; Gradle and the Java toolchain use the JDK 17 in JAVA_HOME (no
        auto-detection, no downloads).
      - Ponder: the unused client [compat] ponder switch, the optional mods.toml entry and the createmod maven were
        removed (Ponder is not supported; feasibility study in docs/audits/PONDER_FEASIBILITY.md).
      - POST_PORT_AUDIT.md and INTEGRATION_ROADMAP.md moved under docs/; machine paths removed from the docs;
        stale "needs a build" statuses corrected; open audit items revalidated into the issue register.
