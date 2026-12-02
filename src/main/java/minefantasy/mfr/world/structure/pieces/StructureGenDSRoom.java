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

public class StructureGenDSRoom extends StructureModule {
	private static final String[] possible_types = new String[]{"living", "forge", "study", "armoury"};
	protected ResourceLocation lootType = BuiltInLootTables.SIMPLE_DUNGEON;
	protected BlockState FLOOR = MFRBlocks.COBBLE_BRICK.get().defaultBlockState();
	private String type = "basic";

	public StructureGenDSRoom(Level world, BlockPos pos, Direction facing, RandomSource random) {
		super(world, pos, facing, random);
		randomiseType();
	}

	private void randomiseType() {
		type = getRandomType();
	}

	/**
	 * @return 10% for Armoury----20& for Forge----30% for Study----40% for Living
	 */
	private String getRandomType() {
		int c = random.nextInt(10);
		if (c == 0)
			return "armoury";// 0 (10%)
		else if (c < 3)
			return "forge";// 1,2 (20%)
		else if (c < 6)
			return "study";// 3,4,5 (30%)

		return "living";// 6,7,8,9 (40%)
	}

	@Override
	public boolean canGenerate() {
		int width_span = getWidthSpan();
		int depth = getDepthSpan();
		int height = getHeight();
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
					state = getWalls(width_span, depth, x, z);
					if (state != null) {
						placeBlockWithState(world, state,  x, y, z);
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
					if (state == MFRBlocks.REINFORCED_STONE_FRAMED.get().defaultBlockState()) {
						for (int h = height - 1; h > 1; h--) {
							if (h == 4){
								placeBlock(world, Blocks.GLOWSTONE, x, h, z);
							}
							else if (h == 2) {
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
		buildDoorway();

		if (type.equalsIgnoreCase("living")) {
			generateLivingHub();
		}
		if (type.equalsIgnoreCase("armoury")) {
			generateArmoury();
		}
		if (type.equalsIgnoreCase("forge")) {
			generateForge();
		}
		if (type.equalsIgnoreCase("study")) {
			generateStudy();
		}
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
		if (type.equalsIgnoreCase("forge")) {
			return 7;
		}
		return 5;
	}

	protected int getDepthSpan() {
		if (type.equalsIgnoreCase("living")) {
			return 19;
		}
		return 13;
	}

	protected int getWidthSpan() {
		return 5;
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
			if ((x == -(radius - 1) && (z == (depth - 1) || z == 1))
					|| (x == (radius - 1) && (z == (depth - 1) || z == 1))) {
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
		if (type.equalsIgnoreCase("living") || type.equalsIgnoreCase("study")) {
			FLOOR = MFRBlocks.REFINED_PLANKS.get().defaultBlockState();
			if (x > -2 && x < 2 && z > 3 && z < (depth - 3)) {
				FLOOR = Blocks.OBSIDIAN.defaultBlockState();
			}
		}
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

	public void generateLivingHub() {
		int width_span = getWidthSpan();
		int depth = getDepthSpan();

		int zOffset = 4;

		boolean hall1 = random.nextInt(3) == 0, hall2 = random.nextInt(3) == 0, hall3 = random.nextInt(3) == 0;
		int offset1 = hall1 ? width_span + 1 : width_span;
		int offset2 = hall2 ? -(width_span + 1) : -width_span;
		int offset3 = hall3 ? depth + 1 : depth;

		tryPlaceMinorRoom(width_span, 0, zOffset, facing.getCounterClockWise(), false);
		tryPlaceMinorRoom(offset1, 0, depth - zOffset, facing.getCounterClockWise(), hall1);

		tryPlaceMinorRoom(-width_span, 0, zOffset, facing.getClockWise(), false);
		tryPlaceMinorRoom(offset2, 0, depth - zOffset, facing.getClockWise(), hall2);
		tryPlaceMinorRoom(0, 0, offset3, facing, hall3);
		// this.placeSpawner(0, 1, depth-5);

		placeMinotaur(0, 1, depth - 5, 1);

	}

	public void generateStudy() {
		int width = getWidthSpan();
		int depth = getDepthSpan();
		int height = getHeight();

		for (int z = 0; z < depth; z++) {
			int ystart = 1;
			if (z == (int) Math.ceil((float) depth / 2) + 1 || z == (int) Math.floor((float) depth / 2) - 1) {
				ystart = 3;
				placeChest(world, -(width - 1), 1, z, random, facing.getClockWise(), StructureLoot.DWARVEN_STUDY);
				placeChest(world, width - 1, 1, z, random, facing.getCounterClockWise(), StructureLoot.DWARVEN_STUDY);
			}
			for (int y = ystart; y < height; y++) {
				if (world.getBlockState(offsetPos(-(width - 1), y, z, facing)).canBeReplaced()) {
					placeBlock(world, Blocks.BOOKSHELF, -(width - 1), y, z);
				}
				if (world.getBlockState(offsetPos(width - 1, y, z, facing)).canBeReplaced()) {
					placeBlock(world, Blocks.BOOKSHELF, width - 1, y, z);
				}
			}
		}
		for (int x = 0; x < 3; x++) {
			placeBlock(world, Blocks.SMOOTH_STONE, -1 + x, 1, (int) Math.floor((float) depth / 2) - 1);
			placeBlock(world, Blocks.SMOOTH_STONE, -1 + x, 1, (int) Math.ceil((float) depth / 2) + 1);
		}
		placeBlock(world, MFRBlocks.SCHEMATIC_BOMB.get(),0, 2, (int) Math.floor((float) depth / 2) - 1);
		placeBlock(world, MFRBlocks.SCHEMATIC_CROSSBOW.get(),  0, 2, (int) Math.ceil((float) depth / 2) + 1);
		placeMinotaur(0, 1, depth / 2, 2);
	}

	public void generateArmoury() {
		int width = getWidthSpan();
		int depth = getDepthSpan();
		int height = getHeight();

		for (int y = 1; y <= 4; y++) {
			placeBlock(world, MFRBlocks.FRAME_BLOCK.get(),0, y, depth - 1);

			placeBlock(world, MFRBlocks.FRAME_BLOCK.get(),-1, y, depth - 2);
			placeBlock(world, MFRBlocks.FRAME_BLOCK.get(),1, y, depth - 2);
		}
		placeBlock(world, MFRBlocks.COGWORK_HOLDER.get(),0, 4, depth - 2);

		int z = (int) Math.ceil((float) depth / 2);
		for (int x = -width; x <= width; x++) {
			placeBlock(world, x == 0 ? MFRBlocks.REINFORCED_STONE_FRAMED_IRON.get() : MFRBlocks.REINFORCED_STONE.get(), x, height, z);
			if (x < -1 || x > 1) {
				if (world.getBlockState(offsetPos(x, 1, z, facing)).canBeReplaced()) {
					Block block = (x == -2 || x == 2) ? MFRBlocks.REINFORCED_STONE_FRAMED.get() : MFRBlocks.REINFORCED_STONE.get();
					placeBlock(world, block, x, 1, z);
				}
			}
			for (int y = 2; y < height; y++) {
				if (x < -1 || x > 1 || y > 3) {
					if (world.getBlockState(offsetPos(x, y, z, facing)).canBeReplaced()) {
						placeBlock(world, MFRBlocks.BRONZE_BARS.get(),  x, y, z);
					}
				}
			}
		}
		placeChest(world, -(width - 2), 1, z - 1, random, facing, StructureLoot.DWARVEN_ARMOURY);
		placeChest(world, -(width - 3), 1, z - 1, random, facing, StructureLoot.DWARVEN_ARMOURY);
		placeChest(world, (width - 2), 1, z - 1, random, facing, StructureLoot.DWARVEN_ARMOURY);
		placeChest(world, (width - 3), 1, z - 1, random, facing, StructureLoot.DWARVEN_ARMOURY);

		for (int z1 = 1; z1 < z; z1++) {
			for (int y = 1; y < height; y++) {
				if (world.getBlockState(offsetPos(-(width - 1), y, z1, facing)).canBeReplaced()) {
					if (y == 1 || y == 3) {
						placeAmmoBox(world, -(width - 1), y, z1, facing.getClockWise(), StructureLoot.DWARVEN_AMMO_BOX);
					} else {
						placeBlockWithState(world, Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), -(width - 1), y, z1);
					}
				}
				if (world.getBlockState(offsetPos((width - 1), y, z1, facing)).canBeReplaced()) {
					if (y == 1 || y == 3) {
						placeAmmoBox(world, (width - 1), y, z1, facing.getCounterClockWise(), StructureLoot.DWARVEN_AMMO_BOX);
					} else {
						placeBlockWithState(world, Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), (width - 1), y, z1);
					}
				}
			}
		}

		placeBlock(world, MFRBlocks.SCHEMATIC_GEARS.get(), -2, 2, depth - 1);
		placeBlock(world, MFRBlocks.SCHEMATIC_COGWORK.get(), 2, 2, depth - 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), -2, 1, depth - 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), 2, 1, depth - 1);
		placeMinotaur(0, 1, z, 3);
	}

	private void generateForge() {
		boolean reverseForge = random.nextBoolean();
		int width = getWidthSpan();
		int depth = getDepthSpan();
		int z = (int) Math.ceil((float) depth / 2);

		int position = reverseForge ? -1 : 1;

		placeBlock(world, MFRBlocks.CHIMNEY_STONE_EXTRACTOR_WIDE.get(), (width * position), 2, z);
		placeBlock(world, MFRBlocks.CHIMNEY_STONE_EXTRACTOR_WIDE.get(), (width * position), 2, z - 1);
		placeBlock(world, MFRBlocks.CHIMNEY_PIPE_THIN.get(), (width * position), 3, z);
		placeBlock(world, MFRBlocks.CHIMNEY_PIPE_THIN.get(), (width * position), 3, z - 1);
		placeBlock(world, MFRBlocks.CHIMNEY_PIPE_THIN.get(), (width * position), 3, z + 1);
		placeBlock(world, MFRBlocks.CHIMNEY_PIPE_THIN.get(), (width * position), 3, z + 2);
		placeBlock(world, MFRBlocks.CHIMNEY_PIPE_THIN.get(), ((width - 1) * position), 3, z + 2);
		placeBlock(world, MFRBlocks.CHIMNEY_PIPE_THIN.get(), ((width - 1) * position), 4, z + 2);
		placeBlock(world, MFRBlocks.CHIMNEY_PIPE_THIN.get(), ((width - 1) * position), 5, z + 2);

		Direction chestFacing = position < 0 ? facing.getCounterClockWise() : facing.getClockWise();
		placeChest(world, (-(width - 2) * position), 1, z, random, chestFacing, StructureLoot.DWARVEN_FORGE);
		placeChest(world, (-(width - 2) * position), 1, z - 1, random, chestFacing, StructureLoot.DWARVEN_FORGE);

		placeBlock(world, MFRBlocks.FORGE_STONE.get(),((width - 1) * position), 1, z);
		placeBlock(world, MFRBlocks.FORGE_STONE.get(),((width - 1) * position), 1, z - 1);
		placeBlock(world, Blocks.AIR,((width - 1) * position), 2, z);
		placeBlock(world, Blocks.AIR,((width - 1) * position), 2, z - 1);

		placeBlock(world, MFRBlocks.SCHEMATIC_ALLOY.get(), ((width - 1) * position), 2, z + 2);
		placeBlock(world, MFRBlocks.SCHEMATIC_FORGE.get(), ((width - 1) * position), 2, z - 3);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), ((width - 1) * position), 1, z + 2);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), ((width - 1) * position), 1, z - 3);

		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(), ((width - 1) * position), 1, z - 2);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(), ((width - 1) * position), 1, z + 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), ((width - 1) * position), 2, z - 2);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), ((width - 1) * position), 2, z + 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED_IRON.get(), ((width - 1) * position), 3, z - 2);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED_IRON.get(), ((width - 1) * position), 3, z + 1);

		placeBlockWithState(world, MFRBlocks.ANVIL_IRON.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing.getClockWise()), position * 2, 1, z);

		if (StructureConfig.STRONGHOLD_CAULDRON.get()) {
			placeBlockWithState(world, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3),  position * 2, 1, z - 1);
		}

		placeMiscMachine1(-(width - 2) * position, 0, depth - 3);
		placeMiscMachine1(-(width - 2) * position, 0, 3);
		// this.placeSpawner(0, 1, depth/2);

		placeMinotaur(0, 1, depth / 2, 2);

	}

	private void placeMiscMachine1(int x, int y, int z) {
		placeBlock(world, Blocks.LAVA, x, y, z);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(), x - 1, y + 1, z - 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(), x - 1, y + 1, z + 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(), x + 1, y + 1, z - 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED.get(), x + 1, y + 1, z + 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x - 1, y + 2, z - 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x - 1, y + 2, z + 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x + 1, y + 2, z - 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x + 1, y + 2, z + 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x, y + 2, z);
		placeBlock(world, MFRBlocks.REINFORCED_STONE.get(), x, y + 3, z);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED_IRON.get(), x + 1, y + 2, z);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED_IRON.get(), x - 1, y + 2, z);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED_IRON.get(), x, y + 2, z + 1);
		placeBlock(world, MFRBlocks.REINFORCED_STONE_FRAMED_IRON.get(), x, y + 2, z - 1);

	}

	private void placeChest(Level world, int x, int y, int z, RandomSource random, Direction facing, ResourceLocation loot) {
		placeChest(x, y, z, facing, loot);
	}

	private void placeAmmoBox(Level world, int x, int y, int z, Direction facing, ResourceLocation loot) {
		placeAmmoBox(x, y, z, facing, loot);
	}

	protected void tryPlaceMinorRoom(int x, int y, int z, Direction facing, boolean hall) {
		String extension = hall ? "ds_hall" : "ds_room_sml2";
		mapStructure(x, y, z, facing, extension);
	}
}
