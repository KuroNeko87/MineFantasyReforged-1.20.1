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

public class StructureGenAncientForgeRoom extends StructureModule {

	private ResourceLocation lootType = BuiltInLootTables.SIMPLE_DUNGEON;
	private boolean hasTrinket = false;

	public StructureGenAncientForgeRoom(Level world, BlockPos pos, Direction facing, RandomSource random) {
		super(world, pos, facing, random);
	}

	@Override
	public void generate() {
		int width = 7;
		int depth = 6;
		// FLOOR
		for (int x = -width / 2; x <= width / 2; x++) {
			for (int z = 0; z <= depth; z++) {
				placeBlockWithState(world, getRandomVariantBlock(Blocks.STONE_BRICKS, random), x, 0, z);
			}
		}

		// CEIL
		for (int x = -width / 2; x <= width / 2; x++) {
			for (int z = 0; z <= depth; z++) {
				placeBlockWithState(world, getRandomVariantBlock(Blocks.STONE_BRICKS, random), x, 5, z);
			}
		}
		// WALLS
		for (int x = -width / 2; x <= width / 2; x++) {
			for (int z = 0; z <= depth; z++) {
				for (int y = 1; y <= 4; y++) {
					placeBlockWithState(world, getRandomVariantBlock(Blocks.STONE_BRICKS, random), x, y, z);
				}
			}
		}
		// HOLLOW
		for (int x = (-width / 2) + 1; x <= (width / 2) - 1; x++) {
			for (int z = 1; z <= depth - 1; z++) {
				for (int y = 1; y <= 4; y++) {
					placeBlock(world, Blocks.AIR, x, y, z);
				}
			}
		}

		//ENTRANCE

		for (int x2 = -1; x2 <= 1; x2++) {
			placeBlock(world, Blocks.AIR, x2, 1, 0);
			placeBlock(world, Blocks.AIR, x2, 2, 0);

		}
		placeBlock(world, Blocks.AIR, 0, 3, 0);

		// CHEST
		int z = depth / 2;

		placeChest(world, 0, 1, depth - 1, random, facing, lootType);
		placeSpawner(world, 0, 1, z, EntityType.SILVERFISH);

	}

	private void placeChest(Level world, int x, int y, int z, RandomSource random, Direction facing, ResourceLocation loot) {
		net.minecraft.world.level.block.entity.ChestBlockEntity chest = placeChest(x, y, z, facing, loot);
		if (chest != null && hasTrinket) {
			// the jewel goes in among the loot (1.12.2: adamantium facing north or west, mithril south or east)
			int artId = random.nextInt(chest.getContainerSize());
			net.minecraft.world.item.Item jewel = facing == Direction.NORTH || facing == Direction.WEST
					? MFRItems.ANCIENT_JEWEL_ADAMANT.get() : MFRItems.ANCIENT_JEWEL_MITHRIL.get();
			chest.setItem(artId, new ItemStack(jewel, 1));
		}
	}

	public void setLoot(ResourceLocation loot) {
		this.lootType = loot;
	}

	public void giveTrinket() {
		hasTrinket = true;
	}
}
