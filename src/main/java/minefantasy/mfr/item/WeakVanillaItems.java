/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.item;

import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * 1.12.2 ConfigHardcore "Weaken Basic items" (MineFantasyItems.weakenItems): vanilla tools and armour keep their
 * recipes but wear out almost at once, so MineFantasy's own gear is the way forward. Runs once at common setup, on
 * client and server alike (the config option needs a restart).
 */
public final class WeakVanillaItems {

	/** Item.maxDamage (SRG f_41371_) */
	private static final String MAX_DAMAGE = "f_41371_";

	private WeakVanillaItems() {}

	public static void apply()
	{
		set(5, Items.WOODEN_PICKAXE, Items.WOODEN_AXE, Items.WOODEN_SHOVEL, Items.WOODEN_SWORD, Items.WOODEN_HOE);
		set(10, Items.STONE_PICKAXE, Items.STONE_AXE, Items.STONE_SHOVEL, Items.STONE_SWORD, Items.STONE_HOE);
		set(25, Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_SWORD, Items.IRON_HOE);
		set(1, Items.GOLDEN_PICKAXE, Items.GOLDEN_AXE, Items.GOLDEN_SHOVEL, Items.GOLDEN_SWORD, Items.GOLDEN_HOE);
		set(100, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_SWORD, Items.DIAMOND_HOE);
		tenth(Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS,
				Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS,
				Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS,
				Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
	}

	private static void set(int durability, Item... items)
	{
		for (Item item : items)
			setMaxDamage(item, durability);
	}

	private static void tenth(Item... items)
	{
		for (Item item : items)
			setMaxDamage(item, item.getMaxDamage() / 10 + 1);
	}

	private static void setMaxDamage(Item item, int durability)
	{
		if (item.getMaxDamage() <= 0)
			return;
		try
		{
			ObfuscationReflectionHelper.setPrivateValue(Item.class, item, durability, MAX_DAMAGE);
		}
		catch (RuntimeException e)
		{
			MineFantasyReforged.LOG.warn("Couldn't weaken {}: {}", item, e.toString());
		}
	}
}
