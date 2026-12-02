/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.blockentity.BloomeryBlockEntity;
import minefantasy.mfr.init.MFRMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/** Bloomery: ore and carbon slots (1.12.2 ContainerBloomery) */
public class BloomeryMenu extends BenchMenu {

	/** Client side */
	public BloomeryMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, find(inventory, buf));
	}

	@Nullable
	private static BloomeryBlockEntity find(Inventory inventory, FriendlyByteBuf buf)
	{
		return inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof BloomeryBlockEntity found ? found : null;
	}

	public BloomeryMenu(int id, Inventory inventory, @Nullable BloomeryBlockEntity bloomery)
	{
		super(MFRMenus.BLOOMERY.get(), id, bloomery);
		IItemHandler handler = bloomery != null ? bloomery.getInventory() : new ItemStackHandler(3);
		addSlot(new SlotItemHandler(handler, BloomeryBlockEntity.INPUT, 80, 30));
		addSlot(new SlotItemHandler(handler, BloomeryBlockEntity.CARBON, 80, 68));
		addPlayerSlots(inventory, 8, 184);
	}
}
