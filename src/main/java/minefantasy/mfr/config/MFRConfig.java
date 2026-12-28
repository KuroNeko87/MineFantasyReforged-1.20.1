/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

import java.util.List;

/**
 * Forge TOML configs. 1.12.2 had a dozen .cfg files; their options move here as the systems they control are ported.
 * Worldgen options are gone: ore and tree generation are data driven (override the JSON with a datapack).
 */
public final class MFRConfig {

	public static final ForgeConfigSpec COMMON_SPEC;
	public static final ForgeConfigSpec CLIENT_SPEC;

	// ------------------------------------------------------------------ common
	/** 1.12.2 ConfigCustomMaterial: materials that should not be loaded at all */
	public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED_MATERIALS;
	/** 1.12.2 ConfigSpecials.mythicOreSoundTooltip */
	public static final ForgeConfigSpec.BooleanValue MYTHIC_ORE_MESSAGE;
	/** 1.12.2 ConfigHardcore crafting options, read by the minefantasyreforged:config recipe condition */
	public static final ForgeConfigSpec.BooleanValue HARDCORE_INGOTS;
	public static final ForgeConfigSpec.BooleanValue ALLOW_STONE_AGE;
	public static final ForgeConfigSpec.BooleanValue PREVENT_FURNACE_FOOD;
	public static final ForgeConfigSpec.BooleanValue PREVENT_FURNACE_CERAMIC;
	public static final ForgeConfigSpec.BooleanValue REMOVE_BOOKS_CRAFT;
	public static final ForgeConfigSpec.BooleanValue REMOVE_TALISMANS_CRAFT;
	/** 1.12.2 ConfigHardcore.HCChotBurn and Heatable.HCCquenchRuin */
	public static final ForgeConfigSpec.BooleanValue HOT_BURN;
	public static final ForgeConfigSpec.BooleanValue HARDCORE_QUENCH;
	public static final ForgeConfigSpec.IntValue DRAGONFORGE_TEMPERATURE;
	/** M9c: the rest of 1.12.2 ConfigHardcore, ConfigTools, ConfigWeapon, ConfigSpecials, ConfigMobs, ConfigCrafting, ConfigClient */
	public static final ForgeConfigSpec.BooleanValue WEAK_VANILLA_ITEMS;
	public static final ForgeConfigSpec.BooleanValue REMOVE_CRAFT_BREAD;
	public static final ForgeConfigSpec.BooleanValue REMOVE_CRAFT_PUMPKIN_PIE;
	public static final ForgeConfigSpec.BooleanValue REMOVE_CRAFT_CAKE;
	public static final ForgeConfigSpec.BooleanValue REMOVE_CRAFT_FLINT_AND_STEEL;
	public static final ForgeConfigSpec.BooleanValue REMOVE_CRAFT_BUCKET;
	public static final ForgeConfigSpec.DoubleValue HANDPICK_BONUS;
	public static final ForgeConfigSpec.BooleanValue HANDPICK_FORTUNE;
	public static final ForgeConfigSpec.IntValue LUMBER_AXE_MAX_LOGS;
	public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LUMBER_AXE_IGNORED_MODS;
	public static final ForgeConfigSpec.DoubleValue HEAVY_TOOL_RUIN_CHANCE;
	public static final ForgeConfigSpec.DoubleValue PARRY_SPEED;
	public static final ForgeConfigSpec.BooleanValue SAVE_ARROWS;
	public static final ForgeConfigSpec.BooleanValue HIT_SOUNDS;
	public static final ForgeConfigSpec.BooleanValue ARMOUR_STEP_SOUND;
	public static final ForgeConfigSpec.BooleanValue CRITICAL_LIMP;
	public static final ForgeConfigSpec.IntValue BLAST_FURNACE_MAX_HEIGHT;
	/** 1.12.2 RPGElements / ConfigHardcore research options */
	public static final ForgeConfigSpec.BooleanValue SKILLS_ENABLED;
	public static final ForgeConfigSpec.DoubleValue LEVEL_SPEED;
	public static final ForgeConfigSpec.DoubleValue LEVEL_UP_DIFFICULTY;
	public static final ForgeConfigSpec.BooleanValue EASY_RESEARCH;
	public static final ForgeConfigSpec.BooleanValue UNLOCK_ALL_RESEARCH;
	public static final ForgeConfigSpec.BooleanValue GIVE_RESEARCH_BOOK;

	// ------------------------------------------------------------------ client
	public static final ForgeConfigSpec.BooleanValue SHOW_WEIGHT;

	// stamina (1.12.2 ConfigStamina), balance (ConfigWeapon)
	public static final ForgeConfigSpec.BooleanValue STAMINA_ENABLED;
	public static final ForgeConfigSpec.DoubleValue STAMINA_MAX;
	public static final ForgeConfigSpec.DoubleValue STAMINA_DECAY;
	public static final ForgeConfigSpec.DoubleValue STAMINA_REGEN;
	public static final ForgeConfigSpec.DoubleValue STAMINA_IDLE;
	public static final ForgeConfigSpec.DoubleValue STAMINA_REGEN_SECONDS;
	public static final ForgeConfigSpec.BooleanValue STAMINA_SCALE_DIFFICULTY;
	public static final ForgeConfigSpec.DoubleValue STAMINA_WEAPON;
	public static final ForgeConfigSpec.DoubleValue STAMINA_SPRINT;
	public static final ForgeConfigSpec.DoubleValue STAMINA_BOW;
	public static final ForgeConfigSpec.DoubleValue STAMINA_MINING;
	public static final ForgeConfigSpec.BooleanValue STAMINA_AFFECT_SPEED;
	public static final ForgeConfigSpec.BooleanValue STAMINA_AFFECT_MINING;
	public static final ForgeConfigSpec.DoubleValue STAMINA_EXHAUSTED_DAMAGE_DEALT;
	public static final ForgeConfigSpec.DoubleValue STAMINA_EXHAUSTED_DAMAGE_TAKEN;
	public static final ForgeConfigSpec.DoubleValue STAMINA_DODGE_FORCE;
	public static final ForgeConfigSpec.DoubleValue STAMINA_DODGE_COST;
	public static final ForgeConfigSpec.DoubleValue STAMINA_DODGE_SHIELD_COST;
	public static final ForgeConfigSpec.BooleanValue STAMINA_LEVEL_UP;
	public static final ForgeConfigSpec.DoubleValue STAMINA_LEVEL_AMOUNT;
	public static final ForgeConfigSpec.BooleanValue WEAPON_BALANCE;
	public static final ForgeConfigSpec.BooleanValue ARROWS_BREAK_GROUND;
	public static final ForgeConfigSpec.IntValue SYRINGE_COOLDOWN;
	public static final ForgeConfigSpec.DoubleValue ARROW_BREAK_MOD;
	public static final ForgeConfigSpec.DoubleValue VANILLA_ARROW_SPREAD;
	public static final ForgeConfigSpec.DoubleValue VANILLA_ARROW_FIREPOWER;
	public static final ForgeConfigSpec.DoubleValue VANILLA_SPECIAL_ARROW_SPREAD;
	public static final ForgeConfigSpec.DoubleValue VANILLA_SPECIAL_ARROW_FIREPOWER;

	// food (1.12.2 ConfigStamina, ConfigHardcore food)
	public static final ForgeConfigSpec.DoubleValue FOOD_EAT_DELAY;
	public static final ForgeConfigSpec.DoubleValue FOOD_FAT;
	public static final ForgeConfigSpec.IntValue FOOD_FAT_THRESHOLD;
	public static final ForgeConfigSpec.IntValue FOOD_REPEAT_LIMIT;
	public static final ForgeConfigSpec.IntValue FOOD_DIRT_MAX;
	public static final ForgeConfigSpec.IntValue FOOD_DIRT_SKILL;
	public static final ForgeConfigSpec.BooleanValue FOOD_OVERHEAT;
	public static final ForgeConfigSpec.BooleanValue FOOD_COOK_BASICS;
	public static final ForgeConfigSpec.BooleanValue HUNTER_KNIFE;
	public static final ForgeConfigSpec.BooleanValue LESS_HUNT;
	public static final ForgeConfigSpec.BooleanValue DROP_RAWHIDE;

	// armour (1.12.2 ConfigArmour)
	public static final ForgeConfigSpec.BooleanValue ARMOUR_DAMAGE_TYPES;
	public static final ForgeConfigSpec.BooleanValue COGWORK_GRIEF;
	public static final ForgeConfigSpec.BooleanValue COGWORK_JUMP;
	public static final ForgeConfigSpec.DoubleValue COGWORK_FUEL;
	public static final ForgeConfigSpec.DoubleValue COGWORK_DURABILITY;
	public static final ForgeConfigSpec.DoubleValue COGWORK_RATING;
	public static final ForgeConfigSpec.IntValue COGWORK_APPAREL;
	public static final ForgeConfigSpec.BooleanValue ARMOUR_DEFLECT_ARROWS;
	public static final ForgeConfigSpec.BooleanValue ARMOUR_SLOWS;
	public static final ForgeConfigSpec.DoubleValue ARMOUR_MIN_SPEED;
	public static final ForgeConfigSpec.DoubleValue ARMOUR_SLOW_RATE;

	// client stamina bar
	public static final ForgeConfigSpec.IntValue STAMINA_BAR_X_ORIENT;
	public static final ForgeConfigSpec.IntValue STAMINA_BAR_Y_ORIENT;
	public static final ForgeConfigSpec.IntValue STAMINA_BAR_X;
	public static final ForgeConfigSpec.IntValue STAMINA_BAR_Y;
	public static final ForgeConfigSpec.IntValue STAMINA_BAR_DIRECTION;
	public static final ForgeConfigSpec.BooleanValue STAMINA_BREATH_SOUND;

	static
	{
		ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();
		common.push("materials");
		DISABLED_MATERIALS = common
				.comment("Custom materials (metal, wood, leather) that are not loaded, e.g. [\"tin\", \"ebony_wood\"].",
						"Items made of a disabled material show up as 'Any'. Needs a restart; a server's list applies to the clients that join it.")
				.defineListAllowEmpty(List.of("disabled"), List::of, o -> o instanceof String);
		common.pop();
		common.push("hardcore");
		HARDCORE_INGOTS = common
				.comment("Raw ores don't smelt into bars in a furnace: they need the bloomery/crucible")
				.define("hardcoreIngots", true);
		ALLOW_STONE_AGE = common.comment("The stone age: bare-handed stone gives sharp rocks, sharp rocks on leaves give sticks and vines,",
				"and the stone age recipes (dry rocks from cobblestone)").define("allowStoneAge", true);
		PREVENT_FURNACE_FOOD = common.comment("Food can't be cooked in a furnace").define("preventFurnaceFood", false);
		PREVENT_FURNACE_CERAMIC = common.comment("Ceramics (bricks, pots, moulds) can't be fired in a furnace").define("preventFurnaceCeramic", false);
		REMOVE_BOOKS_CRAFT = common.comment("Skill books can't be crafted (find them as loot only)").define("removeBooksCraft", false);
		REMOVE_TALISMANS_CRAFT = common.comment("Talismans can't be crafted (find them as loot only)").define("removeTalismansCraft", false);
		HOT_BURN = common
				.comment("Hot items burn you while they are in your inventory and can't be picked up by hand: use tongs.",
						"Blacksmith attire (the leather apron) protects you when this is off")
				.define("hotBurn", true);
		HARDCORE_QUENCH = common
				.comment("Quenching tools in plain water (instead of a trough) damages them")
				.define("hardcoreQuench", true);
		DRAGONFORGE_TEMPERATURE = common
				.comment("Total heat the forges within 4 blocks of the anvil need for the dragonforge ritual")
				.defineInRange("dragonforgeTemperature", 12250, 0, 1000000);
		BLAST_FURNACE_MAX_HEIGHT = common.comment("How many chambers a blast furnace can stack above its heater")
				.defineInRange("blastFurnaceMaxHeight", 16, 1, 64);
		WEAK_VANILLA_ITEMS = common.comment("Vanilla tools and armour are nearly useless (wooden tools last 5 uses, stone 10, iron 25,",
				"diamond 100, gold 1; vanilla armour a tenth of its durability). They can still be made. Needs a restart")
				.worldRestart().define("weakVanillaItems", true);
		REMOVE_CRAFT_BREAD = common.comment("Vanilla's crafting recipe for bread is removed (bake it in the oven)").define("removeCraftBread", true);
		REMOVE_CRAFT_PUMPKIN_PIE = common.comment("Vanilla's crafting recipe for pumpkin pie is removed (bake it)").define("removeCraftPumpkinPie", true);
		REMOVE_CRAFT_CAKE = common.comment("Vanilla's crafting recipe for cake is removed (kitchen bench)").define("removeCraftCake", true);
		REMOVE_CRAFT_FLINT_AND_STEEL = common.comment("Vanilla's crafting recipe for flint and steel is removed (anvil)").define("removeCraftFlintAndSteel", true);
		REMOVE_CRAFT_BUCKET = common.comment("Vanilla's crafting recipe for the bucket is removed (anvil)").define("removeCraftBucket", true);
		common.pop();
		common.push("tools");
		HANDPICK_BONUS = common.comment("Percent chance a handpick drops an ore's drop twice").defineInRange("handpickBonus", 20.0, 0.0, 100.0);
		HANDPICK_FORTUNE = common.comment("Fortune also applies to the handpick's bonus ore drop (it always applies to the ore itself and to random finds)")
				.define("handpickFortune", false);
		LUMBER_AXE_MAX_LOGS = common.comment("Most logs a lumber axe fells at once").defineInRange("lumberAxeMaxLogs", 150, 1, 10000);
		LUMBER_AXE_IGNORED_MODS = common.comment("Mod ids whose logs a lumber axe cuts one at a time (for mods with their own tree felling)")
				.defineListAllowEmpty(List.of("lumberAxeIgnoredMods"), List::of, o -> o instanceof String);
		HEAVY_TOOL_RUIN_CHANCE = common.comment("Percent of the extra blocks a heavy tool (lumber axe, heavy shovel, scythe...) breaks that drop nothing")
				.defineInRange("heavyToolRuinChance", 25.0, 0.0, 100.0);
		common.pop();
		common.push("skills");
		SKILLS_ENABLED = common
				.comment("Skills (artisanry, construction, provisioning, engineering, combat). When off nothing needs a skill level")
				.define("enabled", true);
		LEVEL_SPEED = common.comment("Multiplier on all skill XP gained").defineInRange("levelSpeed", 1.0, 0.0, 100.0);
		LEVEL_UP_DIFFICULTY = common
				.comment("How much more XP each level needs: XP for a level = 10 x (1 + 0.2 x difficulty x (level - 1))")
				.defineInRange("levelUpDifficulty", 1.5, 0.0, 100.0);
		common.pop();
		common.push("research");
		EASY_RESEARCH = common
				.comment("'Baby mode' research: entries are bought in the research book (with the skill levels) instead of studying artefacts")
				.define("easyResearch", false);
		UNLOCK_ALL_RESEARCH = common.comment("Every research entry starts unlocked (perks still need buying)").define("unlockAll", false);
		GIVE_RESEARCH_BOOK = common.comment("Players get a research book the first time they join").define("giveResearchBook", true);
		common.pop();
		common.push("world");
		MYTHIC_ORE_MESSAGE = common
				.comment("Mythic ore tells players within 10 blocks which direction its hum comes from")
				.define("mythicOreMessage", false);
		common.pop();
		common.push("stamina");
		STAMINA_ENABLED = common.comment("The stamina system: sprinting, jumping, fighting, mining and abilities tire you").define("enabled", true);
		STAMINA_MAX = common.comment("Base maximum stamina").defineInRange("maxStamina", 100.0, 1.0, 10000.0);
		STAMINA_DECAY = common.comment("How fast stamina drains").defineInRange("decayModifier", 1.0, 0.0, 100.0);
		STAMINA_REGEN = common.comment("How fast stamina comes back").defineInRange("regenModifier", 1.0, 0.0, 100.0);
		STAMINA_IDLE = common.comment("How long stamina pauses after use before it regenerates").defineInRange("idleModifier", 1.0, 0.0, 100.0);
		STAMINA_REGEN_SECONDS = common.comment("Seconds a full regeneration takes (before the modifiers)").defineInRange("regenSeconds", 15.0, 0.1, 1000.0);
		STAMINA_SCALE_DIFFICULTY = common.comment("Harder difficulties drain stamina faster").define("scaleWithDifficulty", false);
		STAMINA_WEAPON = common.comment("How much hitting with weapons drains").defineInRange("weaponModifier", 1.0, 0.0, 100.0);
		STAMINA_SPRINT = common.comment("How much sprinting drains").defineInRange("sprintModifier", 1.0, 0.0, 100.0);
		STAMINA_BOW = common.comment("How much drawing a bow drains").defineInRange("bowModifier", 1.0, 0.0, 100.0);
		STAMINA_MINING = common.comment("How much breaking blocks drains").defineInRange("miningModifier", 1.0, 0.0, 100.0);
		STAMINA_AFFECT_SPEED = common.comment("Running out of stamina slows you").define("affectSpeed", true);
		STAMINA_AFFECT_MINING = common.comment("Breaking blocks drains stamina, and weakens you when you're out").define("affectMining", true);
		STAMINA_EXHAUSTED_DAMAGE_DEALT = common.comment("Damage dealt when out of stamina (0.85 = 85%)").defineInRange("exhaustedDamageDealt", 0.85, 0.0, 10.0);
		STAMINA_EXHAUSTED_DAMAGE_TAKEN = common.comment("Damage taken when out of stamina (1.5 = 50% more)").defineInRange("exhaustedDamageTaken", 1.5, 1.0, 10.0);
		STAMINA_DODGE_FORCE = common.comment("How far a dodge carries you").defineInRange("dodgeForce", 1.0, 0.0, 10.0);
		STAMINA_DODGE_COST = common.comment("How much a dodge costs").defineInRange("dodgeCost", 1.0, 0.0, 100.0);
		STAMINA_DODGE_SHIELD_COST = common.comment("Extra stamina a dodge costs with a shield in the other hand").defineInRange("dodgeShieldCost", 100.0, 0.0, 10000.0);
		STAMINA_LEVEL_UP = common.comment("Each experience level adds to your maximum stamina").define("levelUp", false);
		STAMINA_LEVEL_AMOUNT = common.comment("Maximum stamina per experience level").defineInRange("levelAmount", 5.0, 0.0, 1000.0);
		common.pop();
		common.push("food");
		FOOD_EAT_DELAY = common.comment("Multiplied by a food's fat content to delay the next time you can eat MFR food")
				.defineInRange("eatDelayModifier", 10.0, 0.0, 1000.0);
		FOOD_FAT = common.comment("Multiplied by a food's fat content: grams of fat it puts on").defineInRange("fatModifier", 10.0, 0.0, 1000.0);
		FOOD_FAT_THRESHOLD = common.comment("Grams of fat past which max stamina drops (by a tenth of the fat)").defineInRange("fatThreshold", 400, 0, 100000);
		FOOD_REPEAT_LIMIT = common.comment("How many berries and the like you can eat in a row before you're sick").defineInRange("repeatLimit", 3, 1, 1000);
		FOOD_DIRT_MAX = common.comment("How dirty a kitchen bench can get before it must be washed").defineInRange("benchDirtMax", 100, 1, 100000);
		FOOD_DIRT_SKILL = common.comment("Provisioning skill cuts the dirt a recipe adds by (level / max level) / this").defineInRange("dirtSkillModifier", 2, 1, 1000);
		FOOD_OVERHEAT = common.comment("Food burns on a stove or in an oven that's too hot, or when left too long").define("overheat", true);
		FOOD_COOK_BASICS = common.comment("Stoves also cook any food a furnace can").define("stoveCooksBasics", true);
		HUNTER_KNIFE = common.comment("Animals only drop meat and hide when the killing blow is from a knife")
				.define("hunterKnife", false);
		LESS_HUNT = common.comment("Animals drop one of each meat (more with looting)").define("lessHunt", false);
		DROP_RAWHIDE = common.comment("Animals drop rawhide (by size) instead of leather").define("dropRawhide", true);
		common.pop();
		common.push("armour");
		ARMOUR_DAMAGE_TYPES = common.comment("Armour resists cutting, blunt and piercing blows differently; weapons deal a mix of them")
				.define("advancedDamageTypes", true);
		ARMOUR_DEFLECT_ARROWS = common.comment("Arrows the armour would bring down to half a heart or less glance off").define("deflectArrows", true);
		ARMOUR_SLOWS = common.comment("Heavy armour (over 20 kg worn) slows you down").define("slowMovement", true);
		ARMOUR_MIN_SPEED = common.comment("The slowest armour can make you, in percent").defineInRange("minSpeed", 10.0, 1.0, 100.0);
		ARMOUR_SLOW_RATE = common.comment("How quickly weight slows you down").defineInRange("slowRate", 1.0, 0.0, 100.0);
		ARMOUR_STEP_SOUND = common.comment("Very heavy armour (50 kg worn and more) clanks as you walk").define("stepSound", true);
		common.push("cogwork");
		COGWORK_GRIEF = common.comment("Cogwork suits trample: grass to dirt, glass and ice broken, plants and snow flattened")
				.define("grief", true);
		COGWORK_JUMP = common.comment("Cogwork suits can jump").define("jump", true);
		COGWORK_FUEL = common.comment("Multiplies the fuel each refined fuel item gives a suit").defineInRange("fuelModifier", 1.0, 0.0, 100.0);
		COGWORK_DURABILITY = common.comment("Multiplies how much damage plating takes before it's wrecked").defineInRange("durabilityModifier", 1.0, 0.01, 100.0);
		COGWORK_RATING = common.comment("Multiplies how much damage plating stops").defineInRange("ratingModifier", 1.0, 0.01, 100.0);
		COGWORK_APPAREL = common.comment("What you can wear inside a suit: -1 nothing, 0 light armour, 1 up to medium, 2 anything")
				.defineInRange("apparel", 0, -1, 2);
		common.pop();
		common.pop();
		common.push("weapons");
		WEAPON_BALANCE = common.comment("Heavy weapons throw your aim off balance when you swing them").define("balance", true);
		PARRY_SPEED = common.comment("Movement while parrying: multiplies vanilla's item-use slowdown by 1 + this (0 = as slow as vanilla blocking)")
				.defineInRange("parrySpeed", 1.5, 0.0, 10.0);
		SAVE_ARROWS = common.comment("Arrows and bolts that hit a creature stay in it and drop when it dies").define("saveArrows", true);
		HIT_SOUNDS = common.comment("Weapons make their own hit sounds (metal on flesh, blunt thuds...)").define("hitSounds", true);
		CRITICAL_LIMP = common.comment("Badly hurt or injured creatures limp and bleed").define("criticalLimp", true);
		SYRINGE_COOLDOWN = common.comment("Ticks before you can inject yourself with another syringe").defineInRange("syringeCooldown", 80, 0, 72000);
		ARROWS_BREAK_GROUND = common.comment("MFR arrows and bolts can break when they hit a block").define("arrowsBreakOnGround", true);
		ARROW_BREAK_MOD = common.comment("Multiplies the chance arrows break on blocks; higher breaks more").defineInRange("arrowBreakModifier", 1.0, 0.0, 100.0);
		VANILLA_ARROW_SPREAD = common.comment("Inaccuracy of plain vanilla arrows from MFR bows (a vanilla bow is 1), times the bow's own spread")
				.defineInRange("vanillaArrowSpread", 3.5, 0.0, 100.0);
		VANILLA_ARROW_FIREPOWER = common.comment("Speed of plain vanilla arrows from MFR bows (MFR arrows and vanilla bows use 3)")
				.defineInRange("vanillaArrowFirepower", 1.5, 0.0, 100.0);
		VANILLA_SPECIAL_ARROW_SPREAD = common.comment("Inaccuracy of tipped and spectral arrows from MFR bows").defineInRange("vanillaSpecialArrowSpread", 1.25, 0.0, 100.0);
		VANILLA_SPECIAL_ARROW_FIREPOWER = common.comment("Speed of tipped and spectral arrows from MFR bows").defineInRange("vanillaSpecialArrowFirepower", 3.0, 0.0, 100.0);
		common.pop();
		minefantasy.mfr.mob.MobConfig.define(common);
		minefantasy.mfr.world.structure.StructureConfig.define(common);
		minefantasy.mfr.compat.common.CompatConfig.defineCommon(common);
		COMMON_SPEC = common.build();

		ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
		client.push("tooltips");
		SHOW_WEIGHT = client.comment("Show the weight of material items").define("showWeight", true);
		client.pop();
		client.push("stamina_bar");
		STAMINA_BAR_X_ORIENT = client.comment("Which side the bar snaps to horizontally: -1 left, 0 middle, 1 right").defineInRange("xOrient", 1, -1, 1);
		STAMINA_BAR_Y_ORIENT = client.comment("Which side the bar snaps to vertically: -1 top, 0 middle, 1 bottom").defineInRange("yOrient", 1, -1, 1);
		STAMINA_BAR_X = client.comment("Offset from that point, (-) left (+) right").defineInRange("xPos", -82, -10000, 10000);
		STAMINA_BAR_Y = client.comment("Offset from that point, (-) up (+) down").defineInRange("yPos", -7, -10000, 10000);
		STAMINA_BAR_DIRECTION = client.comment("Which way the bar empties: -1 to the left, 0 to the middle, 1 to the right").defineInRange("direction", 1, -1, 1);
		STAMINA_BREATH_SOUND = client.comment("Heavy breathing when low on stamina").define("breathSound", true);
		client.pop();
		minefantasy.mfr.compat.common.CompatConfig.defineClient(client);
		CLIENT_SPEC = client.build();
	}

	private MFRConfig() {}

	public static void register()
	{
		ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, COMMON_SPEC);
		ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
	}

	/**
	 * Materials load during mod construction, before Forge has read the config file, so this reads the TOML by hand.
	 */
	public static boolean isMaterialDisabled(String name)
	{
		return ConfigEarlyReader.disabledMaterials().contains(name);
	}

	/** Config value, or its default while the config isn't loaded (early load, or client without a server config) */
	public static boolean get(ForgeConfigSpec.BooleanValue value)
	{
		return COMMON_SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	public static double get(ForgeConfigSpec.DoubleValue value)
	{
		return COMMON_SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	public static int get(ForgeConfigSpec.IntValue value)
	{
		return COMMON_SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	public static float getF(ForgeConfigSpec.DoubleValue value)
	{
		return (float) get(value);
	}

	/** Client config value, or its default before the config loads */
	public static int client(ForgeConfigSpec.IntValue value)
	{
		return CLIENT_SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	public static boolean client(ForgeConfigSpec.BooleanValue value)
	{
		return CLIENT_SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	public static boolean mythicOreMessage()
	{
		return COMMON_SPEC.isLoaded() && MYTHIC_ORE_MESSAGE.get();
	}

	/** Safe client getter: config values throw if read before the config is loaded */
	public static boolean showWeight()
	{
		return !CLIENT_SPEC.isLoaded() || SHOW_WEIGHT.get();
	}
}
