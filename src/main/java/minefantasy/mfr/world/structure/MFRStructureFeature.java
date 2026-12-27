/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.world.structure;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Starts an MFR structure in an overworld chunk on its grid, with its chance (1.12.2 WorldGenStructure). Only the
 * spot is chosen here; a marker builds the structure once the chunk is part of the running world, piece by piece, as
 * 1.12.2 did.
 */
public class MFRStructureFeature extends Feature<NoneFeatureConfiguration> {

	public enum Kind {
		ANCIENT_FORGE, ANCIENT_ALTAR, DWARVEN_STRONGHOLD
	}

	private final Kind kind;

	public MFRStructureFeature(Codec<NoneFeatureConfiguration> codec, Kind kind)
	{
		super(codec);
		this.kind = kind;
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context)
	{
		WorldGenLevel level = context.level();
		if (level.getLevel().dimension() != Level.OVERWORLD)
			return false;
		ChunkPos chunk = new ChunkPos(context.origin());
		RandomSource random = context.random();
		int grid;
		double chance;
		switch (kind)
		{
			case ANCIENT_FORGE ->
			{
				grid = StructureConfig.FORGE_GRID.get();
				chance = StructureConfig.FORGE_CHANCE.get();
			}
			case ANCIENT_ALTAR ->
			{
				grid = StructureConfig.ALTAR_GRID.get();
				chance = StructureConfig.ALTAR_CHANCE.get();
			}
			default ->
			{
				grid = StructureConfig.STRONGHOLD_GRID.get();
				chance = StructureConfig.STRONGHOLD_CHANCE.get();
			}
		}
		if (chunk.x % grid != 0 || chunk.z % grid != 0 || random.nextFloat() >= chance)
			return false;
		StructureStart.Plan plan = find(level, random, chunk.getMinBlockX(), chunk.getMinBlockZ());
		if (plan == null)
			return false;
		StructureStart.mark(level, plan);
		return true;
	}

	/** The first spot in the chunk that fits (1.12.2 generateAncientForge, generateAncientAlter, generateDwarvenStronghold) */
	private StructureStart.Plan find(WorldGenLevel level, RandomSource random, int x, int z)
	{
		switch (kind)
		{
			case ANCIENT_ALTAR ->
			{
				for (int dx = 0; dx < 16; dx++)
				{
					StructureStart.Plan plan = StructureStart.ANCIENT_ALTAR.plan(level, random, x + dx, z);
					if (plan != null)
						return plan;
				}
				return null;
			}
			case ANCIENT_FORGE ->
			{
				for (int dx = 0; dx < 16; dx++)
					for (int dz = 0; dz < 16; dz++)
					{
						StructureStart.Plan plan = StructureStart.ANCIENT_FORGE.plan(level, random, x + dx, z + dz);
						if (plan != null)
							return plan;
					}
				return null;
			}
			default ->
			{
				for (int dx = 0; dx < 16; dx++)
					for (int dz = 0; dz < 16; dz++)
					{
						StructureStart.Plan plan = StructureStart.DWARVEN_STRONGHOLD.plan(level, random, x + dx, z + dz);
						if (plan != null)
							return plan;
					}
				return StructureStart.DWARVEN_STRONGHOLD_SURFACE.plan(level, random, x + random.nextInt(16), z + random.nextInt(16));
			}
		}
	}

	/** For the placer items: the structure at this column, in a running world */
	public static boolean placeAt(Level level, RandomSource random, BlockPos pos, Kind kind)
	{
		StructureStart.Plan plan = switch (kind)
		{
			case ANCIENT_FORGE -> StructureStart.ANCIENT_FORGE.plan(level, random, pos.getX(), pos.getZ());
			case ANCIENT_ALTAR -> StructureStart.ANCIENT_ALTAR.plan(level, random, pos.getX(), pos.getZ());
			case DWARVEN_STRONGHOLD ->
			{
				StructureStart.Plan cliff = StructureStart.DWARVEN_STRONGHOLD.plan(level, random, pos.getX(), pos.getZ());
				yield cliff != null ? cliff : StructureStart.DWARVEN_STRONGHOLD_SURFACE.plan(level, random, pos.getX(), pos.getZ());
			}
		};
		if (plan == null)
			return false;
		StructureStart.build(level, plan, random);
		return true;
	}
}
