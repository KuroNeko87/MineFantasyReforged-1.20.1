/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.food;

import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.item.MFRItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Burnt food (1.12.2 ItemBurntFood). Right-click to scrape it out: a burnt pot, pie or cake gives its container back
 * and the burnt food; burnt food itself crumbles, sometimes into charcoal.
 */
public class BurntFoodItem extends MFRItem {

	public BurntFoodItem(Properties properties)
	{
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (this == MFRItems.BURNT_FOOD.get())
		{
			if (!level.isClientSide && level.random.nextInt(5) == 0)
				player.drop(new ItemStack(Items.CHARCOAL), false);
			stack.shrink(1);
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
		if (!level.isClientSide)
			player.drop(new ItemStack(MFRItems.BURNT_FOOD.get(), stack.getCount()), false);
		ItemStack container = hasCraftingRemainingItem(stack) ? new ItemStack(getCraftingRemainingItem(), stack.getCount()) : ItemStack.EMPTY;
		return InteractionResultHolder.sidedSuccess(container, level.isClientSide);
	}
}
