/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.storage;

import minefantasy.mfr.bomb.BombItem;
import minefantasy.mfr.bomb.MineItem;
import minefantasy.mfr.food.BandageItem;
import minefantasy.mfr.gadget.SyringeItem;
import minefantasy.mfr.init.MFRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a provisions box, ammunition box or crate holds (1.12.2 TileEntityAmmoBox): one kind of item, many stacks of
 * it, more for better wood. The lid lifts a little whenever it is used.
 */
public class StorageBoxBlockEntity extends WoodDecorBlockEntity {

	/** Lid lift in degrees, set to 16 on use and falling by one a tick */
	public static final int OPEN = 16;
	public static final int OPEN_EVENT = 1;

	private ItemStack stored = ItemStack.EMPTY;
	private int stock;
	private int angle;

	public StorageBoxBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.STORAGE_BOX.get(), pos, state);
	}

	public StorageBoxBlock.Type getStorageType()
	{
		return getBlockState().getBlock() instanceof StorageBoxBlock box ? box.getType() : StorageBoxBlock.Type.CRATE;
	}

	public ItemStack getStored()
	{
		return stored;
	}

	public int getStock()
	{
		return stored.isEmpty() ? 0 : stock;
	}

	/** Stocks the box (worldgen: 1.12.2 placeAmmoBox) */
	public void setContents(ItemStack stack, int stock)
	{
		this.stored = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
		this.stock = Math.max(0, stock);
		sendUpdate();
	}

	public int getMaxStock(ItemStack stack)
	{
		return stack.getMaxStackSize() * getCapacity();
	}

	public float getAngle(float partialTick)
	{
		return angle > 0 ? Math.max(0F, angle - partialTick) : 0F;
	}

	public static void tick(Level level, BlockPos pos, BlockState state, StorageBoxBlockEntity box)
	{
		if (box.angle > 0)
			box.angle--;
	}

	/** Food, bandages and syringes; arrows, bolts, bombs and mines; or anything, by box */
	public boolean canAccept(ItemStack stack)
	{
		if (stack.isEmpty() || stack.getItem() instanceof StorageBoxItem)
			return false;
		return switch (getStorageType())
		{
			case FOOD -> stack.isEdible() || stack.getItem() instanceof BandageItem || stack.getItem() instanceof SyringeItem;
			case AMMO -> stack.getItem() instanceof ArrowItem
					|| stack.getItem() instanceof BombItem || stack.getItem() instanceof MineItem;
			case CRATE -> true;
		};
	}

	/** Right-click: put the held stack in, or take a stack out with an empty hand */
	public boolean interact(Player player, ItemStack held)
	{
		if (!held.isEmpty())
		{
			if (!canAccept(held))
				return false;
			if (stored.isEmpty())
			{
				int amount = Math.min(held.getCount(), getMaxStock(held));
				stored = held.copyWithCount(1);
				stock = amount;
				held.shrink(amount);
			}
			else if (ItemStack.isSameItemSameTags(held, stored) && stock < getMaxStock(stored))
			{
				int amount = Math.min(held.getCount(), getMaxStock(stored) - stock);
				stock += amount;
				held.shrink(amount);
			}
			else
				return false;
		}
		else if (!stored.isEmpty())
		{
			int amount = Math.min(stock, stored.getMaxStackSize());
			player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stored.copyWithCount(amount));
			stock -= amount;
			if (stock <= 0)
				stored = ItemStack.EMPTY;
		}
		else
			return false;
		open();
		sendUpdate();
		return true;
	}

	private void open()
	{
		if (level == null)
			return;
		level.playSound(null, worldPosition, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 1.4F);
		level.blockEvent(worldPosition, getBlockState().getBlock(), OPEN_EVENT, 0);
	}

	@Override
	public boolean triggerEvent(int id, int param)
	{
		if (id == OPEN_EVENT)
		{
			angle = OPEN;
			return true;
		}
		return super.triggerEvent(id, param);
	}

	/** "Arrow x96" for the bar above the hotbar */
	public Component getMetreName()
	{
		return stored.getHoverName().copy().append(" x" + stock);
	}

	public float getFill()
	{
		return stored.isEmpty() ? 0F : Math.min(1F, (float) stock / getMaxStock(stored));
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.putInt("stock", getStock());
		if (!stored.isEmpty())
			tag.put("storage", stored.save(new CompoundTag()));
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		stock = tag.getInt("stock");
		stored = tag.contains("storage") ? ItemStack.of(tag.getCompound("storage")) : ItemStack.EMPTY;
	}
}
