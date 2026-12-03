/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.storage;

import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.blockentity.SyncedBlockEntity;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import minefantasy.mfr.init.MFRItems;
import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * A pile of bars, planks, sheets, pots or jugs set down on the ground (1.12.2 TileEntityComponent). Right-click with
 * the same item to add one (sneak: as many as fit), left-click to take one back (sneak: all of them).
 */
public class ComponentBlockEntity extends SyncedBlockEntity {

	private ItemStack stack = ItemStack.EMPTY;
	private ComponentPlacement.Shape shape = ComponentPlacement.Shape.BAR;
	private String texture = "bar";

	public ComponentBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.COMPONENT.get(), pos, state);
	}

	public void setItem(ItemStack stack, ComponentPlacement.Placement placement)
	{
		this.stack = stack;
		this.shape = placement.shape();
		this.texture = placement.texture();
		sendUpdate();
	}

	public ItemStack getStack()
	{
		return stack;
	}

	/** Holding only the persistent flag: an empty, persistent pile waiting to be filled */
	public boolean isFlag()
	{
		return stack.is(MFRItems.PERSISTENT_COMPONENT_FLAG.get());
	}

	public boolean isPersistent()
	{
		return getBlockState().hasProperty(ComponentBlock.PERSIST) && getBlockState().getValue(ComponentBlock.PERSIST);
	}

	/** Emptied: a persistent pile keeps standing with its flag, any other goes away */
	private void emptied()
	{
		if (level == null)
			return;
		if (isPersistent())
		{
			stack = new ItemStack(MFRItems.PERSISTENT_COMPONENT_FLAG.get());
			sendUpdate();
		}
		else
			level.removeBlock(worldPosition, false);
	}

	public ComponentPlacement.Shape getShape()
	{
		return shape;
	}

	public String getTexture()
	{
		return texture;
	}

	public CustomMaterial getMaterial()
	{
		return MaterialHelper.getMain(stack);
	}

	public boolean isFull()
	{
		return !isFlag() && stack.getCount() >= shape.getMax();
	}

	/** True when this held item could join the pile (anything that can be set down, on an empty persistent pile) */
	public boolean canAdd(ItemStack held)
	{
		if (held.isEmpty())
			return false;
		if (isFlag())
			return ComponentPlacement.get(held.getItem()) != null;
		return !stack.isEmpty() && !isFull() && ItemStack.isSameItemSameTags(stack, held);
	}

	/** Adds one of the held items, or as many as fit when sneaking */
	public void add(Player player, ItemStack held)
	{
		if (!canAdd(held))
			return;
		if (isFlag())
		{
			ComponentPlacement.Placement placement = ComponentPlacement.get(held.getItem());
			int amount = Math.min(player.isShiftKeyDown() ? held.getCount() : 1, placement.shape().getMax());
			setItem(held.copyWithCount(amount), placement);
			if (!player.getAbilities().instabuild)
				held.shrink(amount);
			return;
		}
		int amount = Math.min(player.isShiftKeyDown() ? held.getCount() : 1, shape.getMax() - stack.getCount());
		stack.grow(amount);
		if (!player.getAbilities().instabuild)
			held.shrink(amount);
		sendUpdate();
	}

	/** Takes one back, or the whole pile when sneaking; an empty pile goes away */
	public void take(Player player)
	{
		if (stack.isEmpty() || level == null || isFlag())
			return;
		ItemStack held = player.getMainHandItem();
		int amount = player.isShiftKeyDown() ? stack.getCount() : 1;
		if (held.isEmpty())
			amount = Math.min(amount, stack.getMaxStackSize());
		ItemStack taken = stack.copyWithCount(amount);
		if (held.isEmpty())
			player.setItemInHand(InteractionHand.MAIN_HAND, taken);
		else
		{
			// only what fits leaves the pile (audit MFR-002)
			amount = minefantasy.mfr.util.ItemUtil.give(player, taken);
			if (amount <= 0)
				return;
		}
		stack.shrink(amount);
		if (stack.isEmpty())
			emptied();
		else
			sendUpdate();
	}

	public void dropContents()
	{
		if (level != null && !stack.isEmpty())
			Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack.copy());
		// a filled persistent pile gives its flag back too
		if (level != null && isPersistent() && !isFlag())
			Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
					new ItemStack(MFRItems.PERSISTENT_COMPONENT_FLAG.get()));
		stack = ItemStack.EMPTY;
	}

	/** Height of the pile in blocks, for its outline and collision (1.12.2 getBlockHeight) */
	public float getHeight()
	{
		return isFlag() ? 1 / 16F : shape.getHeight(stack.getCount());
	}

	// ------------------------------------------------------------------ automation (1.12.2 inventory capability)

	private final LazyOptional<IItemHandler> handler = LazyOptional.of(() -> new IItemHandler() {
		@Override
		public int getSlots()
		{
			return 1;
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot)
		{
			return isFlag() ? ItemStack.EMPTY : stack;
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack in, boolean simulate)
		{
			ComponentPlacement.Placement placement = in.isEmpty() ? null : ComponentPlacement.get(in.getItem());
			if (placement == null || stack.isEmpty())
				return in;
			if (isFlag())
			{
				int amount = Math.min(in.getCount(), placement.shape().getMax());
				if (!simulate)
					setItem(in.copyWithCount(amount), placement);
				return in.copyWithCount(in.getCount() - amount);
			}
			if (!ItemStack.isSameItemSameTags(stack, in) || isFull())
				return in;
			int amount = Math.min(in.getCount(), shape.getMax() - stack.getCount());
			if (!simulate)
			{
				stack.grow(amount);
				sendUpdate();
			}
			return in.copyWithCount(in.getCount() - amount);
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate)
		{
			if (stack.isEmpty() || isFlag() || amount <= 0)
				return ItemStack.EMPTY;
			int taken = Math.min(amount, Math.min(stack.getCount(), stack.getMaxStackSize()));
			ItemStack out = stack.copyWithCount(taken);
			if (!simulate)
			{
				stack.shrink(taken);
				if (stack.isEmpty())
					emptied();
				else
					sendUpdate();
			}
			return out;
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return isFlag() ? 64 : shape.getMax();
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack in)
		{
			return ComponentPlacement.get(in.getItem()) != null;
		}
	});

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side)
	{
		return cap == ForgeCapabilities.ITEM_HANDLER ? handler.cast() : super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps()
	{
		super.invalidateCaps();
		handler.invalidate();
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.putString("type", shape.getSerializedName());
		tag.putString("tex", texture);
		if (!stack.isEmpty())
			tag.put("item", stack.save(new CompoundTag()));
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		shape = ComponentPlacement.Shape.byName(tag.getString("type"));
		texture = tag.contains("tex") ? tag.getString("tex") : shape.getSerializedName();
		stack = tag.contains("item") ? ItemStack.of(tag.getCompound("item")) : ItemStack.EMPTY;
	}

	/** The outline grows with the pile */
	@Override
	public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet)
	{
		super.onDataPacket(connection, packet);
		if (level != null && level.isClientSide)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
	}
}
