/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.blockentity.ResearchBenchBlockEntity;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRMenus;
import minefantasy.mfr.knowledge.Artefacts;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/** One artefact slot and the study progress bar (1.12.2 ContainerResearchBench) */
public class ResearchBenchMenu extends AbstractContainerMenu {

	private final ContainerLevelAccess access;
	private final ContainerData data;

	/** Client side */
	public ResearchBenchMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof ResearchBenchBlockEntity bench
				? bench : null, new SimpleContainerData(2));
	}

	public ResearchBenchMenu(int id, Inventory inventory, ResearchBenchBlockEntity bench, ContainerData data)
	{
		super(MFRMenus.RESEARCH_BENCH.get(), id);
		this.data = data;
		this.access = bench != null ? ContainerLevelAccess.create(bench.getLevel(), bench.getBlockPos()) : ContainerLevelAccess.NULL;
		ItemStackHandler handler = bench != null ? bench.getInventory() : new ItemStackHandler(1);
		addSlot(new SlotItemHandler(handler, 0, 83, 40));
		for (int row = 0; row < 3; row++)
			for (int col = 0; col < 9; col++)
				addSlot(new Slot(inventory, col + row * 9 + 9, 10 + col * 18, 76 + row * 18));
		for (int col = 0; col < 9; col++)
			addSlot(new Slot(inventory, col, 10 + col * 18, 134));
		addDataSlots(data);
	}

	/** 0..1 */
	public float getProgress()
	{
		int max = data.get(1);
		return max <= 0 ? 0F : Math.min(1F, data.get(0) / (float) max);
	}

	@Override
	public boolean stillValid(Player player)
	{
		return stillValid(access, player, MFRBlocks.RESEARCH_BENCH.get());
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index)
	{
		Slot slot = slots.get(index);
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack copy = stack.copy();
		if (index == 0)
		{
			if (!moveItemStackTo(stack, 1, 37, true))
				return ItemStack.EMPTY;
		}
		else if (Artefacts.isArtefact(stack))
		{
			if (!moveItemStackTo(stack, 0, 1, false))
				return ItemStack.EMPTY;
		}
		else if (index < 28)
		{
			if (!moveItemStackTo(stack, 28, 37, false))
				return ItemStack.EMPTY;
		}
		else if (!moveItemStackTo(stack, 1, 28, false))
			return ItemStack.EMPTY;
		if (stack.isEmpty())
			slot.setByPlayer(ItemStack.EMPTY);
		else
			slot.setChanged();
		return copy;
	}
}
