/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.menu.KitchenBenchMenu;
import minefantasy.mfr.recipe.CarpenterRecipe;
import minefantasy.mfr.recipe.KitchenBenchRecipe;
import minefantasy.mfr.tool.WashClothItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Kitchen bench (1.12.2 TileEntityKitchenBench): a carpenter bench for food. Every craft leaves it a little dirtier
 * (less for a skilled cook); once it's filthy nothing more can be made until it's scrubbed with a wash cloth.
 */
public class KitchenBenchBlockEntity extends CarpenterBlockEntity {

	private float dirt;

	public KitchenBenchBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.KITCHEN_BENCH.get(), pos, state);
	}

	@Override
	protected List<? extends CarpenterRecipe> getRecipes()
	{
		return level.getRecipeManager().getAllRecipesFor(MFRRecipes.KITCHEN_BENCH.get());
	}

	@Override
	public String getBenchIcon()
	{
		return "kitchen_bench";
	}

	public static float getMaxDirt()
	{
		return MFRConfig.get(MFRConfig.FOOD_DIRT_MAX);
	}

	public float getDirt()
	{
		return dirt;
	}

	public boolean isFilthy()
	{
		return dirt >= getMaxDirt();
	}

	@Override
	protected boolean isBlocked()
	{
		return isFilthy();
	}

	/** Skill lowers the mess: dirt - dirt x (level / max level) / modifier (1.12.2 craftItem) */
	@Override
	protected void onCrafted(ServerPlayer player, CarpenterRecipe recipe)
	{
		if (!(recipe instanceof KitchenBenchRecipe kitchen))
			return;
		float skill = (float) Skills.getLevel(player, Skill.PROVISIONING) / Skill.MAX_LEVEL / MFRConfig.get(MFRConfig.FOOD_DIRT_SKILL);
		dirt += kitchen.getDirt() - kitchen.getDirt() * skill;
	}

	/** Clicking the top with a wash cloth scrubs it */
	@Override
	protected void onWrongClick(ServerPlayer player, ItemStack held)
	{
		if (WashClothItem.canWash(held))
			clean(held);
	}

	/** Scrubs off as much dirt as the cloth's efficiency (1.12.2 cleanBench) */
	public void clean(ItemStack cloth)
	{
		if (dirt <= 0)
			return;
		dirt = Math.max(0F, dirt - minefantasy.mfr.tool.ToolHelper.getCrafterEfficiency(cloth));
		level.playSound(null, worldPosition, SoundEvents.SLIME_BLOCK_STEP, SoundSource.BLOCKS, 0.6F, 1.5F);
		updateCraftingData();
		sendUpdate();
	}

	/** A side click with a wash cloth scrubs it, wearing the cloth (1.12.2 BlockKitchenBench.onBlockActivated) */
	public boolean washFromSide(ServerPlayer player)
	{
		ItemStack held = player.getMainHandItem();
		if (!WashClothItem.canWash(held))
			return false;
		clean(held);
		held.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		return true;
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player)
	{
		return new KitchenBenchMenu(id, playerInventory, this);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.putFloat("dirt", dirt);
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		dirt = tag.getFloat("dirt");
	}
}
