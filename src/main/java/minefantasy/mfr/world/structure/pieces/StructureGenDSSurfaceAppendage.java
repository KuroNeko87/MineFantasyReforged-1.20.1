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

public class StructureGenDSSurfaceAppendage extends StructureModule {
	private final String type;

	public StructureGenDSSurfaceAppendage(Level world, BlockPos pos, Direction facing, RandomSource random) {
		super(world, pos, facing, random);
		type = randomiseType();
	}

	private String randomiseType() {
		return random.nextInt(3) == 0 ? "tower" : "room";
	}

	protected int getHeight() {
		return type.equals("tower") ? 12 : 5;
	}

	protected int getDepth() {
		return 6;
	}

	protected int getWidth() {
		return 3;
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
		return ((float) emptySpaces / (float) filledSpaces) > 1.0F;// at least 50% empty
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
				placeBlockWithState(world, getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random), x, -1, z);
				if (z < depth) {
					placeBlockWithState(world, getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random), x, -2, z);
				}
				if (z < depth - 1) {
					placeBlockWithState(world, getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random), x, -3, z);
				}
				// WALLS
				for (int y = 0; y <= height; y++) {
					state = getWalls(width, depth, height, x, y, z);
					if (state != null && this.allowBuildOverBlock(world.getBlockState(offsetPos(x, y, z, facing)))) {
						placeBlockWithState(world, state, x, y, z);
					}
				}
				// CEILING
				state = getCeiling(width, depth, x, z);
				if (state != null) {
					placeBlockWithState(world, state, x, height, z);
				}
				// BATTLEMENT
				if (type.equals("tower")) {
					state = getRoofDecor(width, depth, x, z);
					if (state != null) {
						placeBlockWithState(world, state, x, height + 1, z);
					}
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

		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 0, 3, -1);
		placeBlock(world, Blocks.AIR, 0, 1, -1);
		placeBlock(world, Blocks.AIR, 0, 2, -1);

		if (type.equals("tower")) {
			decorateTower(width, depth, height);
		} else {
			buildHomeFurnishings(width, depth, height);
		}
	}

	private BlockState getFloor(int width, int depth, int x, int z) {
		if (x <= -(width - 1) || x >= (width - 1) || z <= 1 || z >= depth - 1) {
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		return MFRBlocks.COBBLE_BRICK.get().defaultBlockState();
	}

	private BlockState getCeiling(int width, int depth, int x, int z) {
		if (x == -width || x == width || z == 0 || z == depth) {
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		return getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
	}

	private BlockState getRoofDecor(int width, int depth, int x, int z) {
		if (x == -width || x == width || z == 0 || z == depth) {
			if (x == 0 || x == -width || x == width) {
				if (z == 0 || z == depth / 2 || z == depth) {
					return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
				}
			}
			return MFRBlocks.BRONZE_BARS.get().defaultBlockState();
		}
		return null;
	}

	private BlockState getWalls(int radius, int depth, int height, int x, int y, int z) {
		if (x == -radius || x == radius || z == depth || z == 0) {
			if ((x == -radius && (z == depth || z == 0)) || (x == radius && (z == depth || z == 0))) {
				return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
			}

			return getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
		}
		if (type.equals("tower") && y == (height / 2)) {
			return getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
		}
		if (y <= 0) {
			return null;
		}
		return Blocks.AIR.defaultBlockState();
	}

	private void decorateTower(int width, int depth, int height) {
		for (int y = 1; y <= height; y++) {
			if (y >= 2 && y <= (height - 2) && (y < (height / 2) - 1 || y > (height / 2) + 1)) {
				this.placeBlock(world, MFRBlocks.BRONZE_BARS.get(), -width, y, depth / 2);
				this.placeBlock(world, MFRBlocks.BRONZE_BARS.get(), width, y, depth / 2);
				this.placeBlock(world, MFRBlocks.BRONZE_BARS.get(), 0, y, depth);
				if (y > (height / 2) + 1) {
					this.placeBlock(world, MFRBlocks.BRONZE_BARS.get(),0, y, 0);
				}
			}
			this.placeBlockWithState(world, Blocks.LADDER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing.getOpposite()), -1, y, 1);
		}
		this.placeBlock(world, Blocks.GLOWSTONE,  0, height / 2, depth / 2);

	}

	private void buildHomeFurnishings(int width, int depth, int height) {
		for (int x = width - 1; x >= (width - 4); x--) {
			placeBlockWithState(world, getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random), x, 1, 3);
			placeBlockWithState(world, getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random), x, 2, 3);
			placeBlock(world, Blocks.SMOOTH_STONE_SLAB,  x, 3, 3);
		}
		placeBlock(world, Blocks.SMOOTH_STONE_SLAB, width - 1, 1, depth - 1);
		placeBlock(world, Blocks.SMOOTH_STONE_SLAB, width - 2, 1, depth - 1);

		placeChest(width - 3, depth - 1, StructureLoot.DWARVEN_HOME);

		for (int x = -(width - 1); x < width; x++) {
			for (int z = 1; z < depth; z++) {
				if (x == width - 1 || x == -(width - 1) || z == 1 || z == (depth - 1)) {
					placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x, height + 1, z);
				}
			}
		}
	}

	private void placeChest(int x, int z, ResourceLocation loot) {
		placeChest(x, 1, z, facing.getCounterClockWise(), loot);
	}
}
