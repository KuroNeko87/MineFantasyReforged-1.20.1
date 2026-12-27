/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.recipe.RecipeRewards;
import minefantasy.mfr.recipe.SalvageRecipe;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Salvage bench (1.12.2 BlockSalvage). Drop an item on top and right-click: up to four of it break down into parts.
 * Each part comes back with a chance from the bench, the player (artisanry above 10, the scrapper research), the tool
 * in hand (saw or hammer) and how worn the item is.
 */
public class SalvageBlock extends Block {

	public static final String SCRAPPER_RESEARCH = "scrapper";

	private final float dropLevel;

	public SalvageBlock(Properties properties, float dropLevel)
	{
		super(properties);
		this.dropLevel = dropLevel;
	}

	public static float getPlayerDropLevel(Player player)
	{
		float rate = 1F;
		if (Skills.isEnabled())
		{
			int level = Skills.getLevel(player, Skill.ARTISANRY);
			if (level > 10)
				rate += (level - 10) * 0.01F;
		}
		if (GridRecipe.knowsResearch(player, SCRAPPER_RESEARCH))
			rate += 0.5F;
		return rate;
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (hand != InteractionHand.MAIN_HAND)
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		ItemEntity drop = getDrop(level, pos);
		if (drop == null)
		{
			player.displayClientMessage(Component.translatable("info.salvage.usage"), true);
			return InteractionResult.CONSUME;
		}
		ItemStack junk = drop.getItem();
		int amount = Math.min(junk.getCount(), 4);
		for (int i = 0; i < amount; i++)
		{
			if (!salvage(level, player, junk, pos))
				break;
			junk.shrink(1);
			if (junk.isEmpty())
			{
				drop.discard();
				break;
			}
			drop.setItem(junk);
		}
		return InteractionResult.CONSUME;
	}

	@Nullable
	private static ItemEntity getDrop(Level level, BlockPos pos)
	{
		List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class,
				new AABB(pos.getX() + 0.1, pos.getY() + 1, pos.getZ() + 0.1, pos.getX() + 0.9, pos.getY() + 1.5, pos.getZ() + 0.9));
		return drops.isEmpty() ? null : drops.get(0);
	}

	@Nullable
	private static SalvageRecipe findRecipe(Level level, Player player, ItemStack stack)
	{
		for (SalvageRecipe recipe : level.getRecipeManager().getAllRecipesFor(MFRRecipes.SALVAGE.get()))
			if (recipe.matches(stack) && (recipe.getResearch().isEmpty() || GridRecipe.knowsResearch(player, recipe.getResearch())))
				return recipe;
		return null;
	}

	private boolean salvage(Level level, Player player, ItemStack junk, BlockPos pos)
	{
		SalvageRecipe recipe = findRecipe(level, player, junk);
		if (recipe == null)
			return false;
		float modifier = 0.5F;
		ItemStack held = player.getMainHandItem();
		Tool tool = ToolHelper.getToolType(held);
		float efficiency = ToolHelper.getCrafterEfficiency(held);
		if (tool == Tool.SAW)
		{
			modifier += efficiency * 0.1F;
			level.playSound(null, pos, MFRSounds.SAW_CARPENTER.get(), SoundSource.BLOCKS, 2F, 1F);
		}
		if (tool == Tool.HAMMER || tool == Tool.HEAVY_HAMMER)
		{
			modifier += efficiency * 0.05F;
			level.playSound(null, pos, MFRSounds.ANVIL_SUCCEED.get(), SoundSource.BLOCKS, 2F, 1F);
		}
		float durability = junk.isDamaged() ? (float) (junk.getMaxDamage() - junk.getDamageValue()) / junk.getMaxDamage() : 1F;
		float chance = dropLevel * getPlayerDropLevel(player) * modifier * durability;
		List<ItemStack> parts = new ArrayList<>();
		for (SalvageRecipe.Output output : recipe.getOutputs())
			for (int i = 0; i < output.stack().getCount(); i++)
				if (level.random.nextFloat() * 1.25F < chance)
					parts.add(SalvageRecipe.makePiece(output, junk));
		for (ItemStack part : parts)
		{
			ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, part);
			entity.setPickUpDelay(10);
			level.addFreshEntity(entity);
		}
		RecipeRewards.give(player, recipe.getSkill(), recipe.getSkillXp(), recipe.getVanillaXp(), parts.size());
		level.playSound(null, pos, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1F, 1F);
		level.playSound(null, pos, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 0.5F, 1.5F);
		level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 1F, 0.5F);
		return true;
	}
}
