/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.block.ChimneyBlock;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.smoke.ISmokeCarrier;
import minefantasy.mfr.smoke.Smoke;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Chimney (1.12.2 TileEntityChimney). Holds smoke and lets up to 5 a tick out of its top (into the chimney above,
 * or into the air). Pipes pass smoke up first, then sideways into wide chimneys and other pipes, down only when
 * nearly full. A chimney that's overfull and can't vent may blow up.
 */
public class ChimneyBlockEntity extends BlockEntity implements ISmokeCarrier {

	private int smoke;
	private int sharedCooldown;

	public ChimneyBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.CHIMNEY.get(), pos, state);
	}

	private ChimneyBlock block()
	{
		return (ChimneyBlock) getBlockState().getBlock();
	}

	@Override
	public int getSmoke()
	{
		return smoke;
	}

	@Override
	public void setSmoke(int smoke)
	{
		this.smoke = smoke;
		setChanged();
	}

	@Override
	public int getMaxSmoke()
	{
		return getBlockState().getBlock() instanceof ChimneyBlock chimney ? chimney.getSize() : 5;
	}

	@Override
	public boolean canAbsorbIndirect()
	{
		return getBlockState().getBlock() instanceof ChimneyBlock chimney && chimney.isIndirect();
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, ChimneyBlockEntity chimney)
	{
		if (chimney.sharedCooldown > 0)
			chimney.sharedCooldown--;
		if (chimney.smoke > 0)
		{
			if (!chimney.block().isPipe())
				Smoke.emitFromCarrier(level, pos, chimney, 5);
			else if (chimney.tryShare())
				chimney.sharedCooldown = 5;
		}
		if (chimney.smoke > chimney.getMaxSmoke() && level.random.nextInt(500) == 0)
			level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2F, Level.ExplosionInteraction.BLOCK);
	}

	private boolean tryShare()
	{
		if (passTo(Direction.UP, true, false))
			return true;
		for (Direction side : Direction.Plane.HORIZONTAL)
			if (passTo(side, false, true))
				return true;
		return getMaxSmoke() - smoke <= 5 && passTo(Direction.DOWN, false, false);
	}

	private boolean passTo(Direction direction, boolean priority, boolean sideways)
	{
		if (!(level.getBlockEntity(worldPosition.relative(direction)) instanceof ChimneyBlockEntity other))
			return false;
		if (sideways && !(other.block().isWide() || other.block().isPipe()))
			return false;
		int room = other.getMaxSmoke() - other.smoke;
		int limit = priority ? other.getMaxSmoke() : smoke;
		if (other.sharedCooldown > 0 || room <= 0 || other.smoke >= limit)
			return false;
		int pass = Math.min(room, 5);
		other.setSmoke(other.smoke + pass);
		setSmoke(smoke - pass);
		return true;
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.putInt("smoke", smoke);
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		smoke = tag.getInt("smoke");
	}
}
