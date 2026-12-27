/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.world.structure;

import minefantasy.mfr.init.MFRBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import javax.annotation.Nullable;

/**
 * Where a structure can start (1.12.2 WorldGenStructureBase, WorldGenAncientForge, WorldGenAncientAltar and
 * WorldGenDwarvenStronghold): the top of the ground in a column, and a facing that fits.
 * <ul>
 * <li>Ancient forge: dug into a hillside, its entrance facing open air with solid rock behind, above y 67.</li>
 * <li>Ancient altar: on open ground under the sky above y 66, any facing.</li>
 * <li>Dwarven stronghold: dug into solid ground above y 60, or failing that built on the surface facing any way.</li>
 * </ul>
 */
public enum StructureStart {
	ANCIENT_FORGE("ancient_forge_entry", 67, false),
	ANCIENT_ALTAR("ancient_altar", 66, true),
	DWARVEN_STRONGHOLD("ds_entry", 60, false),
	DWARVEN_STRONGHOLD_SURFACE("ds_entry_surface", 60, true);

	/** The first piece: its name, where it goes and which way it faces */
	public record Plan(String piece, BlockPos pos, Direction facing) {}

	private final String piece;
	private final int minY;
	private final boolean randomFacing;

	StructureStart(String piece, int minY, boolean randomFacing)
	{
		this.piece = piece;
		this.minY = minY;
		this.randomFacing = randomFacing;
	}

	/** The plan for this column, if the structure fits there (1.12.2 generate, without building) */
	@Nullable
	public Plan plan(LevelAccessor level, RandomSource random, int x, int z)
	{
		int top = Math.min(level.getMaxBuildHeight() - 1, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z));
		for (int y = top; y >= minY; y--)
		{
			BlockPos ground = new BlockPos(x, y, z);
			if (!isAcceptableOrigin(level, ground))
				continue;
			BlockPos origin = ground.above();
			if (randomFacing)
			{
				Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
				return fits(level, origin, facing) ? plan(origin, facing) : null;
			}
			for (Direction facing : new Direction[] {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST})
				if (fits(level, origin, facing))
					return plan(origin, facing);
			return null;
		}
		return null;
	}

	private Plan plan(BlockPos origin, Direction facing)
	{
		// the stronghold's entry sits one lower, on the ground itself
		BlockPos start = this == DWARVEN_STRONGHOLD || this == DWARVEN_STRONGHOLD_SURFACE ? origin.below() : origin;
		return new Plan(piece, start, facing);
	}

	private boolean isAcceptableOrigin(LevelAccessor level, BlockPos pos)
	{
		BlockState state = level.getBlockState(pos);
		if (!isValidGround(state))
			return false;
		return this != ANCIENT_ALTAR || level.canSeeSkyFromBelowWater(pos.above(2));
	}

	/** Stone, dirt or grass (1.12.2 Material.ROCK, GROUND, GRASS) */
	private static boolean isValidGround(BlockState state)
	{
		if (!state.isSolid())
			return false;
		return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(net.minecraftforge.common.Tags.Blocks.STONE)
				|| state.is(net.minecraftforge.common.Tags.Blocks.COBBLESTONE) || state.is(Blocks.GRAVEL) || state.is(BlockTags.TERRACOTTA);
	}

	private boolean fits(LevelAccessor level, BlockPos origin, Direction facing)
	{
		switch (this)
		{
			case ANCIENT_FORGE ->
			{
				// a cliff: rock a block or two ahead, open air behind where the entrance is
				for (int x = -1; x <= 1; x++)
					for (int y = 0; y < 3; y++)
					{
						for (int z = 1; z <= 2; z++)
						{
							BlockState state = level.getBlockState(StructureModule.offset(origin, x, y, z, facing));
							if (!state.canOcclude() || !state.isSolid())
								return false;
						}
						for (int z = 0; z > -2; z--)
							if (level.getBlockState(StructureModule.offset(origin, x, y, z, facing)).isSolid())
								return false;
					}
				return true;
			}
			case DWARVEN_STRONGHOLD ->
			{
				// solid ground for the entry hall
				BlockPos entry = origin.below();
				for (int x = -3; x <= 3; x++)
					for (int y = 0; y < 5; y++)
						for (int z = 4; z <= 8; z++)
						{
							BlockState state = level.getBlockState(StructureModule.offset(entry, x, y, z, facing));
							if (!state.canOcclude() || !state.isSolid())
								return false;
						}
				return true;
			}
			default ->
			{
				return true;
			}
		}
	}

	/** Builds the first piece now, in a running world (the placer items; worldgen leaves a marker instead) */
	public static void build(Level level, Plan plan, RandomSource random)
	{
		StructureModule.placeStructure(plan.piece(), "normal", 0, 0, level, plan.pos(), plan.facing(), random);
	}

	/** Leaves the first piece for a marker to build once the chunk is in a running world */
	public static void mark(LevelAccessor level, Plan plan)
	{
		BlockState previous = level.getBlockState(plan.pos());
		BlockState state = MFRBlocks.WORLD_GEN_MARKER.get().defaultBlockState();
		level.setBlock(plan.pos(), state, 2);
		// Hand the chunk the marker's saved data instead of making the block entity through getBlockEntity: that
		// left a pending DUMMY tag behind which warned once the marker had built over it (audit MFR-014)
		WorldGenMarkerBlockEntity marker = new WorldGenMarkerBlockEntity(plan.pos(), state);
		marker.set(plan.piece(), "normal", 0, 0, previous, plan.facing(), 0);
		level.getChunk(plan.pos()).setBlockEntityNbt(marker.saveWithFullMetadata());
	}
}
