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

public class StructureGenAncientAltar extends StructureModule {
	private final ResourceLocation lootType = BuiltInLootTables.SIMPLE_DUNGEON;

	public StructureGenAncientAltar(Level world, BlockPos pos, Direction facing, RandomSource random) {
		super(world, pos, facing, random);
	}

	@Override
	public void generate() {
		int radius = 2;

		// Place Floor
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				placeBlockWithState(world, getRandomVariantBlock(Blocks.STONE_BRICKS, random), x, 0 ,z);

				BlockState state = getFoundation(radius, x, z);
				if (state != null) {
					buildFoundation(state, x, -1, z, 32, 3, false);
				}
			}
		}

		//Place Stairs
		for (int p = -1; p <= 1; p++) {
			placeStairBlock(world, Blocks.STONE_BRICK_STAIRS, -radius, 0, p, facing, facing.getClockWise()); //North
			placeStairBlock(world, Blocks.STONE_BRICK_STAIRS, radius, 0, p, facing, facing.getCounterClockWise()); //South
			placeStairBlock(world, Blocks.STONE_BRICK_STAIRS, p, 0, -radius, facing, facing.getClockWise().getClockWise()); //West
			placeStairBlock(world, Blocks.STONE_BRICK_STAIRS, p, 0, radius, facing, facing); //East
		}


		//Place Spires

		placeBlock(world, MFRBlocks.MYTHIC_STONE_DECORATED.get(), -radius, 0, -radius);
		placeBlock(world, MFRBlocks.MYTHIC_STONE_DECORATED.get(), radius, 0, -radius);
		placeBlock(world, MFRBlocks.MYTHIC_STONE_DECORATED.get(), -radius, 0, radius);
		placeBlock(world, MFRBlocks.MYTHIC_STONE_DECORATED.get(), radius, 0, radius);

		placeBlock(world, MFRBlocks.MYTHIC_STONE_FRAMED.get(), -radius, 1, -radius);
		placeBlock(world, MFRBlocks.MYTHIC_STONE_FRAMED.get(), radius, 1, -radius);
		placeBlock(world, MFRBlocks.MYTHIC_STONE_FRAMED.get(), -radius, 1, radius);
		placeBlock(world, MFRBlocks.MYTHIC_STONE_FRAMED.get(), radius, 1, radius);

		placeBlock(world, MFRBlocks.MYTHIC_STONE_DECORATED.get(), -radius, 2, -radius);
		placeBlock(world, MFRBlocks.MYTHIC_STONE_DECORATED.get(), radius, 2, -radius);
		placeBlock(world, MFRBlocks.MYTHIC_STONE_DECORATED.get(), -radius, 2, radius);
		placeBlock(world, MFRBlocks.MYTHIC_STONE_DECORATED.get(), radius, 2, radius);


		// Place Chest and Spawner
		placeBlockWithState(world, getRandomVariantBlock(Blocks.STONE_BRICKS, random), 0, 1, 0);
		placeChest(world, 0, 2, 0, random, facing, lootType);
		placeSpawner(world, 0, 0, 0, EntityType.ENDERMAN);

		MineFantasyReforged.LOG.info("Placed Ancient Altar at {}", pos);
	}

	private BlockState getFoundation(int radius, int x, int z) {
		if (x == -radius && z == -radius)
			return null;
		if (x == radius && z == -radius)
			return null;
		if (x == -radius && z == radius)
			return null;
		if (x == radius && z == radius)
			return null;

		if (x == 0 && z == -radius)
			return Blocks.OBSIDIAN.defaultBlockState();
		if (x == 0 && z == radius)
			return Blocks.OBSIDIAN.defaultBlockState();
		if (x == -radius && z == 0)
			return Blocks.OBSIDIAN.defaultBlockState();
		if (x == radius && z == 0)
			return Blocks.OBSIDIAN.defaultBlockState();

		return getRandomVariantBlock(Blocks.STONE_BRICKS, random);
	}

	private void placeChest(Level world, int x, int y, int z, RandomSource random, Direction facing, ResourceLocation loot) {
		net.minecraft.world.level.block.entity.ChestBlockEntity chest = placeChest(x, y, z, null, loot);
		if (chest != null) {
			chest.setItem(random.nextInt(chest.getContainerSize()), new ItemStack(MFRItems.ANCIENT_JEWEL_MASTER.get(), 1));
		}
	}
}
