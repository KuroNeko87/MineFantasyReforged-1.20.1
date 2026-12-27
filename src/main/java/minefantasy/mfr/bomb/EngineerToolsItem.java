/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.bomb;

import minefantasy.mfr.item.MFRItem;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.world.item.ItemStack;

/**
 * Engineer's anvil tools (1.12.2 ItemEAnvilTools): an ingredient for fiddly anvil work (casings, gears, frames)
 * that comes back one use more worn each time.
 */
public class EngineerToolsItem extends MFRItem {

	public EngineerToolsItem(Properties properties)
	{
		super(properties.durability(64));
	}

	@Override
	public boolean hasCraftingRemainingItem(ItemStack stack)
	{
		return true;
	}

	@Override
	public ItemStack getCraftingRemainingItem(ItemStack stack)
	{
		ItemStack worn = stack.copy();
		worn.setDamageValue(worn.getDamageValue() + 1);
		return worn.getDamageValue() >= worn.getMaxDamage() ? ItemStack.EMPTY : worn;
	}

	@Override
	public int getMaxDamage(ItemStack stack)
	{
		return ToolHelper.applyQuality(stack, super.getMaxDamage(stack));
	}
}
