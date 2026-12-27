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

public class StructureGenAncientForgeEntry extends StructureModule {

	public StructureGenAncientForgeEntry(Level world, BlockPos pos, Direction facing, RandomSource random) {
		super(world, pos, facing, random);
	}

	@Override
	public void generate() {
		// Stairway
		int length = 8 + random.nextInt(8);
		if (pos.getY() > 48)
			length += (pos.getY() - 48);
		for (int d = 1; d <= length; d++) {
			for (int w = 0; w < 3; w++) {
				for (int h = 0; h < 7; h++) {
					if (d != 1 || h != 6){
						placeBlockWithState(world, getRandomVariantBlock(Blocks.STONE_BRICKS, random), -1 + w, -d + h - 1, d + 1);
					}
				}
			}

			for (int h = 0; h < 5; h++){
				placeBlock(world,Blocks.AIR, 0, -d + h, d + 1);
			}
			placeStairBlock(world, Blocks.STONE_BRICK_STAIRS, 0, -d, d + 1, facing, facing);
		}

		placeBlockWithState(world, getRandomVariantBlock(Blocks.STONE_BRICKS, random), 0 , 3, 2);
		for (int x = -1; x <= 1; x++) {
			for (int y = -1; y <= 6; y++) {
				placeBlockWithState(world, getRandomVariantBlock(Blocks.STONE_BRICKS, random), x, y - 3, 1);
			}
		}

		//Doorway
		placeBlock(world, Blocks.AIR, 0,0,1);
		placeBlock(world, Blocks.AIR, 0, 1, 1);
		placeBlock(world, Blocks.AIR, 0, 2, 1);

		MineFantasyReforged.LOG.info("Placed Ancient Forge at {}", pos);

		StructureModule structure = new StructureGenAncientForge(world, offsetPos(0, -length, length + 1, facing), facing, random);
		structure.generate();
	}
}
