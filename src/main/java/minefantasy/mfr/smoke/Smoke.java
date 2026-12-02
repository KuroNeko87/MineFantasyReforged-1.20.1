/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.smoke;

import minefantasy.mfr.init.MFREntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Smoke from forges, crucibles and bloomeries (1.12.2 api.refine.SmokeMechanics). Indoor sources push smoke into an
 * extractor chimney next to or above them; without one it comes out as smoke clouds that make people sick.
 * Chimneys pass it upward and let it out at the top.
 */
public final class Smoke {

	private Smoke() {}

	/** Server only. A source below a room: an extractor chimney within a block takes it, otherwise it fills the room */
	public static void emitIndirect(Level level, BlockPos pos, int value)
	{
		if (tryUseChimney(level, pos, value, true))
			return;
		for (int x = -1; x <= 1; x++)
			for (int y = 0; y <= 1; y++)
				for (int z = -1; z <= 1; z++)
					if (tryUseChimney(level, pos.offset(x, y, z), value, true))
						return;
		spawn(level, pos, value);
	}

	/**
	 * Lets smoke out of the top of pos: into the carrier above if it has room, else as clouds when nothing solid is
	 * in the way.
	 *
	 * @return -1 blocked, 0 handed to the carrier above, 1 let out
	 */
	public static int emit(Level level, BlockPos pos, int value)
	{
		BlockPos above = pos.above();
		BlockEntity blockEntity = level.getBlockEntity(above);
		if (blockEntity instanceof ISmokeCarrier carrier)
		{
			if (carrier.getSmoke() < carrier.getMaxSmoke())
			{
				add(carrier, value);
				return 0;
			}
			return -1;
		}
		if (level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN))
			return -1;
		spawn(level, above, value);
		return 1;
	}

	/** Emits up to max of a carrier's smoke from its top (1.12.2 emitSmokeFromCarrier) */
	public static void emitFromCarrier(Level level, BlockPos pos, ISmokeCarrier carrier, int max)
	{
		int value = Math.min(carrier.getSmoke(), max >= 0 ? max : Integer.MAX_VALUE);
		if (value > 0 && emit(level, pos, value) != -1)
			add(carrier, -value);
	}

	private static boolean tryUseChimney(Level level, BlockPos pos, int value, boolean indirect)
	{
		if (level.getBlockEntity(pos) instanceof ISmokeCarrier carrier && (!indirect || carrier.canAbsorbIndirect())
				&& carrier.getSmoke() < carrier.getMaxSmoke())
		{
			add(carrier, value);
			return true;
		}
		return false;
	}

	public static void add(ISmokeCarrier carrier, int value)
	{
		carrier.setSmoke(Math.max(0, carrier.getSmoke() + value));
	}

	/** Smoke clouds at a position: about half of the value becomes a cloud entity */
	public static void spawn(Level level, BlockPos pos, int value)
	{
		if (level.isClientSide)
			return;
		RandomSource random = level.random;
		for (int i = 0; i < value; i++)
		{
			if (random.nextInt(2) != 0)
				continue;
			float spray = 0.005F;
			SmokeEntity smoke = new SmokeEntity(MFREntities.SMOKE.get(), level);
			smoke.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			smoke.push(random.nextFloat() * spray - spray / 2, 0.001, random.nextFloat() * spray - spray / 2);
			level.addFreshEntity(smoke);
		}
	}

	/** Every block over the 3x3 around pos sees the sky (1.12.2 isOutside) */
	public static boolean isOutside(Level level, BlockPos pos)
	{
		for (int x = -1; x <= 1; x++)
			for (int z = -1; z <= 1; z++)
				if (!level.canSeeSky(pos.offset(x, 1, z)))
					return false;
		return true;
	}
}
