/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.blockentity.ForgeBlockEntity;
import minefantasy.mfr.init.MFRMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/** Forge: the item slot, fuel and temperature gauges (1.12.2 ContainerForge) */
public class ForgeMenu extends BenchMenu {

	private final ContainerData data;
	@Nullable
	private final ForgeBlockEntity forge;

	/** Client side */
	public ForgeMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof ForgeBlockEntity forge ? forge : null,
				new SimpleContainerData(5));
	}

	public ForgeMenu(int id, Inventory inventory, @Nullable ForgeBlockEntity forge, ContainerData data)
	{
		super(MFRMenus.FORGE.get(), id, forge);
		this.forge = forge;
		this.data = data;
		addSlot(new SlotItemHandler(forge != null ? forge.getInventory() : new ItemStackHandler(1), 0, 88, 32));
		addPlayerSlots(inventory, 8, 151);
		addDataSlots(data);
	}

	public int getTemperature()
	{
		return data.get(0);
	}

	public int getFuelTemperature()
	{
		return data.get(1);
	}

	public int getFuel()
	{
		return data.get(2);
	}

	public int getMaxFuel()
	{
		return data.get(3);
	}

	public boolean isLit()
	{
		return data.get(4) != 0;
	}

	/** Stone or metal forge, for the GUI texture */
	public boolean isMetal()
	{
		return forge != null && forge.getTier() == 1;
	}
}
