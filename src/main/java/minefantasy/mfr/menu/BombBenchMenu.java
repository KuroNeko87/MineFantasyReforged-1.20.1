/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.blockentity.BombBenchBlockEntity;
import minefantasy.mfr.init.MFRMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/** Bomb bench: casing, powder, filling, fuse, the result and a spare slot for empty pots (1.12.2 ContainerBombBench) */
public class BombBenchMenu extends BenchMenu {

	/** Client side */
	public BombBenchMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, find(inventory, buf));
	}

	@Nullable
	private static BombBenchBlockEntity find(Inventory inventory, FriendlyByteBuf buf)
	{
		return inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof BombBenchBlockEntity found ? found : null;
	}

	public BombBenchMenu(int id, Inventory inventory, @Nullable BombBenchBlockEntity bench)
	{
		super(MFRMenus.BOMB_BENCH.get(), id, bench);
		IItemHandler handler = bench != null ? bench.getInventory() : new ItemStackHandler(6);
		addSlot(new SlotItemHandler(handler, BombBenchBlockEntity.CASING, 77, 74));
		addSlot(new SlotItemHandler(handler, BombBenchBlockEntity.POWDER, 77, 48));
		addSlot(new SlotItemHandler(handler, BombBenchBlockEntity.FILLING, 52, 23));
		addSlot(new SlotItemHandler(handler, BombBenchBlockEntity.FUSE, 102, 23));
		addSlot(new SlotItemHandler(handler, BombBenchBlockEntity.RESULT, 147, 48));
		addSlot(new SlotItemHandler(handler, BombBenchBlockEntity.SPARE, 147, 75));
		addPlayerSlots(inventory, 8, 184);
	}

	@Override
	protected int insertEnd()
	{
		return BombBenchBlockEntity.RESULT;
	}
}
