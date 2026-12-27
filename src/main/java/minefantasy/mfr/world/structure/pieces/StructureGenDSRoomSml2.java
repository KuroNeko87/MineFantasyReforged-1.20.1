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

public class StructureGenDSRoomSml2 extends StructureModule {
	public StructureGenDSRoomSml2(Level world, BlockPos pos, Direction facing, RandomSource random) {
		super(world, pos, facing, random);
	}

	protected int getHeight() {
		return 5;
	}

	protected int getDepth() {
		return 10;
	}

	protected int getWidth() {
		return 4;
	}

	@Override
	public boolean canGenerate() {
		int width = getWidth(), depth = getDepth(), height = getHeight();
		int filledSpaces = 0, emptySpaces = 0;

		for (int x = -width; x <= width; x++) {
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
		int width = getWidth(), depth = getDepth(), height = getHeight();

		for (int x = -width; x <= width; x++) {
			for (int z = 0; z <= depth; z++) {
				BlockState state;
				// FLOOR
				state = getFloor(width, depth, x, z);
				if (state != null) {
					placeBlockWithState(world, state, x, 0, z);
				}
				// WALLS
				for (int y = 1; y <= height; y++) {
					state = getWalls(width, depth, x, z);
					if (state != null) {
						placeBlockWithState(world, state, x, y, z);
					}
				}
				// CEILING
				state = getCeiling(width, depth, x, z);
				if (state != null) {
					placeBlockWithState(world, state, x, height, z);
				}
			}
		}
		placeBlock(world, Blocks.AIR, 0, 1, 0);
		placeBlock(world, Blocks.AIR, 0, 2, 0);

		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(), -1, 1, -1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), -1, 2, -1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED_IRON.get(), -1, 3, -1);

		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(), 1, 1, -1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 1, 2, -1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED_IRON.get(), 1, 3, -1);

		placeBlock(world, MFRBlocks.REINFORCED_STONE_ENGRAVED_0.get(), 0, 3, -1);
		placeBlock(world, Blocks.AIR, 0, 1, -1);
		placeBlock(world, Blocks.AIR, 0, 2, -1);

		buildHomeFurnishings(width, depth, height);
	}

	private BlockState getFloor(int width, int depth, int x, int z) {
		if (x == -(width - 1) || x == (width - 1) || z == 1 || z == depth - 1) {
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		return MFRBlocks.REFINED_PLANKS.get().defaultBlockState();
	}

	private BlockState getCeiling(int width, int depth, int x, int z) {
		if (x == -(width - 1) || x == (width - 1) || z == 1 || z == depth - 1) {
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		return getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
	}

	private BlockState getWalls(int width, int depth, int x, int z) {
		if (x == -width || x == width || z == depth || z == 0) {
			if ((x == -width && (z == depth || z == 0)) || (x == width && (z == depth || z == 0))) {
				return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
			}

			return getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
		}
		return Blocks.AIR.defaultBlockState();
	}

	private void buildHomeFurnishings(int width, int depth, int height) {
		if (StructureConfig.STRONGHOLD_FURNACE.get()) {
			placeBlockWithState(world, Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing.getClockWise()), width, 2, 2);
		}
		else {
			placeBlockWithState(world, MFRBlocks.OVEN.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing.getCounterClockWise()), width, 2, 2);
			placeBlockWithState(world, MFRBlocks.FORGE_STONE.get().defaultBlockState().setValue(ForgeBlock.UNDER, true), width, 1, 2);
		}

		placeBlock(world, Blocks.SMOOTH_STONE, width - 3, 1, 1);
		placeBlock(world, Blocks.SMOOTH_STONE, width - 3, 1, 2);

		for (int x = width - 1; x >= (width - 4); x--) {
			placeBlockWithState(world, getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random), x, 1, 5);
			placeBlockWithState(world, getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random), x, 2, 5);
			placeBlock(world, Blocks.SMOOTH_STONE_SLAB, x, 3, 5);
		}
		placeBlock(world, Blocks.SMOOTH_STONE_SLAB, width - 1, 1, 7);
		placeBlock(world, Blocks.SMOOTH_STONE_SLAB, width - 2, 1, 7);
		placeBlock(world, Blocks.SMOOTH_STONE_SLAB, width - 1, 1, 8);
		placeBlock(world, Blocks.SMOOTH_STONE_SLAB, width - 2, 1, 8);

		if (StructureConfig.STRONGHOLD_CAULDRON.get()) {
			placeBlock(world, Blocks.CAULDRON, width - 2, 1, 1);
		}

		placeStairBlock(world, Blocks.STONE_BRICK_STAIRS, -(width - 1), 1, 1,facing, facing);
		placeBlockWithState(world, Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), -(width - 1), 1, 2);
		placeStairBlock(world, Blocks.STONE_BRICK_STAIRS, -(width - 1), 1, 3, facing, facing.getOpposite());

		placeChest(world,width - 3, 1, 7, StructureLoot.DWARVEN_HOME_RICH);
	}

	private void placeChest(Level world, int x, int y, int z, ResourceLocation loot) {
		placeChest(x, y, z, facing.getCounterClockWise(), loot);
	}
}
