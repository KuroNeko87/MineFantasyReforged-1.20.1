/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.blockentity.BlastFurnaceBlockEntity;
import minefantasy.mfr.init.MFRMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/** Blast furnace: the chamber's carbon and input, or the heater's fuel (1.12.2 ContainerBlastChamber/Heater) */
public class BlastFurnaceMenu extends BenchMenu {

	private final ContainerData data;
	private final boolean heater;

	/** Client side */
	public BlastFurnaceMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, find(inventory, buf), new SimpleContainerData(2));
	}

	@Nullable
	private static BlastFurnaceBlockEntity find(Inventory inventory, FriendlyByteBuf buf)
	{
		return inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof BlastFurnaceBlockEntity found ? found : null;
	}

	public BlastFurnaceMenu(int id, Inventory inventory, @Nullable BlastFurnaceBlockEntity furnace, ContainerData data)
	{
		super(MFRMenus.BLAST_FURNACE.get(), id, furnace);
		this.data = data;
		this.heater = furnace != null && furnace.isHeater();
		IItemHandler handler = furnace != null ? furnace.getInventory() : new ItemStackHandler(2);
		if (heater)
			addSlot(new SlotItemHandler(handler, BlastFurnaceBlockEntity.FUEL, 80, 76));
		else
		{
			addSlot(new SlotItemHandler(handler, BlastFurnaceBlockEntity.CARBON, 80, 30));
			addSlot(new SlotItemHandler(handler, BlastFurnaceBlockEntity.INPUT, 80, 68));
		}
		addPlayerSlots(inventory, 8, 184);
		addDataSlots(data);
	}

	public boolean isHeater()
	{
		return heater;
	}

	public int getFuel()
	{
		return data.get(0);
	}

	public int getMaxFuel()
	{
		return data.get(1);
	}
}
