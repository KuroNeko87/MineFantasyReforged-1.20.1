/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import minefantasy.mfr.init.MFRWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * {@code minefantasyreforged:climate} placement filter: only places in biomes whose temperature and downfall are inside
 * [min, max), like 1.12.2 WorldGenBiological.isBiomeInConstraint for berry bushes and trees.
 */
public class ClimateFilter extends PlacementFilter {

	public static final Codec<ClimateFilter> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.FLOAT.fieldOf("min_temperature").forGetter(f -> f.minTemperature),
			Codec.FLOAT.fieldOf("max_temperature").forGetter(f -> f.maxTemperature),
			Codec.FLOAT.fieldOf("min_downfall").forGetter(f -> f.minDownfall),
			Codec.FLOAT.fieldOf("max_downfall").forGetter(f -> f.maxDownfall)
	).apply(instance, ClimateFilter::new));

	private final float minTemperature;
	private final float maxTemperature;
	private final float minDownfall;
	private final float maxDownfall;

	public ClimateFilter(float minTemperature, float maxTemperature, float minDownfall, float maxDownfall)
	{
		this.minTemperature = minTemperature;
		this.maxTemperature = maxTemperature;
		this.minDownfall = minDownfall;
		this.maxDownfall = maxDownfall;
	}

	@Override
	protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos)
	{
		Biome.ClimateSettings climate = context.getLevel().getBiome(pos).value().getModifiedClimateSettings();
		return climate.temperature() >= minTemperature && climate.temperature() < maxTemperature
				&& climate.downfall() >= minDownfall && climate.downfall() < maxDownfall;
	}

	@Override
	public PlacementModifierType<?> type()
	{
		return MFRWorldgen.CLIMATE.get();
	}
}
