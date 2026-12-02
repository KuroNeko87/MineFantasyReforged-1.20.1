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

public class StructureGenDSEntry extends StructureModule {
	private static final BlockState FLOOR = MFRBlocks.COBBLE_BRICK.get().defaultBlockState();
	public boolean isSurfaceBuild;
	private ResourceLocation lootType = BuiltInLootTables.SIMPLE_DUNGEON;

	public StructureGenDSEntry(Level world, BlockPos pos, Direction facing, RandomSource random, boolean surface) {
		super(world, pos, facing, random);
		this.isSurfaceBuild = surface;
	}

	@Override
	public void generate() {
		int environment = minefantasy.mfr.mob.MinotaurBreed.getSpecies(world, pos);
		subtype = environment == 2 ? "frost" : "normal";

		int width_span = 4;
		int depth = 10;
		int height = 5;
		for (int x = -width_span; x <= width_span; x++) {
			for (int z = 0; z <= depth; z++) {
				// FOUNDATION
				BlockState state = getFoundation(width_span, depth, x, z);
				if (state != null) {
					this.buildFoundation(state, x, -1, z, 32, 4, false);
				}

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
					placeBlockWithState(world, state, x, height + 2, z);
					placeBlockWithState(world, state, x, height, z);
					if (state == MFRBlocks.REINFORCED_STONE_FRAMED.get().defaultBlockState()) {
						for (int h = height - 1; h > 1; h--) {
							placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x, h, z);
						}
						placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(),  x, 1, z);
					}
				}

			}
		}

		// DOORWAY
		for (int x = -1; x <= 1; x++) {
			for (int y = 1; y <= 3; y++) {
				placeBlock(world, Blocks.AIR, x, y, 0);
			}
			placeBlockWithState(world, getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random), x, 0, -1);
			placeBlockWithState(world, getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random), x, 0, -2);

			placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x, -1, -1);
			placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x, -1, -2);
			placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x, 0, -3);
		}
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), -2, 0, -1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), -2, 0, -2);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 2, 0, -1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 2, 0, -2);

		placeDoorway(-1, height);
		placeDoorway(1, height);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 0, height - 1, -3);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 0, height, -1);

		placeMinotaur(0, 1, depth / 2, 1);

		this.lengthId = -99;
		mapStructure(0, 0, depth, "ds_stairs");

		if (isSurfaceBuild) {
			mapStructure(-width_span, 0, depth - 1, facing.getClockWise(), "ds_surface_appendage");
			mapStructure(-width_span, 0, 2, facing.getClockWise(), "ds_surface_appendage");

			mapStructure(width_span, 0, depth - 1, facing.getCounterClockWise(), "ds_surface_appendage");
			mapStructure(width_span, 0, 2, facing.getCounterClockWise(), "ds_surface_appendage");
		}

		MineFantasyReforged.LOG.info("Placed Dwarven Stronghold at {}", pos);
	}

	private void placeDoorway(int mod, int height) {
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 3 * mod, 1, -1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 3 * mod, 1, -2);
		for (int y = 1; y < height; y++) {
			placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 2 * mod, y, -3);
		}
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), mod, height - 1, -3);

		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 2 * mod, height, -3);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 2 * mod, height, -2);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(),        mod, height, -1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 2 * mod, height, -1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 3 * mod, height, -1);

		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 2 * mod, height + 1, -1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 2 * mod, height + 2, -1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 2 * mod, height + 2, 0);
	}

	private BlockState getTrim(int radius, int depth, int x, int z) {
		if (x == -radius || x == radius || z == depth || z == 0) {
			return null;
		}
		if (x == -(radius - 1) || x == (radius - 1)) {
			if (z == (int) Math.ceil((float) depth / 2)) {
				return MFRBlocks.REINFORCED_STONE_FRAMED.get().defaultBlockState();
			}
		}
		if (x == -(radius - 1) || x == (radius - 1) || z == (depth - 1) || z == 1) {
			if ((x == -(radius - 1) && (z == (depth - 1) || z == 1)) || (x == (radius - 1) && (z == (depth - 1) || z == 1))) {
				return MFRBlocks.REINFORCED_STONE_FRAMED.get().defaultBlockState();
			}
			return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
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

	private BlockState getFoundation(int radius, int depth, int x, int z) {
		if (x == -radius || x == radius || z == depth || z == 0) {
			if (x == -radius || x == radius || x == 0) {
				if (z == depth || z == Math.ceil((float) depth / 2) || z == 0) {
					return MFRBlocks.REINFORCED_STONE.get().defaultBlockState();
				}
			}
		}
		return getRandomVariantBlock(MFRBlocks.REINFORCED_STONE_BRICKS.get(), random);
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
}
