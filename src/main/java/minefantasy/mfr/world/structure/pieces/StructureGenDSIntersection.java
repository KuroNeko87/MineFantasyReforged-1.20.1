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

public class StructureGenDSIntersection extends StructureGenDSHall {

	public StructureGenDSIntersection(Level world, BlockPos pos, Direction facing, RandomSource random) {
		super(world, pos, facing, random);
	}

	@Override
	protected void buildNext(int width_span, int depth, int height) {
		--deviationCount;
		int offset = 0;
		boolean[] intersection = getRandomIntersectionPattern();
		if (intersection[0]) {
			tryPlaceHall(0, 0, depth + offset, facing);
		}
		if (intersection[1]) {
			tryPlaceHall(-(width_span + offset), 0, (int) Math.floor((float) depth / 2), facing.getClockWise());
		}
		if (intersection[2]) {
			tryPlaceHall((width_span + offset), 0, (int) Math.floor((float) depth / 2), facing.getCounterClockWise());
		}
	}

	private boolean[] getRandomIntersectionPattern() {
		boolean[][] groups = new boolean[][]{new boolean[]{true, true, true}, new boolean[]{true, true, false},
				new boolean[]{true, false, true}, new boolean[]{false, true, true},};

		return groups[random.nextInt(groups.length)];
	}

	@Override
	protected int getHeight() {
		return 4;
	}

	@Override
	protected int getDepthSpan() {
		return 8;
	}

	@Override
	protected int getWidthSpan() {
		return 4;
	}

	@Override
	protected BlockState getTrim(int radius, int depth, int x, int z) {
		if (x == -radius || x == radius || z == depth || z == 0) {
			return null;
		}

		if (x == -(radius - 1) || x == (radius - 1) || z == (depth - 1) || z == 1) {
			if ((x == -(radius - 1) && (z == (depth - 1) || z == 1))
					|| (x == (radius - 1) && (z == (depth - 1) || z == 1))) {
				return MFRBlocks.REINFORCED_STONE_FRAMED.get().defaultBlockState();
			}
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		return null;
	}

	@Override
	protected BlockState getCeiling(int radius, int depth, int x, int z) {
		if (x == -radius || x == radius || z == depth || z == 0) {
			return null;
		}
		if (x == -(radius - 1) || x == (radius - 1) || z == (depth - 1) || z == 1) {
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
		}
		return getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
	}

	@Override
	protected BlockState getFloor(int radius, int depth, int x, int z) {
		if (z == 0 && x >= -1 && x <= 1) {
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

	@Override
	protected BlockState getWalls(int radius, int height, int depth, int x, int y, int z) {
		if (x == -radius || x == radius || z == depth || z == 0) {
			if ((x == -radius && (z == depth || z == 0)) || (x == radius && (z == depth || z == 0))) {
				return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
			}

			return y == height / 2 ? getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_ENGRAVED_1.get(), random) : getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
		}
		return Blocks.AIR.defaultBlockState();
	}

	@Override
	protected void buildDoorway(int width_span, int depth, int height) {
		for (int x = -2; x <= 2; x++) {
			for (int y = 1; y <= 3; y++) {
				for (int z = 0; z >= -1; z--) {
					placeBlock(world, Blocks.AIR, x, y, z);
				}
			}
		}
		for (int x = -1; x <= 1; x++) {
			for (int z = 0; z >= -1; z--) {
				placeBlock(world, Blocks.AIR, x, 4, z);
			}
		}

		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(),-2, 4, 0);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 2, 4, 0);

		placeMinotaur(0, 0, depth / 2, 1);
	}

	@Override
	protected String getRandomExtension() {
		if (lengthId == 1) {
			return "ds_room";
		}
		return (pos.getY() >= StructureGenDSStairs.minLevel && random.nextInt(3) == 0) ? "ds_stairs" : "ds_hall";
	}
}
