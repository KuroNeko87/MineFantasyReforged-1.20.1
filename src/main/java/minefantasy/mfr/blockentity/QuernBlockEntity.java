/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.menu.QuernMenu;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.recipe.QuernRecipe;
import minefantasy.mfr.recipe.RecipeRewards;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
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
import java.util.Set;

/**
 * Quern (1.12.2 TileEntityQuern). Right-click the top to turn the stone; every quarter turn grinds one input (with a
 * pot when the recipe needs one) into the output. Right-click a side for the slots.
 */
public class QuernBlockEntity extends SyncedBlockEntity implements MenuProvider {

	public static final int INPUT = 0;
	public static final int POT = 1;
	public static final int OUTPUT = 2;
	public static final int REVOLUTION = 100;

	private int postUseTicks;
	private int turnAngle;
	private Set<String> knownResearch = new HashSet<>();

	private final ItemStackHandler inventory = new ItemStackHandler(3) {
		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack)
		{
			if (slot == OUTPUT)
				return false;
			if (level == null || level.isClientSide)
				return true;
			return slot == INPUT ? isInput(stack) : isPot(stack);
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			setChanged();
		}
	};
	/** Hoppers fill the input and pots and take the output */
	private final LazyOptional<IItemHandler> automation = LazyOptional.of(() -> new IItemHandler() {
		@Override
		public int getSlots()
		{
			return 3;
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
			return inventory.insertItem(slot, stack, simulate);
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate)
		{
			return slot == OUTPUT ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return 64;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack)
		{
			return inventory.isItemValid(slot, stack);
		}
	});

	public QuernBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.QUERN.get(), pos, state);
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	public int getTurnAngle()
	{
		return turnAngle;
	}

	public void setKnownResearch(Set<String> research)
	{
		knownResearch = research;
	}

	public static Set<String> researchOf(Player player)
	{
		Set<String> known = new HashSet<>();
		for (QuernRecipe recipe : player.level().getRecipeManager().getAllRecipesFor(MFRRecipes.QUERN.get()))
			if (!recipe.getResearch().isEmpty() && GridRecipe.knowsResearch(player, recipe.getResearch()))
				known.add(recipe.getResearch());
		return known;
	}

	private boolean known(QuernRecipe recipe)
	{
		return recipe.getResearch().isEmpty() || knownResearch.contains(recipe.getResearch());
	}

	private boolean isInput(ItemStack stack)
	{
		for (QuernRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.QUERN.get()))
			if (known(recipe) && recipe.getIngredient().test(stack))
				return true;
		return false;
	}

	private boolean isPot(ItemStack stack)
	{
		for (QuernRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.QUERN.get()))
			if (known(recipe) && !recipe.getPot().isEmpty() && recipe.getPot().test(stack))
				return true;
		return false;
	}

	@Nullable
	private QuernRecipe findRecipe()
	{
		ItemStack input = inventory.getStackInSlot(INPUT);
		if (input.isEmpty())
			return null;
		for (QuernRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.QUERN.get()))
			if (known(recipe) && recipe.matches(input, inventory.getStackInSlot(POT)))
				return recipe;
		return null;
	}

	/** Right-click on top: keeps the stone turning for half a second (both sides, for the animation) */
	public void onUse()
	{
		if (postUseTicks == 0 && !level.isClientSide)
			level.playSound(null, worldPosition, MFRSounds.QUERN.get(), SoundSource.BLOCKS, 1F, 1F);
		postUseTicks = 10;
	}

	public static void tick(Level level, BlockPos pos, BlockState state, QuernBlockEntity quern)
	{
		int quarter = REVOLUTION / 4;
		if (quern.postUseTicks > 0)
			quern.postUseTicks--;
		// keeps turning to the next quarter even after the player stops
		if (quern.postUseTicks > 0 || quern.turnAngle % quarter != 0)
		{
			quern.turnAngle++;
			if (quern.turnAngle % quarter == 0)
			{
				if (!level.isClientSide)
					level.playSound(null, pos, MFRSounds.QUERN.get(), SoundSource.BLOCKS, 1F, 1F);
				quern.onQuarterTurn();
			}
			if (quern.turnAngle >= REVOLUTION)
				quern.turnAngle = 0;
		}
	}

	private void onQuarterTurn()
	{
		if (level.isClientSide)
		{
			level.addParticle(ParticleTypes.SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, 0, 0.2, 0);
			return;
		}
		level.playSound(null, worldPosition, MFRSounds.CRAFT_PRIMITIVE.get(), SoundSource.BLOCKS, 1F, 1F);
		QuernRecipe recipe = findRecipe();
		if (recipe == null)
			return;
		boolean needsPot = recipe.consumesPot() && !recipe.getPot().isEmpty();
		if (needsPot && inventory.getStackInSlot(POT).isEmpty())
			return;
		ItemStack result = recipe.getResult();
		ItemStack output = inventory.getStackInSlot(OUTPUT);
		if (!output.isEmpty() && (!ItemStack.isSameItemSameTags(output, result) || output.getCount() + result.getCount() > output.getMaxStackSize()))
			return;
		inventory.extractItem(INPUT, 1, false);
		if (needsPot)
			inventory.extractItem(POT, 1, false);
		inventory.setStackInSlot(OUTPUT, output.isEmpty() ? result.copy() : output.copyWithCount(output.getCount() + result.getCount()));
	}

	/** XP for taking ground items out (1.12.2 SlotCraftingOutRestrictive) */
	public void rewardTaking(Player player, ItemStack taken)
	{
		if (level.isClientSide)
			return;
		for (QuernRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.QUERN.get()))
			if (ItemStack.isSameItemSameTags(recipe.getResult(), taken))
			{
				RecipeRewards.give(player, recipe.getSkill(), recipe.getSkillXp(), recipe.getVanillaXp(), taken.getCount());
				return;
			}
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
		return new QuernMenu(id, playerInventory, this);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putString("known_research", String.join(",", knownResearch));
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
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
