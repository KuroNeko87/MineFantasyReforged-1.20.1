/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.blockentity.QuernBlockEntity;
import minefantasy.mfr.init.MFRMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/** Quern: input, pot, output (1.12.2 ContainerQuern) */
public class QuernMenu extends BenchMenu {

	/** Client side */
	public QuernMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, find(inventory, buf));
	}

	@Nullable
	private static QuernBlockEntity find(Inventory inventory, FriendlyByteBuf buf)
	{
		return inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof QuernBlockEntity found ? found : null;
	}

	public QuernMenu(int id, Inventory inventory, @Nullable QuernBlockEntity quern)
	{
		super(MFRMenus.QUERN.get(), id, quern);
		IItemHandler handler = quern != null ? quern.getInventory() : new ItemStackHandler(3);
		addSlot(new SlotItemHandler(handler, QuernBlockEntity.INPUT, 81, 9));
		addSlot(new SlotItemHandler(handler, QuernBlockEntity.POT, 81, 32));
		addSlot(new SlotItemHandler(handler, QuernBlockEntity.OUTPUT, 81, 55) {
			@Override
			public void onTake(Player player, ItemStack stack)
			{
				if (quern != null)
					quern.rewardTaking(player, stack);
				super.onTake(player, stack);
			}
		});
		addPlayerSlots(inventory, 8, 151);
	}

	@Override
	protected int insertEnd()
	{
		return QuernBlockEntity.OUTPUT;
	}
}
