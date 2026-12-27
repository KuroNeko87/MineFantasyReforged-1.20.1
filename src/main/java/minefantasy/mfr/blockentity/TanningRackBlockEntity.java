/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.recipe.RecipeRewards;
import minefantasy.mfr.recipe.TannerRecipe;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Tanning rack (1.12.2 TileEntityTanningRack). Hang a hide (right-click), then work it with the recipe's tool (either
 * click) until it's done; the whole hung stack turns into the result. The shabby rack sometimes falls apart.
 */
public class TanningRackBlockEntity extends SyncedBlockEntity {

	public static final int LEVER_EVENT = 1;

	private float progress;
	private Set<String> knownResearch = new HashSet<>();
	/** The advanced rack's lever: 1 just pulled, back to 0 over a second (1.12.2 acTime) */
	private float lever;
	private float lastLever;

	private final ItemStackHandler inventory = new ItemStackHandler(1) {
		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack)
		{
			return level == null || level.isClientSide || findRecipe(stack) != null;
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			progress = 0;
			if (level != null && !level.isClientSide)
			{
				sendUpdate();
				level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
			}
		}
	};
	private final LazyOptional<ItemStackHandler> inventoryCap = LazyOptional.of(() -> inventory);

	public TanningRackBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.TANNING_RACK.get(), pos, state);
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	public static void tick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, TanningRackBlockEntity rack)
	{
		rack.lastLever = rack.lever;
		if (rack.lever > 0F)
			rack.lever = Math.max(0F, rack.lever - 0.05F);
	}

	public float getLever(float partialTick)
	{
		return lastLever + (lever - lastLever) * partialTick;
	}

	/** Set on both sides by the block event */
	public void setLeverPulled()
	{
		lever = lastLever = 1F;
	}

	/**
	 * The advanced rack's lever (sneak-right-click or a redstone signal): a stroke worth 100 with no tool at all,
	 * once a second (1.12.2 interact with leverPull). Without a player no one gets the skill XP.
	 */
	public boolean pullLever(@Nullable Player player)
	{
		if (lever > 0F)
			return true;
		TannerRecipe recipe = findRecipe(getHung());
		if (recipe == null)
			return false;
		level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.75F, 0.85F);
		level.blockEvent(worldPosition, getBlockState().getBlock(), LEVER_EVENT, 0);
		progress += 100F;
		if (progress >= recipe.getTime())
			finish(player, recipe);
		else
			sendUpdate();
		return true;
	}

	public ItemStack getHung()
	{
		return inventory.getStackInSlot(0);
	}

	public float getProgress()
	{
		return progress;
	}

	public static Set<String> researchOf(Player player)
	{
		Set<String> known = new HashSet<>();
		for (TannerRecipe recipe : player.level().getRecipeManager().getAllRecipesFor(MFRRecipes.TANNER.get()))
			if (!recipe.getResearch().isEmpty() && GridRecipe.knowsResearch(player, recipe.getResearch()))
				known.add(recipe.getResearch());
		return known;
	}

	public void setKnownResearch(Set<String> research)
	{
		knownResearch = research;
	}

	@Nullable
	public TannerRecipe findRecipe(ItemStack stack)
	{
		if (stack.isEmpty() || level == null)
			return null;
		for (TannerRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.TANNER.get()))
			if (recipe.matches(stack) && (recipe.getResearch().isEmpty() || knownResearch.contains(recipe.getResearch())))
				return recipe;
		return null;
	}

	/**
	 * A click on the rack, server side. Working needs the recipe's tool of high enough tier; each stroke adds the tool's
	 * efficiency (less when attacking again too soon). Hands or other items hang or take the item on right-click.
	 */
	public boolean interact(Player player, boolean leftClick)
	{
		ItemStack held = player.getMainHandItem();
		Tool tool = ToolHelper.getToolType(held);
		TannerRecipe recipe = findRecipe(getHung());
		if (recipe != null && tool == recipe.getTool())
		{
			if (ToolHelper.getCrafterTier(held) < recipe.getToolTier())
				return true;
			held.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
			float efficiency = ToolHelper.getCrafterEfficiency(held);
			if (leftClick)
				efficiency *= player.getAttackStrengthScale(0.5F);
			if (efficiency > 0)
				progress += efficiency;
			level.playSound(null, worldPosition, tool == Tool.SHEARS ? SoundEvents.SHEEP_SHEAR : SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1F, 1F);
			if (progress >= recipe.getTime())
				finish(player, recipe);
			else
				sendUpdate();
			return true;
		}
		if (leftClick || (tool != Tool.OTHER && tool != Tool.HANDS))
			return false;
		ItemStack hung = getHung();
		if (hung.isEmpty())
		{
			if (held.isEmpty() || held.getItem() instanceof BlockItem || findRecipe(held) == null)
				return false;
			inventory.setStackInSlot(0, held.copyWithCount(1));
			if (!player.isCreative())
				held.shrink(1);
		}
		else
		{
			// the same stack object: what didn't fit is what drops (audit MFR-012)
			minefantasy.mfr.util.ItemUtil.giveOrDrop(player, hung.copy());
			inventory.setStackInSlot(0, ItemStack.EMPTY);
		}
		level.playSound(null, worldPosition, SoundEvents.HORSE_SADDLE, SoundSource.BLOCKS, 1F, 1F);
		return true;
	}

	private void finish(@Nullable Player player, TannerRecipe recipe)
	{
		int count = Math.max(1, getHung().getCount());
		if (player != null)
			RecipeRewards.give(player, recipe.getSkill(), recipe.getSkillXp(), recipe.getVanillaXp(), count);
		ItemStack result = recipe.getResult().copy();
		result.setCount(Math.min(result.getMaxStackSize(), result.getCount() * count));
		inventory.setStackInSlot(0, result);
		if (player != null && getBlockState().is(MFRBlocks.TANNER.get()) && level.random.nextInt(10) == 0)
		{
			int planks = level.random.nextInt(10);
			for (int i = 0; i < planks; i++)
				player.drop(MaterialHelper.construct(MFRItems.TIMBER.get(), "scrap_wood"), false);
			level.playSound(null, worldPosition, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 1F, 1F);
			level.destroyBlock(worldPosition, false);
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putFloat("progress", progress);
		tag.putString("known_research", String.join(",", knownResearch));
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		progress = tag.getFloat("progress");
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
