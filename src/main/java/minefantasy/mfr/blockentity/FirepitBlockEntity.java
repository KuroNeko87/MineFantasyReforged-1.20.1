/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.block.FirepitBlock;
import minefantasy.mfr.heating.IHeatSource;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nullable;

/**
 * Firepit (1.12.2 TileEntityFirepit): burns sticks and timber for up to 10 minutes, heating a stove or oven on top
 * to 100-200 degrees. Lit with flint and steel or by a neighbouring fire; rain and water put it out.
 */
public class FirepitBlockEntity extends SyncedBlockEntity implements IHeatSource {

	public static final int MAX_FUEL = 12000;

	private final ItemStackHandler inventory = new ItemStackHandler(1) {
		@Override
		public int getSlotLimit(int slot)
		{
			return 1;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			int amount = getBurnTime(stack);
			return amount > 0 && fuel + amount <= MAX_FUEL;
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			if (level != null && !level.isClientSide && !getStackInSlot(0).isEmpty() && addFuel(getStackInSlot(0)))
				setStackInSlot(0, ItemStack.EMPTY);
		}
	};
	private final LazyOptional<ItemStackHandler> inventoryCap = LazyOptional.of(() -> inventory);

	private int fuel;
	private boolean lit;
	private int ticks;

	public FirepitBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.FIREPIT.get(), pos, state);
	}

	/** Sticks 15 s, timber 10 s and timber panes 30 s times the wood's density factor (1.12.2 getItemBurnTime) */
	public static int getBurnTime(ItemStack stack)
	{
		if (stack.isEmpty())
			return 0;
		if (stack.is(Items.STICK))
			return 150;
		if (stack.is(MFRItems.TIMBER.get()) || stack.is(MFRItems.TIMBER_CUT.get()))
			return (int) (200 * burnModifier(stack));
		if (stack.is(MFRItems.TIMBER_PANE.get()))
			return (int) (600 * burnModifier(stack));
		return 0;
	}

	private static float burnModifier(ItemStack stack)
	{
		CustomMaterial material = MaterialHelper.getMain(stack);
		return material != CustomMaterialRegistry.NONE && material.getType() == CustomMaterialType.WOOD_MATERIAL ? 2F * material.getDensity() + 0.5F : 1F;
	}

	public boolean addFuel(ItemStack stack)
	{
		int amount = getBurnTime(stack);
		if (amount <= 0 || fuel + amount > MAX_FUEL)
			return false;
		fuel += amount;
		updateState();
		return true;
	}

	public int getFuel()
	{
		return fuel;
	}

	public boolean isLit()
	{
		return lit;
	}

	public boolean isBurning()
	{
		return lit && fuel > 0;
	}

	/** 100 to 200 degrees and back every 30 ticks while burning (1.12.2 getHeat) */
	@Override
	public int getHeat()
	{
		return isBurning() ? ForgeBlockEntity.wave(ticks, 30, 100, 200) : 0;
	}

	public boolean isWet()
	{
		for (Direction direction : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP})
			if (level.getFluidState(worldPosition.relative(direction)).is(FluidTags.WATER))
				return true;
		return level.isRainingAt(worldPosition.above());
	}

	/** Lights it if there's fuel and it's dry (1.12.2 BlockFirepit.igniteBlock) */
	public boolean ignite()
	{
		if (fuel <= 0 || lit)
			return false;
		if (isWet())
		{
			level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1F);
			return false;
		}
		level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1F, 1F);
		lit = true;
		ticks = 0;
		updateState();
		return true;
	}

	public void extinguish()
	{
		level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 2F + level.random.nextFloat() * 0.4F);
		if (level instanceof ServerLevel server)
			server.sendParticles(ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 3,
					0.1, 0.1, 0.1, 0.01);
		lit = false;
		updateState();
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, FirepitBlockEntity firepit)
	{
		firepit.tick();
	}

	private void tick()
	{
		ticks++;
		if (lit)
		{
			if (isWet())
			{
				extinguish();
				return;
			}
			if (fuel > 0)
				fuel--;
			if (fuel <= 0)
			{
				lit = false;
				updateState();
			}
			else if (ticks % 100 == 0)
				sendUpdate();
		}
		else if (fuel > 0 && ticks % 10 == 0 && isNextToFire())
			ignite();
	}

	private boolean isNextToFire()
	{
		for (Direction direction : Direction.values())
			if (level.getBlockState(worldPosition.relative(direction)).is(BlockTags.FIRE))
				return true;
		return false;
	}

	/** Keeps the block's burning/planks look in step */
	private void updateState()
	{
		setChanged();
		BlockState state = getBlockState();
		if (state.getBlock() instanceof FirepitBlock)
		{
			BlockState updated = state.setValue(FirepitBlock.BURNING, isBurning()).setValue(FirepitBlock.PLANKS, fuel > 0);
			if (updated != state)
				level.setBlock(worldPosition, updated, 3);
		}
		sendUpdate();
	}

	/** "150C Fuel 3:20" (1.12.2 getLocalisedName) */
	public Component getStatusLine()
	{
		int seconds = fuel / 20;
		return Component.literal("150C ").append(Component.translatable("forge.fuel.name"))
				.append(String.format(" %d:%02d", seconds / 60, seconds % 60));
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.putInt("fuel", fuel);
		tag.putBoolean("lit", lit);
		tag.putInt("ticks", ticks);
		tag.put("inventory", inventory.serializeNBT());
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		fuel = tag.getInt("fuel");
		lit = tag.getBoolean("lit");
		ticks = tag.getInt("ticks");
		inventory.deserializeNBT(tag.getCompound("inventory"));
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side)
	{
		if (capability == ForgeCapabilities.ITEM_HANDLER)
			return inventoryCap.cast();
		return super.getCapability(capability, side);
	}

	@Override
	public void invalidateCaps()
	{
		super.invalidateCaps();
		inventoryCap.invalidate();
	}
}
