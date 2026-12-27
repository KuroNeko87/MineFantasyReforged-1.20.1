/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.blockentity.CrossbowBenchBlockEntity;
import minefantasy.mfr.init.MFRMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/** Crossbow bench: stock, arms, mod, muzzle and the result (1.12.2 ContainerCrossbowBench) */
public class CrossbowBenchMenu extends BenchMenu {

	/** Client side */
	public CrossbowBenchMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, find(inventory, buf));
	}

	@Nullable
	private static CrossbowBenchBlockEntity find(Inventory inventory, FriendlyByteBuf buf)
	{
		return inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof CrossbowBenchBlockEntity found ? found : null;
	}

	public CrossbowBenchMenu(int id, Inventory inventory, @Nullable CrossbowBenchBlockEntity bench)
	{
		super(MFRMenus.CROSSBOW_BENCH.get(), id, bench);
		IItemHandler handler = bench != null ? bench.getInventory() : new ItemStackHandler(5);
		addSlot(new SlotItemHandler(handler, CrossbowBenchBlockEntity.STOCK, 77, 74));
		addSlot(new SlotItemHandler(handler, CrossbowBenchBlockEntity.MECHANISM, 77, 48));
		addSlot(new SlotItemHandler(handler, CrossbowBenchBlockEntity.MOD, 52, 48));
		addSlot(new SlotItemHandler(handler, CrossbowBenchBlockEntity.MUZZLE, 100, 30));
		addSlot(new SlotItemHandler(handler, CrossbowBenchBlockEntity.RESULT, 147, 48));
		addPlayerSlots(inventory, 8, 184);
	}

	@Override
	protected int insertEnd()
	{
		return CrossbowBenchBlockEntity.RESULT;
	}
}
