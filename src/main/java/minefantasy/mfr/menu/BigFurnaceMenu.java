/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.blockentity.BigFurnaceBlockEntity;
import minefantasy.mfr.init.MFRMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Big furnace: the heater's fuel slot, or the furnace's four inputs and four outputs (1.12.2 ContainerBigFurnace) */
public class BigFurnaceMenu extends BenchMenu {

	private final ContainerData data;
	private final boolean heater;
	@Nullable
	private final BigFurnaceBlockEntity furnace;

	/** Client side */
	public BigFurnaceMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, find(inventory, buf), new SimpleContainerData(5));
	}

	@Nullable
	private static BigFurnaceBlockEntity find(Inventory inventory, FriendlyByteBuf buf)
	{
		return inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof BigFurnaceBlockEntity found ? found : null;
	}

	public BigFurnaceMenu(int id, Inventory inventory, @Nullable BigFurnaceBlockEntity furnace, ContainerData data)
	{
		super(MFRMenus.BIG_FURNACE.get(), id, furnace);
		this.data = data;
		this.furnace = furnace;
		this.heater = furnace != null && furnace.isHeater();
		IItemHandler handler = furnace != null ? furnace.getInventory() : new ItemStackHandler(8);
		if (heater)
			addSlot(new SlotItemHandler(handler, 0, 59, 44));
		else
		{
			for (int slot = 0; slot < 4; slot++)
				addSlot(new SlotItemHandler(handler, slot, 36 + (slot % 2) * 18, 26 + (slot / 2) * 18));
			for (int slot = 0; slot < 4; slot++)
				addSlot(new SlotItemHandler(handler, slot + 4, 106 + (slot % 2) * 18, 26 + (slot / 2) * 18) {
					@Override
					public boolean mayPlace(@Nonnull ItemStack stack)
					{
						return false;
					}

					@Override
					public void onTake(Player player, ItemStack stack)
					{
						if (furnace != null)
							furnace.rewardTaking(player, stack);
						super.onTake(player, stack);
					}
				});
		}
		addPlayerSlots(inventory, 8, 142);
		addDataSlots(data);
		if (furnace != null && !inventory.player.level().isClientSide)
			furnace.startOpen(inventory.player);
	}

	@Override
	protected int insertEnd()
	{
		return heater ? 1 : 4;
	}

	@Override
	public void removed(Player player)
	{
		super.removed(player);
		if (furnace != null && !player.level().isClientSide)
			furnace.stopOpen(player);
	}

	public boolean isHeater()
	{
		return heater;
	}

	public int getProgress()
	{
		return data.get(0);
	}

	public int getFuel()
	{
		return data.get(1);
	}

	public int getMaxFuel()
	{
		return data.get(2);
	}

	public int getHeat()
	{
		return data.get(3);
	}

	public int getMaxHeat()
	{
		return data.get(4);
	}
}
