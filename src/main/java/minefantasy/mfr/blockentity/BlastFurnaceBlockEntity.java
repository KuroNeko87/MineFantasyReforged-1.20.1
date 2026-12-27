/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.block.BlastFurnaceBlock;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.menu.BlastFurnaceMenu;
import minefantasy.mfr.recipe.BlastFurnaceRecipe;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.smoke.ISmokeCarrier;
import minefantasy.mfr.smoke.Smoke;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Blast furnace chamber and heater (1.12.2 TileEntityBlastChamber/TileEntityBlastHeater). A heater with a column of
 * chambers on top: each chamber walled in by firebrick on its four sides, the heater with firebrick on its four corners
 * and its four sides open for the blast. Carbon and ore go in the top chamber and drop one at a time into the chambers
 * below. The heater burns blast fuel; every minute every built chamber with carbon and an input turns one input into a
 * result, which falls into a crucible under the heater or onto the ground, and fire bursts out of the four sides.
 * Smoke builds up and has to leave through the top (a chimney); a chamber too full of smoke may explode.
 */
public class BlastFurnaceBlockEntity extends SyncedBlockEntity implements MenuProvider, ISmokeCarrier {

	public static final int CARBON = 0;
	public static final int INPUT = 1;
	public static final int FUEL = 0;
	public static final int MAX_PROGRESS = 1200;
	public static final int MAX_SMOKE = 10;
	// chamber stack height: config [hardcore] blastFurnaceMaxHeight (M9c)

	private int ticks;
	private boolean built;
	private boolean contentsChanged;
	private int fireTime;
	private int carbonUses;
	private int smoke;
	private Set<String> knownResearch = new HashSet<>();
	// heater
	private int fuel;
	private int maxFuel;
	private int progress;

	private final ItemStackHandler inventory = new ItemStackHandler(2) {
		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack)
		{
			if (level == null || level.isClientSide)
				return true;
			if (isHeater())
				return slot == FUEL && SmithingData.getBlastBurnTime(stack) > 0;
			return slot == CARBON ? SmithingData.getCarbonUses(stack) > 0 : isInput(stack);
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return isHeater() && slot != FUEL ? 0 : 64;
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			contentsChanged = true;
			setChanged();
		}
	};
	private final LazyOptional<ItemStackHandler> inventoryCap = LazyOptional.of(() -> inventory);

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int index)
		{
			return index == 0 ? fuel : maxFuel;
		}

		@Override
		public void set(int index, int value)
		{
		}

		@Override
		public int getCount()
		{
			return 2;
		}
	};

	public BlastFurnaceBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.BLAST_FURNACE.get(), pos, state);
	}

	public boolean isHeater()
	{
		return getBlockState().getBlock() instanceof BlastFurnaceBlock block && block.isHeater();
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	public void setKnownResearch(Set<String> research)
	{
		knownResearch = research;
		contentsChanged = true;
	}

	public static Set<String> researchOf(Player player)
	{
		Set<String> known = new HashSet<>();
		for (BlastFurnaceRecipe recipe : player.level().getRecipeManager().getAllRecipesFor(MFRRecipes.BLAST_FURNACE.get()))
			if (!recipe.getResearch().isEmpty() && GridRecipe.knowsResearch(player, recipe.getResearch()))
				known.add(recipe.getResearch());
		return known;
	}

	@Nullable
	private BlastFurnaceRecipe findRecipe(ItemStack input)
	{
		if (input.isEmpty())
			return null;
		for (BlastFurnaceRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.BLAST_FURNACE.get()))
			if (recipe.matches(input) && (recipe.getResearch().isEmpty() || knownResearch.contains(recipe.getResearch())))
				return recipe;
		return null;
	}

	private boolean isInput(ItemStack stack)
	{
		return findRecipe(stack) != null;
	}

	public boolean isBurning()
	{
		return fuel > 0;
	}

	// ------------------------------------------------------------------ ticking

	public static void serverTick(Level level, BlockPos pos, BlockState state, BlastFurnaceBlockEntity furnace)
	{
		furnace.tick(state);
	}

	private void tick(BlockState state)
	{
		ticks++;
		boolean heater = isHeater();
		if (!heater && contentsChanged)
		{
			contentsChanged = false;
			if (level.getBlockEntity(worldPosition.below()) instanceof BlastFurnaceBlockEntity below && !below.isHeater())
			{
				below.setKnownResearch(knownResearch);
				passDown(below);
			}
		}
		if (ticks % 200 == 0 || ticks == 1)
			built = checkBuilt();
		if (smoke > 0)
			Smoke.emitFromCarrier(level, worldPosition, this, 5);
		if (smoke > MAX_SMOKE && level.random.nextInt(1000) == 0)
			level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 5F, true,
					Level.ExplosionInteraction.BLOCK);
		if (heater)
			tickHeater(state);
	}

	/** Moves one carbon and one input down into the chamber below when its slot is empty (1.12.2 interact) */
	private void passDown(BlastFurnaceBlockEntity below)
	{
		if (!below.built)
			return;
		for (int slot = 0; slot < 2; slot++)
		{
			ItemStack mine = inventory.getStackInSlot(slot);
			if (!mine.isEmpty() && below.inventory.getStackInSlot(slot).isEmpty())
			{
				below.inventory.setStackInSlot(slot, mine.copyWithCount(1));
				inventory.extractItem(slot, 1, false);
			}
		}
	}

	private void tickHeater(BlockState state)
	{
		boolean wasBurning = isBurning();
		if (fuel > 0)
			fuel--;
		if (built && smoke < MAX_SMOKE)
		{
			if (fuel > 0)
			{
				if (++progress >= MAX_PROGRESS)
				{
					progress -= MAX_PROGRESS;
					blast();
				}
				if (ticks % 10 == 0)
					smoke += 2;
			}
			else
			{
				int burn = SmithingData.getBlastBurnTime(inventory.getStackInSlot(FUEL)) / 4;
				if (burn > 0)
				{
					fuel = maxFuel = burn;
					inventory.extractItem(FUEL, 1, false);
				}
			}
		}
		if (fireTime > 0)
		{
			if (fuel > 0)
				fuel--;
			smoke++;
			fireTime--;
			if (ticks % 2 == 0)
				shootFire();
		}
		if (wasBurning != isBurning() || state.getValue(BlastFurnaceBlock.BURNING) != isBurning())
			level.setBlock(worldPosition, state.setValue(BlastFurnaceBlock.BURNING, isBurning()), 3);
		setChanged();
	}

	/** Every chamber above smelts one item; then the blast (1.12.2 smeltItem) */
	private void blast()
	{
		for (int y = 1, max = MFRConfig.get(MFRConfig.BLAST_FURNACE_MAX_HEIGHT); y <= max; y++)
		{
			if (!(level.getBlockEntity(worldPosition.above(y)) instanceof BlastFurnaceBlockEntity chamber) || chamber.isHeater())
				break;
			ItemStack result = chamber.smeltOne();
			if (!result.isEmpty())
				output(result);
		}
		fireTime = 20;
		level.playSound(null, worldPosition, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 2F, 0.5F);
		level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1F, 0.75F);
		for (Direction side : Direction.Plane.HORIZONTAL)
		{
			BlockPos beside = worldPosition.relative(side);
			if (level.isEmptyBlock(beside))
				level.setBlockAndUpdate(beside, BaseFireBlock.getState(level, beside));
		}
	}

	/** A chamber with carbon and an input gives its result, using up the input and a carbon use */
	private ItemStack smeltOne()
	{
		if (!checkBuilt())
			return ItemStack.EMPTY;
		ItemStack carbon = inventory.getStackInSlot(CARBON);
		if (carbonUses <= 0 && SmithingData.getCarbonUses(carbon) <= 0)
			return ItemStack.EMPTY;
		BlastFurnaceRecipe recipe = findRecipe(inventory.getStackInSlot(INPUT));
		if (recipe == null)
			return ItemStack.EMPTY;
		inventory.extractItem(INPUT, 1, false);
		if (carbonUses > 0)
			carbonUses--;
		else
		{
			carbonUses = SmithingData.getCarbonUses(carbon) - 1;
			inventory.extractItem(CARBON, 1, false);
		}
		return recipe.getResult().copy();
	}

	/**
	 * Into a crucible's output under the heater, else onto the ground. With hardcore ingots, as in 1.12.2, 2 in 3 of
	 * the results that miss a crucible are lost; without hardcore ingots they all drop, where 1.12.2 destroyed them
	 * (intentional difference R4-07, see PORTING.md)
	 */
	private void output(ItemStack result)
	{
		if (level.getBlockEntity(worldPosition.below()) instanceof CrucibleBlockEntity crucible)
		{
			ItemStackHandler crucibleInventory = crucible.getInventory();
			ItemStack rest = crucibleInventory.insertItem(CrucibleBlockEntity.OUTPUT, result, false);
			if (rest.isEmpty())
				return;
			result = rest;
		}
		if (MFRConfig.get(MFRConfig.HARDCORE_INGOTS) && level.random.nextInt(3) != 0)
			return;
		Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, result);
	}

	/**
	 * Flames out of the four open sides: they burn and hurt (8) what's within two blocks. 1.12.2 shot short lived fire
	 * blasts that could also start small explosions.
	 */
	private void shootFire()
	{
		if (!(level instanceof ServerLevel server))
			return;
		for (Direction side : Direction.Plane.HORIZONTAL)
		{
			BlockPos vent = worldPosition.relative(side);
			server.sendParticles(ParticleTypes.FLAME, vent.getX() + 0.5, vent.getY() + 0.5, vent.getZ() + 0.5, 6,
					side.getStepX() * 0.5, 0.2, side.getStepZ() * 0.5, 0.05);
			AABB area = new AABB(vent).expandTowards(side.getStepX(), 0, side.getStepZ());
			for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area))
			{
				entity.setSecondsOnFire(5);
				entity.hurt(level.damageSources().inFire(), 8F);
			}
		}
	}

	// ------------------------------------------------------------------ structure

	/** Chamber: firebrick on the four sides. Heater: firebrick on the four corners, the four sides open */
	private boolean checkBuilt()
	{
		if (isHeater())
			return isFirebrick(-1, -1) && isFirebrick(1, -1) && isFirebrick(-1, 1) && isFirebrick(1, 1)
					&& isOpen(-1, 0) && isOpen(1, 0) && isOpen(0, -1) && isOpen(0, 1);
		return isFirebrick(-1, 0) && isFirebrick(1, 0) && isFirebrick(0, -1) && isFirebrick(0, 1);
	}

	private boolean isFirebrick(int x, int z)
	{
		return level.getBlockState(worldPosition.offset(x, 0, z)).is(MFRBlocks.FIREBRICKS.get());
	}

	private boolean isOpen(int x, int z)
	{
		BlockPos pos = worldPosition.offset(x, 0, z);
		return !level.getBlockState(pos).isRedstoneConductor(level, pos);
	}

	public void updateBuilt()
	{
		if (level != null && !level.isClientSide)
			built = checkBuilt();
	}

	// ------------------------------------------------------------------ smoke

	@Override
	public int getSmoke()
	{
		return smoke;
	}

	@Override
	public void setSmoke(int smoke)
	{
		this.smoke = smoke;
	}

	@Override
	public int getMaxSmoke()
	{
		return MAX_SMOKE;
	}

	@Override
	public boolean canAbsorbIndirect()
	{
		return false;
	}

	// ------------------------------------------------------------------ menu, save

	public ContainerData getData()
	{
		return data;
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
		return new BlastFurnaceMenu(id, playerInventory, this, data);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putBoolean("built", built);
		tag.putInt("fire_time", fireTime);
		tag.putInt("carbon_uses", carbonUses);
		tag.putInt("smoke", smoke);
		tag.putInt("fuel", fuel);
		tag.putInt("max_fuel", maxFuel);
		tag.putInt("progress", progress);
		tag.putString("known_research", String.join(",", knownResearch));
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		built = tag.getBoolean("built");
		fireTime = tag.getInt("fire_time");
		carbonUses = tag.getInt("carbon_uses");
		smoke = tag.getInt("smoke");
		fuel = tag.getInt("fuel");
		maxFuel = tag.getInt("max_fuel");
		progress = tag.getInt("progress");
		knownResearch = new HashSet<>();
		for (String name : tag.getString("known_research").split(","))
			if (!name.isEmpty())
				knownResearch.add(name);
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
