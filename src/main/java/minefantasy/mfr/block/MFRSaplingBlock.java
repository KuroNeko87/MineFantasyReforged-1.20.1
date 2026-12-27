/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Yew, ironbark and ebony saplings (1.12.2 BlockSaplingMF): grow like vanilla saplings but slower; vanilla's
 * 1 in 7 chance per random tick is divided by the growth modifier (yew 4, ironbark 8, ebony 10).
 */
public class MFRSaplingBlock extends SaplingBlock {

	private final float growthModifier;

	public MFRSaplingBlock(AbstractTreeGrower grower, float growthModifier, Properties properties)
	{
		super(grower, properties);
		this.growthModifier = growthModifier;
	}

	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
	{
		if (!level.isAreaLoaded(pos, 1))
			return;
		if (level.getMaxLocalRawBrightness(pos.above()) >= 9 && random.nextFloat() * 100F < 14.30F / growthModifier)
			advanceTree(level, pos, state, random);
	}

	/** Bone meal: 1.12.2 used a flat 45% per use */
	@Override
	public boolean isBonemealSuccess(net.minecraft.world.level.Level level, RandomSource random, BlockPos pos, BlockState state)
	{
		return random.nextFloat() < 0.45F;
	}
}
