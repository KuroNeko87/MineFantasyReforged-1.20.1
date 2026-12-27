/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.archery.CrossbowItem;
import minefantasy.mfr.archery.CrossbowPartItem;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.menu.CrossbowBenchMenu;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Crossbow bench (1.12.2 TileEntityCrossbowBench): slots for the stock, arms, mod and muzzle, and the result. Each
 * spanner stroke adds the spanner's efficiency; at 25 the parts become a crossbow (10 engineering XP).
 */
public class CrossbowBenchBlockEntity extends SyncedBlockEntity implements MenuProvider {

	public static final int STOCK = 0;
	public static final int MECHANISM = 1;
	public static final int MOD = 2;
	public static final int MUZZLE = 3;
	public static final int RESULT = 4;
	public static final float MAX_PROGRESS = 25F;

	private float progress;

	private final ItemStackHandler inventory = new ItemStackHandler(5) {
		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack)
		{
			return slot != RESULT && stack.getItem() instanceof CrossbowPartItem part && part.getSlot() == CrossbowPartItem.Slot.PARTS[slot];
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return slot == RESULT ? 64 : 1;
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			sendUpdate();
		}
	};

	public CrossbowBenchBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.CROSSBOW_BENCH.get(), pos, state);
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	public float getProgress()
	{
		return progress / MAX_PROGRESS;
	}

	@Nullable
	private Item part(int slot)
	{
		ItemStack stack = inventory.getStackInSlot(slot);
		return stack.isEmpty() ? null : stack.getItem();
	}

	/** A crossbow needs at least a stock and arms */
	public ItemStack findResult()
	{
		if (part(STOCK) == null || part(MECHANISM) == null)
			return ItemStack.EMPTY;
		return CrossbowItem.build(MFRItems.CROSSBOW_CUSTOM.get(), part(STOCK), part(MECHANISM), part(MOD), part(MUZZLE));
	}

	/** A spanner stroke; false when nothing can be built, so a right-click opens the bench instead */
	public boolean tryCraft(ServerPlayer player)
	{
		ItemStack result = findResult();
		if (result.isEmpty() || !inventory.getStackInSlot(RESULT).isEmpty())
		{
			if (progress != 0F)
			{
				progress = 0F;
				sendUpdate();
			}
			return false;
		}
		ItemStack spanner = player.getMainHandItem();
		if (ToolHelper.getToolType(spanner) != Tool.SPANNER)
			return false;
		level.playSound(null, worldPosition, MFRSounds.TWIST_BOLT.get(), SoundSource.BLOCKS, 0.25F, 1F);
		float efficiency = ToolHelper.getCrafterEfficiency(spanner);
		spanner.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		progress += efficiency;
		if (progress >= MAX_PROGRESS)
		{
			inventory.setStackInSlot(RESULT, result);
			for (int slot = STOCK; slot <= MUZZLE; slot++)
				inventory.extractItem(slot, 1, false);
			progress = 0F;
			level.playSound(null, worldPosition, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 0.35F, 0.5F);
			Skills.addXP(player, Skill.ENGINEERING, 10);
		}
		sendUpdate();
		return true;
	}

	@Override
	public Component getDisplayName()
	{
		return getBlockState().getBlock().getName();
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player)
	{
		return new CrossbowBenchMenu(id, playerInventory, this);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putFloat("progress", progress);
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		progress = tag.getFloat("progress");
	}
}
