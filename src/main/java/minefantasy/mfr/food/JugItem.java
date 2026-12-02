/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.food;

import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.item.MFRItem;
import minefantasy.mfr.stamina.Stamina;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Clay jugs (1.12.2 ItemJug). An empty one fills from water; water restores 10 stamina, milk also clears potion
 * effects. You only drink when it does something.
 */
public class JugItem extends MFRItem {

	public enum Contents { EMPTY, WATER, MILK }

	private final Contents contents;

	public JugItem(Properties properties, Contents contents)
	{
		super(properties);
		this.contents = contents;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (contents == Contents.EMPTY)
		{
			BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
			if (hit.getType() != HitResult.Type.BLOCK || !isWater(level, hit.getBlockPos()))
				return InteractionResultHolder.pass(stack);
			level.playSound(player, player.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.125F + level.random.nextFloat() / 4F,
					0.5F + level.random.nextFloat());
			ItemStack filled = ItemUtils.createFilledResult(stack, player, new ItemStack(MFRItems.JUG_WATER.get()));
			return InteractionResultHolder.sidedSuccess(filled, level.isClientSide);
		}
		if (!canDrink(player))
			return InteractionResultHolder.fail(stack);
		return ItemUtils.startUsingInstantly(level, player, hand);
	}

	private static boolean isWater(Level level, BlockPos pos)
	{
		return level.getFluidState(pos).is(FluidTags.WATER) || level.getBlockState(pos).is(Blocks.WATER_CAULDRON);
	}

	private boolean canDrink(Player player)
	{
		if (contents == Contents.MILK && !player.getActiveEffects().isEmpty())
			return true;
		return Stamina.affects(player) && Stamina.getValue(player) < Stamina.getMax(player);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity)
	{
		if (!(entity instanceof Player player) || contents == Contents.EMPTY)
			return stack;
		if (!level.isClientSide)
		{
			if (contents == Contents.MILK)
				player.curePotionEffects(new ItemStack(net.minecraft.world.item.Items.MILK_BUCKET));
			if (Stamina.isEnabled())
				Stamina.modify(player, 10F);
		}
		return ItemUtils.createFilledResult(stack, player, new ItemStack(MFRItems.JUG_EMPTY.get()), false);
	}

	@Override
	public int getUseDuration(ItemStack stack)
	{
		return contents == Contents.EMPTY ? 0 : 32;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack)
	{
		return contents == Contents.EMPTY ? UseAnim.NONE : UseAnim.DRINK;
	}
}
