/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.block.CrucibleBlock;
import minefantasy.mfr.blockentity.CrucibleBlockEntity;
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

/** Crucible: 3x3 melting grid and the output (1.12.2 ContainerCrucible) */
public class CrucibleMenu extends BenchMenu {

	private final ContainerData data;
	private final int tier;

	/** Client side */
	public CrucibleMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, find(inventory, buf), new SimpleContainerData(4));
	}

	@Nullable
	private static CrucibleBlockEntity find(Inventory inventory, FriendlyByteBuf buf)
	{
		return inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof CrucibleBlockEntity found ? found : null;
	}

	public CrucibleMenu(int id, Inventory inventory, @Nullable CrucibleBlockEntity crucible, ContainerData data)
	{
		super(MFRMenus.CRUCIBLE.get(), id, crucible);
		this.data = data;
		this.tier = crucible != null && crucible.getBlockState().getBlock() instanceof CrucibleBlock block ? block.getTier() : 0;
		IItemHandler handler = crucible != null ? crucible.getInventory() : new ItemStackHandler(CrucibleBlockEntity.OUTPUT + 1);
		for (int row = 0; row < 3; row++)
			for (int col = 0; col < 3; col++)
				addSlot(new SlotItemHandler(handler, col + row * 3, 62 + col * 18, 14 + row * 18));
		addSlot(new SlotItemHandler(handler, CrucibleBlockEntity.OUTPUT, 129, 32) {
			@Override
			public boolean mayPlace(@Nonnull ItemStack stack)
			{
				return false;
			}

			@Override
			public boolean mayPickup(Player player)
			{
				return !isLocked() && super.mayPickup(player);
			}

			@Override
			public void onTake(Player player, ItemStack stack)
			{
				if (crucible != null)
					crucible.rewardExtraction(player);
				super.onTake(player, stack);
			}
		});
		addPlayerSlots(inventory, 8, 162);
		addDataSlots(data);
	}

	@Override
	protected int insertEnd()
	{
		return CrucibleBlockEntity.OUTPUT;
	}

	public int getTier()
	{
		return tier;
	}

	public float getProgress()
	{
		return data.get(1) > 0 ? data.get(0) / (float) data.get(1) : 0F;
	}

	public int getTemperature()
	{
		return data.get(2);
	}

	/** Hardcore ingots: the metal output must be poured into a mould */
	public boolean isLocked()
	{
		return data.get(3) != 0;
	}
}
