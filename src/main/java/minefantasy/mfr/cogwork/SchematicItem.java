/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.cogwork;

import minefantasy.mfr.knowledge.IArtefact;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;

/**
 * Dwarven schematics (1.12.2 ItemSchematic): rare finds that teach advanced engineering at the research bench, five
 * times slower to study than other artefacts. Which research each teaches is in the artefact item tags.
 */
public class SchematicItem extends BlockItem implements IArtefact {

	public SchematicItem(Block block, Properties properties)
	{
		super(block, properties.rarity(Rarity.RARE));
	}

	@Override
	public int getStudyTime(ItemStack stack)
	{
		return 50;
	}
}
