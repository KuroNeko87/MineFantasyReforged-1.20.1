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

public class StructureGenDSStairs extends StructureModule {
	/**
	 * The minimal height for a stairway to be created
	 */
	public static final int minLevel = 20;
	protected ResourceLocation lootType = BuiltInLootTables.SIMPLE_DUNGEON;

	public StructureGenDSStairs(Level world, BlockPos pos, Direction facing, RandomSource random) {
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
					BlockState state = world.getBlockState(offsetPos(x, y - z, z, facing));
					if (!allowBuildOverBlock(state) || this.isUnbreakable(world, x, y - z, z, facing)) {
						return false;
					}
					if (!state.isSolid()) {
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
		int width_span = getWidthSpan();
		int depth = getDepthSpan();
		int height = getHeight();
		for (int x = -width_span; x <= width_span; x++) {
			for (int z = 0; z <= depth; z++) {
				BlockState state;

				// FLOOR
				state = getFloor(width_span, depth, x, z);
				if (state != null) {
					placeBlockWithState(world, state, x, -z - 1, z);

					placeBlockWithState(world, getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random), x, -z - 2, z);

					if (x == (width_span - 1) || x == -(width_span - 1)) {
						placeBlock(world, MFRBlocks.REINFORCED_STONE.get(),  x, -z, z);
					} else {
						placeBlock(world, Blocks.AIR, x, -z, z);
					}
				}
				// WALLS
				for (int y = 0; y <= height + 1; y++) {
					state = getWalls(width_span, height, depth, x, y, z);
					if (state != null) {
						placeBlockWithState(world, state, x, y - z, z);
					}
				}
				// CEILING
				state = getCeiling(x, z);
				if (state != null) {
					placeBlockWithState(world, state, x, height + 1 - z, z);
				}

				// TRIM
				state = getTrim(width_span, depth, x, z);
				if (state != null) {
					placeBlockWithState(world, state, x, height - z, z);
					if (state == MFRBlocks.REINFORCED_STONE_FRAMED.get().defaultBlockState()) {
						placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x, height - z, z);
						placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(), x, height - z - 1, z);

						for (int h = height - 1; h > 1; h--) {
							if (h == 2){
								placeBlock(world, MFRBlocks.REINFORCED_STONE_ENGRAVED_0.get(), x, h - z - 1, z);
							}
							else {
								placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x, h - z - 1, z);
							}
						}
						placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(), x, -z, z);
					}
				}

			}
		}

		// DOORWAY
		buildDoorway();

		if (lengthId == -100) {
			this.lengthId = -99;
			if ((pos.getY() > 64 && random.nextInt(3) != 0) || (pos.getY() >= 56 && random.nextInt(3) == 0)) {
				mapStructure(0, -depth, depth, "ds_stairs");
			} else {
				mapStructure(0, -depth, depth, "ds_crossroads");
			}
		}
		++lengthId;// Stairs don't count toward length
		if (lengthId > 0) {
			buildNext(depth);
		}
	}

	protected void buildDoorway() {
		for (int x = -1; x <= 1; x++) {
			for (int y = 1; y <= 3; y++) {
				for (int z = 0; z >= -1; z--) {
					placeBlock(world, Blocks.AIR, x, y, z);
				}
			}
			placeStairBlock(world, MFRBlocks.COBBLE_BRICK_STAIRS.get(), x, 0, -1, facing, facing);
		}
	}

	protected void buildNext(int depth) {
		if (lengthId > 1 && random.nextInt(3) == 0 && pos.getY() >= minLevel) {
			mapStructure(0, -depth, depth, "ds_stairs");
		} else {
			tryPlaceHall(0, -depth, depth, facing);
		}
	}

	protected void tryPlaceHall(int x, int y, int z, Direction facing) {
		String extension = getRandomExtension();
		if (extension != null) {
			mapStructure(x, y, z, facing, extension);
		}
	}

	protected int getHeight() {
		return 4;
	}

	protected int getDepthSpan() {
		return 9;
	}

	protected int getWidthSpan() {
		return 3;
	}

	protected String getRandomExtension() {
		if (random.nextInt(20) == 0 && this.pos.getY() > 24) {
			return "ds_stairs";
		}
		if (lengthId == 1) {
			return "ds_room";
		}
		if (deviationCount > 0 && random.nextInt(4) == 0) {
			return "ds_intersection";
		}
		return "ds_hall";
	}

	protected BlockState getTrim(int radius, int depth, int x, int z) {
		if (x == -radius || x == radius) {
			return null;
		}

		if (x == -(radius - 1) || x == (radius - 1)) {
			if (z == Math.floor((float) depth / 2)) {
				return MFRBlocks.REINFORCED_STONE_FRAMED.get().defaultBlockState();
			}
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		return null;
	}

	protected BlockState getCeiling(int x, int z) {
		return x == 0 ? MFRBlocks.REINFORCED_STONE.get().defaultBlockState() : getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
	}

	protected BlockState getFloor(int radius, int depth, int x, int z) {
		if (x >= -1 && x <= 1) {
			if (z >= depth - 1) {
				return MFRBlocks.COBBLE_BRICK.get().defaultBlockState();
			}
			return MFRBlocks.COBBLE_BRICK_STAIRS.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
		}
		if (x == -radius || x == radius || z == depth || z == 0) {
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		if (x == -(radius - 1) || x == (radius - 1) || z == (depth - 1) || z == 1) {
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		return MFRBlocks.COBBLE_BRICK.get().defaultBlockState();
	}

	protected BlockState getWalls(int radius, int height, int depth, int x, int y, int z) {
		if (x != -radius && x != radius && z == 0) {
			return Blocks.AIR.defaultBlockState();
		}
		if (x == -radius || x == radius || z == depth) {
			return y == height / 2 ? getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_ENGRAVED_1.get(), random) : getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
		}
		return Blocks.AIR.defaultBlockState();
	}

	public StructureModule setLoot(ResourceLocation loot) {
		this.lootType = loot;
		return this;
	}
}
