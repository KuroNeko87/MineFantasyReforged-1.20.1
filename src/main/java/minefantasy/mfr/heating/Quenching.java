/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.heating;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Where hot items can be quenched (1.12.2 TongsHelper.getWaterSource). A trough costs nothing; a water source block is
 * used up and hurts the item by 25%, a water cauldron by 10%.
 */
public final class Quenching {

	private Quenching() {}

	public static boolean isWaterSource(Level level, BlockPos pos)
	{
		if (level.getBlockEntity(pos) instanceof IQuenchBlock quench)
			return quench.canQuench();
		return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos).isSource()
				|| level.getBlockState(pos).is(Blocks.WATER_CAULDRON);
	}

	/** Server only: uses the source up. Returns the durability hazard in percent, or -1 when there's no water */
	public static float useWaterSource(Level level, BlockPos pos)
	{
		if (level.getBlockEntity(pos) instanceof IQuenchBlock quench)
			return quench.quench();
		if (level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos).isSource())
		{
			level.removeBlock(pos, false);
			return 25F;
		}
		if (level.getBlockState(pos).is(Blocks.WATER_CAULDRON))
			return 10F;
		return -1F;
	}

	public static void effects(Level level, BlockPos pos)
	{
		level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1F, 1F);
		level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 2F, 0.5F);
		if (level instanceof ServerLevel server)
			server.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 5, 0.1, 0.05, 0.1, 0.02);
	}
}
