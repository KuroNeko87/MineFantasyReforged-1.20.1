/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.menu.CarpenterMenu;
import minefantasy.mfr.recipe.CarpenterRecipe;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Carpenter bench (1.12.2 TileEntityCarpenter). Lay the recipe on the 4x4 grid and click the top with the tool it
 * asks for (or a bare hand). Container items left over (buckets, bowls) go to the four side slots.
 */
public class CarpenterBlockEntity extends SyncedBlockEntity implements MenuProvider {

	/** Ticks between two hits that count (about 6 a second) */
	public static final int MIN_HIT_INTERVAL = 3;
	public static final int WIDTH = 4;
	public static final int HEIGHT = 4;
	public static final int OUTPUT = WIDTH * HEIGHT;
	public static final int SURPLUS = OUTPUT + 1;
	public static final int SIZE = OUTPUT + 5;
	/** The 1.12.2 game only had one carpenter bench, of tier 0 */
	public static final int TIER = 0;

	private final ItemStackHandler inventory = new ItemStackHandler(SIZE) {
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
	private ItemStack resultStack = ItemStack.EMPTY;
	private String toolName = Tool.HANDS.getName();
	private int requiredToolTier;
	private int requiredBenchTier;
	private String research = "";
	private float progress;
	private float progressMax;
	/** Game time of the last accepted hit: strikes are rate limited server side (upstream issue #55, auto clickers) */
	private long lastHit;

	public CarpenterBlockEntity(BlockPos pos, BlockState state)
	{
		this(MFRBlockEntities.CARPENTER.get(), pos, state);
	}

	/** For benches that work like this one (the kitchen bench) */
	protected CarpenterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state)
	{
		super(type, pos, state);
	}

	/** The recipes this bench makes */
	protected List<? extends CarpenterRecipe> getRecipes()
	{
		return level.getRecipeManager().getAllRecipesFor(MFRRecipes.CARPENTER.get());
	}

	/** Something besides a missing project keeping the bench from working (a dirty kitchen bench) */
	protected boolean isBlocked()
	{
		return false;
	}

	/** A click that doesn't work the project (wrong tool, unknown recipe...) */
	protected void onWrongClick(ServerPlayer player, ItemStack held)
	{
	}

	/** After a craft has been made */
	protected void onCrafted(ServerPlayer player, CarpenterRecipe recipe)
	{
	}

	/** Icon and tooltip name of the bench's tier requirement in the screen */
	public String getBenchIcon()
	{
		return "carpenter";
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	public void updateCraftingData()
	{
		if (level == null || level.isClientSide)
			return;
		GridRecipe.Craft old = craft;
		craft = findCraft();
		if (craft != null)
		{
			resultStack = craft.result();
			toolName = craft.recipe().getTool().getName();
			requiredToolTier = craft.toolTier();
			requiredBenchTier = craft.benchTier();
			research = craft.research();
			progressMax = craft.time();
		}
		else
		{
			resultStack = ItemStack.EMPTY;
			requiredToolTier = 0;
			requiredBenchTier = 0;
			research = "";
			progressMax = 0;
		}
		if ((!canCraft() && progress > 0) || (craft != null && old != null && craft.recipe() != old.recipe()))
			progress = 0;
		if (progress > progressMax)
			progress = Math.max(0, progressMax - 1);
	}

	@Nullable
	private GridRecipe.Craft findCraft()
	{
		CraftingGrid grid = CraftingGrid.of(inventory, WIDTH, HEIGHT);
		for (CarpenterRecipe recipe : getRecipes())
		{
			GridRecipe.Craft found = recipe.match(grid);
			if (found != null)
				return found;
		}
		return null;
	}

	public boolean canCraft()
	{
		if (craft == null || progressMax <= 0 || isBlocked())
			return false;
		ItemStack output = inventory.getStackInSlot(OUTPUT);
		ItemStack result = craft.result();
		return output.isEmpty() || (ItemStack.isSameItemSameTags(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize());
	}

	public boolean knowsCraft(Player player)
	{
		return GridRecipe.knowsResearch(player, research);
	}

	/**
	 * One click with a tool or bare hand (1.12.2 tryCraft).
	 *
	 * @return false when there's no project or the held item isn't a crafting tool, so a right-click opens the bench
	 */
	public boolean tryCraft(ServerPlayer player)
	{
		if (craft == null || !(craft.recipe() instanceof CarpenterRecipe recipe))
			return false;
		ItemStack held = player.getMainHandItem();
		Tool tool = ToolHelper.getToolType(held);
		if (tool == Tool.OTHER)
			return false;
		long now = level.getGameTime();
		if (now - lastHit < MIN_HIT_INTERVAL)
			return true;
		lastHit = now;
		int toolTier = ToolHelper.getCrafterTier(held);
		float efficiency = ToolHelper.getCrafterEfficiency(held);
		if (!held.isEmpty())
			held.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		if (knowsCraft(player) && canCraft() && tool == recipe.getTool() && TIER >= requiredBenchTier && toolTier >= requiredToolTier)
		{
			level.playSound(null, worldPosition, recipe.getSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
			float swing = player.getAttackAnim(1.0F);
			if (swing > 0)
				efficiency *= 0.5F - swing;
			progress += Math.max(0.2F, efficiency);
			if (progress >= progressMax)
				craftItem(player, recipe);
		}
		else
		{
			onWrongClick(player, held);
			level.playSound(null, worldPosition, SoundEvents.STONE_STEP, SoundSource.BLOCKS, 1.25F, 1.5F);
		}
		updateCraftingData();
		sendUpdate();
		return true;
	}

	private void craftItem(ServerPlayer player, CarpenterRecipe recipe)
	{
		if (craft == null || !canCraft())
			return;
		if (recipe.getSkill() != null)
		{
			float baseXp = progressMax / 10F;
			recipe.giveXp(player, baseXp + 1, baseXp);
		}
		ItemStack result = craft.result().copy();
		ItemStack output = inventory.getStackInSlot(OUTPUT);
		if (output.isEmpty())
		{
			if (result.getMaxStackSize() == 1)
				result.getOrCreateTag().putString(ToolHelper.CRAFTED_BY_TAG, player.getName().getString());
			inventory.setStackInSlot(OUTPUT, result);
		}
		else
		{
			ItemStack grown = output.copy();
			grown.grow(result.getCount());
			inventory.setStackInSlot(OUTPUT, grown);
		}
		consumeResources(player);
		progress = 0;
		onCrafted(player, recipe);
		updateCraftingData();
	}

	/** Takes one of each grid item; container items go to the side slots, then to the player (1.12.2 consumeResources) */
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
				{
					ItemStack left = storeSurplus(remainder);
					minefantasy.mfr.util.ItemUtil.giveOrDrop(player, left);
				}
				inventory.extractItem(slot, 1, false);
			}
		}
	}

	private ItemStack storeSurplus(ItemStack stack)
	{
		for (int slot = SURPLUS; slot < SIZE && !stack.isEmpty(); slot++)
			stack = inventory.insertItem(slot, stack, false);
		return stack;
	}

	// ------------------------------------------------------------------ client view

	public ItemStack getResultStack()
	{
		return resultStack;
	}

	public Component getResultName()
	{
		return resultStack.isEmpty() ? Component.translatable("gui.no_project_set") : resultStack.getHoverName();
	}

	public Tool getRequiredTool()
	{
		Tool tool = Tool.byName(toolName);
		return tool != null ? tool : Tool.HANDS;
	}

	public int getRequiredToolTier()
	{
		return requiredToolTier;
	}

	public int getRequiredBenchTier()
	{
		return requiredBenchTier;
	}

	public boolean hasProject()
	{
		return !resultStack.isEmpty();
	}

	public float getProgress()
	{
		return progressMax > 0 ? Math.min(1F, progress / progressMax) : 0F;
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
		return new CarpenterMenu(id, playerInventory, this);
	}

	@Override
	public void onLoad()
	{
		super.onLoad();
		if (level != null && !level.isClientSide)
			updateCraftingData();
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putFloat("progress", progress);
		tag.putFloat("progress_max", progressMax);
		tag.put("result", resultStack.save(new CompoundTag()));
		tag.putString("tool", toolName);
		tag.putInt("tool_tier_required", requiredToolTier);
		tag.putInt("bench_tier_required", requiredBenchTier);
		tag.putString("research", research);
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		progress = tag.getFloat("progress");
		progressMax = tag.getFloat("progress_max");
		resultStack = ItemStack.of(tag.getCompound("result"));
		toolName = tag.getString("tool");
		requiredToolTier = tag.getInt("tool_tier_required");
		requiredBenchTier = tag.getInt("bench_tier_required");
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
