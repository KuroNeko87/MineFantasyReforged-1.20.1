/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

/** Shared slot layout and shift-click for the MFR benches (1.12.2 ContainerBase) */
public abstract class BenchMenu extends AbstractContainerMenu {

	protected final ContainerLevelAccess access;
	@Nullable
	protected final BlockEntity blockEntity;
	/** Bench slots are 0..benchSlots-1, the player's follow */
	protected int benchSlots;

	protected BenchMenu(MenuType<?> type, int id, @Nullable BlockEntity blockEntity)
	{
		super(type, id);
		this.blockEntity = blockEntity;
		this.access = blockEntity != null && blockEntity.getLevel() != null
				? ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()) : ContainerLevelAccess.NULL;
	}

	/** 1.12.2 addPlayerSlots: the main inventory sits 58 pixels above the hotbar */
	protected void addPlayerSlots(Inventory inventory, int x, int hotbarY)
	{
		benchSlots = slots.size();
		for (int row = 0; row < 3; row++)
			for (int col = 0; col < 9; col++)
				addSlot(new Slot(inventory, col + row * 9 + 9, x + col * 18, hotbarY - 58 + row * 18));
		for (int col = 0; col < 9; col++)
			addSlot(new Slot(inventory, col, x + col * 18, hotbarY));
	}

	/** Slots shift-clicked items may go into, from the player's inventory */
	protected int insertStart()
	{
		return 0;
	}

	protected int insertEnd()
	{
		return benchSlots;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index)
	{
		Slot slot = slots.get(index);
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack copy = stack.copy();
		int playerStart = benchSlots;
		int playerEnd = slots.size();
		if (index < benchSlots)
		{
			if (!moveItemStackTo(stack, playerStart, playerEnd, true))
				return ItemStack.EMPTY;
		}
		else if (!moveItemStackTo(stack, insertStart(), insertEnd(), false))
		{
			int hotbar = playerEnd - 9;
			if (index < hotbar ? !moveItemStackTo(stack, hotbar, playerEnd, false) : !moveItemStackTo(stack, playerStart, hotbar, false))
				return ItemStack.EMPTY;
		}
		if (stack.isEmpty())
			slot.setByPlayer(ItemStack.EMPTY);
		else
			slot.setChanged();
		if (stack.getCount() == copy.getCount())
			return ItemStack.EMPTY;
		slot.onTake(player, stack);
		return copy;
	}

	/** Valid while the same block entity is there and the player is within 8 blocks (works for every anvil tier) */
	@Override
	public boolean stillValid(Player player)
	{
		return access.evaluate((level, pos) -> level.getBlockEntity(pos) == blockEntity
				&& player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0, true);
	}
}
