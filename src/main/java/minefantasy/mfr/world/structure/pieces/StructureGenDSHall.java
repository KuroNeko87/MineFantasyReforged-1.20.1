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

public class StructureGenDSHall extends StructureModule {
	protected static BlockState FLOOR = MFRBlocks.COBBLE_BRICK.get().defaultBlockState();
	protected ResourceLocation lootType = BuiltInLootTables.SIMPLE_DUNGEON;

	public StructureGenDSHall(Level world, BlockPos pos, Direction facing, RandomSource random) {
		super(world, pos, facing, random);
	}

	@Override
	public boolean canGenerate() {
		int width_span = getWidthSpan();
		int depth = getDepthSpan();
		int height = getHeight();
		int empty_spaces = 0;
		int filledSpaces = 0, emptySpaces = 0;
		for (int x = -width_span; x <= width_span; x++) {
			for (int y = 0; y <= height; y++) {
				for (int z = 1; z <= depth; z++) {
					BlockState state = world.getBlockState(offsetPos(x, y, z, facing));
					if (!allowBuildOverBlock(state) || this.isUnbreakable(world, x, y, z, facing)) {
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
					placeBlockWithState(world, state, x, 0, z);
				}
				// WALLS
				for (int y = 1; y <= height + 1; y++) {
					state = getWalls(width_span, height, depth, x, y, z);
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
					placeBlockWithState(world, state,  x, height, z);
					if (state == MFRBlocks.REINFORCED_STONE_FRAMED.get().defaultBlockState()) {
						for (int h = height - 1; h > 1; h--) {
							if (h == 2){
								placeBlock(world, MFRBlocks.REINFORCED_STONE_ENGRAVED_0.get(), x, h, z);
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
		buildDoorway(width_span, depth, height);

		if (lengthId > 0) {
			buildNext(width_span, depth, height);
		} else {
			mapStructure(0, 0, depth, "ds_room");
		}
		if (random.nextInt(3) != 0 && !(this instanceof StructureGenDSIntersection)) {
			tryPlaceMinorRoom((width_span), (int) Math.floor((float) depth / 2), facing.getCounterClockWise());
		}
		if (random.nextInt(3) != 0 && !(this instanceof StructureGenDSIntersection)) {
			tryPlaceMinorRoom(-(width_span), (int) Math.floor((float) depth / 2), facing.getClockWise());
		}
		if (this instanceof StructureGenDSIntersection || this.lengthId % 2 == 0) {
			placeBlock(world, Blocks.GLOWSTONE, 0, height + 1, depth / 2);
		}
	}

	protected void buildDoorway(int width_span, int depth, int height) {
		for (int x = -1; x <= 1; x++) {
			for (int y = 1; y <= 3; y++) {
				for (int z = 0; z >= -1; z--) {
					placeBlock(world, Blocks.AIR,  x, y, z);
				}
			}
		}
	}

	protected void buildNext(int width_span, int depth, int height) {
		tryPlaceHall(0, 0, depth, facing);
	}

	protected void tryPlaceHall(int x, int y, int z, Direction facing) {
		String extension = getRandomExtension();
		if (extension != null) {
			mapStructure(x, y, z, facing, extension);
		}
	}

	protected void tryPlaceMinorRoom(int x, int z, Direction facing) {
		String extension = getRandomMinorRoom();
		if (extension != null) {
			mapStructure(x, 0, z, facing, extension);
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

	protected String getRandomMinorRoom() {
		return "ds_room_sml";
	}

	protected String getRandomExtension() {
		if (lengthId == 1) {
			return "ds_room";
		}
		if (deviationCount > 0 && random.nextInt(4) == 0) {
			return "ds_intersection";
		}
		if (random.nextInt(16) == 0 && this.pos.getY() >= StructureGenDSStairs.minLevel) {
			return "ds_stairs";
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

	protected BlockState getCeiling(int radius, int depth, int x, int z) {
		return x == 0 ? MFRBlocks.REINFORCED_STONE.get().defaultBlockState() : getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
	}

	protected BlockState getFloor(int radius, int depth, int x, int z) {
		if (x >= -1 && x <= 1) {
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
