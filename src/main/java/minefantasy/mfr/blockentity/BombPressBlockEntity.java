/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.init.MFRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Bomb press (1.12.2 TileEntityBombPress): sits on a bomb crafting table and builds what's in it in one push,
 * when right-clicked or powered by redstone. The press slams down and slowly rises again.
 */
public class BombPressBlockEntity extends BlockEntity {

	public static final int PRESS_EVENT = 1;

	/** 1 just pressed, back to 0 over a second */
	private float animation;
	private float lastAnimation;

	public BombPressBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.BOMB_PRESS.get(), pos, state);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, BombPressBlockEntity press)
	{
		press.lastAnimation = press.animation;
		boolean powered = level.hasNeighborSignal(pos);
		if (!level.isClientSide && powered && press.animation <= 0F)
			press.use(null);
		if (!powered && press.animation > 0F)
			press.animation = Math.max(0F, press.animation - 0.05F);
	}

	/** Presses the bench below, if the press is up */
	public void use(@Nullable Player player)
	{
		if (level == null || level.isClientSide || animation > 0F)
			return;
		if (level.getBlockEntity(worldPosition.below()) instanceof BombBenchBlockEntity bench)
		{
			bench.tryCraft(player, true);
			level.blockEvent(worldPosition, getBlockState().getBlock(), PRESS_EVENT, 0);
			level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1F, 0.75F);
		}
	}

	public void press()
	{
		animation = lastAnimation = 1F;
	}

	public float getAnimation(float partialTick)
	{
		return lastAnimation + (animation - lastAnimation) * partialTick;
	}
}
