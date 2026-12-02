/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gadget;

import minefantasy.mfr.item.MFRItem;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A tinderbox (1.12.2 ItemLighter): a cheap fire starter whose sparks only catch half the time. It lights fires,
 * forges, firepits and bloomeries like flint and steel, and only wears when a spark catches.
 */
public class TinderboxItem extends MFRItem {

	private final float chance;

	public TinderboxItem(Properties properties, float chance, int uses)
	{
		super(properties.durability(uses));
		this.chance = chance;
	}

	public float getChance()
	{
		return chance;
	}

	public enum Result {
		/** Not a fire starter */
		NONE,
		/** Lit */
		LIT,
		/** A spark that didn't catch */
		FAILED
	}

	/**
	 * Tries to light something with what the player holds (1.12.2 ItemLighter.tryUse): flint and steel and fire
	 * charges always work, a tinderbox at its chance. Plays the sound and uses up or wears the lighter when it lights.
	 * Call server side, and only when there's something to light.
	 */
	public static Result tryLight(Level level, BlockPos pos, Player player, InteractionHand hand)
	{
		ItemStack held = player.getItemInHand(hand);
		boolean charge = held.getItem() instanceof FireChargeItem;
		boolean works;
		if (held.getItem() instanceof FlintAndSteelItem || charge)
			works = true;
		else if (held.getItem() instanceof TinderboxItem tinderbox)
			works = player.getRandom().nextFloat() < tinderbox.getChance();
		else
			return Result.NONE;
		level.playSound(null, pos, charge ? SoundEvents.FIRECHARGE_USE : SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1F,
				player.getRandom().nextFloat() * 0.4F + 0.8F);
		if (!works)
			return Result.FAILED;
		if (!player.getAbilities().instabuild)
		{
			if (charge)
				held.shrink(1);
			else
				held.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(hand));
		}
		return Result.LIT;
	}

	/** Lighting the ground (1.12.2 onItemUse) */
	@Override
	public InteractionResult useOn(UseOnContext context)
	{
		Player player = context.getPlayer();
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
		if (player == null || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand()))
			return InteractionResult.FAIL;
		if (!level.isClientSide && BaseFireBlock.canBePlacedAt(level, pos, context.getHorizontalDirection())
				&& tryLight(level, pos, player, context.getHand()) == Result.LIT)
		{
			BlockState fire = BaseFireBlock.getState(level, pos);
			level.setBlock(pos, fire, 11);
			level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
