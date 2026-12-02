/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.block.CrucibleBlock;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.menu.CrucibleMenu;
import minefantasy.mfr.recipe.AlloyRecipe;
import minefantasy.mfr.recipe.CraftingGrid;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.smoke.Smoke;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Crucible (1.12.2 TileEntityCrucible). Melts the 3x3 grid into an alloy while it's hot: on a forge (its temperature),
 * fire or lava. Fireclay and auto crucibles must be walled in firebrick on all four sides; the ancient ones need the
 * eight eye-filled end portal frames around them. With hardcore ingots on, the result has to be poured into an ingot
 * mould (right-click the crucible with one), except from the auto crucible.
 */
public class CrucibleBlockEntity extends SyncedBlockEntity implements MenuProvider {

	public static final int OUTPUT = 9;

	private int progress;
	private int progressMax = 400;
	private int temperature;
	private Set<String> knownResearch = new HashSet<>();
	@Nullable
	private ResourceLocation lastRecipe;

	private final ItemStackHandler inventory = new ItemStackHandler(OUTPUT + 1) {
		@Override
		protected void onContentsChanged(int slot)
		{
			setChanged();
		}
	};

	/** Hoppers fill the grid and, where the result may be taken by hand, empty the output */
	private final IItemHandler automation = new IItemHandler() {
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
			return slot < OUTPUT ? inventory.insertItem(slot, stack, simulate) : stack;
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate)
		{
			return slot == OUTPUT && canTakeOutput() ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return inventory.getSlotLimit(slot);
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack)
		{
			return slot < OUTPUT;
		}
	};
	private final LazyOptional<IItemHandler> automationCap = LazyOptional.of(() -> automation);

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int index)
		{
			return switch (index)
			{
				case 0 -> progress;
				case 1 -> progressMax;
				case 2 -> temperature;
				default -> canTakeOutput() ? 0 : 1;
			};
		}

		@Override
		public void set(int index, int value)
		{
		}

		@Override
		public int getCount()
		{
			return 4;
		}
	};

	public CrucibleBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.CRUCIBLE.get(), pos, state);
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	public int getTier()
	{
		return getBlockState().getBlock() instanceof CrucibleBlock crucible ? crucible.getTier() : 0;
	}

	public boolean isAuto()
	{
		return getBlockState().getBlock() instanceof CrucibleBlock crucible && crucible.isAuto();
	}

	public void setKnownResearch(Set<String> research)
	{
		knownResearch = research;
	}

	/** Names of the alloy recipes' research the player has (creative knows them all) */
	public static Set<String> researchOf(Player player)
	{
		Set<String> known = new HashSet<>();
		for (AlloyRecipe recipe : player.level().getRecipeManager().getAllRecipesFor(MFRRecipes.ALLOY.get()))
			if (!recipe.getResearch().isEmpty() && GridRecipe.knowsResearch(player, recipe.getResearch()))
				known.add(recipe.getResearch());
		return known;
	}

	// ------------------------------------------------------------------ heat

	/** Heat from below (forge temperature, fire 10, lava 50); fireclay and up only work walled in firebrick */
	public int getTemperature()
	{
		if (getTier() >= 1 && !isCoated())
			return 0;
		if (getTier() >= 2)
			return 500;
		BlockPos below = worldPosition.below();
		if (level.getBlockEntity(below) instanceof ForgeBlockEntity forge)
			return Math.round(forge.getBlockTemperature());
		if (level.getFluidState(below).is(FluidTags.LAVA))
			return 50;
		if (level.getBlockState(below).getBlock() instanceof BaseFireBlock)
			return 10;
		return 0;
	}

	public boolean isHot()
	{
		return getTier() >= 2 ? isCoated() : getTemperature() > 0;
	}

	/** Firebrick on the four sides, or the ancient crucibles' ring of eight filled end portal frames below */
	public boolean isCoated()
	{
		if (getTier() >= 2)
			return isAltar(-1, -3) && isAltar(-1, 3) && isAltar(-3, -1) && isAltar(3, -1)
					&& isAltar(1, -3) && isAltar(1, 3) && isAltar(-3, 1) && isAltar(3, 1);
		for (Direction side : Direction.Plane.HORIZONTAL)
		{
			BlockState state = level.getBlockState(worldPosition.relative(side));
			if (!state.is(MFRBlocks.FIREBRICKS.get()) && !state.is(MFRBlocks.FIREBRICK_STAIRS.get()))
				return false;
		}
		return true;
	}

	private boolean isAltar(int x, int z)
	{
		BlockState state = level.getBlockState(worldPosition.offset(x, -1, z));
		return state.is(Blocks.END_PORTAL_FRAME) && state.getValue(EndPortalFrameBlock.HAS_EYE);
	}

	// ------------------------------------------------------------------ smelting

	public static void serverTick(Level level, BlockPos pos, BlockState state, CrucibleBlockEntity crucible)
	{
		crucible.tick(state);
	}

	private void tick(BlockState state)
	{
		boolean hot = isHot();
		if (state.getValue(CrucibleBlock.ACTIVE) != hot)
			level.setBlock(worldPosition, state.setValue(CrucibleBlock.ACTIVE, hot), 3);
		temperature = getTemperature();
		progressMax = getTier() >= 2 ? 2000 : 400;
		AlloyRecipe recipe = hot ? findRecipe() : null;
		if (recipe != null && canSmelt(recipe))
		{
			progress += Math.max(1, Math.round(temperature / 600F));
			if (progress >= progressMax)
			{
				progress = 0;
				smelt(recipe);
				if (isAuto())
				{
					level.playSound(null, worldPosition, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 1F, 1F);
					level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1F, 1F);
				}
			}
		}
		else
			progress = 0;
		if (progress > 0 && level.random.nextInt(4) == 0 && getTier() < 2 && !Smoke.isOutside(level, worldPosition))
			Smoke.emitIndirect(level, worldPosition, 1);
	}

	@Nullable
	private AlloyRecipe findRecipe()
	{
		CraftingGrid grid = CraftingGrid.of(inventory, 3, 3);
		boolean empty = true;
		for (int i = 0; i < OUTPUT; i++)
			if (!inventory.getStackInSlot(i).isEmpty())
				empty = false;
		if (empty)
			return null;
		for (AlloyRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.ALLOY.get()))
			if (recipe.getCrucibleTier() <= getTier() && (recipe.getResearch().isEmpty() || knownResearch.contains(recipe.getResearch()))
					&& recipe.match(grid) > 0)
				return recipe;
		return null;
	}

	private boolean canSmelt(AlloyRecipe recipe)
	{
		if (temperature <= 0)
			return false;
		ItemStack result = recipe.getResult(CraftingGrid.of(inventory, 3, 3));
		ItemStack output = inventory.getStackInSlot(OUTPUT);
		if (result.isEmpty())
			return false;
		return output.isEmpty() || (ItemStack.isSameItemSameTags(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize());
	}

	private void smelt(AlloyRecipe recipe)
	{
		ItemStack result = recipe.getResult(CraftingGrid.of(inventory, 3, 3));
		ItemStack output = inventory.getStackInSlot(OUTPUT);
		if (output.isEmpty())
			inventory.setStackInSlot(OUTPUT, result);
		else
			inventory.setStackInSlot(OUTPUT, output.copyWithCount(output.getCount() + result.getCount()));
		for (int slot = 0; slot < OUTPUT; slot++)
			if (!inventory.getStackInSlot(slot).isEmpty())
				inventory.extractItem(slot, 1, false);
		lastRecipe = recipe.getId();
		if (getTier() >= 2 && level instanceof net.minecraft.server.level.ServerLevel)
			for (int[] offset : new int[][] {{-3, 0}, {3, 0}, {0, -3}, {0, 3}})
				level.levelEvent(2003, worldPosition.offset(offset[0], 0, offset[1]), 0);
		sendUpdate();
	}

	/** Blocks always come out by hand; metal only without hardcore ingots, or from the auto crucible */
	public boolean canTakeOutput()
	{
		ItemStack output = inventory.getStackInSlot(OUTPUT);
		return output.getItem() instanceof BlockItem || !MFRConfig.get(MFRConfig.HARDCORE_INGOTS) || isAuto();
	}

	/** Skill and vanilla XP for taking out a result (1.12.2 gave it when pouring, or when taking by hand without hardcore) */
	public void rewardExtraction(Player player)
	{
		if (lastRecipe == null || level.isClientSide)
			return;
		level.getRecipeManager().byKey(lastRecipe).ifPresent(found -> {
			if (found instanceof AlloyRecipe recipe)
			{
				if (recipe.getSkill() != null)
					Skills.addXP(player, recipe.getSkill(), recipe.getSkillXp());
				if (recipe.getVanillaXp() > 0 && level.random.nextFloat() < recipe.getVanillaXp())
					level.addFreshEntity(new ExperienceOrb(level, player.getX(), player.getY() + 0.5, player.getZ(), 1));
			}
		});
	}

	public ContainerData getData()
	{
		return data;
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
		return new CrucibleMenu(id, playerInventory, this, data);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putInt("progress", progress);
		tag.putInt("progressMax", progressMax);
		tag.putString("known_research", String.join(",", knownResearch));
		if (lastRecipe != null)
			tag.putString("last_recipe", lastRecipe.toString());
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		progress = tag.getInt("progress");
		progressMax = tag.contains("progressMax") ? tag.getInt("progressMax") : 400;
		knownResearch = new HashSet<>();
		for (String name : tag.getString("known_research").split(","))
			if (!name.isEmpty())
				knownResearch.add(name);
		lastRecipe = tag.contains("last_recipe") ? ResourceLocation.tryParse(tag.getString("last_recipe")) : null;
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side)
	{
		if (capability == ForgeCapabilities.ITEM_HANDLER)
			return automationCap.cast();
		return super.getCapability(capability, side);
	}

	@Override
	public void invalidateCaps()
	{
		super.invalidateCaps();
		automationCap.invalidate();
	}
}
