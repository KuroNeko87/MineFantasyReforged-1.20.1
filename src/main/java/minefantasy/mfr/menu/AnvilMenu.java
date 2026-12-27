/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.blockentity.AnvilBlockEntity;
import minefantasy.mfr.init.MFRMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/**
 * Anvil: 6x4 grid and the output slot (1.12.2 ContainerAnvil). The screen reads the project, progress and tiers
 * from the block entity, which is synced to clients.
 */
public class AnvilMenu extends BenchMenu {

	@Nullable
	private final AnvilBlockEntity anvil;

	/** Client side */
	public AnvilMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, find(inventory, buf));
	}

	@Nullable
	private static AnvilBlockEntity find(Inventory inventory, FriendlyByteBuf buf)
	{
		return inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof AnvilBlockEntity found ? found : null;
	}

	public AnvilMenu(int id, Inventory inventory, @Nullable AnvilBlockEntity anvil)
	{
		super(MFRMenus.ANVIL.get(), id, anvil);
		this.anvil = anvil;
		IItemHandler handler = anvil != null ? anvil.getInventory() : new ItemStackHandler(AnvilBlockEntity.OUTPUT + 1);
		for (int y = 0; y < AnvilBlockEntity.HEIGHT; y++)
			for (int x = 0; x < AnvilBlockEntity.WIDTH; x++)
				addSlot(new SlotItemHandler(handler, x + y * AnvilBlockEntity.WIDTH, 44 + x * 18, 38 + y * 18));
		addSlot(new SlotItemHandler(handler, AnvilBlockEntity.OUTPUT, 214, 66));
		addPlayerSlots(inventory, 36, 186);
	}

	@Nullable
	public AnvilBlockEntity getAnvil()
	{
		return anvil;
	}

	/** Shift-clicked items only go to the grid, not the output */
	@Override
	protected int insertEnd()
	{
		return AnvilBlockEntity.OUTPUT;
	}
}
