/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.world.structure.pieces;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.block.ForgeBlock;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.world.structure.StructureConfig;
import minefantasy.mfr.world.structure.StructureLoot;
import minefantasy.mfr.world.structure.StructureModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

public class StructureGenDSCrossroads extends StructureModule {
	protected ResourceLocation lootType = BuiltInLootTables.SIMPLE_DUNGEON;
	protected BlockState FLOOR = MFRBlocks.COBBLE_BRICK.get().defaultBlockState();

	public StructureGenDSCrossroads(Level world, BlockPos pos, Direction facing, RandomSource random) {
		super(world, pos, facing, random);
	}

	@Override
	public boolean canGenerate() {
		if (lengthId == -100) {
			return true;
		}
		int width_span = getWidthSpan();
		int depth = getDepthSpan();
		int height = getHeight();
		int filledSpaces = 0, emptySpaces = 0;
		for (int x = -width_span; x <= width_span; x++) {
			for (int y = 0; y <= height; y++) {
				for (int z = 1; z <= depth; z++) {
					BlockState block = world.getBlockState(offsetPos(x, y, z, facing));
					if (!allowBuildOverBlock(block) || this.isUnbreakable(world, x, y, z, facing)) {
						return false;
					}
					if (!block.isSolid()) {
						++emptySpaces;
					} else {
						++filledSpaces;
					}
				}
			}
		}
		if (false) {
			return true;
		}
		return ((float) emptySpaces / (float) (emptySpaces + filledSpaces)) < StructureConfig.MAX_AIR;// at
		// least
		// 75%
		// full
	}


	@Override
	public void generate() {
		if (lengthId == -100) {
			this.lengthId = StructureConfig.STRONGHOLD_LENGTH.get();
			this.deviationCount = StructureConfig.STRONGHOLD_DEVIATIONS.get();
		}

		int width_span = getWidthSpan();
		int depth = getDepthSpan();
		int height = getHeight();
		for (int x = -width_span; x <= width_span; x++) {
			for (int z = 0; z <= depth; z++) {
				BlockState state;
				// FLOOR
				state = getFloor(width_span, depth, x, z);
				if (state != null) {
					placeBlockWithState(world, state, x, 0, z);
				}
				// WALLS
				for (int y = 1; y <= height + 1; y++) {
					state = getWalls(width_span, depth, x, z);
					if (state != null) {

						placeBlockWithState(world, state, x, y, z);
					}
				}
				// CEILING
				state = getCeiling(width_span, depth, x, z);
				if (state != null) {
					placeBlockWithState(world, state, x, height + 1, z);
				}

				// TRIM
				state = getTrim(width_span, depth, x, z);
				if (state != null) {
					placeBlockWithState(world, state, x, height, z);
					placeBlockWithState(world, state, x, 4, z);
					if (state == MFRBlocks.REINFORCED_STONE_FRAMED.get().defaultBlockState()) {
						for (int h = height - 1; h > 1; h--) {
							if (h == 5){
								placeBlock(world, Blocks.GLOWSTONE, x, h, z);
							}
							else if (h == 2){
								placeBlock(world, MFRBlocks.REINFORCED_STONE_ENGRAVED_0.get(), x, h, z );
							}
							else {
								placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x, h, z);
							}
						}
						placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(), x, 1, z);
					}
				}

			}
		}

		// DOORWAY
		buildDoorway();

		generateCrossroad();
	}

	protected void buildDoorway() {
		for (int x = -1; x <= 1; x++) {
			for (int y = 1; y <= 3; y++) {
				for (int z = 0; z >= -1; z--) {
					placeBlock(world, Blocks.AIR, x, y, z);
				}
			}
		}
	}

	protected int getHeight() {
		return 7;
	}

	protected int getDepthSpan() {
		return 19;
	}

	protected int getWidthSpan() {
		return 7;
	}

	private BlockState getTrim(int radius, int depth, int x, int z) {
		if (x == -radius || x == radius || z == depth || z == 0) {
			return null;
		}
		if (x == -(radius - 1) || x == (radius - 1)) {
			if (z == (int) Math.ceil((float) depth / 2) || z == (int) Math.floor((float) depth / 2)) {
				return MFRBlocks.REINFORCED_STONE_FRAMED.get().defaultBlockState();
			}
		}
		if (x == -(radius - 1) || x == (radius - 1) || z == (depth - 1) || z == 1) {
			if ((x == -(radius - 1) && (z == (depth - 1) || z == 1)) || (x == (radius - 1) && (z == (depth - 1) || z == 1))) {
				return MFRBlocks.REINFORCED_STONE_FRAMED.get().defaultBlockState();
			}
			Block block = MFRBlocks.REINFORCED_STONE.get();
			if (x == 0 || z == 5 || z == (depth - 5)) {
				block = MFRBlocks.REINFORCED_STONE_ENGRAVED_0.get();
			}
			return block.defaultBlockState();
		}
		return null;
	}

	private BlockState getCeiling(int radius, int depth, int x, int z) {
		if (x == -radius || x == radius || z == depth || z == 0) {
			return null;
		}
		if (x == -(radius - 1) || x == (radius - 1) || z == (depth - 1) || z == 1) {
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		return getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
	}

	private BlockState getFloor(int radius, int depth, int x, int z) {
		if (z < 2 && x >= -1 && x <= 1) {
			return FLOOR;
		}
		if (x == -radius || x == radius || z == depth || z == 0) {
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		if (x == -(radius - 1) || x == (radius - 1) || z == (depth - 1) || z == 1) {
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		return FLOOR;
	}

	private BlockState getWalls(int radius, int depth, int x, int z) {
		if (x == -radius || x == radius || z == depth || z == 0) {
			if ((x == -radius && (z == depth || z == 0)) || (x == radius && (z == depth || z == 0))) {
				return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
			}

			return getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
		}
		return Blocks.AIR.defaultBlockState();
	}

	public StructureModule setLoot(ResourceLocation loot) {
		this.lootType = loot;
		return this;
	}

	public void generateCrossroad() {
		int width_span = getWidthSpan();
		int depth = getDepthSpan();

		int zOffset = 4;

		boolean stairSide = random.nextBoolean();

		tryPlaceCrossroadHall(0, depth + 1, facing, stairSide, 0);

		tryPlaceCrossroadHall((width_span + 1), zOffset, facing.getCounterClockWise(), stairSide, 20);
		tryPlaceCrossroadHall((width_span + 1), depth - zOffset, facing.getCounterClockWise(), !stairSide, 40);

		tryPlaceCrossroadHall(-(width_span + 1), zOffset, facing.getClockWise(), stairSide, 60);
		tryPlaceCrossroadHall(-(width_span + 1), depth - zOffset, facing.getClockWise(), !stairSide, 80);

		this.placeMinotaur(depth - 2);
		this.placeMinotaur(2);

		int w = 2, d = 3;
		for (int x = -w; x <= w; x++) {
			for (int z = -d; z <= d; z++) {
				Block block = Blocks.WATER;
				if (z == -d || z == d || x == -w || x == w) {
					block = MFRBlocks.REINFORCED_STONE.get();
				}
				this.placeBlock(world, block, x, 1, depth / 2 + z);
			}
		}

	}

	private void placeMinotaur(int z) {
		placeMinotaur(0, 1, z, 1);
	}

	protected void tryPlaceCrossroadHall(int x, int z, Direction facing, boolean stair, int delay) {
		String extension = stair ? "ds_stairs" : "ds_hall";
		mapStructure(x, 0, z, facing, extension, delay);
	}
}
