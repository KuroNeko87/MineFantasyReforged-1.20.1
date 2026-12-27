/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.block.BellowsBlock;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.heating.IBellowsUseable;
import minefantasy.mfr.init.MFRSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Bellows (1.12.2 TileEntityBellows): pumping them blows into the forge they point at, even through one solid block.
 * The press value drives the squeeze animation; it's set through a block event so every client sees it.
 */
public class BellowsBlockEntity extends BlockEntity {

	public static final int PRESS_EVENT = 1;
	private int press;

	public BellowsBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.BELLOWS.get(), pos, state);
	}

	public int getPress()
	{
		return press;
	}

	public static void tick(Level level, BlockPos pos, BlockState state, BellowsBlockEntity bellows)
	{
		if (bellows.press > 0)
			bellows.press = Math.max(0, bellows.press - 2);
	}

	/** One pump; ignored while the bellows are still mostly squeezed (1.12.2 interact) */
	public void pump(float power)
	{
		if (level == null || level.isClientSide || press >= 10)
			return;
		level.playSound(null, worldPosition, MFRSounds.BELLOWS.get(), SoundSource.BLOCKS, 1F, 1F);
		press = 50;
		level.blockEvent(worldPosition, getBlockState().getBlock(), PRESS_EVENT, press);
		IBellowsUseable target = getFacingForge();
		if (target != null)
			target.onUsedWithBellows(power);
	}

	/** Client side copy of the press from the block event */
	public void setPress(int press)
	{
		this.press = press;
	}

	@Nullable
	private IBellowsUseable getFacingForge()
	{
		Direction facing = getBlockState().getValue(BellowsBlock.FACING);
		BlockPos front = worldPosition.relative(facing);
		if (level.getBlockEntity(front) instanceof IBellowsUseable forge)
			return forge;
		if (level.getBlockState(front).isSolid() && level.getBlockEntity(front.relative(facing)) instanceof IBellowsUseable forge)
			return forge;
		return null;
	}
}
