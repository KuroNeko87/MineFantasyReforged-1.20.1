/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.blockentity.CarpenterBlockEntity;
import minefantasy.mfr.init.MFRMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/** Carpenter bench: 4x4 grid, output and the four container slots on the left (1.12.2 ContainerCarpenter) */
public class CarpenterMenu extends BenchMenu {

	@Nullable
	private final CarpenterBlockEntity bench;

	/** Client side */
	public CarpenterMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, find(inventory, buf));
	}

	@Nullable
	protected static CarpenterBlockEntity find(Inventory inventory, FriendlyByteBuf buf)
	{
		return inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof CarpenterBlockEntity found ? found : null;
	}

	public CarpenterMenu(int id, Inventory inventory, @Nullable CarpenterBlockEntity bench)
	{
		this(MFRMenus.CARPENTER.get(), id, inventory, bench);
	}

	protected CarpenterMenu(MenuType<?> type, int id, Inventory inventory, @Nullable CarpenterBlockEntity bench)
	{
		super(type, id, bench);
		this.bench = bench;
		IItemHandler handler = bench != null ? bench.getInventory() : new ItemStackHandler(CarpenterBlockEntity.SIZE);
		for (int y = 0; y < CarpenterBlockEntity.HEIGHT; y++)
			for (int x = 0; x < CarpenterBlockEntity.WIDTH; x++)
				addSlot(new SlotItemHandler(handler, x + y * CarpenterBlockEntity.WIDTH, 44 + x * 18, 54 + y * 18));
		addSlot(new SlotItemHandler(handler, CarpenterBlockEntity.OUTPUT, 174, 80));
		for (int y = 0; y < 4; y++)
			addSlot(new SlotItemHandler(handler, CarpenterBlockEntity.SURPLUS + y, 3, 54 + y * 18));
		addPlayerSlots(inventory, 8, 216);
	}

	@Nullable
	public CarpenterBlockEntity getBench()
	{
		return bench;
	}

	@Override
	protected int insertEnd()
	{
		return CarpenterBlockEntity.OUTPUT;
	}
}
