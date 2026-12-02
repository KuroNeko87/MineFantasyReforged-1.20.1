/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Minotaur kinds and ranks (1.12.2 MinotaurBreed): brown, dread (nether) and frost minotaurs, each lesser, warrior,
 * elite or warlord. Ranks above lesser carry forged weapons, are smarter in a fight and never despawn; warlords throw
 * bombs. Their stats live in the config (MobConfig).
 */
public final class MinotaurBreed {

	public static final int BROWN = 0;
	public static final int NETHER = 1;
	public static final int FROST = 2;

	private static final String[][] NAMES = {
			{"minotaur", "minotaur_guard", "minotaur_elite", "minotaur_boss"},
			{"dread_minotaur", "dread_minotaur_guard", "dread_minotaur_elite", "dread_minotaur_boss"},
			{"frost_minotaur", "frost_minotaur_guard", "frost_minotaur_elite", "frost_minotaur_boss"}};
	private static final String[] TEXTURES = {"brown", "nether", "white"};
	private static final String[] RANK_TEXTURES = {"", "guard_", "elite_", "boss_"};
	private static final int[][] XP = {{10, 20, 40, 100}, {15, 25, 50, 150}, {15, 25, 50, 120}};
	/** The metal of their weapons, by rank */
	private static final String[] WEAPONS = {null, "iron", "steel", "obsidian"};

	private MinotaurBreed() {}

	public static int clampSpecies(int species)
	{
		return Math.max(0, Math.min(2, species));
	}

	public static int clampTier(int tier)
	{
		return Math.max(0, Math.min(3, tier));
	}

	/** Lang key, e.g. entity.frost_minotaur_guard.name */
	public static String getName(int species, int tier)
	{
		return "entity." + NAMES[clampSpecies(species)][clampTier(tier)] + ".name";
	}

	/** minotaur_guard_white, minotaur_nether_bloodied... under textures/models/monster/minotaur */
	public static String getTexture(int species, int tier, boolean bloodied)
	{
		return "minotaur_" + RANK_TEXTURES[clampTier(tier)] + TEXTURES[clampSpecies(species)] + (bloodied ? "_bloodied" : "");
	}

	public static int getXp(int species, int tier)
	{
		return XP[clampSpecies(species)][clampTier(tier)];
	}

	public static String getWeaponMetal(int tier)
	{
		return WEAPONS[clampTier(tier)];
	}

	/** Higher ranks read a fight: 0 lesser to 3 warlord */
	public static int getIntelligence(int tier)
	{
		return clampTier(tier);
	}

	public static boolean throwsBombs(int tier)
	{
		return clampTier(tier) == 3;
	}

	/** Lesser minotaurs come and go; the ranked ones guard their ground */
	public static boolean isSpecial(int tier)
	{
		return clampTier(tier) > 0;
	}

	public static float getHealth(int tier)
	{
		return MobConfig.MINOTAUR_HEALTH[clampTier(tier)].get();
	}

	public static float getPound(int tier)
	{
		return MobConfig.MINOTAUR_POUND[clampTier(tier)].get();
	}

	public static float getGore(int tier)
	{
		return MobConfig.MINOTAUR_GORE[clampTier(tier)].get();
	}

	public static float getBeserk(int tier)
	{
		return MobConfig.MINOTAUR_BESERK[clampTier(tier)].get();
	}

	public static int getBeserkThreshold(int tier)
	{
		return MobConfig.MINOTAUR_BESERK_THRESHOLD[clampTier(tier)].get();
	}

	public static int getDisarmChance(int tier)
	{
		return MobConfig.MINOTAUR_DISARM[clampTier(tier)].get();
	}

	public static int getGrabChance(int tier, boolean beserk)
	{
		return (beserk ? MobConfig.MINOTAUR_GRAB_BESERK : MobConfig.MINOTAUR_GRAB)[clampTier(tier)].get();
	}

	public static int getThrowChance(int tier)
	{
		return MobConfig.MINOTAUR_THROW[clampTier(tier)].get();
	}

	/** Armour rating, plus the frost or dread hide */
	public static int getArmourRating(int species, int tier)
	{
		int rating = MobConfig.MINOTAUR_ARMOUR[clampTier(tier)].get();
		if (species == FROST)
			rating += MobConfig.MINOTAUR_FROST_ARMOUR.get();
		else if (species == NETHER)
			rating += MobConfig.MINOTAUR_DREAD_ARMOUR.get();
		return rating;
	}

	/** Nether minotaurs in the nether, frost ones in the cold, brown ones elsewhere (1.12.2 getEnvironment) */
	public static int getSpecies(Level level, BlockPos pos)
	{
		Holder<Biome> biome = level.getBiome(pos);
		if (biome.is(BiomeTags.IS_NETHER))
			return NETHER;
		if (biome.value().coldEnoughToSnow(pos) || biome.value().getBaseTemperature() <= 0.25F)
			return FROST;
		return BROWN;
	}
}
