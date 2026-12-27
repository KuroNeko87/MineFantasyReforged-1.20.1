/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.heating;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.item.ApronItem;
import minefantasy.mfr.menu.AnvilMenu;
import minefantasy.mfr.menu.ForgeMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Hot item handling (1.12.2 MFREventHandler.itemEvent / onContainerClosed, PlayerTickHandler hot burns) */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class HeatingEvents {

	private HeatingEvents() {}

	public static boolean hotBurns()
	{
		return MFRConfig.get(MFRConfig.HOT_BURN);
	}

	/**
	 * Blacksmith attire keeps the forge from burning you. Hot items in the inventory burn you anyway while the hot
	 * burn option is on (1.12.2: "apron or not, tongs must be used").
	 */
	public static boolean isProtected(Player player)
	{
		return ApronItem.isWorn(player);
	}

	/** Tongs in hand grab hot items from the ground; without them hot items can't be picked up */
	@SubscribeEvent
	public static void onPickup(EntityItemPickupEvent event)
	{
		Player player = event.getEntity();
		ItemEntity drop = event.getItem();
		ItemStack item = drop.getItem();
		if (!Heatable.isHot(item))
			return;
		ItemStack held = player.getMainHandItem();
		if (held.getItem() instanceof TongsItem && TongsItem.trySetHeld(held, item))
		{
			drop.discard();
			event.setCanceled(true);
			return;
		}
		if (hotBurns())
			event.setCanceled(true);
	}

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event)
	{
		Player player = event.player;
		if (event.phase != TickEvent.Phase.END || player.level().isClientSide || player.isCreative() || player.isSpectator())
			return;
		int interval = player.isInWaterOrRain() ? 20 : 100;
		if (player.tickCount % interval != 0)
			return;
		if (!hotBurns() && isProtected(player))
			return;
		boolean hasHot = false;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++)
			if (Heatable.isHot(player.getInventory().getItem(i)))
			{
				hasHot = true;
				break;
			}
		if (!hasHot)
			return;
		if (player.getLastDamageSource() == null || !player.getLastDamageSource().is(DamageTypeTags.IS_FIRE))
			player.displayClientMessage(Component.translatable("info.noHeatProtection.message"), true);
		player.setSecondsOnFire(5);
		DamageSource fire = player.damageSources().onFire();
		player.hurt(fire, player.isInWaterOrRain() ? 3 : 1);
	}

	/** Hot items put in any other container are thrown out when it closes (1.12.2 onContainerClosed) */
	@SubscribeEvent
	public static void onContainerClose(PlayerContainerEvent.Close event)
	{
		AbstractContainerMenu menu = event.getContainer();
		Player player = event.getEntity();
		if (!hotBurns() || player.level().isClientSide || menu instanceof AnvilMenu || menu instanceof ForgeMenu
				|| menu instanceof InventoryMenu)
			return;
		Container playerInventory = player.getInventory();
		for (Slot slot : menu.slots)
		{
			if (slot.container == playerInventory || !Heatable.isHot(slot.getItem()) || !slot.mayPickup(player))
				continue;
			ItemStack stack = slot.getItem().copy();
			slot.set(ItemStack.EMPTY);
			player.drop(stack, false);
		}
		menu.broadcastChanges();
	}
}
