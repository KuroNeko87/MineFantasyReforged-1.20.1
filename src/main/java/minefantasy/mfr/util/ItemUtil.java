/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Handing items to players. {@code Inventory.add} can put part of a stack away and still return false, leaving
 * only the rest in the stack: always give or drop the same stack object, never a fresh copy, and count what moved by
 * what's left.
 */
public final class ItemUtil {

	private ItemUtil() {}

	/** Puts the stack in the player's inventory and drops whatever doesn't fit at their feet */
	public static void giveOrDrop(Player player, ItemStack stack)
	{
		if (stack.isEmpty())
			return;
		player.getInventory().add(stack);
		if (!stack.isEmpty())
			player.drop(stack, false);
	}

	/** Puts as much of the stack as fits in the player's inventory; returns how many went in (the stack keeps the rest) */
	public static int give(Player player, ItemStack stack)
	{
		int before = stack.getCount();
		player.getInventory().add(stack);
		return before - stack.getCount();
	}
}
