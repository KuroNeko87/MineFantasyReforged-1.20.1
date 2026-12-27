/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.block.BloomeryBlock;
import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.menu.BloomeryMenu;
import minefantasy.mfr.recipe.BloomeryRecipe;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.smoke.Smoke;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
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
import net.minecraftforge.items.wrapper.RangedWrapper;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Bloomery (1.12.2 TileEntityBloomery). Ore goes in with exactly the carbon it needs (one coal per ore), then it is
 * lit; under open sky it smelts 15 seconds per ore into a bloom, which is hammered apart one hot bar at a time.
 * The recipes known are those of the last player who used it (1.12.2 knownResearches).
 */
public class BloomeryBlockEntity extends SyncedBlockEntity implements MenuProvider {

	public static final int INPUT = 0;
	public static final int CARBON = 1;
	public static final int BLOOM = 2;
	private static final int TICKS_PER_ITEM = 300;

	private float progress;
	private float progressMax;
	private boolean active;
	private Set<String> knownResearch = new HashSet<>();

	private final ItemStackHandler inventory = new ItemStackHandler(3) {
		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack)
		{
			if (level == null || level.isClientSide)
				return slot != BLOOM;
			if (slot == CARBON)
				return SmithingData.getCarbonUses(stack) > 0;
			return slot == INPUT && findRecipe(stack) != null;
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			if (level != null && !level.isClientSide)
			{
				BlockState state = getBlockState();
				if (state.getValue(BloomeryBlock.BLOOM) != hasBloom())
					level.setBlock(worldPosition, state.setValue(BloomeryBlock.BLOOM, hasBloom()), 3);
				sendUpdate();
			}
		}
	};
	/** Hoppers reach the ore and carbon slots; the bloom has to be hammered */
	private final LazyOptional<IItemHandler> inventoryCap = LazyOptional.of(() -> new RangedWrapper(inventory, INPUT, BLOOM));

	public BloomeryBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.BLOOMERY.get(), pos, state);
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	public boolean isActive()
	{
		return active;
	}

	public boolean hasBloom()
	{
		return !inventory.getStackInSlot(BLOOM).isEmpty();
	}

	public void setKnownResearch(Set<String> research)
	{
		knownResearch = research;
	}

	@Nullable
	private BloomeryRecipe findRecipe(ItemStack input)
	{
		if (input.isEmpty())
			return null;
		for (BloomeryRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.BLOOMERY.get()))
			if (recipe.matches(input) && (recipe.getResearch().isEmpty() || knownResearch.contains(recipe.getResearch())))
				return recipe;
		return null;
	}

	/** The recipe that would run now: no bloom yet, ore in, exactly enough carbon */
	@Nullable
	public BloomeryRecipe getCurrentRecipe()
	{
		if (hasBloom())
			return null;
		ItemStack input = inventory.getStackInSlot(INPUT);
		ItemStack carbon = inventory.getStackInSlot(CARBON);
		int uses = SmithingData.getCarbonUses(carbon);
		if (input.isEmpty() || uses <= 0 || carbon.getCount() != (int) Math.ceil(input.getCount() / (float) uses))
			return null;
		return findRecipe(input);
	}

	/** Lights the bloomery: needs a recipe, open sky and no bloom (1.12.2 igniteBlock) */
	public boolean canIgnite()
	{
		return !active && getCurrentRecipe() != null && level.canSeeSky(worldPosition.above());
	}

	public boolean ignite()
	{
		if (!canIgnite())
			return false;
		active = true;
		progress = 0;
		progressMax = inventory.getStackInSlot(INPUT).getCount() * TICKS_PER_ITEM;
		sendUpdate();
		return true;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, BloomeryBlockEntity bloomery)
	{
		if (!bloomery.active)
			return;
		if (bloomery.progressMax <= 0 || !level.canSeeSky(pos.above()))
		{
			bloomery.active = false;
			bloomery.progress = bloomery.progressMax = 0;
			bloomery.sendUpdate();
			return;
		}
		bloomery.progress++;
		if (level.random.nextInt(4) == 0)
			Smoke.spawn(level, pos, 1);
		if (bloomery.progress >= bloomery.progressMax)
			bloomery.smelt();
	}

	/** Turns ALL the ore into a bloom of as many bars, eating the carbon */
	private void smelt()
	{
		BloomeryRecipe recipe = getCurrentRecipe();
		if (recipe != null)
		{
			ItemStack bloom = recipe.getResult().copy();
			bloom.setCount(inventory.getStackInSlot(INPUT).getCount());
			inventory.setStackInSlot(INPUT, ItemStack.EMPTY);
			inventory.setStackInSlot(CARBON, ItemStack.EMPTY);
			inventory.setStackInSlot(BLOOM, bloom);
		}
		active = false;
		progress = progressMax = 0;
		sendUpdate();
	}

	/**
	 * A hammer blow on the bloom: a chance (the hammer's efficiency in ten) to knock a hot bar out
	 * (1.12.2 tryHammer). Needs open space above.
	 */
	public boolean tryHammer(ServerPlayer player)
	{
		if (!hasBloom() || active || level.getBlockState(worldPosition.above()).isSolid())
			return false;
		ItemStack held = player.getMainHandItem();
		Tool tool = ToolHelper.getToolType(held);
		if (tool != Tool.HAMMER && tool != Tool.HEAVY_HAMMER)
			return false;
		float power = ToolHelper.getCrafterEfficiency(held);
		held.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		if (level.random.nextFloat() * 10F < power)
		{
			ItemStack bar = inventory.getStackInSlot(BLOOM).copyWithCount(1);
			BloomeryRecipe recipe = findRecipeByResult(bar);
			inventory.extractItem(BLOOM, 1, false);
			if (recipe != null && recipe.getSkill() != null && Skills.getLevel(player, recipe.getSkill()) <= 20)
			{
				Skills.addXP(player, recipe.getSkill(), recipe.getSkillXp());
				if (recipe.getVanillaXp() > 0 && level.random.nextFloat() < recipe.getVanillaXp())
					level.addFreshEntity(new ExperienceOrb(level, player.getX(), player.getY() + 0.5, player.getZ(), 1));
			}
			ItemStack hot = Heatable.createHot(bar, 1200);
			hot.getOrCreateTag().putBoolean("bloomery", true);
			ItemEntity drop = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.25, worldPosition.getZ() + 0.5, hot, 0, 0, 0);
			drop.setPickUpDelay(10);
			level.addFreshEntity(drop);
		}
		level.playSound(null, worldPosition, MFRSounds.ANVIL_SUCCEED.get(), SoundSource.BLOCKS, 0.25F, 1.0F);
		return true;
	}

	@Nullable
	private BloomeryRecipe findRecipeByResult(ItemStack bar)
	{
		for (BloomeryRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.BLOOMERY.get()))
			if (ItemStack.isSameItemSameTags(recipe.getResult().copyWithCount(1), bar))
				return recipe;
		return null;
	}

	/** Names of the bloomery recipes' research the player has (creative knows them all) */
	public static Set<String> researchOf(Player player)
	{
		Set<String> known = new HashSet<>();
		for (BloomeryRecipe recipe : player.level().getRecipeManager().getAllRecipesFor(MFRRecipes.BLOOMERY.get()))
			if (!recipe.getResearch().isEmpty() && GridRecipe.knowsResearch(player, recipe.getResearch()))
				known.add(recipe.getResearch());
		return known;
	}

	public float getProgress()
	{
		return progressMax > 0 ? progress / progressMax : 0F;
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
		return new BloomeryMenu(id, playerInventory, this);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putFloat("progress", progress);
		tag.putFloat("progress_max", progressMax);
		tag.putBoolean("active", active);
		tag.putString("known_research", String.join(",", knownResearch));
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		progress = tag.getFloat("progress");
		progressMax = tag.getFloat("progress_max");
		active = tag.getBoolean("active");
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
