/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.material.MFRRarity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;

/** Block item with an MFR rarity (1.12.2 ItemBlockOreMFR / ItemBlockBase) */
public class MFRBlockItem extends BlockItem {

	private final MFRRarity rarity;

	public MFRBlockItem(Block block, Properties properties, MFRRarity rarity)
	{
		super(block, properties);
		this.rarity = rarity;
	}

	@Override
	public Rarity getRarity(ItemStack stack)
	{
		MFRRarity value = rarity;
		if (stack.isEnchanted())
			value = (value == MFRRarity.POOR ? MFRRarity.COMMON : value).next();
		return value.toVanilla();
	}
}
