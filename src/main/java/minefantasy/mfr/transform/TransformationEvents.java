/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.transform;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.recipe.RecipeRewards;
import minefantasy.mfr.recipe.TransformationRecipe;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Block transformations (1.12.2 ToolHelper.performBlockTransformation): right-clicking a block with a crafting tool
 * runs the first matching {@link TransformationRecipe}. Recipes with several steps count uses on the same block;
 * the progress shows above the hotbar.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class TransformationEvents {

	private record Progress(BlockPos pos, BlockState state, int count) {}

	/** Server side, per player: the block being worked and how many uses it has had */
	private static final Map<UUID, Progress> PROGRESS = new HashMap<>();

	private TransformationEvents() {}

	@SubscribeEvent
	public static void onRightClick(PlayerInteractEvent.RightClickBlock event)
	{
		Player player = event.getEntity();
		ItemStack held = event.getItemStack();
		Tool tool = ToolHelper.getToolType(held);
		if (event.getHand() != InteractionHand.MAIN_HAND || tool == Tool.HANDS || tool == Tool.OTHER)
			return;
		Level level = event.getLevel();
		BlockPos pos = event.getPos();
		BlockState state = level.getBlockState(pos);
		TransformationRecipe recipe = find(level, player, tool, state, pos, event);
		if (recipe == null)
			return;
		event.setCanceled(true);
		if (level.isClientSide)
		{
			event.setCancellationResult(InteractionResult.SUCCESS);
			return;
		}
		event.setCancellationResult(InteractionResult.CONSUME);
		SoundEvent sound = recipe.getSound() != null ? ForgeRegistries.SOUND_EVENTS.getValue(recipe.getSound()) : null;
		if (sound != null)
			level.playSound(null, pos, sound, SoundSource.BLOCKS, 1F, 1F);
		if (recipe.isProgressive())
		{
			drop(level, pos, recipe.getDrop());
			perform(level, pos, player, held, recipe, recipe.getNextState(state));
			return;
		}
		BlockState result = recipe.getResultState(state);
		if (recipe.getMaxProgress() <= 1)
		{
			perform(level, pos, player, held, recipe, result);
			return;
		}
		Progress progress = PROGRESS.get(player.getUUID());
		int count = progress != null && progress.pos().equals(pos) && progress.state() == state ? progress.count() + 1 : 1;
		if (recipe.dropsOnProgress())
			drop(level, pos, recipe.getDrop());
		Component name = result.isAir() ? recipe.getDrop().getHoverName() : result.getBlock().getName();
		player.displayClientMessage(Component.translatable("info.minefantasyreforged.transformation", name, count, recipe.getMaxProgress()), true);
		if (count >= recipe.getMaxProgress())
		{
			PROGRESS.remove(player.getUUID());
			perform(level, pos, player, held, recipe, result);
		}
		else
			PROGRESS.put(player.getUUID(), new Progress(pos.immutable(), state, count));
	}

	@Nullable
	private static TransformationRecipe find(Level level, Player player, Tool tool, BlockState state, BlockPos pos,
			PlayerInteractEvent.RightClickBlock event)
	{
		for (TransformationRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.TRANSFORMATION.get()))
		{
			if (!recipe.matches(tool, state) || !player.mayUseItemAt(pos, event.getFace() != null ? event.getFace() : Direction.UP, event.getItemStack()))
				continue;
			if (!recipe.getResearch().isEmpty() && !GridRecipe.knowsResearch(player, recipe.getResearch()))
			{
				if (!level.isClientSide)
					player.displayClientMessage(Component.translatable("knowledge.unknownUse"), true);
				continue;
			}
			if (!recipe.getOffhand().isEmpty() && !recipe.getOffhand().test(player.getOffhandItem()))
				continue;
			if (player.isCreative() || recipe.getConsumables().stream().allMatch(c -> count(player.getInventory(), c) >= c.count()))
				return recipe;
		}
		return null;
	}

	private static int count(Inventory inventory, TransformationRecipe.Consumable consumable)
	{
		int total = 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++)
			if (consumable.ingredient().test(inventory.getItem(slot)))
				total += inventory.getItem(slot).getCount();
		return total;
	}

	/** Uses the consumables (giving back containers), XP, wears the tool, drops, and swaps the block */
	private static void perform(Level level, BlockPos pos, Player player, ItemStack held, TransformationRecipe recipe, BlockState result)
	{
		if (!player.isCreative())
		{
			Inventory inventory = player.getInventory();
			for (TransformationRecipe.Consumable consumable : recipe.getConsumables())
			{
				int left = consumable.count();
				for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++)
				{
					ItemStack stack = inventory.getItem(slot);
					if (!consumable.ingredient().test(stack))
						continue;
					int taken = Math.min(left, stack.getCount());
					ItemStack remainder = stack.getCraftingRemainingItem();
					stack.shrink(taken);
					left -= taken;
					if (!remainder.isEmpty())
						for (int i = 0; i < taken; i++)
							if (!inventory.add(remainder.copy()))
								player.drop(remainder.copy(), false);
				}
			}
		}
		RecipeRewards.give(player, recipe.getSkill(), recipe.getSkillXp(), recipe.getVanillaXp(), 1);
		held.hurtAndBreak(recipe.getMaxProgress(), player, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		if (!recipe.dropsOnProgress() && !recipe.isProgressive())
			drop(level, pos, recipe.getDrop());
		level.levelEvent(2001, pos, Block.getId(level.getBlockState(pos)));
		level.setBlock(pos, result, Block.UPDATE_ALL);
	}

	private static void drop(Level level, BlockPos pos, ItemStack drop)
	{
		if (!drop.isEmpty())
			Block.popResource(level, pos.above(), drop.copy());
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event)
	{
		PROGRESS.remove(event.getEntity().getUUID());
	}
}
