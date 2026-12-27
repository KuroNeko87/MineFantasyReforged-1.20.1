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
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Dragon colours (1.12.2 DragonBreed): which breath, which model and picture, and how they fight. Each comes in four
 * ages (young, adult, mature, elder); the ancient dragon is a breed of its own.
 */
public enum DragonBreed {
	RED("red", "dragon_red", DragonBreath.FIRE, 200, 300),
	WHITE("white", "dragon_frost", DragonBreath.FROST, 200, 300),
	GREEN("green", "dragon_green", DragonBreath.POISON, 100, 200),
	ASH("ash", "dragon_ash", DragonBreath.ASH, 200, 300),
	/** The ancient dragon */
	DIRE("dire", "dragon_ancient", DragonBreath.FIRE, 300, 300);

	public static final String[] TIER_NAMES = {"dragon_young", "dragon", "dragon_mature", "dragon_elder", "dragon_ancient"};
	private static final float[] REGEN = {0F, 0F, 1F, 2F, 5F};

	private final String name;
	private final String texture;
	private final DragonBreath breath;
	private final int youngDisengage;
	private final int disengage;

	DragonBreed(String name, String texture, DragonBreath breath, int youngDisengage, int disengage)
	{
		this.name = name;
		this.texture = texture;
		this.breath = breath;
		this.youngDisengage = youngDisengage;
		this.disengage = disengage;
	}

	public String getName()
	{
		return name;
	}

	public String getTexture()
	{
		return texture;
	}

	public DragonBreath getBreath()
	{
		return breath;
	}

	/** One in this many ticks it breaks off and circles away */
	public int getDisengageChance(int tier)
	{
		return tier == 0 ? youngDisengage : disengage;
	}

	public static float getRegen(int tier)
	{
		return REGEN[clamp(tier)];
	}

	public static float getHealth(int tier)
	{
		return MobConfig.DRAGON_HEALTH[clamp(tier)].get();
	}

	public static float getBite(int tier)
	{
		return MobConfig.DRAGON_BITE[clamp(tier)].get();
	}

	public static float getBreathDamage(int tier)
	{
		return MobConfig.DRAGON_BREATH[clamp(tier)].get();
	}

	public static int clamp(int tier)
	{
		return Math.max(0, Math.min(4, tier));
	}

	public static DragonBreed byName(String name)
	{
		for (DragonBreed breed : values())
			if (breed.name.equals(name))
				return breed;
		return RED;
	}

	/**
	 * The breed of the land it comes to (1.12.2 getBreedForBiome): the nether brings red or ash, dry lands ash, cold
	 * ones frost, wet ones, seas and rain green, the rest red. Ancients are always dire.
	 */
	public static DragonBreed forPlace(Level level, BlockPos pos, int tier, RandomSource random)
	{
		if (tier >= 4)
			return DIRE;
		Holder<Biome> holder = level.getBiome(pos);
		if (holder.is(BiomeTags.IS_NETHER))
			return random.nextBoolean() ? ASH : RED;
		Biome biome = holder.value();
		if (!biome.hasPrecipitation())
			return ASH;
		if (biome.coldEnoughToSnow(pos) || biome.getBaseTemperature() <= 0.25F)
			return WHITE;
		if (biome.getModifiedClimateSettings().downfall() > 0.85F || holder.is(BiomeTags.IS_OCEAN)
				|| (level.isRaining() && biome.getBaseTemperature() < 1F))
			return GREEN;
		return RED;
	}
}
