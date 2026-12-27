/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.block.BigFurnaceBlock;
import minefantasy.mfr.heating.IBellowsUseable;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.menu.BigFurnaceMenu;
import minefantasy.mfr.recipe.BigFurnaceRecipe;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.recipe.RecipeRewards;
import minefantasy.mfr.smoke.Smoke;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Big furnace (1.12.2 TileEntityBigFurnace): a heater burning forge fuel with a furnace on top that smelts four items
 * at once with the heater's heat. Both must be built in: solid blocks on the sides and back (the same block, firebrick
 * or firebrick stairs), the front open, and firebrick on top of the furnace. Bellows on the heater push the heat up.
 */
public class BigFurnaceBlockEntity extends SyncedBlockEntity implements MenuProvider, IBellowsUseable {

	public static final int MAX_PROGRESS = 100000;
	/** The furnace gauges are scaled to the forge's maximum */
	public static final int MAX_TEMPERATURE = 5000;

	private int fuel;
	private int maxFuel;
	private int heat;
	private int maxHeat;
	private int progress;
	private boolean built;
	private int justShared;
	private int ticks;
	private Set<String> knownResearch = new HashSet<>();
	/** Players with the menu open, and the door angle (0..20) on the client */
	private int users;
	private float doorAngle;
	private float prevDoorAngle;

	private final ItemStackHandler inventory = new ItemStackHandler(8) {
		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack)
		{
			if (level == null || level.isClientSide)
				return true;
			if (isHeater())
				return slot == 0 && getBurnTime(stack) > 0;
			return slot < 4 && !getResult(stack).isEmpty();
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			setChanged();
		}
	};
	/** Hoppers: fuel into the heater; into the furnace's inputs and out of its outputs */
	private final LazyOptional<IItemHandler> automation = LazyOptional.of(() -> new IItemHandler() {
		@Override
		public int getSlots()
		{
			return inventory.getSlots();
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot)
		{
			return inventory.getStackInSlot(slot);
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate)
		{
			return (isHeater() ? slot == 0 : slot < 4) ? inventory.insertItem(slot, stack, simulate) : stack;
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate)
		{
			return !isHeater() && slot >= 4 ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return inventory.getSlotLimit(slot);
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack)
		{
			return inventory.isItemValid(slot, stack);
		}
	});

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int index)
		{
			return switch (index)
			{
				case 0 -> progress / 10; // data slots are shorts; progress runs to 100000
				case 1 -> fuel;
				case 2 -> maxFuel;
				case 3 -> heat;
				default -> maxHeat;
			};
		}

		@Override
		public void set(int index, int value)
		{
		}

		@Override
		public int getCount()
		{
			return 5;
		}
	};

	public BigFurnaceBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.BIG_FURNACE.get(), pos, state);
	}

	public boolean isHeater()
	{
		return getBlockState().getBlock() instanceof BigFurnaceBlock furnace && furnace.isHeater();
	}

	public int getTier()
	{
		return getBlockState().getBlock() instanceof BigFurnaceBlock furnace ? furnace.getTier() : 0;
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	public ContainerData getData()
	{
		return data;
	}

	public void setKnownResearch(Set<String> research)
	{
		knownResearch = research;
	}

	public static Set<String> researchOf(Player player)
	{
		Set<String> known = new HashSet<>();
		for (BigFurnaceRecipe recipe : player.level().getRecipeManager().getAllRecipesFor(MFRRecipes.BIG_FURNACE.get()))
			if (!recipe.getResearch().isEmpty() && GridRecipe.knowsResearch(player, recipe.getResearch()))
				known.add(recipe.getResearch());
		return known;
	}

	/** Heater fuel: an eighth of the forge fuel's duration, at the fuel's temperature */
	public static int getBurnTime(ItemStack stack)
	{
		SmithingData.ForgeFuel fuel = SmithingData.getFuel(stack);
		return fuel == null ? 0 : (int) Math.ceil(fuel.duration() / 8F);
	}

	public boolean isBurning()
	{
		return isHeater() ? heat > 0 : progress > 0 && heat > 0;
	}

	// ------------------------------------------------------------------ ticking

	public static void serverTick(Level level, BlockPos pos, BlockState state, BigFurnaceBlockEntity furnace)
	{
		furnace.ticks++;
		if (furnace.justShared > 0)
			furnace.justShared--;
		if (furnace.ticks % 10 == 0)
			furnace.built = furnace.structureExists();
		if (furnace.isHeater())
			furnace.tickHeater(state);
		else
			furnace.tickFurnace();
	}

	public static void clientTick(Level level, BlockPos pos, BlockState state, BigFurnaceBlockEntity furnace)
	{
		furnace.prevDoorAngle = furnace.doorAngle;
		if (furnace.users > 0 && furnace.doorAngle < 20)
			furnace.doorAngle++;
		else if (furnace.users <= 0 && furnace.doorAngle > 0)
			furnace.doorAngle--;
		if (state.getValue(BigFurnaceBlock.BURNING) && level.random.nextInt(furnace.isHeater() ? 4 : 10) == 0)
			level.addParticle(ParticleTypes.FLAME, pos.getX() + level.random.nextDouble() * 0.8 + 0.1, pos.getY() + 0.4,
					pos.getZ() + level.random.nextDouble() * 0.8 + 0.1, 0, 0.01, 0);
	}

	private void tickHeater(BlockState state)
	{
		if (ticks % 20 == 0 && state.getValue(BigFurnaceBlock.BURNING) != isBurning())
			level.setBlock(worldPosition, state.setValue(BigFurnaceBlock.BURNING, isBurning()), 3);
		if (!built)
		{
			if (heat != 0 || fuel != 0)
			{
				heat = maxHeat = fuel = maxFuel = 0;
				setChanged();
			}
			return;
		}
		if (heat < maxHeat)
			heat++;
		if (heat > maxHeat)
			heat--;
		if (fuel > 0)
			fuel--;
		else
		{
			ItemStack item = inventory.getStackInSlot(0);
			int burn = getBurnTime(item);
			if (burn > 0)
			{
				fuel = maxFuel = burn;
				SmithingData.ForgeFuel stats = SmithingData.getFuel(item);
				maxHeat = stats != null ? stats.temperature() : 0;
				ItemStack remainder = item.getCraftingRemainingItem();
				if (!remainder.isEmpty() && item.getCount() == 1)
					inventory.setStackInSlot(0, remainder);
				else
					inventory.extractItem(0, 1, false);
			}
			if (fuel <= 0)
			{
				if (heat > 0)
					heat--;
				maxHeat = 0;
			}
		}
		if (isBurning() && level.random.nextInt(5) == 0)
			puffSmoke(state);
		setChanged();
	}

	private void tickFurnace()
	{
		BigFurnaceBlockEntity heater = getHeater();
		heat = heater != null ? heater.heat : Math.max(0, heat - 4);
		boolean canSmelt = false;
		boolean smelted = false;
		for (int slot = 0; slot < 4; slot++)
		{
			if (canSmelt(inventory.getStackInSlot(slot), inventory.getStackInSlot(slot + 4)))
			{
				canSmelt = true;
				if (progress >= MAX_PROGRESS)
				{
					smelt(slot);
					smelted = true;
				}
			}
		}
		if (canSmelt)
			progress += heat;
		if (!canSmelt || smelted)
			progress = 0;
		BlockState state = getBlockState();
		if (state.getValue(BigFurnaceBlock.BURNING) != isBurning())
			level.setBlock(worldPosition, state.setValue(BigFurnaceBlock.BURNING, isBurning()), 3);
		if (isBurning() && level.random.nextInt(5) == 0)
			puffSmoke(state);
		setChanged();
	}

	/** Smoke goes out the back wall and up (two blocks for the heater, past the furnace), as in 1.12.2 */
	private void puffSmoke(BlockState state)
	{
		Direction back = state.getValue(BigFurnaceBlock.FACING).getOpposite();
		Smoke.emitIndirect(level, worldPosition.relative(back).above(isHeater() ? 2 : 1), 1);
	}

	@Nullable
	private BigFurnaceBlockEntity getHeater()
	{
		return level.getBlockEntity(worldPosition.below()) instanceof BigFurnaceBlockEntity below && below.isHeater() ? below : null;
	}

	private boolean canSmelt(ItemStack input, ItemStack output)
	{
		if (!built)
			return false;
		ItemStack result = getResult(input);
		if (result.isEmpty())
			return false;
		return output.isEmpty() || ItemStack.isSameItemSameTags(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize();
	}

	private void smelt(int slot)
	{
		ItemStack result = getResult(inventory.getStackInSlot(slot));
		ItemStack output = inventory.getStackInSlot(slot + 4);
		inventory.setStackInSlot(slot + 4, output.isEmpty() ? result.copy() : output.copyWithCount(output.getCount() + result.getCount()));
		inventory.extractItem(slot, 1, false);
	}

	/** An MFR big furnace recipe the user knows, else vanilla smelting; food isn't cooked here (1.12.2 burnt it) */
	public ItemStack getResult(ItemStack input)
	{
		BigFurnaceRecipe recipe = findRecipe(input);
		if (recipe != null)
			return recipe.getResult();
		if (input.isEmpty() || input.isEdible())
			return ItemStack.EMPTY;
		Container container = new SimpleContainer(input);
		Optional<SmeltingRecipe> vanilla = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, container, level);
		if (vanilla.isEmpty())
			return ItemStack.EMPTY;
		ItemStack result = vanilla.get().assemble(container, level.registryAccess());
		return result.isEdible() ? ItemStack.EMPTY : result;
	}

	@Nullable
	private BigFurnaceRecipe findRecipe(ItemStack input)
	{
		if (input.isEmpty())
			return null;
		for (BigFurnaceRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.BIG_FURNACE.get()))
			if (recipe.getTier() <= getTier() && recipe.matches(input)
					&& (recipe.getResearch().isEmpty() || knownResearch.contains(recipe.getResearch())))
				return recipe;
		return null;
	}

	/** XP for taking smelted items out (1.12.2 SlotCraftingOutput) */
	public void rewardTaking(Player player, ItemStack taken)
	{
		if (level.isClientSide)
			return;
		for (BigFurnaceRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.BIG_FURNACE.get()))
			if (ItemStack.isSameItemSameTags(recipe.getResult(), taken))
			{
				RecipeRewards.give(player, recipe.getSkill(), recipe.getSkillXp(), recipe.getVanillaXp(), taken.getCount());
				return;
			}
	}

	// ------------------------------------------------------------------ structure

	/** Sides and back the same block as itself, firebrick or firebrick stairs; front not solid; furnace topped with firebrick */
	private boolean structureExists()
	{
		Direction facing = getBlockState().getValue(BigFurnaceBlock.FACING);
		if (level.getBlockState(worldPosition.relative(facing)).isSolid())
			return false;
		if (!isHeater() && !isFirebrick(worldPosition.above()))
			return false;
		return isWall(worldPosition.relative(facing.getClockWise())) && isWall(worldPosition.relative(facing.getCounterClockWise()))
				&& isWall(worldPosition.relative(facing.getOpposite()));
	}

	private boolean isWall(BlockPos pos)
	{
		BlockState state = level.getBlockState(pos);
		return state.is(getBlockState().getBlock()) || isFirebrick(pos);
	}

	private boolean isFirebrick(BlockPos pos)
	{
		BlockState state = level.getBlockState(pos);
		return state.is(MFRBlocks.FIREBRICKS.get()) || state.is(MFRBlocks.FIREBRICK_STAIRS.get());
	}

	public boolean isBuilt()
	{
		return built;
	}

	// ------------------------------------------------------------------ bellows, door

	@Override
	public void onUsedWithBellows(float power)
	{
		if (!isHeater() || justShared > 0)
			return;
		justShared = 5;
		if (fuel > 0)
		{
			if (heat < maxHeat * 1.5F)
				heat += (int) (50 * power);
			if (level instanceof ServerLevel server)
				server.sendParticles(ParticleTypes.FLAME, worldPosition.getX() + 0.5, worldPosition.getY() + 0.4,
						worldPosition.getZ() + 0.5, 10, 0.3, 0, 0.3, 0.01);
		}
		for (Direction side : Direction.Plane.HORIZONTAL)
			if (level.getBlockEntity(worldPosition.relative(side)) instanceof BigFurnaceBlockEntity neighbour && neighbour.isHeater())
				neighbour.onUsedWithBellows(power * 0.9F);
	}

	public void startOpen(Player player)
	{
		if (users++ == 0)
			level.playSound(null, worldPosition, MFRSounds.FURNACE_OPEN.get(), SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
		level.blockEvent(worldPosition, getBlockState().getBlock(), 1, users);
	}

	public void stopOpen(Player player)
	{
		if (--users <= 0)
		{
			users = 0;
			level.playSound(null, worldPosition, MFRSounds.FURNACE_CLOSE.get(), SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
		}
		level.blockEvent(worldPosition, getBlockState().getBlock(), 1, users);
	}

	@Override
	public boolean triggerEvent(int id, int value)
	{
		if (id == 1)
		{
			users = value;
			return true;
		}
		return super.triggerEvent(id, value);
	}

	public float getDoorAngle(float partialTick)
	{
		return prevDoorAngle + (doorAngle - prevDoorAngle) * partialTick;
	}

	// ------------------------------------------------------------------ menu, save

	@Override
	public Component getDisplayName()
	{
		return getBlockState().getBlock().getName();
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player)
	{
		return new BigFurnaceMenu(id, playerInventory, this, data);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putInt("fuel", fuel);
		tag.putInt("max_fuel", maxFuel);
		tag.putInt("heat", heat);
		tag.putInt("max_heat", maxHeat);
		tag.putInt("progress", progress);
		tag.putBoolean("built", built);
		tag.putString("known_research", String.join(",", knownResearch));
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		fuel = tag.getInt("fuel");
		maxFuel = tag.getInt("max_fuel");
		heat = tag.getInt("heat");
		maxHeat = tag.getInt("max_heat");
		progress = tag.getInt("progress");
		built = tag.getBoolean("built");
		knownResearch = new HashSet<>();
		for (String name : tag.getString("known_research").split(","))
			if (!name.isEmpty())
				knownResearch.add(name);
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side)
	{
		if (capability == ForgeCapabilities.ITEM_HANDLER)
			return automation.cast();
		return super.getCapability(capability, side);
	}

	@Override
	public void invalidateCaps()
	{
		super.invalidateCaps();
		automation.invalidate();
	}
}
