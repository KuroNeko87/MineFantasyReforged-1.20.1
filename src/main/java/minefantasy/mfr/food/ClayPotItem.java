/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.food;

import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.item.MFRItem;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The clay pot (1.12.2 ItemBowl "clay_pot"): it holds flour, salt, sugar and the like, and scoops up salt water from
 * the sea, beaches, or water over sand.
 */
public class ClayPotItem extends MFRItem {

	public ClayPotItem(Properties properties)
	{
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		if (hit.getType() != HitResult.Type.BLOCK || !isSaltWater(level, hit.getBlockPos()))
			return InteractionResultHolder.pass(stack);
		level.playSound(player, player.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.125F + level.random.nextFloat() / 4F,
				0.5F + level.random.nextFloat());
		ItemStack filled = ItemUtils.createFilledResult(stack, player, new ItemStack(MFRItems.BOWL_WATER_SALT.get()));
		return InteractionResultHolder.sidedSuccess(filled, level.isClientSide);
	}

	private static boolean isSaltWater(Level level, BlockPos pos)
	{
		if (!level.getFluidState(pos).is(FluidTags.WATER))
			return false;
		var biome = level.getBiome(pos);
		if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_DEEP_OCEAN))
			return true;
		return level.getBlockState(pos.below()).is(BlockTags.SAND);
	}
}
