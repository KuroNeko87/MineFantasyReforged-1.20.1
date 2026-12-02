/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.block.RoastBlock;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.food.BurntFoodItem;
import minefantasy.mfr.heating.IHeatSource;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.recipe.RecipeRewards;
import minefantasy.mfr.recipe.RoastRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Stove and oven (1.12.2 TileEntityRoast). One item sits on (or in) it and cooks from the heat of the forge or
 * firepit underneath; the oven bakes, the stove fries, and also cooks anything a furnace cooks as food.
 */
public class RoastBlockEntity extends SyncedBlockEntity {

	private final ItemStackHandler inventory = new ItemStackHandler(1) {
		@Override
		public int getSlotLimit(int slot)
		{
			return 1;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return level == null || findRecipe(stack, null) != null;
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			if (level != null && !level.isClientSide)
			{
				onNewItem();
				sendUpdate();
			}
		}
	};
	private final LazyOptional<ItemStackHandler> inventoryCap = LazyOptional.of(() -> inventory);

	/** The recipe of the item put in; kept once it's cooked, for burning it */
	@Nullable
	private RoastRecipe recipe;
	@Nullable
	private ResourceLocation recipeId;
	private boolean cooked;
	private float progress;
	private int ticks;

	public RoastBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.ROAST.get(), pos, state);
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	public boolean isOven()
	{
		return getBlockState().getBlock() instanceof RoastBlock roast && roast.isOven();
	}

	public int getHeat()
	{
		if (level == null)
			return 0;
		BlockEntity below = level.getBlockEntity(worldPosition.below());
		return below instanceof IHeatSource source ? source.getHeat() : 0;
	}

	/** A recipe for the item here (null player: any recipe, research isn't checked) */
	@Nullable
	public RoastRecipe findRecipe(ItemStack stack, @Nullable Player player)
	{
		if (stack.isEmpty() || stack.getItem() instanceof BurntFoodItem || level == null)
			return null;
		boolean oven = isOven();
		for (RoastRecipe candidate : level.getRecipeManager().getAllRecipesFor(MFRRecipes.ROAST.get()))
			if (candidate.matches(stack, oven) && (player == null || GridRecipe.knowsResearch(player, candidate.getResearch())))
				return candidate;
		if (!oven && MFRConfig.get(MFRConfig.FOOD_COOK_BASICS) && stack.isEdible())
		{
			Optional<net.minecraft.world.item.crafting.SmeltingRecipe> smelting = level.getRecipeManager()
					.getRecipeFor(RecipeType.SMELTING, new SimpleContainer(stack), level);
			if (smelting.isPresent())
			{
				ItemStack output = smelting.get().getResultItem(level.registryAccess());
				if (output.isEdible())
					return RoastRecipe.basic(stack, output);
			}
		}
		return null;
	}

	private void onNewItem()
	{
		ItemStack stack = inventory.getStackInSlot(0);
		if (cooked && recipe != null && ItemStack.isSameItem(stack, recipe.getResult()))
			return;
		recipe = findRecipe(stack, null);
		recipeId = recipe != null ? recipe.getId() : null;
		cooked = false;
		progress = 0;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, RoastBlockEntity roast)
	{
		roast.tick();
	}

	private void tick()
	{
		if (++ticks % 20 != 0)
			return;
		if (recipe == null && recipeId != null)
			recipe = level.getRecipeManager().byKey(recipeId).filter(r -> r instanceof RoastRecipe).map(r -> (RoastRecipe) r)
					.orElseGet(() -> findRecipe(inventory.getStackInSlot(0), null));
		if (recipe == null || inventory.getStackInSlot(0).isEmpty())
			return;
		int heat = getHeat();
		if (heat <= 0)
			return;
		progress += heat / 100F;
		boolean changed = false;
		if (!cooked && progress >= recipe.getCookTime() && heat > recipe.getMinTemperature())
		{
			cooked = true;
			inventory.setStackInSlot(0, recipe.getResult().copy());
			changed = true;
		}
		if (MFRConfig.get(MFRConfig.FOOD_OVERHEAT) && recipe.canBurn() && heat > recipe.getMinTemperature()
				&& (heat > recipe.getMaxTemperature() || (cooked && recipe.getBurnTime() > 0 && progress > recipe.getBurnTime())))
		{
			cooked = false;
			RoastRecipe burnt = recipe;
			recipe = null;
			recipeId = null;
			progress = 0;
			inventory.setStackInSlot(0, burnt.getBurnt().copy());
			changed = true;
		}
		if (changed)
		{
			setChanged();
			sendUpdate();
		}
	}

	/** Puts the held item on, or takes what's there (1.12.2 interact) */
	public boolean interact(Player player)
	{
		ItemStack held = player.getMainHandItem();
		ItemStack inside = inventory.getStackInSlot(0);
		if (inside.isEmpty())
		{
			if (held.isEmpty() || held.getItem() instanceof BlockItem || findRecipe(held, player) == null)
				return false;
			ItemStack one = held.copyWithCount(1);
			if (!player.getAbilities().instabuild)
				held.shrink(1);
			inventory.setStackInSlot(0, one);
			if (!isOven() && getHeat() > 0)
				level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1F, 1F);
			return true;
		}
		if (cooked && recipe != null)
			RecipeRewards.give(player, recipe.getSkill(), recipe.getSkillXp(), recipe.getVanillaXp(), 1);
		ItemStack taken = inside.copy();
		recipe = null;
		recipeId = null;
		cooked = false;
		inventory.setStackInSlot(0, ItemStack.EMPTY);
		minefantasy.mfr.util.ItemUtil.giveOrDrop(player, taken);
		return true;
	}

	public static void clientTick(Level level, BlockPos pos, BlockState state, RoastBlockEntity roast)
	{
		if (level.random.nextInt(20) == 0 && roast.getHeat() > 0)
			level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.2 + level.random.nextFloat() * 0.6, pos.getY() + 0.2,
					pos.getZ() + 0.2 + level.random.nextFloat() * 0.6, 0, 0, 0);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putFloat("progress", progress);
		tag.putBoolean("cooked", cooked);
		if (recipeId != null)
			tag.putString("recipe", recipeId.toString());
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		progress = tag.getFloat("progress");
		cooked = tag.getBoolean("cooked");
		recipeId = tag.contains("recipe") ? ResourceLocation.tryParse(tag.getString("recipe")) : null;
		recipe = null;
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
