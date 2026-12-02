/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/**
 * Dragon and minotaur settings (1.12.2 ConfigMobs), in the common config under "mobs". Where they spawn and how often
 * minotaurs do is data driven: data/minefantasyreforged/forge/biome_modifier/*_spawns.json.
 */
public final class MobConfig {

	/** Young, adult, mature (dire), elder, ancient */
	public static final String[] DRAGON_TIERS = {"young", "adult", "mature", "elder", "ancient"};
	/** Lesser, warrior (guard), elite, warlord (boss) */
	public static final String[] MINOTAUR_TIERS = {"lesser", "warrior", "elite", "warlord"};

	public static ForgeConfigSpec.IntValue[] DRAGON_HEALTH = new ForgeConfigSpec.IntValue[5];
	public static ForgeConfigSpec.IntValue[] DRAGON_BITE = new ForgeConfigSpec.IntValue[5];
	public static ForgeConfigSpec.IntValue[] DRAGON_BREATH = new ForgeConfigSpec.IntValue[5];
	public static ForgeConfigSpec.IntValue DRAGON_INTERVAL;
	public static ForgeConfigSpec.DoubleValue DRAGON_CHANCE;
	public static ForgeConfigSpec.ConfigValue<List<? extends String>> DRAGON_DIMENSIONS;
	public static ForgeConfigSpec.BooleanValue DRAGON_GRIEF_FIRE;
	public static ForgeConfigSpec.BooleanValue DRAGON_GRIEF;
	public static ForgeConfigSpec.BooleanValue DRAGON_MESSAGE;
	public static ForgeConfigSpec.DoubleValue DRAGON_HEART_CHANCE;

	public static ForgeConfigSpec.IntValue[] MINOTAUR_HEALTH = new ForgeConfigSpec.IntValue[4];
	public static ForgeConfigSpec.IntValue[] MINOTAUR_POUND = new ForgeConfigSpec.IntValue[4];
	public static ForgeConfigSpec.IntValue[] MINOTAUR_GORE = new ForgeConfigSpec.IntValue[4];
	public static ForgeConfigSpec.IntValue[] MINOTAUR_BESERK = new ForgeConfigSpec.IntValue[4];
	public static ForgeConfigSpec.IntValue[] MINOTAUR_BESERK_THRESHOLD = new ForgeConfigSpec.IntValue[4];
	public static ForgeConfigSpec.IntValue[] MINOTAUR_DISARM = new ForgeConfigSpec.IntValue[4];
	public static ForgeConfigSpec.IntValue[] MINOTAUR_GRAB = new ForgeConfigSpec.IntValue[4];
	public static ForgeConfigSpec.IntValue[] MINOTAUR_GRAB_BESERK = new ForgeConfigSpec.IntValue[4];
	public static ForgeConfigSpec.IntValue[] MINOTAUR_THROW = new ForgeConfigSpec.IntValue[4];
	public static ForgeConfigSpec.IntValue[] MINOTAUR_ARMOUR = new ForgeConfigSpec.IntValue[4];
	public static ForgeConfigSpec.IntValue MINOTAUR_FROST_ARMOUR;
	public static ForgeConfigSpec.IntValue MINOTAUR_DREAD_ARMOUR;

	public static ForgeConfigSpec.BooleanValue UPGRADE_MOBS;
	public static ForgeConfigSpec.DoubleValue ZOMBIE_WEAPON_CHANCE;
	public static ForgeConfigSpec.BooleanValue FAST_ZOMBIES;
	public static ForgeConfigSpec.BooleanValue SWORD_SKELETONS;
	public static ForgeConfigSpec.BooleanValue SPIDER_RIDERS;

	private static final int[][] DRAGON_DEFAULTS = {{60, 4, 2}, {100, 7, 5}, {200, 8, 8}, {500, 14, 10}, {1000, 20, 10}};
	/** health, pound, gore, beserk, threshold %, disarm %, grab %, grab when beserk %, throw %, armour rating */
	private static final int[][] MINOTAUR_DEFAULTS = {{30, 5, 5, 7, 25, 10, 5, 10, 20, 0}, {30, 6, 7, 8, 35, 10, 5, 10, 20, 100},
			{50, 6, 6, 8, 40, 20, 10, 20, 20, 400}, {60, 8, 10, 10, 40, 40, 20, 40, 20, 600}};

	private MobConfig() {}

	public static void define(ForgeConfigSpec.Builder builder)
	{
		builder.push("mobs");
		builder.push("dragons");
		for (int tier = 0; tier < DRAGON_TIERS.length; tier++)
		{
			builder.push(DRAGON_TIERS[tier]);
			DRAGON_HEALTH[tier] = builder.defineInRange("health", DRAGON_DEFAULTS[tier][0], 1, 100000);
			DRAGON_BITE[tier] = builder.defineInRange("biteDamage", DRAGON_DEFAULTS[tier][1], 0, 10000);
			DRAGON_BREATH[tier] = builder.defineInRange("breathDamage", DRAGON_DEFAULTS[tier][2], 0, 10000);
			builder.pop();
		}
		DRAGON_INTERVAL = builder.comment("Ticks between dragon visits (12000 is twice a day); each visit has a chance of a dragon")
				.defineInRange("spawnInterval", 12000, 20, 10000000);
		DRAGON_CHANCE = builder.comment("Percent chance (0-100) a dragon comes at each visit").defineInRange("spawnChance", 5.0, 0.0, 100.0);
		DRAGON_DIMENSIONS = builder.comment("Dimensions dragons visit. The nether also gets natural dragon spawns (see the biome modifier).")
				.defineListAllowEmpty(List.of("dimensions"), () -> List.of("minecraft:overworld", "minecraft:the_nether"), o -> o instanceof String);
		DRAGON_GRIEF_FIRE = builder.comment("Fire breath starts fires").define("griefFire", true);
		DRAGON_GRIEF = builder.comment("Frost breath freezes water and snows, fire melts ice and shatters glass, landings shatter glass (needs mobGriefing)")
				.define("griefBlocks", true);
		DRAGON_MESSAGE = builder.comment("Players near a dragon's arrival get a message").define("arrivalMessage", true);
		DRAGON_HEART_CHANCE = builder.comment("Multiplies the chance of a dragon heart from mature and adult dragons")
				.defineInRange("heartChance", 1.0, 0.0, 100.0);
		builder.pop();
		builder.push("minotaurs");
		for (int tier = 0; tier < MINOTAUR_TIERS.length; tier++)
		{
			int[] d = MINOTAUR_DEFAULTS[tier];
			builder.push(MINOTAUR_TIERS[tier]);
			MINOTAUR_HEALTH[tier] = builder.defineInRange("health", d[0], 1, 100000);
			MINOTAUR_POUND[tier] = builder.defineInRange("poundDamage", d[1], 0, 10000);
			MINOTAUR_GORE[tier] = builder.defineInRange("goreDamage", d[2], 0, 10000);
			MINOTAUR_BESERK[tier] = builder.defineInRange("beserkDamage", d[3], 0, 10000);
			MINOTAUR_BESERK_THRESHOLD[tier] = builder.comment("Goes beserk below this percent of its health").defineInRange("beserkThreshold", d[4], 0, 100);
			MINOTAUR_DISARM[tier] = builder.comment("Percent chance a power attack disarms a blocking player").defineInRange("disarmChance", d[5], 0, 100);
			MINOTAUR_GRAB[tier] = builder.comment("Percent chance a hit grabs the target").defineInRange("grabChance", d[6], 0, 100);
			MINOTAUR_GRAB_BESERK[tier] = builder.defineInRange("grabChanceBeserk", d[7], 0, 100);
			MINOTAUR_THROW[tier] = builder.comment("Percent chance a hit throws a held target").defineInRange("throwChance", d[8], 0, 100);
			MINOTAUR_ARMOUR[tier] = builder.comment("Armour rating, 100 per 'point'").defineInRange("armourRating", d[9], 0, 100000);
			builder.pop();
		}
		MINOTAUR_FROST_ARMOUR = builder.comment("Extra armour rating of frost minotaurs").defineInRange("frostArmourBonus", 50, 0, 100000);
		MINOTAUR_DREAD_ARMOUR = builder.comment("Extra armour rating of dread (nether) minotaurs").defineInRange("dreadArmourBonus", 100, 0, 100000);
		builder.pop();
		builder.push("upgrades");
		UPGRADE_MOBS = builder.comment("Zombies may spawn with forged iron weapons, zombie knights (steel plate) and brutes (iron mail),",
				"skeletons with bronze swords, wither skeletons with encrusted and zombified piglins with obsidian weapons")
				.define("upgradeMobs", true);
		ZOMBIE_WEAPON_CHANCE = builder.comment("Multiplies the chance of a zombie getting a weapon (doubled on hard, halved on peaceful)")
				.defineInRange("zombieWeaponChance", 1.0, 0.0, 100.0);
		FAST_ZOMBIES = builder.comment("Ordinary zombies move faster").define("fastZombies", true);
		SWORD_SKELETONS = builder.comment("A third of skeletons carry bronze swords").define("swordSkeletons", true);
		SPIDER_RIDERS = builder.comment("Spiders may carry a witch or a creeper (harder difficulties more often). 1.12.2 only did this",
				"when upgradeMobs was off, which looked like a slip, so it has its own switch here").define("spiderRiders", false);
		builder.pop();
		builder.pop();
	}
}
