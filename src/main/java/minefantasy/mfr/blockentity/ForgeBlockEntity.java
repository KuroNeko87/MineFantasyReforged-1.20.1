/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.block.ForgeBlock;
import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.heating.IBellowsUseable;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.menu.ForgeMenu;
import minefantasy.mfr.smoke.Smoke;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Forge (1.12.2 TileEntityForge). Fuel sets the fire temperature; the forge creeps toward it two degrees a tick and
 * heats the item inside a little every second. Bellows push it up to 1.5x (2x for the advanced forge). Neighbouring
 * forges share heat and fuel. The advanced (metal) forge is lit by redstone and never goes out on its own.
 * <p>
 * Items go in by hand or tongs (top), fuel by hand or a hopper (top side); other sides reach the item slot.
 */
public class ForgeBlockEntity extends SyncedBlockEntity implements MenuProvider, IBellowsUseable, minefantasy.mfr.heating.IHeatSource {

	public static final float MAX_TEMPERATURE = 5000F;

	private float fuel;
	private float maxFuel = 6000F;
	private float temperature;
	private float fuelTemperature;
	private boolean lit;
	private int justShared;
	private int ticks;

	private final ItemStackHandler inventory = new ItemStackHandler(1) {
		@Override
		protected void onContentsChanged(int slot)
		{
			sendUpdate();
		}
	};

	/** Hopper fuel input; used up as soon as it fits */
	private final ItemStackHandler fuelInventory = new ItemStackHandler(1) {
		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack)
		{
			return SmithingData.getFuel(stack) != null;
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return 1;
		}
	};

	private final LazyOptional<ItemStackHandler> inventoryCap = LazyOptional.of(() -> inventory);
	private final LazyOptional<ItemStackHandler> fuelCap = LazyOptional.of(() -> fuelInventory);

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int index)
		{
			return switch (index)
			{
				case 0 -> (int) getBlockTemperature();
				case 1 -> (int) fuelTemperature;
				case 2 -> (int) fuel;
				case 3 -> (int) maxFuel;
				default -> lit ? 1 : 0;
			};
		}

		@Override
		public void set(int index, int value)
		{
			switch (index)
			{
				case 0 -> temperature = value;
				case 1 -> fuelTemperature = value;
				case 2 -> fuel = value;
				case 3 -> maxFuel = value;
				default -> lit = value != 0;
			}
		}

		@Override
		public int getCount()
		{
			return 5;
		}
	};

	public ForgeBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.FORGE.get(), pos, state);
	}

	public int getTier()
	{
		return getBlockState().getBlock() instanceof ForgeBlock forge ? forge.getTier() : 0;
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	public boolean isLit()
	{
		return lit;
	}

	public float getFuel()
	{
		return fuel;
	}

	public float getMaxFuel()
	{
		return maxFuel;
	}

	public float getFuelTemperature()
	{
		return fuelTemperature;
	}

	/** Temperature of a lit forge, 0 when out */
	public float getBlockTemperature()
	{
		return lit ? temperature : 0F;
	}

	public boolean isBurning()
	{
		return fuel > 0 && temperature > 0;
	}

	/** Heat for a stove or oven on top: the temperature, swinging 20% either way over 20 seconds (1.12.2 getHeat) */
	@Override
	public int getHeat()
	{
		float temperature = getBlockTemperature();
		if (temperature <= 0 || level == null)
			return 0;
		return wave(level.getGameTime(), 400, temperature * 1.2F, temperature * 0.8F);
	}

	/** 1.12.2 Functions.getIntervalWave1_i: from a down to c and back over p ticks */
	public static int wave(long time, int period, float a, float c)
	{
		return (int) (Math.cos(time * Math.PI / (period / 2.0)) * ((a - c) / 2) + (a - c) / 2 + c);
	}

	// ------------------------------------------------------------------ ticking

	public static void serverTick(Level level, BlockPos pos, BlockState state, ForgeBlockEntity forge)
	{
		forge.tick();
	}

	private void tick()
	{
		ticks++;
		if (justShared > 0)
			justShared--;
		maxFuel = getTier() == 1 ? 12000F : 6000F;
		float oldTemperature = temperature;
		float oldFuel = fuel;
		if (ticks % 20 == 0)
		{
			heatItem();
			ItemStack fuelItem = fuelInventory.getStackInSlot(0);
			SmithingData.ForgeFuel stats = SmithingData.getFuel(fuelItem);
			// The 1.12.2 forge voided the remainder too (a hopper-fed lava bucket's bucket), so the slot never clogs
			if (stats != null && addFuel(stats, false))
				fuelInventory.setStackInSlot(0, ItemStack.EMPTY);
		}
		if (ticks % 10 == 0)
			for (Direction direction : Direction.Plane.HORIZONTAL)
				shareTo(direction);
		if (!lit)
		{
			if (temperature > 0 && ticks % 5 == 0)
			{
				temperature = 0;
				sendUpdate();
			}
			return;
		}
		fuel = Math.max(0, fuel - 0.2F);
		if (fuel <= 0)
		{
			extinguish();
			sendUpdate();
			return;
		}
		float target = fuelTemperature + getUnderTemperature();
		if (temperature < target)
			temperature = Math.min(target, temperature + 2F);
		else if (temperature > target && level.random.nextInt(20) == 0)
			temperature -= 10;
		if ((oldTemperature != temperature && ticks % 20 == 0) || (oldFuel != fuel && ticks % 40 == 0))
		{
			updateState();
			sendUpdate();
		}
		// 1.12.2 puffSmoke: hot forges smoke indoors; a furnace or crucible on top carries it up a block
		if (temperature > 250 && level.random.nextInt(20) == 0 && !Smoke.isOutside(level, worldPosition))
			Smoke.emitIndirect(level, hasBlockAbove() ? worldPosition.above() : worldPosition, getTier() == 1 ? 3 : 1);
	}

	/** Heats the item inside toward the forge temperature, or cools it when the forge is cold (1.12.2 modifyItem) */
	private void heatItem()
	{
		ItemStack item = inventory.getStackInSlot(0);
		if (item.isEmpty())
			return;
		if (Heatable.isHot(item))
		{
			int itemTemperature = Heatable.getTemperature(item);
			float forgeTemperature = getBlockTemperature();
			if (forgeTemperature > 0)
			{
				if (itemTemperature > forgeTemperature)
					itemTemperature = (int) forgeTemperature;
				else
				{
					int increase = (int) (forgeTemperature / (20F * (1F + item.getCount() / 16F)));
					itemTemperature = itemTemperature >= forgeTemperature - increase ? (int) forgeTemperature : itemTemperature + increase;
				}
				Heatable.setTemperature(item, Math.max(0, itemTemperature));
			}
			else
			{
				Heatable.setTemperature(item, itemTemperature - 10);
				if (Heatable.getTemperature(item) <= 0)
				{
					inventory.setStackInSlot(0, Heatable.cool(item));
					return;
				}
			}
			sendUpdate();
		}
		else if (getBlockTemperature() > 0)
		{
			ItemStack hot = Heatable.createHot(item, false);
			if (hot != item)
				inventory.setStackInSlot(0, hot);
		}
	}

	/** Lights an unlit neighbour, evens out temperature and fuel with it (1.12.2 shareTo) */
	private void shareTo(Direction direction)
	{
		if (fuel <= 0)
			return;
		BlockPos other = worldPosition.relative(direction);
		if (!(level.getBlockEntity(other) instanceof ForgeBlockEntity forge))
			return;
		boolean changed = false;
		if (lit && !forge.lit && forge.fuel > 0)
		{
			forge.ignite();
			changed = true;
		}
		if (!forge.isBurning() && temperature > 1)
		{
			forge.temperature = 1;
			changed = true;
		}
		float share = 2;
		if (forge.temperature < temperature - share)
		{
			if (forge.fuelTemperature < fuelTemperature)
				forge.fuelTemperature = fuelTemperature;
			forge.temperature += share;
			temperature -= share;
			changed = true;
		}
		share = 1200;
		if (forge.fuel < fuel - share)
		{
			forge.fuel += share;
			fuel -= share;
			changed = true;
		}
		if (changed)
		{
			forge.sendUpdate();
			sendUpdate();
		}
	}

	private float getUnderTemperature()
	{
		BlockPos below = worldPosition.below();
		BlockState under = level.getBlockState(below);
		if (under.getBlock() instanceof BaseFireBlock)
			return 50F;
		if (level.getFluidState(below).is(FluidTags.LAVA))
			return 100F;
		return 0F;
	}

	// ------------------------------------------------------------------ fuel and fire

	/**
	 * Adds fuel. By hand it tops up whatever fits; hoppers wait until the whole item fits. Hotter fuel raises the fire
	 * temperature, lighting fuels set the stone forge alight.
	 *
	 * @return whether the fuel item was used
	 */
	public boolean addFuel(SmithingData.ForgeFuel stats, boolean byHand)
	{
		maxFuel = getTier() == 1 ? 12000F : 6000F;
		boolean used = stats.temperature() > fuelTemperature;
		float room = maxFuel - fuel;
		if ((byHand && room > 0) || (!byHand && (fuel == 0 || room >= stats.duration())))
		{
			used = true;
			fuel = Math.min(fuel + stats.duration(), maxFuel);
		}
		if (stats.lights() && !lit)
		{
			if (getTier() != 1)
				ignite();
			used = true;
		}
		if (used)
			fuelTemperature = stats.temperature();
		updateState();
		sendUpdate();
		return used;
	}

	/** Lights the forge if it has fuel; rain puts the match out */
	public void ignite()
	{
		if (fuel <= 0 || lit)
			return;
		if (level.isRainingAt(worldPosition.above()))
		{
			level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1F);
			return;
		}
		lit = true;
		updateState();
		sendUpdate();
	}

	/** The advanced forge only goes out when its redstone signal stops */
	public void extinguish()
	{
		if (getTier() == 1)
			return;
		forceExtinguish();
	}

	public void forceExtinguish()
	{
		lit = false;
		updateState();
		sendUpdate();
	}

	/** Bellows: boost toward 1.5x (2x advanced) of the fuel temperature, also pumps the neighbours */
	@Override
	public void onUsedWithBellows(float power)
	{
		if (!isBurning() || justShared > 0 || fuel <= 0)
			return;
		justShared = 5;
		float max = Math.min(fuelTemperature * (getTier() == 1 ? 2.0F : 1.5F), MAX_TEMPERATURE);
		if (temperature < max)
			temperature = Math.min(max, temperature + 500F * power);
		if (level instanceof ServerLevel server)
			server.sendParticles(ParticleTypes.FLAME, worldPosition.getX() + 0.5, worldPosition.getY() + 0.4, worldPosition.getZ() + 0.5,
					10, 0.3, 0.05, 0.3, 0.01);
		for (Direction direction : Direction.Plane.HORIZONTAL)
			if (level.getBlockEntity(worldPosition.relative(direction)) instanceof ForgeBlockEntity forge)
				forge.onUsedWithBellows(power * 0.9F);
		sendUpdate();
	}

	private void updateState()
	{
		BlockState state = getBlockState();
		int heat = !lit ? 0 : temperature < 500 ? 1 : temperature < 1500 ? 2 : 3;
		if (state.getBlock() instanceof ForgeBlock && (state.getValue(ForgeBlock.LIT) != lit || state.getValue(ForgeBlock.UNDER) != hasBlockAbove()
				|| state.getValue(ForgeBlock.HEAT) != heat))
			level.setBlock(worldPosition, state.setValue(ForgeBlock.LIT, lit).setValue(ForgeBlock.UNDER, hasBlockAbove())
					.setValue(ForgeBlock.HEAT, heat), 3);
	}

	/** A furnace or crucible sitting on the forge; it hides the GUI and adds the stand */
	public boolean hasBlockAbove()
	{
		if (level == null)
			return false;
		BlockEntity above = level.getBlockEntity(worldPosition.above());
		return above instanceof AbstractFurnaceBlockEntity || above instanceof CrucibleBlockEntity || above instanceof RoastBlockEntity;
	}

	/** Puts one item in the empty slot, or adds to a matching hot stack (1.12.2 tryAddHeatable) */
	public boolean tryAddHeatable(ItemStack held)
	{
		ItemStack contents = inventory.getStackInSlot(0);
		if (contents.isEmpty())
		{
			inventory.setStackInSlot(0, held.copyWithCount(1));
			return true;
		}
		if (Heatable.isHot(contents) && contents.getCount() < contents.getMaxStackSize())
		{
			ItemStack inside = Heatable.getContents(contents);
			if (ItemStack.isSameItemSameTags(inside, held.copyWithCount(1)))
			{
				contents.grow(1);
				sendUpdate();
				return true;
			}
		}
		return false;
	}

	/** 0 cold, 1 workable, 2 unstable */
	public int getWorkableState()
	{
		return Heatable.getStage(inventory.getStackInSlot(0));
	}

	/** HUD line: "1200C Workable" (1.12.2 getLocalisedName) */
	public Component getStatusLine()
	{
		int state = getWorkableState();
		return Component.literal((int) getBlockTemperature() + "°C ")
				.append(Component.translatable(state >= 2 ? "state.unstable" : state == 1 ? "state.workable" : "forge.fuel.name"));
	}

	// ------------------------------------------------------------------ menu

	@Override
	public Component getDisplayName()
	{
		return getBlockState().getBlock().getName();
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player)
	{
		return new ForgeMenu(id, playerInventory, this, data);
	}

	// ------------------------------------------------------------------ save

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.putFloat("temperature", temperature);
		tag.putFloat("fuelTemperature", fuelTemperature);
		tag.putFloat("fuel", fuel);
		tag.putFloat("maxFuel", maxFuel);
		tag.putBoolean("isLit", lit);
		tag.put("inventory", inventory.serializeNBT());
		tag.put("fuelInventory", fuelInventory.serializeNBT());
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		temperature = tag.getFloat("temperature");
		fuelTemperature = tag.getFloat("fuelTemperature");
		fuel = tag.getFloat("fuel");
		maxFuel = tag.contains("maxFuel") ? tag.getFloat("maxFuel") : 6000F;
		lit = tag.getBoolean("isLit");
		inventory.deserializeNBT(tag.getCompound("inventory"));
		fuelInventory.deserializeNBT(tag.getCompound("fuelInventory"));
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side)
	{
		if (capability == ForgeCapabilities.ITEM_HANDLER)
			return side == Direction.UP ? fuelCap.cast() : inventoryCap.cast();
		return super.getCapability(capability, side);
	}

	@Override
	public void invalidateCaps()
	{
		super.invalidateCaps();
		inventoryCap.invalidate();
		fuelCap.invalidate();
	}
}
