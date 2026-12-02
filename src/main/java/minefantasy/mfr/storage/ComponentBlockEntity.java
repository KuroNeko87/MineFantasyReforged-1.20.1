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
		return stack.getCount() >= shape.getMax();
	}

	/** True when this held item could join the pile */
	public boolean canAdd(ItemStack held)
	{
		return !held.isEmpty() && !stack.isEmpty() && !isFull() && ItemStack.isSameItemSameTags(stack, held);
	}

	/** Adds one of the held items, or as many as fit when sneaking */
	public void add(Player player, ItemStack held)
	{
		if (!canAdd(held))
			return;
		int amount = Math.min(player.isShiftKeyDown() ? held.getCount() : 1, shape.getMax() - stack.getCount());
		stack.grow(amount);
		if (!player.getAbilities().instabuild)
			held.shrink(amount);
		sendUpdate();
	}

	/** Takes one back, or the whole pile when sneaking; an empty pile goes away */
	public void take(Player player)
	{
		if (stack.isEmpty() || level == null)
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
			level.removeBlock(worldPosition, false);
		else
			sendUpdate();
	}

	public void dropContents()
	{
		if (level != null && !stack.isEmpty())
			Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack.copy());
		stack = ItemStack.EMPTY;
	}

	/** Height of the pile in blocks, for its outline and collision (1.12.2 getBlockHeight) */
	public float getHeight()
	{
		return shape.getHeight(stack.getCount());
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
