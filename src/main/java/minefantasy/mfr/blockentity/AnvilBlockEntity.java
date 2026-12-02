/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.block.AnvilBlock;
import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.menu.AnvilMenu;
import minefantasy.mfr.recipe.AnvilRecipe;
import minefantasy.mfr.recipe.CraftingGrid;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nullable;

/**
 * Anvil (1.12.2 TileEntityAnvil). Lay hot metal out on the 6x4 grid and hammer the top: right-click pushes the
 * quality marker one way, left-click the other, by an amount that changes every craft. Keep the marker inside the
 * threshold: near the centre makes a superior item, past the threshold the item is damaged, off the end the work is
 * ruined. A lower tier hammer than the recipe asks for doubles every push. Sneak-left-click "upsets" the work back a
 * step.
 */
public class AnvilBlockEntity extends SyncedBlockEntity implements MenuProvider {

	/** Ticks between two hits that count (about 6 a second) */
	public static final int MIN_HIT_INTERVAL = 3;
	public static final int WIDTH = 6;
	public static final int HEIGHT = 4;
	public static final int OUTPUT = WIDTH * HEIGHT;

	private final ItemStackHandler inventory = new ItemStackHandler(OUTPUT + 1) {
		@Override
		protected void onContentsChanged(int slot)
		{
			if (level != null && !level.isClientSide)
			{
				updateCraftingData();
				sendUpdate();
			}
		}
	};
	private final LazyOptional<ItemStackHandler> inventoryCap = LazyOptional.of(() -> inventory);

	@Nullable
	private GridRecipe.Craft craft;
	/** Client copies of the current craft (the recipe itself only lives on the server) */
	private ItemStack resultStack = ItemStack.EMPTY;
	/** An ornate / dragonforged design the catalyst in the output slot turns the craft into (server only) */
	@Nullable
	private minefantasy.mfr.recipe.SpecialRecipe special;
	/** Client copy: what the design makes, shown as the project */
	private ItemStack specialStack = ItemStack.EMPTY;
	private String toolName = Tool.HAMMER.getName();
	private int requiredToolTier;
	private int requiredAnvilTier;
	private String research = "";
	private float progress;
	private float progressMax;
	private float qualityBalance;
	private float leftHit;
	private float rightHit;
	private float threshold = 0.1F;
	private int ticks;
	/** Game time of the last accepted hit: strikes are rate limited server side (upstream issue #55, auto clickers) */
	private long lastHit;

	public AnvilBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.ANVIL.get(), pos, state);
	}

	public int getTier()
	{
		return getBlockState().getBlock() instanceof AnvilBlock anvil ? anvil.getTier() : 0;
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	// ------------------------------------------------------------------ ticking

	public static void serverTick(Level level, BlockPos pos, BlockState state, AnvilBlockEntity anvil)
	{
		anvil.ticks++;
		if (anvil.ticks % 120 == 0)
			anvil.coolItems();
		if (anvil.ticks % 20 == 0)
		{
			boolean hot = anvil.calcAverageTemp() > 0;
			if (state.getValue(AnvilBlock.LIT) != hot)
				level.setBlock(pos, state.setValue(AnvilBlock.LIT, hot), 3);
		}
	}

	/** Hot items on the anvil cool a degree every 6 seconds */
	private void coolItems()
	{
		for (int slot = 0; slot < inventory.getSlots(); slot++)
		{
			ItemStack stack = inventory.getStackInSlot(slot);
			if (!Heatable.isHot(stack))
				continue;
			ItemStack cooled = stack.copy();
			Heatable.setTemperature(cooled, Heatable.getTemperature(stack) - 1);
			inventory.setStackInSlot(slot, Heatable.getTemperature(cooled) <= 0 ? Heatable.cool(cooled) : cooled);
		}
	}

	public int calcAverageTemp()
	{
		float total = 0;
		int count = 0;
		for (int slot = 0; slot < OUTPUT; slot++)
		{
			ItemStack stack = inventory.getStackInSlot(slot);
			if (Heatable.isHot(stack))
			{
				count++;
				total += Heatable.getTemperature(stack);
			}
		}
		return count > 0 && total > 0 ? (int) (total / count) : 0;
	}

	// ------------------------------------------------------------------ crafting

	/** Finds the recipe for the grid and resets the work when it changes (1.12.2 updateCraftingData) */
	public void updateCraftingData()
	{
		if (level == null || level.isClientSide)
			return;
		ItemStack oldResult = resultStack;
		craft = findCraft();
		if (craft != null)
		{
			resultStack = craft.result();
			toolName = craft.recipe().getTool().getName();
			requiredToolTier = craft.toolTier();
			requiredAnvilTier = craft.benchTier();
			research = craft.research();
			progressMax = craft.time();
			special = findSpecial(craft.result());
			specialStack = special != null ? special.apply(craft.result()) : ItemStack.EMPTY;
		}
		else
		{
			resultStack = ItemStack.EMPTY;
			requiredToolTier = 0;
			requiredAnvilTier = 0;
			research = "";
			progressMax = 0;
			special = null;
			specialStack = ItemStack.EMPTY;
		}
		if ((!canCraft() && progress > 0) || (!resultStack.isEmpty() && !oldResult.isEmpty() && !ItemStack.isSameItem(resultStack, oldResult)))
			resetWork();
		if (progress > progressMax)
			progress = Math.max(0, progressMax - 1);
		updateThreshold();
	}

	@Nullable
	private GridRecipe.Craft findCraft()
	{
		CraftingGrid grid = CraftingGrid.of(inventory, WIDTH, HEIGHT);
		for (AnvilRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.ANVIL.get()))
		{
			GridRecipe.Craft found = recipe.match(grid);
			if (found != null)
				return found;
		}
		return null;
	}

	/** The design whose catalyst sits alone in the output slot, for this craft (1.12.2 CraftingManagerSpecial) */
	@Nullable
	private minefantasy.mfr.recipe.SpecialRecipe findSpecial(ItemStack crafted)
	{
		ItemStack catalyst = inventory.getStackInSlot(OUTPUT);
		if (catalyst.isEmpty())
			return null;
		for (minefantasy.mfr.recipe.SpecialRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.SPECIAL.get()))
			if (recipe.matches(crafted, catalyst))
				return recipe;
		return null;
	}

	/**
	 * The dragonforge ritual (1.12.2 modifySpecials): every lit forge within 4 blocks bursts, and if their heat adds up
	 * to the configured total a dragon comes for the smith. Either way the heart is spent.
	 */
	private boolean dragonforge(ServerPlayer player)
	{
		float total = 0;
		for (BlockPos at : BlockPos.betweenClosed(worldPosition.offset(-4, -4, -4), worldPosition.offset(4, 4, 4)))
			if (level.getBlockEntity(at) instanceof ForgeBlockEntity forge && forge.getBlockTemperature() > 0)
			{
				total += forge.getBlockTemperature();
				level.explode(null, at.getX(), at.getY(), at.getZ(), 1F, Level.ExplosionInteraction.NONE);
			}
		if (total >= minefantasy.mfr.config.MFRConfig.DRAGONFORGE_TEMPERATURE.get())
		{
			minefantasy.mfr.mob.DragonSpawner.spawnDragon(player, 64);
			minefantasy.mfr.mob.DragonSpawner.addPoints(player, 2);
			return true;
		}
		player.sendSystemMessage(Component.translatable("info.dragonforged.ritual.failure"));
		return false;
	}

	/**
	 * The 1.12.2 threshold method (7.5% on normal and hard, 10% on easy, a quarter of that on too low an anvil) was
	 * never called there, so every anvil worked with the 10% default. Kept that way.
	 */
	private void updateThreshold()
	{
		threshold = 0.1F;
	}

	public boolean canCraft()
	{
		return craft != null && progressMax > 0 && canFitResult(craft.result());
	}

	private boolean canFitResult(ItemStack result)
	{
		ItemStack output = Heatable.unwrap(inventory.getStackInSlot(OUTPUT));
		if (output.isEmpty() || result.isEmpty() || special != null)
			return true;
		ItemStack current = inventory.getStackInSlot(OUTPUT);
		return ItemStack.isSameItemSameTags(output, result) && current.getCount() + result.getCount() <= output.getMaxStackSize();
	}

	public boolean knowsCraft(Player player)
	{
		return GridRecipe.knowsResearch(player, research);
	}

	/**
	 * One hammer blow (1.12.2 tryCraft).
	 *
	 * @return false when there is no project or no hammer, so a right-click opens the anvil instead
	 */
	public boolean tryCraft(ServerPlayer player, boolean rightClick)
	{
		if (craft == null || !(craft.recipe() instanceof AnvilRecipe recipe))
			return false;
		ItemStack held = player.getMainHandItem();
		Tool tool = ToolHelper.getToolType(held);
		if (tool != Tool.HAMMER && tool != Tool.HEAVY_HAMMER)
			return false;
		long now = level.getGameTime();
		if (now - lastHit < MIN_HIT_INTERVAL)
			return true;
		lastHit = now;
		int toolTier = ToolHelper.getCrafterTier(held);
		float efficiency = ToolHelper.getCrafterEfficiency(held) * (rightClick ? 0.75F : 1.0F);
		held.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		if (knowsCraft(player) && canCraft() && tool == recipe.getTool())
		{
			float push = 1.0F;
			if (toolTier < requiredToolTier)
			{
				push = 2.0F;
				if (level.random.nextInt(5) == 0)
					reassignHitValues();
			}
			if (rightClick)
				qualityBalance += rightHit * push;
			else
				qualityBalance -= leftHit * push;
			level.playSound(null, worldPosition, MFRSounds.ANVIL_SUCCEED.get(), SoundSource.BLOCKS, 0.25F, rightClick ? 1.2F : 1.0F);
			if (qualityBalance >= 1.0F || qualityBalance <= -1.0F)
			{
				ruinCraft(player);
				return true;
			}
			float swing = player.getAttackAnim(1.0F);
			if (swing > 0)
				efficiency *= 0.5F - swing;
			progress += Math.max(0.2F, efficiency);
			if (progress >= progressMax)
				craftItem(player, recipe);
		}
		else
			level.playSound(null, worldPosition, MFRSounds.ANVIL_FAIL.get(), SoundSource.BLOCKS, 0.25F, 1.0F);
		updateCraftingData();
		sendUpdate();
		return true;
	}

	/** Sneak-left-click: knocks the progress back a tenth (1.12.2 upset) */
	public void upset(ServerPlayer player)
	{
		if (progress <= 0 || progressMax <= 0)
			return;
		level.playSound(null, worldPosition, MFRSounds.ANVIL_SUCCEED.get(), SoundSource.BLOCKS, 0.25F, 0.75F);
		progress -= progressMax / 10F;
		if (progress < 0)
			ruinCraft(player);
		sendUpdate();
	}

	private void ruinCraft(ServerPlayer player)
	{
		consumeResources(player);
		resetWork();
		level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
		updateCraftingData();
		sendUpdate();
	}

	private void resetWork()
	{
		progress = 0;
		qualityBalance = 0;
		reassignHitValues();
	}

	public void reassignHitValues()
	{
		if (level == null || level.isClientSide)
			return;
		leftHit = 0.1F + 0.01F * level.random.nextInt(11);
		rightHit = 0.1F + 0.01F * level.random.nextInt(11);
	}

	private void craftItem(ServerPlayer player, AnvilRecipe recipe)
	{
		if (craft == null || !canCraft())
			return;
		ItemStack result = craft.result().copy();
		// A design takes the catalyst in its place. Without its research the catalyst stays put and the plain item
		// goes to the smith (1.12.2 silently spent it)
		boolean replaceCatalyst = false;
		if (special != null && GridRecipe.knowsResearch(player, special.getResearch()))
		{
			replaceCatalyst = true;
			if (!special.isDragonforged() || dragonforge(player))
				result = special.apply(result);
		}
		result = applyQuality(result);
		if (result.getMaxStackSize() == 1)
			result.getOrCreateTag().putString(ToolHelper.CRAFTED_BY_TAG, player.getName().getString());
		int temperature = calcAverageTemp();
		if (recipe.isHotOutput() && temperature > 0)
			result = Heatable.createHot(result, temperature);
		ItemStack output = inventory.getStackInSlot(OUTPUT);
		if (output.isEmpty() || replaceCatalyst)
			inventory.setStackInSlot(OUTPUT, result);
		else if (ItemStack.isSameItemSameTags(Heatable.unwrap(output), Heatable.unwrap(result))
				&& output.getCount() + result.getCount() <= Heatable.unwrap(output).getMaxStackSize())
			inventory.setStackInSlot(OUTPUT, merge(output, result));
		else
			dropAt(player, result);
		float baseXp = progressMax / 10F / (1.0F + Math.abs(qualityBalance));
		recipe.giveXp(player, (int) baseXp + 1, baseXp);
		consumeResources(player);
		resetWork();
		updateCraftingData();
	}

	/**
	 * Stacks a new result onto the output. Hot wrappers carry their temperature, so they're compared by what they hold
	 * and the stack takes the average heat (audit MFR-017: canFitResult already compared them that way, so a second hot
	 * craft used to be pushed out of the anvil)
	 */
	private static ItemStack merge(ItemStack output, ItemStack result)
	{
		int count = output.getCount() + result.getCount();
		int heat = (Heatable.getTemperature(output) * output.getCount() + Heatable.getTemperature(result) * result.getCount()) / count;
		ItemStack merged = Heatable.unwrap(output).copyWithCount(count);
		return heat > 0 ? Heatable.createHot(merged, heat) : merged;
	}

	/** Quality from how close to centre the marker ended (1.12.2 modifySpecials / damageItem) */
	private ItemStack applyQuality(ItemStack result)
	{
		boolean tool = result.getMaxStackSize() == 1 && result.isDamageableItem();
		float balance = Math.abs(qualityBalance);
		if (isPerfect(balance) && result.isEnchantable())
		{
			setTrait(result, false);
			ToolHelper.setQuality(result, 200F);
			return result;
		}
		if (tool)
			applyComponentQuality(result);
		float damage = getItemDamage(balance);
		if (damage > 0.5F && result.isEnchantable())
		{
			setTrait(result, true);
			ToolHelper.setQuality(result, Math.max(10F, 100F * (0.75F - (damage - 0.5F))));
		}
		if (tool && damage > 0)
			result.setDamageValue((int) (damage * result.getMaxDamage()));
		return result;
	}

	private boolean isPerfect(float balance)
	{
		int limit = (int) (100F * getSuperThreshold() / 2F);
		int total = (int) (100F * balance - limit);
		return total <= limit;
	}

	private float getItemDamage(float balance)
	{
		int limit = (int) (100F * threshold / 2F);
		int total = (int) (100F * balance - limit);
		return total > limit ? (total - limit) / (100F - limit) : 0F;
	}

	/** Superior or inferior parts carry over to the tool (1.12.2 modifyQualityComponents) */
	private void applyComponentQuality(ItemStack result)
	{
		float points = 0;
		int parts = 0;
		for (int slot = 0; slot < OUTPUT; slot++)
		{
			ItemStack part = Heatable.unwrap(inventory.getStackInSlot(slot));
			if (part.getTag() != null && part.getTag().contains(ToolHelper.INFERIOR_TAG))
			{
				parts++;
				points += part.getTag().getBoolean(ToolHelper.INFERIOR_TAG) ? -50F : 100F;
			}
		}
		if (parts == 0 || points <= 0)
			return;
		points /= parts;
		ToolHelper.setQuality(result, ToolHelper.getQuality(result) + points);
		if (points >= 80)
			setTrait(result, false);
	}

	private static void setTrait(ItemStack stack, boolean inferior)
	{
		if (stack.getMaxStackSize() == 1 && stack.isDamageableItem())
			stack.getOrCreateTag().putBoolean(ToolHelper.INFERIOR_TAG, inferior);
	}

	/** Takes one of each grid item, leaving container items behind (1.12.2 consumeResources) */
	private void consumeResources(Player player)
	{
		for (int slot = 0; slot < OUTPUT; slot++)
		{
			ItemStack stack = inventory.getStackInSlot(slot);
			if (stack.isEmpty())
				continue;
			ItemStack remainder = stack.getCraftingRemainingItem();
			if (!remainder.isEmpty() && stack.getCount() == 1)
				inventory.setStackInSlot(slot, remainder);
			else
			{
				if (!remainder.isEmpty())
					dropAt(player, remainder);
				inventory.extractItem(slot, 1, false);
			}
		}
	}

	private static void dropAt(Player player, ItemStack stack)
	{
		minefantasy.mfr.util.ItemUtil.giveOrDrop(player, stack);
	}

	// ------------------------------------------------------------------ client side view

	public ItemStack getResultStack()
	{
		return specialStack.isEmpty() ? resultStack : specialStack;
	}

	public Component getResultName()
	{
		ItemStack shown = getResultStack();
		return shown.isEmpty() ? Component.translatable("gui.no_project_set") : shown.getHoverName();
	}

	public Tool getRequiredTool()
	{
		Tool tool = Tool.byName(toolName);
		return tool != null ? tool : Tool.HAMMER;
	}

	public int getRequiredToolTier()
	{
		return requiredToolTier;
	}

	public int getRequiredAnvilTier()
	{
		return requiredAnvilTier;
	}

	public boolean hasProject()
	{
		return !resultStack.isEmpty();
	}

	public float getProgress()
	{
		return progressMax > 0 ? Math.min(1F, progress / progressMax) : 0F;
	}

	public float getQualityBalance()
	{
		return qualityBalance;
	}

	public float getThreshold()
	{
		return threshold;
	}

	public float getSuperThreshold()
	{
		return threshold / 3.5F;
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
		return new AnvilMenu(id, playerInventory, this);
	}

	@Override
	public void onLoad()
	{
		super.onLoad();
		if (level != null && !level.isClientSide)
		{
			if (leftHit == 0)
				reassignHitValues();
			updateCraftingData();
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putFloat("progress", progress);
		tag.putFloat("progress_max", progressMax);
		tag.putFloat("quality", qualityBalance);
		tag.putFloat("left_hit", leftHit);
		tag.putFloat("right_hit", rightHit);
		tag.putFloat("threshold", threshold);
		tag.put("result", resultStack.save(new CompoundTag()));
		tag.put("special_result", specialStack.save(new CompoundTag()));
		tag.putString("tool", toolName);
		tag.putInt("required_hammer_tier", requiredToolTier);
		tag.putInt("required_anvil_tier", requiredAnvilTier);
		tag.putString("research", research);
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		progress = tag.getFloat("progress");
		progressMax = tag.getFloat("progress_max");
		qualityBalance = tag.getFloat("quality");
		leftHit = tag.getFloat("left_hit");
		rightHit = tag.getFloat("right_hit");
		threshold = tag.contains("threshold") ? tag.getFloat("threshold") : 0.1F;
		resultStack = ItemStack.of(tag.getCompound("result"));
		specialStack = ItemStack.of(tag.getCompound("special_result"));
		toolName = tag.getString("tool");
		requiredToolTier = tag.getInt("required_hammer_tier");
		requiredAnvilTier = tag.getInt("required_anvil_tier");
		research = tag.getString("research");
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
